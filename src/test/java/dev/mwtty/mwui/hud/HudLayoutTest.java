package dev.mwtty.mwui.hud;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HudLayoutTest {
    private static final float W = 480f, H = 270f;

    @Test
    void offsetsGrowInwardsFromEveryEdge() {
        HudPlacement p = new HudPlacement(HudAnchor.BOTTOM_RIGHT, 4f, 6f);
        assertEquals(W - 100f - 4f, p.left(W, 100f));
        assertEquals(H - 20f - 6f, p.top(H, 20f));
        assertEquals(190f, new HudPlacement(HudAnchor.TOP, 0f, 0f).left(W, 100f));
    }

    @Test
    void neverLeavesTheScreen() {
        assertEquals(W - 100f, new HudPlacement(HudAnchor.TOP_LEFT, 5000f, 0f).left(W, 100f));
        assertEquals(0f, new HudPlacement(HudAnchor.TOP_RIGHT, 5000f, 0f).left(W, 100f));
        assertEquals(0f, new HudPlacement(HudAnchor.CENTER, 0f, 0f).left(W, 600f), "wider than the screen");
    }

    @Test
    void positionsRoundTripThroughTheNearestAnchor() {
        for (float x : new float[] {0f, 37f, 190f, 260f, 380f}) {
            for (float y : new float[] {0f, 120f, 250f}) {
                HudPlacement p = HudPlacement.at(x, y, 1.5f, W, H, 100f, 20f);
                assertEquals(x, p.left(W, 100f), 0.01f);
                assertEquals(y, p.top(H, 20f), 0.01f);
            }
        }
        assertEquals(HudAnchor.BOTTOM_RIGHT, HudPlacement.at(380f, 250f, 1f, W, H, 100f, 20f).anchor());
        assertEquals(HudAnchor.CENTER, HudPlacement.at(190f, 125f, 1f, W, H, 100f, 20f).anchor());
    }

    @Test
    void scaleIsLimitedAndBadNumbersRejected() {
        assertEquals(HudPlacement.MAX_SCALE, new HudPlacement(HudAnchor.TOP, 0f, 0f, 50f).scale());
        assertThrows(IllegalArgumentException.class, () -> new HudPlacement(HudAnchor.TOP, Float.NaN, 0f));
    }

    @Test
    void snapsToTheClosestLineOnly() {
        HudSnap.Result r = HudSnap.snap(5f, 100f, W, List.of());
        assertEquals(HudSnap.MARGIN, r.at());
        r = HudSnap.snap(191f, 100f, W, List.of());
        assertEquals(190f, r.at());
        assertEquals(W / 2f, r.guide());
        r = HudSnap.snap(102f, 50f, W, List.of(new float[] {40f, 100f}));
        assertEquals(100f, r.at(), "next to another element");
        r = HudSnap.snap(130f, 50f, W, List.of());
        assertEquals(130f, r.at());
        assertTrue(Float.isNaN(r.guide()));
    }

    @Test
    void groupsKeepTheirProportions() {
        List<HudGroup.Box> two = List.of(new HudGroup.Box(10f, 10f, 40f, 20f, 1f), new HudGroup.Box(60f, 40f, 20f, 10f, 0.5f));
        List<HudGroup.Box> big = HudGroup.resize(two, 1.5f, W, H);
        assertEquals(new HudGroup.Box(10f, 10f, 60f, 30f, 1.5f), big.get(0), "grows away from the nearest corner");
        assertEquals(new HudGroup.Box(85f, 55f, 30f, 15f, 0.75f), big.get(1), "the gap grows as well");
        assertEquals(two, HudGroup.resize(two, 0.8f, W, H), "one is at its minimum already");

        List<HudGroup.Box> moved = HudGroup.moveTo(two, 5000f, -50f, W, H);
        assertEquals(W, moved.get(1).right(), "stops at the edge as a block");
        assertEquals(50f, moved.get(1).left() - moved.get(0).left());
        assertEquals(0f, moved.get(0).top());

        List<HudGroup.Box> wide = List.of(new HudGroup.Box(0f, 0f, 100f, 20f, 1f), new HudGroup.Box(300f, 0f, 100f, 20f, 1f));
        assertEquals(W, HudGroup.bounds(HudGroup.resize(wide, 2.5f, W, H)).width(), 0.01f, "no wider than the screen");
    }

    @Test
    void savesOnlyChangesAndKeepsUnknownElements(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("mod-hud.json");
        HudLayoutFile a = new HudLayoutFile(file);
        HudLayoutFile.Entry moved = new HudLayoutFile.Entry(new HudPlacement(HudAnchor.LEFT, 3f, -8.5f, 1.25f), true);
        a.put("moved", moved);
        a.put("hidden", new HudLayoutFile.Entry(null, true));
        a.put("untouched", HudLayoutFile.Entry.DEFAULT);
        a.save();
        assertFalse(Files.readString(file).contains("untouched"));

        HudLayoutFile b = new HudLayoutFile(file); // a version of the mod that only knows one of them
        assertEquals(moved, b.get("moved"));
        b.put("moved", HudLayoutFile.Entry.DEFAULT);
        b.save();
        HudLayoutFile c = new HudLayoutFile(file);
        assertEquals(HudLayoutFile.Entry.DEFAULT, c.get("moved"));
        assertTrue(c.get("hidden").hidden());
    }

    @Test
    void badFilesDoNotBreakTheHud(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("mod-hud.json");
        Files.writeString(file, "{\"elements\": {\"a\": {\"anchor\": \"NOWHERE\", \"x\": 1, \"y\": 1, \"scale\": 1}, \"b\": 3}}");
        HudLayoutFile f = new HudLayoutFile(file);
        assertEquals(HudLayoutFile.Entry.DEFAULT, f.get("a"));
        assertEquals(HudLayoutFile.Entry.DEFAULT, f.get("b"));
        Files.writeString(file, "not json");
        assertEquals(HudLayoutFile.Entry.DEFAULT, new HudLayoutFile(file).get("a"));
        assertTrue(Files.exists(dir.resolve("mod-hud.json.bad")));
    }
}
