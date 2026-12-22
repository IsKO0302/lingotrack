package com.lingotrack.ui.component;

import com.lingotrack.review.Rating;

/** The same rating has the same colour everywhere. Its name always stands next to the colour. */
public final class RatingColor {

    private RatingColor() {
    }

    public static String of(Rating rating) {
        return switch (rating) {
            case AGAIN -> "color-coral";
            case HARD -> "color-amber";
            case GOOD -> "color-blue";
            case EASY -> "color-mint";
        };
    }
}
