package dev.mwtty.mwui.icon;

import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.PathIterator;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The filled outline of an icon, read from an SVG file and turned into per-pixel coverage at any size. Only what the
 * icons use is supported: a square viewBox from 0 0 and {@code <path>} elements with absolute M, L, H, V, Q, C and Z
 * commands, filled with the nonzero rule. Other path commands are an error rather than a wrong drawing.
 *
 * <p>With {@code shape-rendering="crispEdges"} (pixel art) one viewBox unit is always a whole number of pixels, so
 * the drawing can be a little larger or smaller than asked: see {@link #drawnSize}.
 */
public final class SvgShape {
    private static final Pattern VIEW_BOX = Pattern.compile("viewBox=\"0 0 (\\d+) (\\d+)\"");
    private static final Pattern PATH = Pattern.compile("<path[^>]*\\sd=\"([^\"]*)\"");
    private static final Pattern PART = Pattern.compile("[A-Za-z]|-?(?:\\d+\\.?\\d*|\\.\\d+)");
    /** Rows sampled inside each pixel; across a row the coverage is exact. */
    private static final int SUBROWS = 16;

    private final Path2D.Double path;
    private final int viewBox;
    private final boolean crisp;

    private SvgShape(Path2D.Double path, int viewBox, boolean crisp) {
        this.path = path;
        this.viewBox = viewBox;
        this.crisp = crisp;
    }

    /** Null if there is no such file. */
    static SvgShape load(String resource) {
        try (InputStream in = SvgShape.class.getResourceAsStream(resource)) {
            if (in == null) return null;
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    public static SvgShape parse(String svg) {
        Matcher box = VIEW_BOX.matcher(svg);
        if (!box.find() || !box.group(1).equals(box.group(2))) throw new IllegalArgumentException("Expected viewBox=\"0 0 N N\"");
        Path2D.Double path = new Path2D.Double(Path2D.WIND_NON_ZERO);
        Matcher paths = PATH.matcher(svg);
        while (paths.find()) append(path, paths.group(1));
        if (path.getCurrentPoint() == null) throw new IllegalArgumentException("No <path> in the SVG");
        return new SvgShape(path, Integer.parseInt(box.group(1)), svg.contains("shape-rendering=\"crispEdges\""));
    }

    private static void append(Path2D.Double path, String data) {
        Matcher part = PART.matcher(data);
        char command = 0;
        double[] args = new double[6];
        int count = 0;
        while (part.find()) {
            String s = part.group();
            if (Character.isLetter(s.charAt(0))) {
                if (count != 0) throw new IllegalArgumentException("Incomplete " + command + " in path: " + data);
                command = s.charAt(0);
                if (command == 'Z') path.closePath();
                else argumentCount(command);
                continue;
            }
            args[count++] = Double.parseDouble(s);
            if (count < argumentCount(command)) continue;
            count = 0;
            switch (command) {
                case 'M' -> { path.moveTo(args[0], args[1]); command = 'L'; } // further pairs are lines
                case 'L' -> path.lineTo(args[0], args[1]);
                case 'H' -> path.lineTo(args[0], path.getCurrentPoint().getY());
                case 'V' -> path.lineTo(path.getCurrentPoint().getX(), args[0]);
                case 'Q' -> path.quadTo(args[0], args[1], args[2], args[3]);
                default -> path.curveTo(args[0], args[1], args[2], args[3], args[4], args[5]);
            }
        }
        if (count != 0) throw new IllegalArgumentException("Incomplete " + command + " in path: " + data);
    }

    private static int argumentCount(char command) {
        return switch (command) {
            case 'H', 'V' -> 1;
            case 'M', 'L' -> 2;
            case 'Q' -> 4;
            case 'C' -> 6;
            default -> throw new IllegalArgumentException("Unsupported path command '" + command + "'");
        };
    }

    /**
     * The size in pixels to draw this at when {@code size} is wanted. Only pixel art differs: it takes the next multiple
     * of its viewBox when that is at most 1/8 larger, or else the previous one. Too small for either, it is blurred.
     */
    public int drawnSize(int size) {
        if (!crisp) return size;
        int above = (size + viewBox - 1) / viewBox * viewBox;
        if (above * 8 <= size * 9) return above;
        return above > viewBox ? above - viewBox : size;
    }

    /** How much of each pixel the shape covers (0 to 1, row by row) when drawn {@code size} pixels wide and tall. */
    public float[] coverage(int size) {
        double scale = (double) size / viewBox;
        double[][] edges = edges(scale);
        float[] out = new float[size * size];
        double[][] crossings = new double[edges.length][];
        for (int row = 0; row < size * SUBROWS; row++) {
            double y = (row + 0.5) / SUBROWS;
            int n = 0;
            for (double[] e : edges) {
                if ((e[1] <= y) == (e[3] <= y)) continue;
                double x = e[0] + (y - e[1]) / (e[3] - e[1]) * (e[2] - e[0]);
                crossings[n++] = new double[] {x, e[3] > e[1] ? 1 : -1};
            }
            Arrays.sort(crossings, 0, n, (a, b) -> Double.compare(a[0], b[0]));
            int winding = 0;
            for (int i = 0; i + 1 < n; i++) {
                winding += (int) crossings[i][1];
                if (winding != 0) addSpan(out, size, row / SUBROWS, crossings[i][0], crossings[i + 1][0]);
            }
        }
        for (int i = 0; i < out.length; i++) out[i] = Math.min(1f, out[i]);
        return out;
    }

    private static void addSpan(float[] out, int size, int y, double from, double to) {
        from = Math.max(0, from);
        to = Math.min(size, to);
        for (int x = (int) from; x < to; x++) {
            out[y * size + x] += (float) ((Math.min(to, x + 1) - Math.max(from, x)) / SUBROWS);
        }
    }

    /** The outline as straight segments {x1, y1, x2, y2}, in pixels. */
    private double[][] edges(double scale) {
        java.util.List<double[]> edges = new java.util.ArrayList<>();
        double[] p = new double[6];
        double x = 0, y = 0, startX = 0, startY = 0;
        AffineTransform toPixels = AffineTransform.getScaleInstance(scale, scale);
        for (PathIterator it = path.getPathIterator(toPixels, 0.02); !it.isDone(); it.next()) {
            switch (it.currentSegment(p)) {
                case PathIterator.SEG_MOVETO -> { x = startX = p[0]; y = startY = p[1]; }
                case PathIterator.SEG_LINETO -> { edges.add(new double[] {x, y, p[0], p[1]}); x = p[0]; y = p[1]; }
                default -> { edges.add(new double[] {x, y, startX, startY}); x = startX; y = startY; }
            }
        }
        return edges.toArray(double[][]::new);
    }
}
