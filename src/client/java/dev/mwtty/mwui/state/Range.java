package dev.mwtty.mwui.state;

/** A closed interval; {@code low <= high}. */
public record Range(double low, double high) {
    public Range {
        if (low > high) throw new IllegalArgumentException("low must be <= high");
    }
}
