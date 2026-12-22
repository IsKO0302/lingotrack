package com.lingotrack.learning;

import com.lingotrack.domain.Example;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningItem;
import com.lingotrack.domain.TextNormalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.MatchResult;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hides the word in its example. The form is marked with brackets by the user, or the sentence contains the word
 * exactly as it stands in the vocabulary. The question always goes from the native language to the learned one.
 */
public final class FillBlankFactory implements QuestionFactory {

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{M}\\p{N}'’-]+");
    private static final Pattern MARK = Pattern.compile("\\[[^\\[\\]]*]");

    @Override
    public QuestionType type() {
        return QuestionType.FILL_BLANK;
    }

    @Override
    public Optional<Question> create(LearningItem item, QuestionContext context) {
        Example example = item.details().example();
        if (example.translation().isEmpty()) {
            return Optional.empty();
        }
        Locale language = context.languages().targetLocale();
        String sentence = MARK.matcher(example.sentence()).replaceFirst(FillBlankQuestion.BLANK);
        Optional<String> answer = example.markedForm().isEmpty()
                ? findWord(sentence, item.details().term(), language)
                : Optional.of(example.markedForm());
        return answer
                .map(form -> new QuestionContent(Direction.NATIVE_TO_TARGET, hideWord(sentence, form, language),
                        example.translation(), form, List.of()))
                .map(content -> restore(item, content, context.languages()));
    }

    @Override
    public Question restore(LearningItem item, QuestionContent content, LanguagePair languages) {
        return new FillBlankQuestion(item, content, languages);
    }

    /** The word as it is written in the sentence. Part of a longer word does not count. */
    private static Optional<String> findWord(String sentence, String term, Locale language) {
        return WORD.matcher(sentence).results()
                .map(MatchResult::group)
                .filter(word -> isSame(word, term, language))
                .findFirst();
    }

    /** Hides every occurrence: a second one would give the answer away. */
    private static String hideWord(String sentence, String form, Locale language) {
        return WORD.matcher(sentence).replaceAll(word -> isSame(word.group(), form, language)
                ? FillBlankQuestion.BLANK
                : Matcher.quoteReplacement(word.group()));
    }

    private static boolean isSame(String word, String other, Locale language) {
        return TextNormalizer.normalize(word, language).equals(TextNormalizer.normalize(other, language));
    }
}
