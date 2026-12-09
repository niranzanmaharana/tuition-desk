package com.tuitiondesk.controller;

import com.tuitiondesk.view.CreateTenantAdminRequestView;
import com.tuitiondesk.view.TenantEntitlementsView;
import com.tuitiondesk.view.TenantView;
import com.tuitiondesk.view.UserAccountView;
import com.tuitiondesk.service.EntitlementService;
import com.tuitiondesk.service.OrgSettingsService;
import com.tuitiondesk.service.TenantService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/tenants")
public class TenantController {

    private final TenantService tenantService;
    private final EntitlementService entitlementService;

    public TenantController(TenantService tenantService, EntitlementService entitlementService) {
        this.tenantService = tenantService;
        this.entitlementService = entitlementService;
    }

    @GetMapping
    public ResponseEntity<List<TenantView>> list() {
        return ResponseEntity.ok(tenantService.listTenants());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TenantView> get(@PathVariable Long id) {
        return ResponseEntity.ok(tenantService.getTenant(id));
    }

    @PostMapping
    public ResponseEntity<TenantView> create(@Valid @RequestBody TenantView request) {
        return new ResponseEntity<>(tenantService.createTenant(request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TenantView> update(@PathVariable Long id, @RequestBody TenantView request) {
        return ResponseEntity.ok(tenantService.updateTenant(id, request));
    }

    @PostMapping(value = "/{id}/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<TenantView> uploadLogo(
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(tenantService.uploadLogo(id, file));
    }

    @DeleteMapping("/{id}/logo")
    public ResponseEntity<TenantView> clearLogo(@PathVariable Long id) {
        return ResponseEntity.ok(tenantService.clearLogo(id));
    }

    @GetMapping("/{id}/logo")
    public ResponseEntity<byte[]> getLogo(@PathVariable Long id) {
        OrgSettingsService.LogoPayload logo = tenantService.getLogo(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate().getHeaderValue())
                .contentType(MediaType.parseMediaType(logo.contentType()))
                .body(logo.bytes());
    }

    @GetMapping("/{id}/entitlements")
    public ResponseEntity<TenantEntitlementsView> getEntitlements(@PathVariable Long id) {
        return ResponseEntity.ok(entitlementService.getTenantEntitlements(id));
    }

    @PutMapping("/{id}/entitlements")
    public ResponseEntity<TenantEntitlementsView> updateEntitlements(
            @PathVariable Long id,
            @RequestBody TenantEntitlementsView request) {
        return ResponseEntity.ok(entitlementService.updateTenantEntitlements(id, request));
    }

    @GetMapping("/{id}/admins")
    public ResponseEntity<List<UserAccountView>> listAdmins(@PathVariable Long id) {
        return ResponseEntity.ok(tenantService.listAdmins(id));
    }

    @PostMapping("/{id}/admins")
    public ResponseEntity<UserAccountView> createAdmin(
            @PathVariable Long id,
            @Valid @RequestBody CreateTenantAdminRequestView request) {
        return new ResponseEntity<>(tenantService.createAdmin(id, request), HttpStatus.CREATED);
    }
}
