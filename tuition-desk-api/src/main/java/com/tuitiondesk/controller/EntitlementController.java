package com.tuitiondesk.controller;

import com.tuitiondesk.service.EntitlementService;
import com.tuitiondesk.view.EntitlementModuleView;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/entitlements")
public class EntitlementController {

    private final EntitlementService entitlementService;

    public EntitlementController(EntitlementService entitlementService) {
        this.entitlementService = entitlementService;
    }

    @GetMapping("/catalog")
    public ResponseEntity<List<EntitlementModuleView>> catalog() {
        return ResponseEntity.ok(entitlementService.getCatalog());
    }
}
