package com.lingotrack.domain;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Something the user learns: a word or a phrase. The object never changes, every action returns a new one.
 * Subclasses decide how strictly an answer is compared.
 */
public abstract class LearningItem {

    private final ItemMetadata metadata;
    private final ItemDetails details;
    private final ReviewState review;

    protected LearningItem(ItemMetadata metadata, ItemDetails details, ReviewState review) {
        this.metadata = Objects.requireNonNull(metadata, "metadata");
        this.details = Objects.requireNonNull(details, "details");
        this.review = Objects.requireNonNull(review, "review");
    }

    public abstract ItemType type();

    /** The form in which an answer and a correct variant are compared. */
    protected abstract String comparable(String text, Locale language);

    /** The same kind of item with other contents. */
    protected abstract LearningItem copy(ItemMetadata metadata, ItemDetails details, ReviewState review);

    /**
     * Checks a typed answer. Both texts may hold several variants separated by ";".
     * The answer is right if it is not empty and each of its variants is among the expected ones.
     */
    public final boolean accepts(String answer, String expected, Locale language) {
        List<String> given = comparableVariants(answer, language);
        return !given.isEmpty() && comparableVariants(expected, language).containsAll(given);
    }

    public final LearningStatus status() {
        return isArchived() ? LearningStatus.ARCHIVED : review.status();
    }

    public final boolean isArchived() {
        return metadata.archivedAt() != null;
    }

    public final long id() {
        return metadata.id();
    }

    public final ItemMetadata metadata() {
        return metadata;
    }

    public final ItemDetails details() {
        return details;
    }

    public final ReviewState review() {
        return review;
    }

    public final LearningItem withId(long id) {
        return copy(metadata.withId(id), details, review);
    }

    public final LearningItem withDetails(ItemDetails changed, Instant now) {
        return copy(metadata.updatedAt(now), changed, review);
    }

    public final LearningItem withReview(ReviewState next) {
        return copy(metadata, details, next);
    }

    public final LearningItem withFavorite(boolean favorite) {
        return copy(metadata, details.withFavorite(favorite), review);
    }

    public final LearningItem archive(Instant now) {
        return isArchived() ? this : copy(metadata.archivedAt(now), details, review);
    }

    /** The learning progress is kept: a mastered word comes back as mastered. */
    public final LearningItem restore() {
        return copy(metadata.archivedAt(null), details, review);
    }

    private List<String> comparableVariants(String text, Locale language) {
        return Variants.split(text == null ? "" : text).stream()
                .map(variant -> TextNormalizer.withoutYo(comparable(variant, language)))
                .filter(variant -> !variant.isEmpty())
                .toList();
    }
}
