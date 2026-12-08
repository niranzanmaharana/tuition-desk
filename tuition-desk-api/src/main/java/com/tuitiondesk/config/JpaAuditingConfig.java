package com.tuitiondesk.config;

import org.springframework.context.annotation.Configuration;

/**
 * Entity audit columns are applied by BaseEntity lifecycle callbacks.
 * Field-level change history is written by Hibernate audit listeners.
 */
@Configuration
public class JpaAuditingConfig {
}
