package dev.mwtty.mwui.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ObservableTest {
    @Test
    void notifiesOnlyOnRealChange() {
        Observable<Integer> o = Observable.of(1);
        List<Integer> seen = new ArrayList<>();
        o.onChange(seen::add);
        o.set(1);
        o.set(2);
        o.set(2);
        o.set(3);
        assertEquals(List.of(2, 3), seen);
    }

    @Test
    void removedListenerIsNotCalled() {
        Observable<String> o = Observable.of("a");
        List<String> seen = new ArrayList<>();
        Runnable remove = o.onChange(seen::add);
        remove.run();
        o.set("b");
        assertTrue(seen.isEmpty());
    }

    @Test
    void linkKeepsBothInSync() {
        Observable<Integer> a = Observable.of(1);
        Observable<Integer> b = Observable.of(9);
        a.link(b);
        assertEquals(1, b.get());
        b.set(5);
        assertEquals(5, a.get());
        a.set(7);
        assertEquals(7, b.get());
    }
}
