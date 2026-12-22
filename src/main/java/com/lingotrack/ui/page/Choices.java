package com.lingotrack.ui.page;

import com.lingotrack.domain.Language;
import com.lingotrack.service.LanguageService;
import com.lingotrack.ui.Texts;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextFormatter;
import javafx.util.StringConverter;
import org.springframework.stereotype.Component;

/** Lists and number fields: the code works with values, the user sees names. */
@Component
class Choices {

    private static final String UP_TO_THREE_DIGITS = "\\d{0,3}";

    private final LanguageService languages;
    private final Texts texts;

    Choices(LanguageService languages, Texts texts) {
        this.languages = languages;
        this.texts = texts;
    }

    /** A list of all languages. Its value is the code of a language. */
    ComboBox<String> language(String selected) {
        ComboBox<String> box = list(texts::language);
        box.getItems().setAll(languages.findAll().stream().map(Language::code).toList());
        box.setValue(selected);
        return box;
    }

    /** An empty list whose values are shown by their names. */
    static <T> ComboBox<T> list(Function<T, String> name) {
        ComboBox<T> box = new ComboBox<>();
        box.setMaxWidth(Double.MAX_VALUE);
        box.setConverter(new StringConverter<>() {
            @Override
            public String toString(T value) {
                return value == null ? "" : name.apply(value);
            }

            @Override
            public T fromString(String text) {
                throw new UnsupportedOperationException("The list cannot be edited by hand");
            }
        });
        return box;
    }

    /** A list whose first line means that nothing is chosen. */
    static <T> ComboBox<Optional<T>> optional(String nothing, List<T> values, Function<T, String> name, T selected) {
        ComboBox<Optional<T>> box = list(choice -> choice.map(name).orElse(nothing));
        box.getItems().add(Optional.empty());
        values.stream().map(Optional::of).forEach(box.getItems()::add);
        box.setValue(Optional.ofNullable(selected));
        return box;
    }

    /** A filter: the first line means that everything fits, then {@code changed} receives null. */
    static <T> ComboBox<Optional<T>> filter(String anything, List<T> values, Function<T, String> name, T selected,
                                            Consumer<T> changed) {
        ComboBox<Optional<T>> box = optional(anything, values, name, selected);
        box.valueProperty().addListener((value, before, now) -> changed.accept(now.orElse(null)));
        return box;
    }

    /** Letters cannot be typed. A number outside the limits becomes the nearest allowed one, and the field shows it. */
    static Spinner<Integer> number(int min, int max, int value) {
        Spinner<Integer> spinner = new Spinner<>(min, max, value);
        spinner.setEditable(true);
        spinner.setMaxWidth(Double.MAX_VALUE);
        spinner.getEditor().setTextFormatter(new TextFormatter<>(change ->
                change.getControlNewText().matches(UP_TO_THREE_DIGITS) ? change : null));
        spinner.getValueFactory().setConverter(numberOr(spinner::getValue));
        spinner.getEditor().textProperty().addListener((text, before, now) -> {
            if (!now.isEmpty()) {
                spinner.getValueFactory().setValue(Math.clamp(Integer.parseInt(now), min, max));
            }
        });
        spinner.getEditor().focusedProperty().addListener((focused, before, now) -> {
            if (!now) {
                spinner.getEditor().setText(String.valueOf(spinner.getValue()));
            }
        });
        return spinner;
    }

    /** An empty field means the value from before. Without this JavaFX would make null of it. */
    private static StringConverter<Integer> numberOr(Supplier<Integer> valueBefore) {
        return new StringConverter<>() {
            @Override
            public String toString(Integer value) {
                return String.valueOf(value);
            }

            @Override
            public Integer fromString(String text) {
                return text.isEmpty() ? valueBefore.get() : Integer.valueOf(text);
            }
        };
    }
}
