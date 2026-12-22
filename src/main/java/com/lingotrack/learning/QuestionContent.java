package com.lingotrack.learning;

import java.util.List;
import java.util.Objects;

/**
 * Everything that is saved about a question when a session starts. Later changes of the word do not affect it.
 *
 * @param promptDetail second line of the question, may be empty
 * @param options      choices to show, empty for most types
 */
public record QuestionContent(Direction direction, String prompt, String promptDetail, String expectedAnswer,
                              List<String> options) {

    public QuestionContent {
        Objects.requireNonNull(direction, "direction");
        Objects.requireNonNull(prompt, "prompt");
        Objects.requireNonNull(promptDetail, "promptDetail");
        Objects.requireNonNull(expectedAnswer, "expectedAnswer");
        options = List.copyOf(options);
    }
}
