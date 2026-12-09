package com.tuitiondesk.controller;

import com.tuitiondesk.view.AuthResponseView;
import com.tuitiondesk.view.ChangePasswordRequestView;
import com.tuitiondesk.view.LoginRequestView;
import com.tuitiondesk.view.UpdateProfileRequestView;
import com.tuitiondesk.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseView> login(@Valid @RequestBody LoginRequestView request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponseView> me() {
        return ResponseEntity.ok(authService.me());
    }

    @PutMapping("/profile")
    public ResponseEntity<AuthResponseView> updateProfile(@Valid @RequestBody UpdateProfileRequestView request) {
        return ResponseEntity.ok(authService.updateProfile(request));
    }

    @PostMapping(value = "/profile/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AuthResponseView> uploadPhoto(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(authService.uploadPhoto(file));
    }

    @DeleteMapping("/profile/photo")
    public ResponseEntity<AuthResponseView> clearPhoto() {
        return ResponseEntity.ok(authService.clearPhoto());
    }

    @PutMapping("/password")
    public ResponseEntity<Void> changePassword(@Valid @RequestBody ChangePasswordRequestView request) {
        authService.changePassword(request);
        return ResponseEntity.noContent().build();
    }
}
