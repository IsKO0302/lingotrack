package com.lingotrack.grammar;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AnswerCheckerTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "Evler büyük.|evler büyük",
        "  EVLER   büyük !|evler büyük",
        "evler büyük?|Evler büyük."})
    void capitalsSpacesAndPunctuationDoNotMatter(String given, String accepted) {
        GrammarExercise exercise = Lessons.typed("x.1", ExerciseType.CORRECT, "Evlar büyük.", false, accepted);

        assertThat(AnswerChecker.accepts(exercise, given, "tr")).isTrue();
    }

    @Test
    void wrongEndingIsStillWrong() {
        GrammarExercise exercise = Lessons.typed("x.1", ExerciseType.FILL, "Ev___ büyük.", false, "ler");

        assertThat(AnswerChecker.accepts(exercise, "lar", "tr")).isFalse();
        assertThat(AnswerChecker.accepts(exercise, "", "tr")).isFalse();
        assertThat(AnswerChecker.accepts(exercise, null, "tr")).isFalse();
    }

    @Test
    void gapMayBeAnsweredWithTheWholeSentence() {
        GrammarExercise exercise = Lessons.typed("x.1", ExerciseType.FILL, "Ev___ büyük.", false, "ler");

        assertThat(AnswerChecker.accepts(exercise, "Evler büyük.", "tr")).isTrue();
        assertThat(AnswerChecker.accepts(exercise, "ler", "tr")).isTrue();
        assertThat(AnswerChecker.accepts(exercise, "Evlar büyük.", "tr")).isFalse();
    }

    @Test
    void turkishCapitalIBecomesDotlessI() {
        GrammarExercise exercise = Lessons.typed("x.1", ExerciseType.FILL, "Bu ___ mı?", false, "ılık");

        assertThat(AnswerChecker.accepts(exercise, "ILIK", "tr")).isTrue();
        assertThat(AnswerChecker.accepts(exercise, "ilik", "tr")).isFalse();
    }

    @Test
    void russianYoIsTheSameAsYe() {
        GrammarExercise exercise = Lessons.typed("x.1", ExerciseType.FILL, "Он ___ домой.", false, "идёт");

        assertThat(AnswerChecker.accepts(exercise, "идет", "ru")).isTrue();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "I don't like coffee.|I do not like coffee.",
        "She can't swim.|She cannot swim.",
        "She can not swim.|She cannot swim.",
        "I’m tired.|I am tired.",
        "They won't come.|They will not come.",
        "We've finished.|We have finished."})
    void englishShortFormsAreTheSameAsLongOnes(String given, String accepted) {
        GrammarExercise exercise = Lessons.typed("x.1", ExerciseType.TRANSLATE, "", false, accepted);

        assertThat(AnswerChecker.accepts(exercise, given, "en")).isTrue();
    }

    @Test
    void everyListedAlternativeIsAccepted() {
        GrammarExercise exercise = Lessons.typed("x.1", ExerciseType.TRANSLATE, "", false,
                "Kitap okuyorum.", "Ben kitap okuyorum.");

        assertThat(AnswerChecker.accepts(exercise, "ben kitap okuyorum", "tr")).isTrue();
        assertThat(AnswerChecker.accepts(exercise, "Kitap okudum", "tr")).isFalse();
    }

    @Test
    void freeWordOrderOnlyWhereTheTaskAllowsIt() {
        GrammarExercise free = Lessons.typed("x.1", ExerciseType.TRANSLATE, "", true, "Я читаю книгу.");
        GrammarExercise fixed = Lessons.typed("x.2", ExerciseType.TRANSLATE, "", false, "Я читаю книгу.");

        assertThat(AnswerChecker.accepts(free, "Книгу я читаю.", "ru")).isTrue();
        assertThat(AnswerChecker.accepts(fixed, "Книгу я читаю.", "ru")).isFalse();
        assertThat(AnswerChecker.accepts(free, "Книгу я читаю сейчас.", "ru")).isFalse();
    }

    @Test
    void apostropheOfTurkishPlaceNamesStays() {
        GrammarExercise exercise = Lessons.typed("x.1", ExerciseType.FILL, "Ali ___ yaşıyor.", false, "İstanbul'da");

        assertThat(AnswerChecker.accepts(exercise, "istanbul’da", "tr")).isTrue();
    }
}
