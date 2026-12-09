package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class AuditLogResponseView {

    private Long id;
    private String sessionId;
    private Long tenantId;
    private String entityName;
    private String entityId;
    private String action;
    private String fieldName;
    private String oldValue;
    private String newValue;
    private Long createdBy;
    private String actorUsername;
    private LocalDateTime createdAt;

}
