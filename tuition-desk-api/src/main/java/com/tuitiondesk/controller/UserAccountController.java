package com.tuitiondesk.controller;

import com.tuitiondesk.view.EntitlementFeatureView;
import com.tuitiondesk.view.StaffFeatureGrantView;
import com.tuitiondesk.view.UserAccountView;
import com.tuitiondesk.service.UserAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserAccountController {

    private final UserAccountService userAccountService;

    public UserAccountController(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    @GetMapping
    public ResponseEntity<List<UserAccountView>> list() {
        return ResponseEntity.ok(userAccountService.listUsers());
    }

    @GetMapping("/assignable-features")
    public ResponseEntity<List<EntitlementFeatureView>> assignableFeatures() {
        return ResponseEntity.ok(userAccountService.listAssignableFeatures());
    }

    @PostMapping
    public ResponseEntity<UserAccountView> create(@Valid @RequestBody UserAccountView request) {
        return new ResponseEntity<>(userAccountService.createUser(request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserAccountView> update(@PathVariable Long id, @RequestBody UserAccountView request) {
        return ResponseEntity.ok(userAccountService.updateUser(id, request));
    }

    @GetMapping("/{id}/permissions")
    public ResponseEntity<List<StaffFeatureGrantView>> getPermissions(@PathVariable Long id) {
        return ResponseEntity.ok(userAccountService.getPermissions(id));
    }

    @PutMapping("/{id}/permissions")
    public ResponseEntity<List<StaffFeatureGrantView>> setPermissions(
            @PathVariable Long id,
            @RequestBody List<StaffFeatureGrantView> grants) {
        return ResponseEntity.ok(userAccountService.setPermissions(id, grants));
    }

    @PutMapping("/{id}/designation")
    public ResponseEntity<UserAccountView> changeDesignation(
            @PathVariable Long id,
            @RequestBody Map<String, Long> body) {
        return ResponseEntity.ok(userAccountService.changeDesignation(id, body.get("designationId")));
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<Void> resetPassword(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        userAccountService.resetPassword(id, body.get("password"));
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        userAccountService.deactivateUser(id);
        return ResponseEntity.noContent().build();
    }
}
