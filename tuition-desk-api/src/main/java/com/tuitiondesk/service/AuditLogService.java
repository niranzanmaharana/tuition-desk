package com.tuitiondesk.service;

import com.tuitiondesk.view.AuditLogResponseView;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.entity.AuditLog;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.AuditLogRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.security.TenantContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class AuditLogService {

    private static final int MAX_LOOKBACK_DAYS = 7;

    private final AuditLogRepository auditLogRepository;
    private final UserAccountRepository userAccountRepository;
    private final EntitlementService entitlementService;

    public AuditLogService(
            AuditLogRepository auditLogRepository,
            UserAccountRepository userAccountRepository,
            EntitlementService entitlementService) {
        this.auditLogRepository = auditLogRepository;
        this.userAccountRepository = userAccountRepository;
        this.entitlementService = entitlementService;
    }

    /**
     * @param scope MINE (default) or ORG — ORG requires {@code FEATURE_ACTIVITY_ORG}
     *              (Org Admin has all entitled features; Staff need an explicit grant)
     */
    public PageResponseView<AuditLogResponseView> search(
            String scope,
            LocalDateTime from,
            LocalDateTime to,
            String entityName,
            int page,
            int size) {
        entitlementService.requireAnyFeature(false,
                FeatureCodes.FEATURE_ACTIVITY_OWN,
                FeatureCodes.FEATURE_ACTIVITY_ORG);

        TenantContext.AuthPrincipal principal = TenantContext.get();
        if (principal == null || principal.userId() == null) {
            throw new RuntimeException("Not authenticated");
        }
        if (principal.tenantId() == null) {
            throw new RuntimeException("Activity logs are only available for organization users");
        }

        boolean orgScope = scope != null && "ORG".equalsIgnoreCase(scope.trim());
        if (orgScope) {
            entitlementService.requireFeature(FeatureCodes.FEATURE_ACTIVITY_ORG, false);
        } else {
            entitlementService.requireFeature(FeatureCodes.FEATURE_ACTIVITY_OWN, false);
        }

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime earliest = now.minusDays(MAX_LOOKBACK_DAYS);
        LocalDateTime rangeFrom = from != null && from.isAfter(earliest) ? from : earliest;
        LocalDateTime rangeTo = to != null && to.isBefore(now) ? to : now;
        if (!rangeTo.isAfter(rangeFrom)) {
            rangeTo = now;
            rangeFrom = earliest;
        }

        Long filterUserId = orgScope ? null : principal.userId();
        String entityFilter = entityName != null && !entityName.isBlank() ? entityName.trim() : null;

        int pageIndex = Math.max(page, 0);
        int pageSize = size > 0 ? Math.min(size, 100) : 20;

        Page<AuditLog> result = auditLogRepository.search(
                principal.tenantId(),
                rangeFrom,
                rangeTo,
                filterUserId,
                entityFilter,
                PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.DESC, "createdAt", "id")));

        Map<Long, String> usernames = loadUsernames(result.getContent());
        List<AuditLogResponseView> content = result.getContent().stream()
                .map(log -> toDto(log, usernames))
                .collect(Collectors.toList());
        return PageResponseView.map(result, content);
    }

    private Map<Long, String> loadUsernames(List<AuditLog> logs) {
        Set<Long> ids = logs.stream()
                .map(AuditLog::getCreatedBy)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<Long, String> map = new HashMap<>();
        for (UserAccount user : userAccountRepository.findAllById(ids)) {
            map.put(user.getId(), user.getUsername());
        }
        return map;
    }

    private AuditLogResponseView toDto(AuditLog log, Map<Long, String> usernames) {
        AuditLogResponseView dto = new AuditLogResponseView();
        dto.setId(log.getId());
        dto.setSessionId(log.getSessionId());
        dto.setTenantId(log.getTenantId());
        dto.setEntityName(log.getEntityName());
        dto.setEntityId(log.getEntityId());
        dto.setAction(log.getAction());
        dto.setFieldName(log.getFieldName());
        dto.setOldValue(log.getOldValue());
        dto.setNewValue(log.getNewValue());
        dto.setCreatedBy(log.getCreatedBy());
        dto.setCreatedAt(log.getCreatedAt());
        if (log.getCreatedBy() != null) {
            dto.setActorUsername(usernames.getOrDefault(log.getCreatedBy(), "User #" + log.getCreatedBy()));
        }
        return dto;
    }
}
