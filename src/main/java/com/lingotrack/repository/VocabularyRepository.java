package com.lingotrack.repository;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.Page;
import com.lingotrack.domain.ReviewState;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** The languages of the track are needed to compare texts by their rules. */
public interface VocabularyRepository {

    Optional<VocabularyEntry> findById(long id);

    /** Finds the same term regardless of letter case and extra spaces, also in the archive. */
    Optional<LearningItem> findByTerm(long trackId, String term, LanguagePair languages);

    /** Every word of the track that is not in the archive. */
    List<LearningItem> findAllActive(long trackId);

    /** Pictures that words of the track have, also the ones in the archive. */
    Set<ImageKey> findImages(long trackId);

    Page<VocabularyEntry> search(long trackId, VocabularyFilter filter, LanguagePair languages);

    /** Saves a new item with its review state and returns it with its id. */
    LearningItem insert(LearningItem item, LanguagePair languages);

    /** Saves everything except the review state. */
    void update(LearningItem item, LanguagePair languages);

    void updateReview(long id, ReviewState review);

    void delete(long id);
}
