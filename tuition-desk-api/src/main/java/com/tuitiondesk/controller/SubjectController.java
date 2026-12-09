package com.tuitiondesk.controller;

import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.SubjectView;
import com.tuitiondesk.service.SubjectService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @PostMapping
    public ResponseEntity<SubjectView> createSubject(@Valid @RequestBody SubjectView subjectDTO) {
        return new ResponseEntity<>(subjectService.createSubject(subjectDTO), HttpStatus.CREATED);
    }

    @PostMapping("/find-or-create")
    public ResponseEntity<SubjectView> findOrCreate(@RequestBody Map<String, String> body) {
        String name = body.get("name");
        return ResponseEntity.ok(subjectService.findOrCreateByName(name));
    }

    @GetMapping(params = "page")
    public ResponseEntity<PageResponseView<SubjectView>> searchSubjectsPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String name,
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        return ResponseEntity.ok(subjectService.searchSubjectsPaged(page, size, name, includeInactive));
    }

    @GetMapping
    public ResponseEntity<List<SubjectView>> getSubjects(
            @RequestParam(required = false) String q,
            @RequestParam(required = false, defaultValue = "false") boolean activeOnly) {
        if (q != null || activeOnly) {
            return ResponseEntity.ok(subjectService.searchSubjects(q, activeOnly));
        }
        return ResponseEntity.ok(subjectService.getAllSubjects());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubjectView> getSubjectById(@PathVariable Long id) {
        return ResponseEntity.ok(subjectService.getSubjectById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SubjectView> updateSubject(@PathVariable Long id,
                                                    @Valid @RequestBody SubjectView subjectDTO) {
        return ResponseEntity.ok(subjectService.updateSubject(id, subjectDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivateSubject(@PathVariable Long id) {
        subjectService.deactivateSubject(id);
        return ResponseEntity.noContent().build();
    }
}
