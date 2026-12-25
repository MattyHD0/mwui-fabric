package dev.mwtty.mwui.hud;

import java.util.List;

/** Magnetic alignment along one axis: screen edges, a small margin, the centre, and the edges of other elements. */
final class HudSnap {
    static final float MARGIN = 4f, DISTANCE = 4f;

    /** @param guide where to draw the alignment line, or NaN when nothing was close enough */
    record Result(float at, float guide) {}

    private HudSnap() {}

    /** @param others start and end of every other element on this axis */
    static Result snap(float at, float size, float screen, List<float[]> others) {
        Best best = new Best(at, size);
        best.center(screen / 2f);
        best.start(0f);
        best.start(MARGIN);
        best.end(screen);
        best.end(screen - MARGIN);
        for (float[] o : others) {
            best.start(o[0]);
            best.end(o[1]);
            best.start(o[1]);
            best.end(o[0]);
            best.center((o[0] + o[1]) / 2f);
        }
        return new Result(best.result, best.guide);
    }

    private static final class Best {
        final float at, size;
        float result, guide = Float.NaN, distance = DISTANCE;

        Best(float at, float size) {
            this.at = at;
            this.size = size;
            result = at;
        }

        void start(float line) { offer(line, line); }

        void end(float line) { offer(line - size, line); }

        void center(float line) { offer(line - size / 2f, line); }

        private void offer(float candidate, float line) {
            float d = Math.abs(candidate - at);
            if (d >= distance) return;
            distance = d;
            result = candidate;
            guide = line;
        }
    }
}
