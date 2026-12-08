package com.tuitiondesk.controller;

import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.StudentBulkUploadView;
import com.tuitiondesk.view.StudentView;
import com.tuitiondesk.service.StudentBulkUploadService;
import com.tuitiondesk.service.StudentService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentService studentService;
    private final StudentBulkUploadService studentBulkUploadService;

    public StudentController(StudentService studentService, StudentBulkUploadService studentBulkUploadService) {
        this.studentService = studentService;
        this.studentBulkUploadService = studentBulkUploadService;
    }

    @PostMapping
    public ResponseEntity<StudentView> registerStudent(@Valid @RequestBody StudentView studentDTO) {
        StudentView savedStudent = studentService.registerStudent(studentDTO);
        return new ResponseEntity<>(savedStudent, HttpStatus.CREATED);
    }

    @GetMapping("/bulk/template")
    public ResponseEntity<byte[]> downloadBulkTemplate() {
        byte[] file = studentBulkUploadService.buildTemplate();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=student-bulk-upload-template.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file);
    }

    @PostMapping(value = "/bulk/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<StudentBulkUploadView> bulkUpload(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(studentBulkUploadService.upload(file));
    }

    @PostMapping(value = "/bulk/results-excel", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<byte[]> downloadBulkResults(@RequestBody StudentBulkUploadView result) {
        byte[] file = studentBulkUploadService.buildResultExcel(result);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=student-bulk-upload-results.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(file);
    }

    @GetMapping(params = "page")
    public ResponseEntity<PageResponseView<StudentView>> searchStudents(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Integer rollNumber,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate joinedFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate joinedTo,
            @RequestParam(required = false) String enrollmentStatus,
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        return ResponseEntity.ok(studentService.searchStudents(
                page, size, name, rollNumber, joinedFrom, joinedTo, enrollmentStatus, includeInactive));
    }

    @GetMapping
    public ResponseEntity<List<StudentView>> getAllStudents() {
        return ResponseEntity.ok(studentService.getAllStudents());
    }

    @GetMapping("/active")
    public ResponseEntity<List<StudentView>> getActiveStudents() {
        return ResponseEntity.ok(studentService.getActiveStudents());
    }

    @GetMapping("/unenrolled")
    public ResponseEntity<List<StudentView>> getUnenrolledStudents() {
        return ResponseEntity.ok(studentService.getUnenrolledStudents());
    }

    @GetMapping("/{id}")
    public ResponseEntity<StudentView> getStudentById(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.getStudentById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<StudentView> updateStudent(@PathVariable Long id,
                                                     @Valid @RequestBody StudentView studentDTO) {
        return ResponseEntity.ok(studentService.updateStudent(id, studentDTO));
    }

    @PostMapping(value = "/{id}/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<StudentView> uploadPhoto(
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(studentService.uploadPhoto(id, file));
    }

    @DeleteMapping("/{id}/photo")
    public ResponseEntity<StudentView> clearPhoto(@PathVariable Long id) {
        return ResponseEntity.ok(studentService.clearPhoto(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {
        studentService.deleteStudent(id);
        return ResponseEntity.noContent().build();
    }
}
