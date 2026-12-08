package com.tuitiondesk.service;

import com.tuitiondesk.config.UploadProperties;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.util.TenantLogoSupport;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

@Service
public class LogoStorageService {

    private static final String LOGO_SUBDIR = "logos";
    private static final Map<String, String> EXTENSIONS = Map.of(
            MediaType.IMAGE_PNG_VALUE, ".png",
            MediaType.IMAGE_JPEG_VALUE, ".jpg",
            "image/jpg", ".jpg",
            "image/webp", ".webp",
            "image/gif", ".gif"
    );

    private final UploadProperties uploadProperties;

    public LogoStorageService(UploadProperties uploadProperties) {
        this.uploadProperties = uploadProperties;
    }

    public void storeLogo(Tenant tenant, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Logo file is required");
        }
        if (file.getSize() > TenantLogoSupport.MAX_LOGO_BYTES) {
            throw new RuntimeException("Logo must be 2 MB or smaller");
        }
        String contentType = TenantLogoSupport.normalizeContentType(file.getContentType());
        String extension = EXTENSIONS.get(contentType);
        if (extension == null) {
            throw new RuntimeException("Logo must be a PNG, JPEG, WEBP, or GIF image");
        }
        if (tenant.getId() == null) {
            throw new RuntimeException("Tenant must be saved before uploading a logo");
        }

        deleteStoredFile(tenant.getLogoPath());

        String relativePath = LOGO_SUBDIR + "/tenant-" + tenant.getId() + "-" + System.currentTimeMillis() + extension;
        Path target = resolvePath(relativePath);
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException ex) {
            throw new RuntimeException("Could not store logo file", ex);
        }
        tenant.setLogoPath(relativePath);
    }

    public void clearLogo(Tenant tenant) {
        deleteStoredFile(tenant.getLogoPath());
        tenant.setLogoPath(null);
    }

    public byte[] readLogoBytes(Tenant tenant) {
        if (!tenant.hasLogo()) {
            throw new RuntimeException("Logo not found");
        }
        Path path = resolvePath(tenant.getLogoPath());
        if (!Files.isRegularFile(path)) {
            throw new RuntimeException("Logo not found");
        }
        try {
            return Files.readAllBytes(path);
        } catch (IOException ex) {
            throw new RuntimeException("Could not read logo file", ex);
        }
    }

    public String contentTypeFor(Tenant tenant) {
        String path = tenant.getLogoPath();
        if (path == null) {
            return MediaType.IMAGE_PNG_VALUE;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG_VALUE;
        }
        if (lower.endsWith(".webp")) {
            return "image/webp";
        }
        if (lower.endsWith(".gif")) {
            return MediaType.IMAGE_GIF_VALUE;
        }
        return MediaType.IMAGE_PNG_VALUE;
    }

    /** Public URL path, e.g. {@code /uploads/logos/tenant-1.png}. */
    public String toPublicUrl(String logoPath) {
        if (logoPath == null || logoPath.isBlank()) {
            return null;
        }
        String publicPath = uploadProperties.getPublicPath();
        if (publicPath.endsWith("/")) {
            publicPath = publicPath.substring(0, publicPath.length() - 1);
        }
        String relative = logoPath.startsWith("/") ? logoPath.substring(1) : logoPath;
        return publicPath + "/" + relative;
    }

    private Path resolvePath(String relativePath) {
        Path root = Path.of(uploadProperties.getDir()).toAbsolutePath().normalize();
        Path resolved = root.resolve(relativePath).normalize();
        if (!resolved.startsWith(root)) {
            throw new RuntimeException("Invalid logo path");
        }
        return resolved;
    }

    private void deleteStoredFile(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolvePath(relativePath));
        } catch (IOException ignored) {
            // Best-effort cleanup; DB path is cleared regardless.
        }
    }
}
