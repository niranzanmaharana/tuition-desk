package com.tuitiondesk.controller;

import com.tuitiondesk.service.DesignationService;
import com.tuitiondesk.view.DesignationView;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/designations")
public class DesignationController {

    private final DesignationService designationService;

    public DesignationController(DesignationService designationService) {
        this.designationService = designationService;
    }

    @GetMapping
    public ResponseEntity<List<DesignationView>> list(
            @RequestParam(defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(designationService.list(activeOnly));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DesignationView> get(@PathVariable Long id) {
        return ResponseEntity.ok(designationService.get(id));
    }

    @PostMapping
    public ResponseEntity<DesignationView> create(@Valid @RequestBody DesignationView request) {
        return new ResponseEntity<>(designationService.create(request), HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<DesignationView> update(
            @PathVariable Long id, @RequestBody DesignationView request) {
        return ResponseEntity.ok(designationService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        designationService.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
