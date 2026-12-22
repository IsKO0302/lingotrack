package com.lingotrack.service;

import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSelector;
import com.lingotrack.repository.StudySessionRepository;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;
import org.springframework.stereotype.Service;

/** Finds the words that the user has chosen for a session. */
@Service
class WordSelectionService {

    private final StudySessionRepository sessions;
    private final ProgressService progress;
    private final RandomGenerator random;
    private final Clock clock;

    WordSelectionService(StudySessionRepository sessions, ProgressService progress, RandomGenerator random,
                         Clock clock) {
        this.sessions = sessions;
        this.progress = progress;
        this.random = random;
        this.clock = clock;
    }

    /** The most urgent words come first. The list may be longer than the session. */
    List<LearningItem> select(LearningTrack track, List<LearningItem> vocabulary, WordSelection selection) {
        WordSelector selector = new WordSelector(vocabulary, clock.instant(), random);
        List<LearningItem> chosen = choose(selector, track, selection);
        return selection.shuffled() ? mixFirst(chosen, selection.size()) : chosen;
    }

    private List<LearningItem> choose(WordSelector selector, LearningTrack track, WordSelection selection) {
        return switch (selection.source()) {
            case TODAY -> selector.forToday(progress.countNewWordsLeft(track));
            case ALL -> selector.all();
            case CATEGORY -> selector.ofCategory(selection.categoryId());
            case FAVORITES -> selector.favorites();
            case LAST_MISTAKES -> selector.withIds(sessions.findLastMistakes(track.id()));
        };
    }

    /** Only the words that fit into the session change places, so urgent ones are not lost behind the others. */
    private List<LearningItem> mixFirst(List<LearningItem> words, int size) {
        List<LearningItem> mixed = new ArrayList<>(words);
        Collections.shuffle(mixed.subList(0, Math.min(size, mixed.size())), random);
        return List.copyOf(mixed);
    }
}
