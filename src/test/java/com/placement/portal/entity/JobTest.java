package com.placement.portal.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JobTest {

    @Test
    void packageIsShownInLpa() {
        assertEquals("6 LPA", Job.formatLpa(6.0));
        assertEquals("6.5 LPA", Job.formatLpa(6.5));
        assertEquals("12.25 LPA", Job.formatLpa(12.25));
    }
}
