package com.lingotrack.repository;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.CategoryDetails;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CategoryRepository {

    /** Categories of the track in alphabetical order. */
    List<Category> findByTrack(long trackId);

    Optional<Category> findById(long id);

    /** Finds a category with this name regardless of letter case. */
    Optional<Category> findByName(long trackId, String name);

    Category insert(long trackId, CategoryDetails details, Instant createdAt);

    void update(Category category);

    /** The words of the category stay in the vocabulary without a category. */
    void deleteAndKeepWords(long id);
}
