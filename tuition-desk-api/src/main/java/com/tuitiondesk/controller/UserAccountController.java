package com.tuitiondesk.controller;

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

    @PostMapping
    public ResponseEntity<UserAccountView> create(@Valid @RequestBody UserAccountView request) {
        return new ResponseEntity<>(userAccountService.createUser(request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserAccountView> update(@PathVariable Long id, @RequestBody UserAccountView request) {
        return ResponseEntity.ok(userAccountService.updateUser(id, request));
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
