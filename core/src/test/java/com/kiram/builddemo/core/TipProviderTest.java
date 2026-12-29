package com.kiram.builddemo.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TipProviderTest {

    @Test
    public void indexIsAlwaysInRange() {
        for (int day = -400; day <= 400; day++) {
            int idx = TipProvider.indexForDay(day);
            assertTrue(idx >= 0 && idx < TipProvider.COUNT);
        }
    }

    @Test
    public void sameDayGivesSameTipAndNextWraps() {
        assertEquals(TipProvider.indexForDay(123), TipProvider.indexForDay(123));
        assertEquals(0, TipProvider.indexForDay(0));
        assertEquals(0, TipProvider.indexForDay(TipProvider.COUNT));
        assertEquals(TipProvider.COUNT - 1, TipProvider.indexForDay(TipProvider.COUNT - 1));
        assertEquals(0, TipProvider.next(TipProvider.COUNT - 1));
        assertEquals(1, TipProvider.next(0));
    }

    @Test
    public void walkingNextVisitsEveryTip() {
        boolean[] seen = new boolean[TipProvider.COUNT];
        int idx = 0;
        for (int i = 0; i < TipProvider.COUNT; i++) {
            seen[idx] = true;
            idx = TipProvider.next(idx);
        }
        assertEquals(0, idx);
        for (boolean b : seen) assertTrue(b);
    }
}
