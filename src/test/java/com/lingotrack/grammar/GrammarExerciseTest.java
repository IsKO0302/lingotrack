package com.lingotrack.grammar;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import org.junit.jupiter.api.Test;

class GrammarExerciseTest {

    @Test
    void choiceNeedsItsAnswerAmongTheOptions() {
        assertThatIllegalArgumentException().isThrownBy(() -> Lessons.choice("x.1", "Ev___", "lar", "ler", "ları"));
        assertThatIllegalArgumentException().isThrownBy(() -> Lessons.choice("x.1", "Ev___", "ler", "ler", "ler"));
        assertThatIllegalArgumentException().isThrownBy(() -> Lessons.choice("x.1", "Evler", "ler", "ler", "lar"));
    }

    @Test
    void gapIsWrittenExactlyOnce() {
        assertThatIllegalArgumentException().isThrownBy(
                () -> Lessons.typed("x.1", ExerciseType.FILL, "Ev___ ve kitap___", false, "ler"));
    }

    @Test
    void correctionMustStartFromAWrongSentence() {
        assertThatIllegalArgumentException().isThrownBy(
                () -> Lessons.typed("x.1", ExerciseType.CORRECT, "Evler büyük.", false, "Evler büyük."));
    }

    @Test
    void piecesAreTheWordsInAnotherOrderAndStayTheSame() {
        GrammarExercise build = Lessons.typed("x.3", ExerciseType.BUILD, "", false, "Ben her gün kitap okuyorum.");

        assertThat(build.pieces()).containsExactlyInAnyOrder("Ben", "her", "gün", "kitap", "okuyorum")
                .isNotEqualTo(List.of("Ben", "her", "gün", "kitap", "okuyorum"))
                .isEqualTo(build.pieces());
    }

    @Test
    void wordsLoseOnlyThePunctuationAroundThem() {
        assertThat(GrammarExercise.words("«Привет», — сказал он. İstanbul'da!"))
                .containsExactly("Привет", "сказал", "он", "İstanbul'da");
    }
}
