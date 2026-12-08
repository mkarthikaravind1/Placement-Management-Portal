package com.placement.portal.entity;

import org.junit.jupiter.api.Test;

import static com.placement.portal.entity.Application.Status.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The pipeline only moves forward; Selected, Rejected and Withdrawn are final
class ApplicationStatusTest {

    @Test
    void forwardMovesAreAllowedIncludingSkippingRounds() {
        assertTrue(APPLIED.canMoveTo(SHORTLISTED));
        assertTrue(APPLIED.canMoveTo(HR));
        assertTrue(TECHNICAL.canMoveTo(SELECTED));
    }

    @Test
    void rejectionIsPossibleFromAnyOpenStage() {
        for (Application.Status s : new Application.Status[] { APPLIED, SHORTLISTED, APTITUDE, TECHNICAL, HR }) {
            assertTrue(s.canMoveTo(REJECTED), s.name());
        }
    }

    @Test
    void backwardsAndSameStageAreBlocked() {
        assertFalse(HR.canMoveTo(APTITUDE));
        assertFalse(SHORTLISTED.canMoveTo(SHORTLISTED));
        assertFalse(APPLIED.canMoveTo(WITHDRAWN)); // only the student withdraws
    }

    @Test
    void finalStagesAreLocked() {
        assertFalse(SELECTED.canMoveTo(REJECTED));
        assertFalse(REJECTED.canMoveTo(SELECTED));
        assertFalse(WITHDRAWN.canMoveTo(APPLIED));
        assertTrue(SELECTED.nextStatuses().isEmpty());
    }

    @Test
    void pipelineHasSixSteps() {
        assertEquals(6, Application.Status.totalSteps());
        assertEquals(APPLIED, Application.Status.pipeline().get(0));
    }
}
