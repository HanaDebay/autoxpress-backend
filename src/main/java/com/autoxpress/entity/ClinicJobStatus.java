package com.autoxpress.entity;

public enum ClinicJobStatus {
    RECEIVED,
    IN_PROGRESS,
    COMPLETED,
    COLLECTED,
    CANCELLED;

    // The single place where the allowed status moves are defined.
    public boolean canChangeTo(ClinicJobStatus next) {
        if (this == RECEIVED) {
            return next == IN_PROGRESS || next == CANCELLED;
        }
        if (this == IN_PROGRESS) {
            return next == COMPLETED || next == CANCELLED;
        }
        if (this == COMPLETED) {
            return next == COLLECTED;
        }
        // COLLECTED and CANCELLED are final
        return false;
    }

    // Services can only be added or removed while the job is still open
    public boolean allowsServiceChanges() {
        return this == RECEIVED || this == IN_PROGRESS;
    }
}