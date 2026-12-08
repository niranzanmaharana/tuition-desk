package com.tuitiondesk.service;

import com.tuitiondesk.config.UploadProperties;
import com.tuitiondesk.entity.Student;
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
public class StudentPhotoStorageService {

    private static final String PHOTO_SUBDIR = "students";
    private static final Map<String, String> EXTENSIONS = Map.of(
            MediaType.IMAGE_PNG_VALUE, ".png",
            MediaType.IMAGE_JPEG_VALUE, ".jpg",
            "image/jpg", ".jpg",
            "image/webp", ".webp",
            "image/gif", ".gif"
    );

    private final UploadProperties uploadProperties;

    public StudentPhotoStorageService(UploadProperties uploadProperties) {
        this.uploadProperties = uploadProperties;
    }

    public void storePhoto(Student student, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new RuntimeException("Photo file is required");
        }
        if (file.getSize() > TenantLogoSupport.MAX_LOGO_BYTES) {
            throw new RuntimeException("Photo must be 2 MB or smaller");
        }
        String contentType = TenantLogoSupport.normalizeContentType(file.getContentType());
        String extension = EXTENSIONS.get(contentType);
        if (extension == null) {
            throw new RuntimeException("Photo must be a PNG, JPEG, WEBP, or GIF image");
        }
        if (student.getId() == null) {
            throw new RuntimeException("Student must be saved before uploading a photo");
        }

        deleteStoredFile(student.getPhotoPath());

        String relativePath = PHOTO_SUBDIR + "/student-" + student.getId() + "-" + System.currentTimeMillis() + extension;
        Path target = resolvePath(relativePath);
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException ex) {
            throw new RuntimeException("Could not store student photo", ex);
        }
        student.setPhotoPath(relativePath);
    }

    public void clearPhoto(Student student) {
        deleteStoredFile(student.getPhotoPath());
        student.setPhotoPath(null);
    }

    public String toPublicUrl(String photoPath) {
        if (photoPath == null || photoPath.isBlank()) {
            return null;
        }
        String publicPath = uploadProperties.getPublicPath();
        if (publicPath.endsWith("/")) {
            publicPath = publicPath.substring(0, publicPath.length() - 1);
        }
        String relative = photoPath.startsWith("/") ? photoPath.substring(1) : photoPath;
        return publicPath + "/" + relative;
    }

    private Path resolvePath(String relativePath) {
        Path root = Path.of(uploadProperties.getDir()).toAbsolutePath().normalize();
        Path resolved = root.resolve(relativePath).normalize();
        if (!resolved.startsWith(root)) {
            throw new RuntimeException("Invalid photo path");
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
            // Best-effort cleanup
        }
    }
}
