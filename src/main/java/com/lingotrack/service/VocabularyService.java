package com.lingotrack.service;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.Page;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.exception.NotFoundException;
import com.lingotrack.repository.CategoryRepository;
import com.lingotrack.repository.OwnPictureRepository;
import com.lingotrack.repository.StudySessionRepository;
import com.lingotrack.repository.VocabularyRepository;
import java.time.Clock;
import java.util.Objects;
import java.util.function.UnaryOperator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Words and phrases of a learning track. */
@Service
public class VocabularyService {

    private final VocabularyRepository vocabulary;
    private final CategoryRepository categories;
    private final StudySessionRepository sessions;
    private final LearningTrackService tracks;
    private final ImageCatalog images;
    private final OwnPictureRepository ownPictures;
    private final Clock clock;

    VocabularyService(VocabularyRepository vocabulary, CategoryRepository categories,
                      StudySessionRepository sessions, LearningTrackService tracks, ImageCatalog images,
                      OwnPictureRepository ownPictures, Clock clock) {
        this.vocabulary = vocabulary;
        this.categories = categories;
        this.sessions = sessions;
        this.tracks = tracks;
        this.images = images;
        this.ownPictures = ownPictures;
        this.clock = clock;
    }

    public VocabularyEntry get(long id) {
        return vocabulary.findById(id).orElseThrow(() -> new NotFoundException("No vocabulary item with id " + id));
    }

    /** A page that does not exist any more, for example because its only word was archived, becomes the last one. */
    public Page<VocabularyEntry> search(long trackId, VocabularyFilter filter) {
        LanguagePair languages = tracks.get(trackId).details().languages();
        Page<VocabularyEntry> page = vocabulary.search(trackId, filter, languages);
        return page.number() <= page.count()
                ? page
                : vocabulary.search(trackId, filter.withPage(page.count()), languages);
    }

    @Transactional
    public LearningItem create(long trackId, ItemDraft draft) {
        LearningTrack track = tracks.requireEditable(trackId);
        requireValidLinks(trackId, draft.details());
        requireFreeImage(trackId, draft.details().image());
        requireUniqueTerm(track, draft.details().term(), 0);
        return vocabulary.insert(draft.toNewItem(trackId, clock.instant()), track.details().languages());
    }

    /** Changes the contents. The learning progress stays. */
    @Transactional
    public LearningItem update(long id, ItemDraft draft) {
        LearningItem saved = get(id).item();
        LearningTrack track = tracks.requireEditable(saved.metadata().trackId());
        requireValidLinks(track.id(), draft.details());
        if (!Objects.equals(draft.details().image(), saved.details().image())) {
            requireFreeImage(track.id(), draft.details().image());
        }
        requireUniqueTerm(track, draft.details().term(), id);
        LearningItem changed = draft.applyTo(saved, clock.instant());
        vocabulary.update(changed, track.details().languages());
        ownPictures.deleteUnused();
        return changed;
    }

    @Transactional
    public LearningItem setFavorite(long id, boolean favorite) {
        return change(id, item -> item.withFavorite(favorite));
    }

    /** The word leaves reviews and quizzes, even a running one. Its progress stays. */
    @Transactional
    public LearningItem archive(long id) {
        sessions.detachOpenQuestions(id);
        return change(id, item -> item.archive(clock.instant()));
    }

    @Transactional
    public LearningItem restore(long id) {
        return change(id, LearningItem::restore);
    }

    /** Deletes the word and its progress. Past answers stay in the history of sessions. */
    @Transactional
    public void delete(long id) {
        tracks.requireEditable(get(id).item().metadata().trackId());
        vocabulary.delete(id);
        ownPictures.deleteUnused();
    }

    private LearningItem change(long id, UnaryOperator<LearningItem> action) {
        LearningItem saved = get(id).item();
        LearningTrack track = tracks.requireEditable(saved.metadata().trackId());
        LearningItem changed = action.apply(saved);
        vocabulary.update(changed, track.details().languages());
        return changed;
    }

    /** The category belongs to the same track and the illustration exists. */
    private void requireValidLinks(long trackId, ItemDetails details) {
        images.requireKnown(details.image());
        if (details.categoryId() == null) {
            return;
        }
        categories.findById(details.categoryId())
                .map(Category::trackId)
                .filter(owner -> owner == trackId)
                .orElseThrow(() -> new BusinessRuleException(BusinessError.CATEGORY_OF_ANOTHER_TRACK));
    }

    /** Two words with one picture could not be told apart in a visual exercise. */
    private void requireFreeImage(long trackId, ImageKey imageOrNull) {
        if (imageOrNull != null && vocabulary.findImages(trackId).contains(imageOrNull)) {
            throw new BusinessRuleException(BusinessError.IMAGE_IN_USE);
        }
    }

    private void requireUniqueTerm(LearningTrack track, String term, long ownId) {
        vocabulary.findByTerm(track.id(), term, track.details().languages())
                .filter(other -> other.id() != ownId)
                .ifPresent(other -> {
                    throw new BusinessRuleException(
                            other.isArchived() ? BusinessError.WORD_ARCHIVED : BusinessError.WORD_EXISTS);
                });
    }
}
