package com.lingotrack.service;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.CategoryDetails;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.exception.NotFoundException;
import com.lingotrack.repository.CategoryRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final LearningTrackService tracks;
    private final ImageCatalog images;
    private final Clock clock;

    CategoryService(CategoryRepository categories, LearningTrackService tracks, ImageCatalog images, Clock clock) {
        this.categories = categories;
        this.tracks = tracks;
        this.images = images;
        this.clock = clock;
    }

    public List<Category> findByTrack(long trackId) {
        return categories.findByTrack(trackId);
    }

    public Category get(long id) {
        return categories.findById(id).orElseThrow(() -> new NotFoundException("No category with id " + id));
    }

    @Transactional
    public Category create(long trackId, CategoryDetails details) {
        tracks.requireEditable(trackId);
        images.requireKnown(details.image());
        if (categories.findByName(trackId, details.name()).isPresent()) {
            throw new BusinessRuleException(BusinessError.CATEGORY_EXISTS);
        }
        return categories.insert(trackId, details, clock.instant());
    }

    @Transactional
    public Category update(long id, CategoryDetails details) {
        Category category = get(id);
        tracks.requireEditable(category.trackId());
        images.requireKnown(details.image());
        categories.findByName(category.trackId(), details.name())
                .filter(other -> other.id() != id)
                .ifPresent(other -> {
                    throw new BusinessRuleException(BusinessError.CATEGORY_EXISTS);
                });
        Category changed = category.withDetails(details);
        categories.update(changed);
        return changed;
    }

    /** The words stay in the vocabulary without a category. */
    @Transactional
    public void delete(long id) {
        tracks.requireEditable(get(id).trackId());
        categories.deleteAndKeepWords(id);
    }
}
