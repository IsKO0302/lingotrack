package com.lingotrack.ui.page;

import com.lingotrack.domain.Category;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.service.CategoryService;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Ui;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Which words to practise and how many: the same questions before cards and before a quiz. */
@Component
class WordChooser {

    private static final List<Integer> SIZES = List.of(5, 10, 20, 50);
    private static final int USUAL_SIZE = 10;

    private final CategoryService categories;
    private final Texts texts;

    WordChooser(CategoryService categories, Texts texts) {
        this.categories = categories;
        this.texts = texts;
    }

    Choice build(long trackId) {
        return new Choice(categories.findByTrack(trackId));
    }

    final class Choice {

        private final ToggleGroup source = new ToggleGroup();
        private final ToggleGroup size = new ToggleGroup();
        private final ComboBox<Category> category = Choices.list(choice -> choice.details().name());
        private final CheckBox shuffled = new CheckBox(texts.get("chooser.shuffle"));
        private final Node node;

        private Choice(List<Category> all) {
            category.getItems().setAll(all);
            category.setPromptText(texts.get("chooser.category"));
            category.setMaxWidth(280);
            category.valueProperty().addListener((value, before, now) -> select(source, WordSource.CATEGORY));
            FlowPane sources = new FlowPane(8, 8);
            for (WordSource choice : WordSource.values()) {
                sources.getChildren().add(chip(source, choice, texts.of(choice), choice == WordSource.TODAY));
            }
            FlowPane sizes = new FlowPane(8, 8);
            SIZES.forEach(number -> sizes.getChildren().add(
                    chip(size, number, String.valueOf(number), number == USUAL_SIZE)));
            VBox column = Ui.column(16,
                    Ui.field(texts.get("chooser.words"), sources),
                    category,
                    Ui.field(texts.get("chooser.size"), sizes),
                    shuffled);
            category.visibleProperty().bind(source.selectedToggleProperty().map(
                    toggle -> toggle.getUserData() == WordSource.CATEGORY));
            category.managedProperty().bind(category.visibleProperty());
            node = column;
        }

        Node node() {
            return node;
        }

        WordSelection read() {
            WordSource chosen = (WordSource) source.getSelectedToggle().getUserData();
            Long categoryId = chosen == WordSource.CATEGORY && category.getValue() != null
                    ? Long.valueOf(category.getValue().id())
                    : null;
            return new WordSelection(chosen, categoryId, (int) size.getSelectedToggle().getUserData(),
                    shuffled.isSelected());
        }
    }

    /** One of several answers. A press on the chosen one does not remove it. */
    static ToggleButton chip(ToggleGroup group, Object value, String text, boolean selected) {
        ToggleButton chip = new ToggleButton(text);
        chip.getStyleClass().add("chip");
        chip.setUserData(value);
        chip.setToggleGroup(group);
        chip.setSelected(selected);
        chip.setOnAction(event -> chip.setSelected(true));
        return chip;
    }

    private static void select(ToggleGroup group, Object value) {
        group.getToggles().stream()
                .filter(toggle -> toggle.getUserData() == value)
                .findFirst()
                .ifPresent(group::selectToggle);
    }
}
