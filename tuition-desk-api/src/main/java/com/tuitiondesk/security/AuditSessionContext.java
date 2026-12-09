package com.tuitiondesk.security;

import java.util.UUID;

/**
 * Holds a random session id for the current HTTP request / thread,
 * used to correlate audit log rows from one user action.
 */
public final class AuditSessionContext {

    private static final ThreadLocal<String> SESSION_ID = new ThreadLocal<>();

    private AuditSessionContext() {
    }

    public static void start() {
        SESSION_ID.set(UUID.randomUUID().toString());
    }

    public static String getSessionId() {
        String id = SESSION_ID.get();
        if (id == null) {
            id = UUID.randomUUID().toString();
            SESSION_ID.set(id);
        }
        return id;
    }

    public static void clear() {
        SESSION_ID.remove();
    }
}
