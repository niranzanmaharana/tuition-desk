package com.tuitiondesk.audit;

import com.tuitiondesk.entity.AuditLog;
import com.tuitiondesk.entity.BaseEntity;
import com.tuitiondesk.security.AuditSessionContext;
import com.tuitiondesk.security.TenantContext;
import org.hibernate.event.spi.PostDeleteEvent;
import org.hibernate.event.spi.PostDeleteEventListener;
import org.hibernate.event.spi.PostInsertEvent;
import org.hibernate.event.spi.PostInsertEventListener;
import org.hibernate.event.spi.PostUpdateEvent;
import org.hibernate.event.spi.PostUpdateEventListener;
import org.hibernate.persister.entity.EntityPersister;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Set;

@Component
public class EntityAuditEventListener
        implements PostInsertEventListener, PostUpdateEventListener, PostDeleteEventListener {

    private static final Set<String> IGNORED_FIELDS = Set.of(
            "id",
            "createdAt",
            "createdBy",
            "updatedAt",
            "updatedBy",
            "passwordHash",
            "hibernateLazyInitializer",
            "handler"
    );

    private static final int MAX_VALUE_LENGTH = 4000;

    private final AuditLogWriter auditLogWriter;

    public EntityAuditEventListener(AuditLogWriter auditLogWriter) {
        this.auditLogWriter = auditLogWriter;
    }

    @Override
    public void onPostInsert(PostInsertEvent event) {
        Object entity = event.getEntity();
        if (shouldSkip(entity)) {
            return;
        }
        String entityName = entity.getClass().getSimpleName();
        String entityId = resolveEntityId(entity, event.getId());
        String[] propertyNames = event.getPersister().getPropertyNames();
        Object[] state = event.getState();

        for (int i = 0; i < propertyNames.length; i++) {
            String field = propertyNames[i];
            if (IGNORED_FIELDS.contains(field)) {
                continue;
            }
            String newValue = stringify(state[i]);
            if (newValue == null) {
                continue;
            }
            enqueue(entityName, entityId, "CREATE", field, null, newValue);
        }
    }

    @Override
    public void onPostUpdate(PostUpdateEvent event) {
        Object entity = event.getEntity();
        if (shouldSkip(entity)) {
            return;
        }
        String entityName = entity.getClass().getSimpleName();
        String entityId = resolveEntityId(entity, event.getId());
        String[] propertyNames = event.getPersister().getPropertyNames();
        Object[] oldState = event.getOldState();
        Object[] newState = event.getState();
        if (oldState == null || newState == null) {
            return;
        }

        int[] dirty = event.getDirtyProperties();
        if (dirty == null) {
            return;
        }
        for (int index : dirty) {
            String field = propertyNames[index];
            if (IGNORED_FIELDS.contains(field)) {
                continue;
            }
            String oldValue = stringify(oldState[index]);
            String newValue = stringify(newState[index]);
            if (Objects.equals(oldValue, newValue)) {
                continue;
            }
            enqueue(entityName, entityId, "UPDATE", field, oldValue, newValue);
        }
    }

    @Override
    public void onPostDelete(PostDeleteEvent event) {
        Object entity = event.getEntity();
        if (shouldSkip(entity)) {
            return;
        }
        String entityName = entity.getClass().getSimpleName();
        String entityId = resolveEntityId(entity, event.getId());
        String[] propertyNames = event.getPersister().getPropertyNames();
        Object[] deletedState = event.getDeletedState();
        if (deletedState == null) {
            enqueue(entityName, entityId, "DELETE", null, null, null);
            return;
        }
        for (int i = 0; i < propertyNames.length; i++) {
            String field = propertyNames[i];
            if (IGNORED_FIELDS.contains(field)) {
                continue;
            }
            String oldValue = stringify(deletedState[i]);
            if (oldValue == null) {
                continue;
            }
            enqueue(entityName, entityId, "DELETE", field, oldValue, null);
        }
    }

    @Override
    public boolean requiresPostCommitHandling(EntityPersister persister) {
        return false;
    }

    private boolean shouldSkip(Object entity) {
        return entity == null || entity instanceof AuditLog;
    }

    private void enqueue(
            String entityName,
            String entityId,
            String action,
            String fieldName,
            String oldValue,
            String newValue) {
        AuditLog entry = new AuditLog();
        entry.setSessionId(AuditSessionContext.getSessionId());
        entry.setTenantId(currentTenantId());
        entry.setEntityName(entityName);
        entry.setEntityId(entityId);
        entry.setAction(action);
        entry.setFieldName(fieldName);
        entry.setOldValue(oldValue);
        entry.setNewValue(newValue);
        AuditChangeBuffer.enqueue(entry, auditLogWriter);
    }

    private static Long currentTenantId() {
        TenantContext.AuthPrincipal principal = TenantContext.get();
        return principal != null ? principal.tenantId() : null;
    }

    private static String resolveEntityId(Object entity, Object hibernateId) {
        if (entity instanceof BaseEntity base && base.getId() != null) {
            return String.valueOf(base.getId());
        }
        return hibernateId != null ? String.valueOf(hibernateId) : null;
    }

    private static String stringify(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BaseEntity base) {
            return base.getId() != null ? String.valueOf(base.getId()) : value.getClass().getSimpleName();
        }
        if (value instanceof Iterable<?> iterable) {
            StringBuilder sb = new StringBuilder("[");
            boolean first = true;
            for (Object item : iterable) {
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append(stringify(item));
            }
            sb.append(']');
            return truncate(sb.toString());
        }
        return truncate(String.valueOf(value));
    }

    private static String truncate(String value) {
        if (value.length() <= MAX_VALUE_LENGTH) {
            return value;
        }
        return value.substring(0, MAX_VALUE_LENGTH);
    }
}
