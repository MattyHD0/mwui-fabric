package dev.mwtty.mwui.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IdleTrackerTest {
    private final IdleTracker<String> tracker = new IdleTracker<>(1000);
    private final List<String> released = new ArrayList<>();

    private void sweep(long now) { tracker.sweep(now, thing -> false, released::add); }

    @Test
    void releasesOnlyWhatStoppedBeingUsed() {
        tracker.used("gone", 0);
        tracker.used("drawn", 0);
        tracker.used("drawn", 900);
        sweep(999);
        assertEquals(List.of(), released);
        sweep(1000);
        assertEquals(List.of("gone"), released);
    }

    @Test
    void releasesEachThingOnceUntilItIsUsedAgain() {
        tracker.used("panel", 0);
        sweep(2000);
        sweep(4000);
        tracker.used("panel", 5000);
        sweep(6000);
        assertEquals(List.of("panel", "panel"), released);
    }

    @Test
    void forgetsWhatItMustKeepWithoutReleasingIt() {
        tracker.used("open", 0);
        tracker.sweep(0, "open"::equals, released::add);
        sweep(5000);
        assertEquals(List.of(), released);
    }
}
