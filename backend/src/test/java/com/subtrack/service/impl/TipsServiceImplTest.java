package com.subtrack.service.impl;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class TipsServiceImplTest {

    private final TipsServiceImpl tipsService = new TipsServiceImpl();

    @Test
    void testGetTipsReturnsGuideContent() {
        var tips = tipsService.getTips();

        assertEquals(6, tips.size());
        assertEquals("plan-ahead", tips.getFirst().id());
        assertEquals("calendar", tips.getFirst().illustration());
        assertFalse(tips.stream().anyMatch(tip ->
                tip.id().isBlank()
                        || tip.eyebrow().isBlank()
                        || tip.title().isBlank()
                        || tip.text().isBlank()));
    }
}
