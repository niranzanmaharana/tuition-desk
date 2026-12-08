package com.tuitiondesk.audit;

import com.tuitiondesk.entity.AuditLog;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Collects audit rows during a transaction and flushes them after successful commit.
 */
final class AuditChangeBuffer {

    private static final ThreadLocal<List<AuditLog>> BUFFER = ThreadLocal.withInitial(ArrayList::new);
    private static final ThreadLocal<Boolean> REGISTERED = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private AuditChangeBuffer() {
    }

    static void enqueue(AuditLog entry, AuditLogWriter writer) {
        if (entry == null) {
            return;
        }
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            writer.writeAll(List.of(entry));
            return;
        }

        BUFFER.get().add(entry);
        if (Boolean.TRUE.equals(REGISTERED.get())) {
            return;
        }
        REGISTERED.set(Boolean.TRUE);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                List<AuditLog> pending = drain();
                if (!pending.isEmpty()) {
                    writer.writeAll(pending);
                }
            }

            @Override
            public void afterCompletion(int status) {
                clear();
            }
        });
    }

    private static List<AuditLog> drain() {
        List<AuditLog> copy = new ArrayList<>(BUFFER.get());
        BUFFER.get().clear();
        return copy;
    }

    private static void clear() {
        BUFFER.get().clear();
        BUFFER.remove();
        REGISTERED.remove();
    }
}
