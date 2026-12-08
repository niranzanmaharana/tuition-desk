package com.tuitiondesk.controller;

import com.tuitiondesk.service.SalaryPaymentService;
import com.tuitiondesk.service.TeacherService;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.SalaryPaymentView;
import com.tuitiondesk.view.TeacherView;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/teachers")
public class TeacherController {

    private final TeacherService teacherService;
    private final SalaryPaymentService salaryPaymentService;

    public TeacherController(TeacherService teacherService, SalaryPaymentService salaryPaymentService) {
        this.teacherService = teacherService;
        this.salaryPaymentService = salaryPaymentService;
    }

    @PostMapping
    public ResponseEntity<TeacherView> createTeacher(@Valid @RequestBody TeacherView request) {
        return new ResponseEntity<>(teacherService.createTeacher(request), HttpStatus.CREATED);
    }

    @GetMapping(params = "page")
    public ResponseEntity<PageResponseView<TeacherView>> searchTeachers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate joinedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate joinedTo,
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        return ResponseEntity.ok(teacherService.searchTeachers(
                page, size, name, joinedFrom, joinedTo, includeInactive));
    }

    @GetMapping
    public ResponseEntity<List<TeacherView>> getAllTeachers() {
        return ResponseEntity.ok(teacherService.getAllTeachers());
    }

    @GetMapping("/active")
    public ResponseEntity<List<TeacherView>> getActiveTeachers() {
        return ResponseEntity.ok(teacherService.getActiveTeachers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<TeacherView> getTeacherById(@PathVariable Long id) {
        return ResponseEntity.ok(teacherService.getTeacherById(id));
    }

    @GetMapping("/{id}/salaries")
    public ResponseEntity<List<SalaryPaymentView>> getTeacherSalaries(@PathVariable Long id) {
        return ResponseEntity.ok(salaryPaymentService.getPaymentsByTeacherId(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<TeacherView> updateTeacher(
            @PathVariable Long id,
            @Valid @RequestBody TeacherView request) {
        return ResponseEntity.ok(teacherService.updateTeacher(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTeacher(@PathVariable Long id) {
        teacherService.deleteTeacher(id);
        return ResponseEntity.noContent().build();
    }
}
