package com.tuitiondesk.controller;

import com.tuitiondesk.view.BulkEnrollmentRequestView;
import com.tuitiondesk.view.BulkEnrollmentResultView;
import com.tuitiondesk.view.EnrollmentView;
import com.tuitiondesk.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/enrollments")
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping
    public ResponseEntity<EnrollmentView> enroll(@Valid @RequestBody EnrollmentView dto) {
        return new ResponseEntity<>(enrollmentService.enroll(dto), HttpStatus.CREATED);
    }

    @PostMapping("/bulk")
    public ResponseEntity<BulkEnrollmentResultView> bulkEnroll(
            @Valid @RequestBody BulkEnrollmentRequestView request) {
        return new ResponseEntity<>(enrollmentService.bulkEnroll(request), HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<EnrollmentView>> getAllEnrollments() {
        return ResponseEntity.ok(enrollmentService.getAllEnrollments());
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<EnrollmentView>> getByStudent(@PathVariable Long studentId) {
        return ResponseEntity.ok(enrollmentService.getEnrollmentsByStudent(studentId));
    }

    @GetMapping("/batch/{batchId}")
    public ResponseEntity<List<EnrollmentView>> getByBatch(@PathVariable Long batchId) {
        return ResponseEntity.ok(enrollmentService.getEnrollmentsByBatch(batchId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EnrollmentView> getById(@PathVariable Long id) {
        return ResponseEntity.ok(enrollmentService.getEnrollmentById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EnrollmentView> update(@PathVariable Long id, @Valid @RequestBody EnrollmentView dto) {
        return ResponseEntity.ok(enrollmentService.updateEnrollment(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivate(@PathVariable Long id) {
        enrollmentService.deactivateEnrollment(id);
        return ResponseEntity.noContent().build();
    }
}
