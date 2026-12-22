package com.lingotrack.ui;

import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Forms and questions in a window above the page. A broken rule keeps the form open and is explained in it. */
@Component
public class FormDialog {

    private static final double MAX_FIELDS_HEIGHT = 470;
    private static final double QUESTION_WIDTH = 440;

    private final Texts texts;

    FormDialog(Texts texts) {
        this.texts = texts;
    }

    /** @param save throws {@link BusinessRuleException} if the form is filled in wrongly */
    public void open(Navigator navigator, String title, double width, Node fields, Runnable save) {
        Label error = Ui.paragraph("", "form-error");
        error.setMaxWidth(Double.MAX_VALUE);
        show(error, "");
        Button submit = Ui.primary(texts.get("button.save"), Icon.FLOPPY_DISK, () -> {
            try {
                save.run();
            } catch (BusinessRuleException e) {
                show(error, texts.of(e));
            }
        });
        submit.setDefaultButton(true);
        ScrollPane scroll = Ui.scroll(fields);
        scroll.setMaxHeight(MAX_FIELDS_HEIGHT);
        scroll.setFocusTraversable(false);
        HBox header = Ui.row(12, Ui.grow(Ui.label(title, "heading")),
                Ui.iconButton(texts.get("button.close"), Icon.X, navigator::closeDialog));
        VBox form = Ui.column(16, header, scroll, error, buttons(navigator, submit));
        form.setPrefWidth(width);
        navigator.showDialog(form);
    }

    /** Asks before something is deleted. */
    public void confirm(Navigator navigator, String title, String explanation, String action, Runnable confirmed) {
        confirm(navigator, title, explanation, action, Icon.TRASH, confirmed);
    }

    /** Asks before any other step that cannot simply be undone. */
    public void confirm(Navigator navigator, String title, String explanation, String action, Icon icon,
                        Runnable confirmed) {
        Button submit = Ui.danger(action, icon, () -> {
            navigator.closeDialog();
            confirmed.run();
        });
        VBox question = Ui.column(16, Ui.paragraph(title, "heading"), Ui.paragraph(explanation, "soft"),
                buttons(navigator, submit));
        question.setPrefWidth(QUESTION_WIDTH);
        navigator.showDialog(question);
    }

    private HBox buttons(Navigator navigator, Button submit) {
        return Ui.row(10, Ui.spacer(),
                Ui.quiet(texts.get("button.cancel"), null, navigator::closeDialog), submit);
    }

    private static void show(Label error, String text) {
        error.setText(text);
        error.setVisible(!text.isEmpty());
        error.setManaged(!text.isEmpty());
    }
}
