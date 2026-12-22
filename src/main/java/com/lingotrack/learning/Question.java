package com.lingotrack.learning;

import com.lingotrack.domain.LearningItem;
import com.lingotrack.review.Rating;
import java.util.List;
import java.util.Objects;

/** A question about one word. Every subclass knows how to check its own kind of answer. */
public abstract class Question {

    private final LearningItem item;
    private final QuestionContent content;

    protected Question(LearningItem item, QuestionContent content) {
        this.item = Objects.requireNonNull(item, "item");
        this.content = Objects.requireNonNull(content, "content");
    }

    public abstract QuestionType type();

    public abstract boolean isCorrect(String answer);

    /** What the answer means for the next review of the word. */
    public Rating rate(String answer) {
        return isCorrect(answer) ? Rating.GOOD : Rating.AGAIN;
    }

    public final LearningItem item() {
        return item;
    }

    public final QuestionContent content() {
        return content;
    }

    public final List<String> options() {
        return content.options();
    }

    protected final String expectedAnswer() {
        return content.expectedAnswer();
    }
}
