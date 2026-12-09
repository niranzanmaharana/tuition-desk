package com.tuitiondesk.controller;

import com.tuitiondesk.view.BatchView;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.service.BatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/batches")
public class BatchController {

    private final BatchService batchService;

    public BatchController(BatchService batchService) {
        this.batchService = batchService;
    }

    @PostMapping
    public ResponseEntity<BatchView> createBatch(@Valid @RequestBody BatchView batchDTO) {
        return new ResponseEntity<>(batchService.createBatch(batchDTO), HttpStatus.CREATED);
    }

    @GetMapping(params = "page")
    public ResponseEntity<PageResponseView<BatchView>> searchBatches(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) Long courseId,
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        return ResponseEntity.ok(
                batchService.searchBatches(page, size, name, code, courseId, includeInactive));
    }

    @GetMapping
    public ResponseEntity<List<BatchView>> getAllBatches(
            @RequestParam(required = false) Long courseId) {
        if (courseId != null) {
            return ResponseEntity.ok(batchService.getBatchesByCourse(courseId));
        }
        return ResponseEntity.ok(batchService.getAllBatches());
    }

    @GetMapping("/active")
    public ResponseEntity<List<BatchView>> getActiveBatches() {
        return ResponseEntity.ok(batchService.getActiveBatches());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BatchView> getBatchById(@PathVariable Long id) {
        return ResponseEntity.ok(batchService.getBatchById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<BatchView> updateBatch(@PathVariable Long id,
                                                @Valid @RequestBody BatchView batchDTO) {
        return ResponseEntity.ok(batchService.updateBatch(id, batchDTO));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deactivateBatch(@PathVariable Long id) {
        batchService.deactivateBatch(id);
        return ResponseEntity.noContent().build();
    }
}
