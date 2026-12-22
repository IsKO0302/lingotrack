package com.lingotrack.ui.component;

/**
 * The arithmetic of the smooth wheel: how far a click of a wheel takes the page and how the page glides there. It knows
 * nothing about JavaFX, so it is tested alone. Places are pixels from the top of the page, down is positive.
 */
final class ScrollGlide {

    /** JavaFX on Windows turns one click of a wheel into 40 pixels. */
    static final double NOTCH = 40;
    /** One line of text as JavaFX counts it: the setting of Windows "lines for one click" moves whole lines. */
    private static final double LINE = NOTCH / 3;
    /** How far one click takes the page: a few lines of text, like a web browser. */
    static final double STEP = 110;
    /** Quick clicks in one direction go farther, at most this many times. */
    static final double MAX_BOOST = 2.5;

    private static final double BOOST_STEP = 0.35;
    private static final long QUICK_NANOS = 90_000_000;
    /** Wheels send whole clicks; a touchpad sends small parts of one. */
    private static final double WHOLE = 0.02;
    /** The page never runs more than one and a half windows ahead of what is shown. */
    private static final double LEAD = 1.5;
    /** Time in which the rest of the way shrinks to about a third: the page brakes softly and stops in half a second. */
    private static final double SETTLE_SECONDS = 0.07;
    /** Closer than this the eye sees no difference, the page stands at the target. */
    private static final double CLOSE = 0.5;

    private double boost = 1;
    private long lastClick;
    private int lastDirection;

    /** True for whole clicks of a mouse wheel, false for the fine steps of a touchpad. */
    static boolean isWheel(double deltaY) {
        // JavaFX gives 40/3 pixels for each line that Windows scrolls; one click is 3 lines unless the user changed it
        double lines = Math.abs(deltaY) / LINE;
        return Math.abs(deltaY) >= NOTCH * (1 - WHOLE) && Math.abs(lines - Math.rint(lines)) < WHOLE;
    }

    /**
     * Where the page goes after a click of the wheel.
     *
     * @param shown where the page stands now
     * @param target where it was going before this click
     * @param deltaY of the event: positive is up, as in JavaFX
     * @param nanos time of the event
     * @param bottom the lowest place of the page
     * @param viewport height of the visible part
     */
    double aim(double shown, double target, double deltaY, long nanos, double bottom, double viewport) {
        int direction = deltaY > 0 ? -1 : 1;
        boolean quick = direction == lastDirection && nanos - lastClick < QUICK_NANOS;
        boost = quick ? Math.min(MAX_BOOST, boost + BOOST_STEP) : 1;
        lastClick = nanos;
        lastDirection = direction;
        // the same direction adds to the way left, the other one turns back from where the page is now
        double from = Math.signum(target - shown) == direction ? target : shown;
        double aim = from + direction * Math.abs(deltaY) / NOTCH * STEP * boost;
        double farthest = shown + direction * viewport * LEAD;
        aim = direction > 0 ? Math.min(aim, farthest) : Math.max(aim, farthest);
        return Math.clamp(aim, 0, Math.max(0, bottom));
    }

    /** One frame of the way: the farther the target, the faster the page, so it brakes as it comes. */
    static double glide(double shown, double target, double seconds) {
        double next = shown + (target - shown) * (1 - Math.exp(-seconds / SETTLE_SECONDS));
        return Math.abs(target - next) < CLOSE ? target : next;
    }
}
