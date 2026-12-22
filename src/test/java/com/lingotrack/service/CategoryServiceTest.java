package com.lingotrack.service;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lingotrack.DatabaseTest;
import com.lingotrack.domain.Category;
import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.CategoryDetails;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.NotFoundException;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class CategoryServiceTest extends DatabaseTest {

    private static final ImageKey PICTURE = new ImageKey("vocabulary/airplane");

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private LearningTrackService tracks;

    @Autowired
    private CategoryService categories;

    @Autowired
    private ProgressService progress;

    @Autowired
    private VocabularyService vocabulary;

    private long turkish;
    private long english;

    @BeforeEach
    void createTwoTracks() {
        turkish = onboarding.start(new ProfileDetails("Test", "ru", Theme.LIGHT),
                new TrackDetails("Türkçe", "", new LanguagePair("ru", "tr"), TrackGoals.DEFAULT), false).id();
        english = tracks.create(
                new TrackDetails("İngilizce", "", new LanguagePair("ru", "en"), TrackGoals.DEFAULT)).id();
    }

    @Test
    void categoryIsSavedWithItsColorAndPicture() {
        Category travel = categories.create(turkish, new CategoryDetails("Seyahat", CategoryColor.MINT, PICTURE));

        assertThat(categories.get(travel.id())).isEqualTo(travel);
        assertThat(travel.details()).isEqualTo(new CategoryDetails("Seyahat", CategoryColor.MINT, PICTURE));
    }

    @Test
    void wordsAreCountedByCategoryWithoutTheArchive() {
        long travel = categories.create(turkish, named("Seyahat")).id();
        long empty = categories.create(turkish, named("Ev")).id();
        vocabulary.create(turkish, ItemDraft.word(null, inCategory("bilet", travel)));
        vocabulary.create(turkish, ItemDraft.word(null, inCategory("bavul", travel)));
        vocabulary.create(turkish, ItemDraft.word(null, ItemDetails.of("ve", "и")));
        vocabulary.archive(vocabulary.create(turkish, ItemDraft.word(null, inCategory("vize", travel))).id());

        assertThat(progress.countWordsByCategory(turkish)).containsExactly(Map.entry(travel, 2))
                .doesNotContainKey(empty);
        assertThat(progress.countWordsByCategory(english)).isEmpty();
    }

    @Test
    void listFollowsTheTurkishAlphabetAndShowsOnlyThisTrack() {
        categories.create(turkish, named("Ulaşım"));
        categories.create(turkish, named("Çanta"));
        categories.create(turkish, named("Cadde"));
        categories.create(english, named("Başka"));

        assertThat(categories.findByTrack(turkish)).extracting(category -> category.details().name())
                .containsExactly("Cadde", "Çanta", "Ulaşım");
    }

    @Test
    void sameNameInAnotherLetterCaseIsRejected() {
        categories.create(turkish, named("İŞ"));

        assertRule(BusinessError.CATEGORY_EXISTS, () -> categories.create(turkish, named("iş")));
        assertThat(categories.create(english, named("iş"))).isNotNull();
    }

    @Test
    void nameIsRequiredAndLimited() {
        assertRule(BusinessError.CATEGORY_NAME_INVALID, () -> named(" "));
        assertRule(BusinessError.CATEGORY_NAME_INVALID, () -> named("a".repeat(41)));
    }

    @Test
    void pictureOutsideTheLibraryIsRejected() {
        CategoryDetails unknown = new CategoryDetails("Seyahat", CategoryColor.BLUE, new ImageKey("categories/no-such"));

        assertRule(BusinessError.IMAGE_UNKNOWN, () -> categories.create(turkish, unknown));
    }

    @Test
    void categoryCanBeRenamed() {
        Category work = categories.create(turkish, named("iş"));
        categories.create(turkish, named("Ev"));

        categories.update(work.id(), named("İş"));

        assertThat(categories.get(work.id()).details().name()).isEqualTo("İş");
        assertRule(BusinessError.CATEGORY_EXISTS, () -> categories.update(work.id(), named("EV")));
    }

    @Test
    void wordsStayWhenTheirCategoryIsDeleted() {
        long category = categories.create(turkish, named("Ev")).id();
        long word = vocabulary.create(turkish, ItemDraft.word(null, inCategory("kapı", category))).id();

        categories.delete(category);

        assertThat(vocabulary.get(word).category()).isNull();
        assertThat(vocabulary.get(word).item().details().term()).isEqualTo("kapı");
        assertThatThrownBy(() -> categories.get(category)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void categoriesOfAnArchivedTrackCannotBeChanged() {
        long category = categories.create(turkish, named("Ev")).id();
        tracks.archive(turkish);

        assertRule(BusinessError.TRACK_ARCHIVED, () -> categories.create(turkish, named("İş")));
        assertRule(BusinessError.TRACK_ARCHIVED, () -> categories.update(category, named("İş")));
        assertRule(BusinessError.TRACK_ARCHIVED, () -> categories.delete(category));
    }

    private static ItemDetails inCategory(String term, long category) {
        return new ItemDetails(term, "x", Pronunciation.NONE, null, Example.NONE, "", category, null, false);
    }

    private static CategoryDetails named(String name) {
        return new CategoryDetails(name, CategoryColor.BLUE, null);
    }
}
