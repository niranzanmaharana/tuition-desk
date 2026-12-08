package com.tuitiondesk.audit;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.event.service.spi.EventListenerRegistry;
import org.hibernate.event.spi.EventType;
import org.hibernate.internal.SessionFactoryImpl;
import org.springframework.stereotype.Component;

@Component
public class HibernateAuditListenerRegistrar {

    private final EntityManagerFactory entityManagerFactory;
    private final EntityAuditEventListener auditEventListener;

    public HibernateAuditListenerRegistrar(
            EntityManagerFactory entityManagerFactory,
            EntityAuditEventListener auditEventListener) {
        this.entityManagerFactory = entityManagerFactory;
        this.auditEventListener = auditEventListener;
    }

    @PostConstruct
    public void registerListeners() {
        SessionFactoryImplementor sessionFactory = entityManagerFactory.unwrap(SessionFactoryImpl.class);
        EventListenerRegistry registry = sessionFactory
                .getServiceRegistry()
                .getService(EventListenerRegistry.class);
        if (registry == null) {
            return;
        }
        registry.appendListeners(EventType.POST_INSERT, auditEventListener);
        registry.appendListeners(EventType.POST_UPDATE, auditEventListener);
        registry.appendListeners(EventType.POST_DELETE, auditEventListener);
    }
}
