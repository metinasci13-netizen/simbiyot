package dev.simbiyot.v3;

/** Pure motion model, independent of rendering and Minecraft mappings. */
public final class TendrilMotion {
    public static final int DURATION_TICKS = 20;
    public static final int TENDRILS = 6;
    public static final double RANGE = 5.0;
    private TendrilMotion() {}
    public record Point(double x, double y, double z, double radius) {}
    private static double clamp(double x) { return Math.max(0, Math.min(1, x)); }
    private static double smooth(double x) { x = clamp(x); return x*x*(3-2*x); }
    public static double reach(double tick) {
        double t = clamp(tick / DURATION_TICKS);
        return RANGE * smooth((t-.30)/.14) * (1-smooth((t-.53)/.36));
    }
    public static double coating(double tick) {
        double t = clamp(tick / DURATION_TICKS);
        return smooth(t/.23)*(1-smooth((t-.79)/.21));
    }
    /** Local coordinates relative to the animated hand, positive Z forward. */
    public static Point sample(int strand, double progress, double tick) {
        if (strand < 0 || strand >= TENDRILS) throw new IllegalArgumentException("strand");
        double s = clamp(progress), t = clamp(tick/DURATION_TICKS), r = reach(tick);
        double angle = strand * 2*Math.PI/TENDRILS + s*5.5 + t*3;
        double spread = (.09+.16*s*s+.12*Math.sin(Math.PI*s))*Math.min(1,r/.35);
        double length = r*(.88+.12*Math.cos(strand*2.3));
        return new Point(Math.cos(angle)*spread, Math.sin(angle)*spread+.13*Math.sin(s*5-t*8)*s*Math.min(1,r/.35), length*s,
            (.087*Math.pow(1-s,.55)+.002)*Math.min(1,r/.35));
    }
}
