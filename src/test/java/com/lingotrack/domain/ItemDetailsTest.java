package com.lingotrack.domain;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.exception.BusinessError;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Rules of the fields of a word, and completing them with the information of a ready-made collection. */
class ItemDetailsTest {

    private static final ItemDetails READY = new ItemDetails("kitap", "книга", new Pronunciation("ki-TAP", "kiˈtap"),
            CefrLevel.A1, new Example("Bu [kitap] çok ilginç.", "Эта книга очень интересная."), "Во мн. числе: kitaplar",
            7L, new ImageKey("vocabulary/tr/kitap"), false);

    @Test
    void emptyFieldsAreTakenFromTheOtherDescription() {
        ItemDetails own = new ItemDetails("Kitap", "книжка", Pronunciation.NONE, null, Example.NONE, "", 3L, null, true);

        assertThat(own.withEmptyFieldsFrom(READY)).isEqualTo(new ItemDetails("Kitap", "книжка", READY.pronunciation(),
                CefrLevel.A1, READY.example(), READY.notes(), 3L, READY.image(), true));
    }

    @Test
    void nothingWrittenByTheUserIsReplaced() {
        ItemDetails own = new ItemDetails("Kitap", "книжка", new Pronunciation("kitap", "x"), CefrLevel.C2,
                new Example("Benim [kitabım].", ""), "not", null, new ImageKey("vocabulary/book"), false);

        assertThat(own.withEmptyFieldsFrom(READY)).isEqualTo(own);
    }

    @Test
    void partsOfThePronunciationAreCompletedSeparately() {
        ItemDetails own = new ItemDetails("Kitap", "книжка", new Pronunciation("kitap", ""), CefrLevel.C2,
                READY.example(), "not", null, READY.image(), false);

        assertThat(own.withEmptyFieldsFrom(READY).pronunciation()).isEqualTo(new Pronunciation("kitap", "kiˈtap"));
    }

    /** A collage of a whole topic would teach a wrong meaning. */
    @ParameterizedTest
    @ValueSource(strings = {"categories/food", "core/onboarding", "vocabularyx/kitap"})
    void pictureOfACategoryOrAScreenIsNotAPictureOfAWord(String key) {
        assertRule(BusinessError.IMAGE_NOT_FOR_WORDS, () -> withPicture(key));
    }

    @ParameterizedTest
    @ValueSource(strings = {"vocabulary/tr/kitap", "vocabulary/book", "own/0a1b2c"})
    void pictureOfAnObjectOrAnOwnOneBelongsToAWord(String key) {
        assertThat(withPicture(key).image()).isEqualTo(new ImageKey(key));
    }

    private static ItemDetails withPicture(String key) {
        return new ItemDetails("kitap", "книга", Pronunciation.NONE, null, Example.NONE, "", null, new ImageKey(key),
                false);
    }
}
