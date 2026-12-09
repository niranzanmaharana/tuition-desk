package com.tuitiondesk.audit;

import com.tuitiondesk.entity.AuditLog;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuditLogWriter {

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void writeAll(List<AuditLog> entries) {
        if (entries == null || entries.isEmpty()) {
            return;
        }
        for (AuditLog entry : entries) {
            entityManager.persist(entry);
        }
        entityManager.flush();
    }
}
