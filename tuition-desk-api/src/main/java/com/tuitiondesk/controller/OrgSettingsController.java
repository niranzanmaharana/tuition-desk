package com.tuitiondesk.controller;

import com.tuitiondesk.view.AuthResponseView;
import com.tuitiondesk.view.OrgSettingsResponseView;
import com.tuitiondesk.view.UpdateOrgSettingsRequestView;
import com.tuitiondesk.service.OrgSettingsService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/org")
public class OrgSettingsController {

    private final OrgSettingsService orgSettingsService;

    public OrgSettingsController(OrgSettingsService orgSettingsService) {
        this.orgSettingsService = orgSettingsService;
    }

    @GetMapping("/settings")
    public ResponseEntity<OrgSettingsResponseView> getSettings() {
        return ResponseEntity.ok(orgSettingsService.getSettings());
    }

    @PutMapping("/settings")
    public ResponseEntity<AuthResponseView> updateSettings(@Valid @RequestBody UpdateOrgSettingsRequestView request) {
        return ResponseEntity.ok(orgSettingsService.updateSettings(request));
    }

    @PostMapping(value = "/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AuthResponseView> uploadLogo(@RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(orgSettingsService.uploadLogo(file));
    }

    @DeleteMapping("/logo")
    public ResponseEntity<AuthResponseView> clearLogo() {
        return ResponseEntity.ok(orgSettingsService.clearLogo());
    }

    @GetMapping("/logo")
    public ResponseEntity<byte[]> getLogo() {
        OrgSettingsService.LogoPayload logo = orgSettingsService.getLogo();
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate().getHeaderValue())
                .contentType(MediaType.parseMediaType(logo.contentType()))
                .body(logo.bytes());
    }
}
