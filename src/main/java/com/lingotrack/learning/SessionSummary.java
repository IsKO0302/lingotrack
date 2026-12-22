package com.lingotrack.learning;

import com.lingotrack.review.Rating;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Results of a session.
 *
 * @param ratings     how many answers got each rating
 * @param movedUp     words that went to a higher box
 * @param movedDown   words that returned to a lower one
 * @param mistakes    questions with a wrong answer
 */
public record SessionSummary(int answered, int correct, Map<Rating, Integer> ratings, List<SessionStep> movedUp,
                             List<SessionStep> movedDown, List<SessionStep> mistakes) {

    public SessionSummary {
        ratings = Map.copyOf(ratings);
        movedUp = List.copyOf(movedUp);
        movedDown = List.copyOf(movedDown);
        mistakes = List.copyOf(mistakes);
    }

    public static SessionSummary of(List<SessionStep> steps) {
        List<SessionStep> answered = steps.stream().filter(SessionStep::isAnswered).toList();
        List<SessionStep> mistakes = answered.stream().filter(step -> !step.answer().rating().isCorrect()).toList();
        return new SessionSummary(
                answered.size(),
                answered.size() - mistakes.size(),
                countRatings(answered),
                answered.stream().filter(step -> step.answer().boxAfter() > step.answer().boxBefore()).toList(),
                answered.stream().filter(step -> step.answer().boxAfter() < step.answer().boxBefore()).toList(),
                mistakes);
    }

    private static Map<Rating, Integer> countRatings(List<SessionStep> answered) {
        Map<Rating, Integer> counts = new EnumMap<>(Rating.class);
        for (Rating rating : Rating.values()) {
            counts.put(rating, (int) answered.stream().filter(step -> step.answer().rating() == rating).count());
        }
        return counts;
    }
}
