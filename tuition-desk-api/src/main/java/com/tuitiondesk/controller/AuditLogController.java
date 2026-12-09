package com.tuitiondesk.controller;

import com.tuitiondesk.view.ActivityActorView;
import com.tuitiondesk.view.AuditLogResponseView;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.service.AuditLogService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/activity-logs")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<PageResponseView<AuditLogResponseView>> search(
            @RequestParam(defaultValue = "MINE") String scope,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) String entityName,
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(auditLogService.search(scope, from, to, entityName, userId, page, size));
    }

    @GetMapping("/actors")
    public ResponseEntity<List<ActivityActorView>> actors() {
        return ResponseEntity.ok(auditLogService.listActors());
    }
}
