package com.lingotrack.demo;

import com.lingotrack.learning.SessionStep;
import com.lingotrack.review.Rating;
import java.util.random.RandomGenerator;

/** Answers like a person: most words are easy, every fourth one is forgotten more often. */
final class DemoLearner {

    private static final int DIFFICULT_WORD = 4;
    private static final double FORGETS_DIFFICULT = 0.35;
    private static final double FORGETS_OTHERS = 0.08;
    private static final double FINDS_IT_EASY = 0.35;
    private static final String NO_IDEA = "bilmiyorum";

    private final RandomGenerator random;

    DemoLearner(RandomGenerator random) {
        this.random = random;
    }

    String answer(SessionStep step) {
        boolean difficult = step.itemId() % DIFFICULT_WORD == 0;
        boolean forgotten = random.nextDouble() < (difficult ? FORGETS_DIFFICULT : FORGETS_OTHERS);
        return switch (step.type()) {
            case FLASHCARD, PICTURE_CARD -> rate(difficult, forgotten).name();
            case MULTIPLE_CHOICE, TRANSLATION, FILL_BLANK, TRUE_FALSE, PICTURE_TO_WORD, WORD_TO_PICTURE ->
                    forgotten ? wrongAnswer(step) : step.content().expectedAnswer();
        };
    }

    private Rating rate(boolean difficult, boolean forgotten) {
        if (forgotten) {
            return Rating.AGAIN;
        }
        if (difficult) {
            return Rating.HARD;
        }
        return random.nextDouble() < FINDS_IT_EASY ? Rating.EASY : Rating.GOOD;
    }

    private static String wrongAnswer(SessionStep step) {
        String correct = step.content().expectedAnswer();
        return switch (step.type()) {
            case TRUE_FALSE -> String.valueOf(!Boolean.parseBoolean(correct));
            case MULTIPLE_CHOICE, PICTURE_TO_WORD, WORD_TO_PICTURE -> step.content().options().stream()
                    .filter(option -> !option.equals(correct))
                    .findFirst()
                    .orElseThrow();
            case FLASHCARD, PICTURE_CARD, TRANSLATION, FILL_BLANK -> NO_IDEA;
        };
    }
}
