package com.tuitiondesk.service;

import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.SubjectView;
import com.tuitiondesk.entity.Subject;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.SubjectRepository;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.spec.StatusEntitySpecs;
import com.tuitiondesk.security.TenantContext;
import com.tuitiondesk.util.TextNormalizer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final TenantRepository tenantRepository;
    private final EntitlementService entitlementService;

    public SubjectService(
            SubjectRepository subjectRepository,
            TenantRepository tenantRepository,
            EntitlementService entitlementService) {
        this.subjectRepository = subjectRepository;
        this.tenantRepository = tenantRepository;
        this.entitlementService = entitlementService;
    }

    public SubjectView createSubject(SubjectView dto) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SUBJECTS, true);
        Long tenantId = TenantContext.requireTenantId();
        Tenant tenant = requireTenant(tenantId);
        String name = TextNormalizer.upperRequired(dto.getName(), "Subject name");
        ensureUniqueName(tenantId, name, null);

        Subject subject = new Subject();
        subject.setTenant(tenant);
        subject.setName(name);
        subject.setStatus(dto.getStatus() != null && !dto.getStatus().isBlank()
                ? dto.getStatus().trim().toUpperCase(Locale.ROOT)
                : "ACTIVE");
        return toDTO(subjectRepository.save(subject));
    }

    /** Find an existing subject by name (case-insensitive) or create it. */
    public SubjectView findOrCreateByName(String rawName) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SUBJECTS, true);
        Long tenantId = TenantContext.requireTenantId();
        Tenant tenant = requireTenant(tenantId);
        String name = TextNormalizer.upperRequired(rawName, "Subject name");

        return subjectRepository.findByTenantIdAndNameIgnoreCase(tenantId, name)
                .map(this::toDTO)
                .orElseGet(() -> {
                    Subject subject = new Subject();
                    subject.setTenant(tenant);
                    subject.setName(name);
                    subject.setStatus("ACTIVE");
                    return toDTO(subjectRepository.save(subject));
                });
    }

    public List<SubjectView> getAllSubjects() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SUBJECTS, false);
        Long tenantId = TenantContext.requireTenantId();
        return subjectRepository.findByTenantIdOrderByNameAsc(tenantId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public PageResponseView<SubjectView> searchSubjectsPaged(
            int page, int size, String name, boolean includeInactive) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SUBJECTS, false);
        Long tenantId = TenantContext.requireTenantId();
        int pageIndex = Math.max(page, 0);
        int pageSize = size > 0 ? Math.min(size, 100) : 20;

        Specification<Subject> spec = Specification
                .where(StatusEntitySpecs.<Subject>tenantId(tenantId))
                .and(StatusEntitySpecs.activeUnlessIncluded(includeInactive))
                .and(StatusEntitySpecs.nameContains(name));

        Page<Subject> result = subjectRepository.findAll(
                spec, PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.ASC, "name")));
        List<SubjectView> content = result.getContent().stream().map(this::toDTO).collect(Collectors.toList());
        return PageResponseView.map(result, content);
    }

    public List<SubjectView> searchSubjects(String query, boolean activeOnly) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SUBJECTS, false);
        Long tenantId = TenantContext.requireTenantId();
        String q = query == null ? "" : query.trim();
        List<Subject> subjects;
        if (q.isEmpty()) {
            subjects = activeOnly
                    ? subjectRepository.findByTenantIdAndStatusOrderByNameAsc(tenantId, "ACTIVE")
                    : subjectRepository.findByTenantIdOrderByNameAsc(tenantId);
        } else if (activeOnly) {
            subjects = subjectRepository.findByTenantIdAndStatusAndNameContainingIgnoreCaseOrderByNameAsc(
                    tenantId, "ACTIVE", q);
        } else {
            subjects = subjectRepository.findByTenantIdAndNameContainingIgnoreCaseOrderByNameAsc(tenantId, q);
        }
        return subjects.stream().map(this::toDTO).collect(Collectors.toList());
    }

    public SubjectView getSubjectById(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SUBJECTS, false);
        return toDTO(requireSubject(id));
    }

    public SubjectView updateSubject(Long id, SubjectView dto) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SUBJECTS, true);
        Long tenantId = TenantContext.requireTenantId();
        Subject existing = requireSubject(id);
        String name = TextNormalizer.upperRequired(dto.getName(), "Subject name");
        ensureUniqueName(tenantId, name, id);
        existing.setName(name);
        if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
            existing.setStatus(dto.getStatus().trim().toUpperCase(Locale.ROOT));
        }
        return toDTO(subjectRepository.save(existing));
    }

    public void deactivateSubject(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SUBJECTS, true);
        Subject subject = requireSubject(id);
        subject.setStatus("INACTIVE");
        subjectRepository.save(subject);
    }

    public List<Subject> resolveSubjects(List<Long> subjectIds) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SUBJECTS, false);
        Long tenantId = TenantContext.requireTenantId();
        if (subjectIds == null || subjectIds.isEmpty()) {
            return List.of();
        }
        List<Long> distinctIds = subjectIds.stream().distinct().toList();
        List<Subject> found = subjectRepository.findByTenantIdAndIdIn(tenantId, distinctIds);
        if (found.size() != distinctIds.size()) {
            throw new RuntimeException("One or more subjects were not found");
        }
        return found;
    }

    private void ensureUniqueName(Long tenantId, String name, Long excludeId) {
        boolean exists = excludeId == null
                ? subjectRepository.existsByTenantIdAndNameIgnoreCase(tenantId, name)
                : subjectRepository.existsByTenantIdAndNameIgnoreCaseAndIdNot(tenantId, name, excludeId);
        if (exists) {
            throw new RuntimeException("A subject with this name already exists");
        }
    }

    private Subject requireSubject(Long id) {
        Long tenantId = TenantContext.requireTenantId();
        return subjectRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new RuntimeException("Subject not found"));
    }

    private Tenant requireTenant(Long tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));
    }

    private SubjectView toDTO(Subject subject) {
        SubjectView dto = new SubjectView();
        dto.setId(subject.getId());
        dto.setName(subject.getName());
        dto.setStatus(subject.getStatus());
        dto.setCreatedAt(subject.getCreatedAt());
        return dto;
    }
}
