package com.lingotrack.domain;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.exception.BusinessError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ExampleTest {

    @Test
    void markedFormIsFoundAndTheReaderDoesNotSeeTheBrackets() {
        Example example = new Example("Yarın okula [gidiyorum].", "Завтра я иду в школу.");

        assertThat(example.markedForm()).isEqualTo("gidiyorum");
        assertThat(example.withoutMark()).isEqualTo("Yarın okula gidiyorum.");
    }

    @Test
    void exampleWithoutAMarkOrWithoutTextIsAllowed() {
        assertThat(new Example("Bu bir kitap.", null).markedForm()).isEmpty();
        assertThat(new Example(null, null)).isEqualTo(Example.NONE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"[iki] ayrı [kelime]", "boş [] işaret", "boş [  ] işaret", "açık [işaret", "kapalı] işaret"})
    void unclearMarkIsRejected(String sentence) {
        assertRule(BusinessError.WORD_EXAMPLE_MARK_INVALID, () -> new Example(sentence, ""));
    }

    @Test
    void tooLongTextIsRejected() {
        assertRule(BusinessError.WORD_TEXT_TOO_LONG, () -> new Example("a".repeat(501), ""));
        assertRule(BusinessError.WORD_TEXT_TOO_LONG, () -> new Example("", "a".repeat(501)));
    }
}
