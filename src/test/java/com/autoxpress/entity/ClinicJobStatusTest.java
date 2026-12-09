package com.autoxpress.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClinicJobStatusTest {

    @Test
    void received_canMoveToInProgressOrCancelled() {
        assertTrue(ClinicJobStatus.RECEIVED.canChangeTo(ClinicJobStatus.IN_PROGRESS));
        assertTrue(ClinicJobStatus.RECEIVED.canChangeTo(ClinicJobStatus.CANCELLED));
    }

    @Test
    void received_cannotSkipToCompletedOrCollected() {
        assertFalse(ClinicJobStatus.RECEIVED.canChangeTo(ClinicJobStatus.COMPLETED));
        assertFalse(ClinicJobStatus.RECEIVED.canChangeTo(ClinicJobStatus.COLLECTED));
    }

    @Test
    void completed_canOnlyMoveToCollected() {
        assertTrue(ClinicJobStatus.COMPLETED.canChangeTo(ClinicJobStatus.COLLECTED));
        assertFalse(ClinicJobStatus.COMPLETED.canChangeTo(ClinicJobStatus.IN_PROGRESS));
        assertFalse(ClinicJobStatus.COMPLETED.canChangeTo(ClinicJobStatus.CANCELLED));
    }

    @Test
    void collectedAndCancelled_areFinal() {
        for (ClinicJobStatus next : ClinicJobStatus.values()) {
            assertFalse(ClinicJobStatus.COLLECTED.canChangeTo(next));
            assertFalse(ClinicJobStatus.CANCELLED.canChangeTo(next));
        }
    }

    @Test
    void servicesCanBeChangedOnlyWhileTheJobIsOpen() {
        assertTrue(ClinicJobStatus.RECEIVED.allowsServiceChanges());
        assertTrue(ClinicJobStatus.IN_PROGRESS.allowsServiceChanges());
        assertFalse(ClinicJobStatus.COMPLETED.allowsServiceChanges());
        assertFalse(ClinicJobStatus.COLLECTED.allowsServiceChanges());
        assertFalse(ClinicJobStatus.CANCELLED.allowsServiceChanges());
    }
}