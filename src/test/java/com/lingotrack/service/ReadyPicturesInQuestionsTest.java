package com.lingotrack.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.DatabaseTest;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.Question;
import com.lingotrack.learning.QuestionComposer;
import com.lingotrack.repository.VocabularyRepository;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

/** Every word of the three collections is asked in every visual exercise, and each time with its own picture. */
class ReadyPicturesInQuestionsTest extends DatabaseTest {

    @Autowired
    private OnboardingService onboarding;
    @Autowired
    private VocabularyRepository vocabulary;
    @Autowired
    private QuestionComposer composer;
    @Autowired
    private ImageCatalog catalog;

    @ParameterizedTest
    @CsvSource({"ru, tr", "tr, ru", "tr, en"})
    void pictureInTheQuestionIsTheOneOfTheWord(String source, String target) {
        Collection collection = start(source, target);

        for (Question question : collection.ask(PracticeMode.PICTURE_TO_WORD)) {
            String term = question.item().details().term();
            assertThat(question.content().prompt()).isEqualTo(collection.pictures().get(term));
            assertThat(question.content().expectedAnswer()).isEqualTo(term);
            assertThat(question.options()).hasSize(4).doesNotHaveDuplicates().contains(term);
            assertThat(question.options().stream().map(collection.pictures()::get)).doesNotHaveDuplicates();
        }
    }

    @ParameterizedTest
    @CsvSource({"ru, tr", "tr, ru", "tr, en"})
    void picturesInTheOptionsBelongToFourDifferentWords(String source, String target) {
        Collection collection = start(source, target);

        for (Question question : collection.ask(PracticeMode.WORD_TO_PICTURE)) {
            String term = question.item().details().term();
            assertThat(question.content().prompt()).isEqualTo(term);
            assertThat(question.content().expectedAnswer()).isEqualTo(collection.pictures().get(term));
            assertThat(question.options()).hasSize(4).doesNotHaveDuplicates()
                    .contains(collection.pictures().get(term))
                    .allMatch(key -> catalog.find(new ImageKey(key)).isPresent())
                    .allMatch(key -> key.startsWith("vocabulary/" + target + "/"));
        }
    }

    @ParameterizedTest
    @CsvSource({"ru, tr", "tr, ru", "tr, en"})
    void cardsAndVisualReviewShowTheSamePicture(String source, String target) {
        Collection collection = start(source, target);

        for (PracticeMode mode : List.of(PracticeMode.PICTURE_CARDS, PracticeMode.VISUAL_REVIEW)) {
            assertThat(collection.ask(mode)).allSatisfy(question -> assertThat(question.content().prompt())
                    .isEqualTo(collection.pictures().get(question.item().details().term())));
        }
    }

    private Collection start(String source, String target) {
        LanguagePair pair = new LanguagePair(source, target);
        long track = onboarding.start(new ProfileDetails("Test", source, Theme.LIGHT),
                new TrackDetails("Test", "", pair, TrackGoals.DEFAULT), true).id();
        Map<String, String> pictures = TsvFile.read(LanguagePackService.fileOf(target)).stream()
                .collect(Collectors.toMap(row -> row.get("term"),
                        row -> "vocabulary/" + target + "/" + row.get("image")));
        List<LearningItem> words = vocabulary.findAllActive(track);
        return new Collection(pictures, mode -> composer.compose(mode, words, words.size(), words, pair));
    }

    /** @param pictures key of the picture by term, read from the file and not from the program */
    private record Collection(Map<String, String> pictures, Function<PracticeMode, List<Question>> questions) {

        List<Question> ask(PracticeMode mode) {
            List<Question> asked = questions.apply(mode);
            assertThat(asked).as("no word is left out").hasSize(pictures.size());
            return asked;
        }
    }
}
