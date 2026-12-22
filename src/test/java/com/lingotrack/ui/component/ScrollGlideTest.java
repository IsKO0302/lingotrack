package com.lingotrack.ui.component;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The arithmetic of the smooth wheel, without a window. */
class ScrollGlideTest {

    private static final double FAR = 10_000;
    private static final double VIEWPORT = 700;
    private static final long MS = 1_000_000;
    private static final double ONE_CLICK_DOWN = -ScrollGlide.NOTCH;
    private static final Offset<Double> TINY = Offset.offset(0.001);

    @Test
    void oneClickMovesALittleDown() {
        ScrollGlide glide = new ScrollGlide();

        double target = glide.aim(0, 0, ONE_CLICK_DOWN, 0, FAR, VIEWPORT);

        assertThat(target).isEqualTo(ScrollGlide.STEP).isBetween(80.0, 160.0);
    }

    @Test
    void clickUpMovesUp() {
        ScrollGlide glide = new ScrollGlide();

        assertThat(glide.aim(500, 500, -ONE_CLICK_DOWN, 0, FAR, VIEWPORT)).isEqualTo(500 - ScrollGlide.STEP);
    }

    @Test
    void slowClicksMoveTheSameDistanceEachTime() {
        ScrollGlide glide = new ScrollGlide();

        double first = glide.aim(0, 0, ONE_CLICK_DOWN, 0, FAR, VIEWPORT);
        double second = glide.aim(first, first, ONE_CLICK_DOWN, 400 * MS, FAR, VIEWPORT);

        assertThat(second - first).isEqualTo(first);
    }

    @Test
    void quickClicksGoFartherAndFarther() {
        ScrollGlide glide = new ScrollGlide();

        double target = 0;
        double previousStep = 0;
        for (int click = 0; click < 4; click++) {
            double next = glide.aim(0, target, ONE_CLICK_DOWN, click * 30 * MS, FAR, VIEWPORT);
            assertThat(next - target).isGreaterThan(previousStep);
            previousStep = next - target;
            target = next;
        }
        assertThat(previousStep).isLessThanOrEqualTo(ScrollGlide.STEP * ScrollGlide.MAX_BOOST);
    }

    @Test
    void manyQuickClicksStopAtTheLimitOfTheBoost() {
        ScrollGlide glide = new ScrollGlide();

        double target = 0;
        double step = 0;
        for (int click = 0; click < 30; click++) {
            double next = glide.aim(target, target, ONE_CLICK_DOWN, click * 20 * MS, FAR, VIEWPORT);
            step = next - target;
            target = next;
        }

        assertThat(step).isCloseTo(ScrollGlide.STEP * ScrollGlide.MAX_BOOST, TINY);
    }

    @Test
    void turnBackChangesTheDirectionAtOnce() {
        ScrollGlide glide = new ScrollGlide();
        glide.aim(0, 0, ONE_CLICK_DOWN, 0, FAR, VIEWPORT);

        // the page is still on its way down to 110, at 40
        double back = glide.aim(40, ScrollGlide.STEP, -ONE_CLICK_DOWN, 20 * MS, FAR, VIEWPORT);

        assertThat(back).isLessThan(40).isEqualTo(Math.max(0, 40 - ScrollGlide.STEP));
    }

    @Test
    void theTargetLeadsTheShownPlaceByLessThanTwoWindows() {
        ScrollGlide glide = new ScrollGlide();

        double target = 0;
        for (int click = 0; click < 60; click++) {
            target = glide.aim(0, target, ONE_CLICK_DOWN, click * 10 * MS, FAR, VIEWPORT);
        }

        assertThat(target).isLessThanOrEqualTo(VIEWPORT * 1.5);
    }

    @ParameterizedTest
    @CsvSource({"0, 40, 0", "990, -40, 1000", "20, 120, 0", "900, -200, 1000"})
    void theTargetStaysInsideThePage(double from, double deltaY, double expected) {
        ScrollGlide glide = new ScrollGlide();

        assertThat(glide.aim(from, from, deltaY, 0, 1000, VIEWPORT)).isEqualTo(expected);
    }

    @Test
    void glideComesCloserEveryFrameAndStopsExactlyAtTheTarget() {
        double place = 0;
        int frames = 0;
        while (place != 300 && frames < 200) {
            double next = ScrollGlide.glide(place, 300, 1.0 / 60);
            assertThat(next).isGreaterThan(place).isLessThanOrEqualTo(300);
            place = next;
            frames++;
        }

        assertThat(place).isEqualTo(300);
        // about half a second at 60 frames a second, not a long drift
        assertThat(frames).isBetween(10, 36);
    }

    @Test
    void aLongPauseBetweenFramesDoesNotJumpPastTheTarget() {
        assertThat(ScrollGlide.glide(0, 300, 2.0)).isEqualTo(300);
        assertThat(ScrollGlide.glide(300, 0, 2.0)).isEqualTo(0);
    }

    @ParameterizedTest
    @CsvSource({"40, true", "-40, true", "80, true", "120, true", "3.3, false", "-12.5, false", "39, false", "60, false",
        "0, false",
        // Windows set to 4, 5 or 1 lines for one click: whole lines of 40/3 pixels, a click is at least one notch
        "53.333333, true", "66.666667, true", "-66.666667, true", "13.333333, false", "26.666667, false"})
    void wholeClicksOfAWheelAreToldFromTheSmallStepsOfATouchpad(double deltaY, boolean wheel) {
        assertThat(ScrollGlide.isWheel(deltaY)).isEqualTo(wheel);
    }
}
