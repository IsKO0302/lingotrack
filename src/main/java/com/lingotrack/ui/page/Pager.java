package com.lingotrack.ui.page;

import com.lingotrack.domain.Page;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import java.util.function.IntConsumer;
import javafx.scene.Node;
import javafx.scene.control.Button;
import org.springframework.stereotype.Component;

/** Two arrows and the number of the page under a long list. */
@Component
class Pager {

    private final Texts texts;

    Pager(Texts texts) {
        this.texts = texts;
    }

    /** @param open receives the number of the page that the user wants to see */
    Node build(Page<?> page, IntConsumer open) {
        Button previous = Ui.iconButton(texts.get("pager.previous"), Icon.CARET_LEFT,
                () -> open.accept(page.number() - 1));
        Button next = Ui.iconButton(texts.get("pager.next"), Icon.CARET_RIGHT, () -> open.accept(page.number() + 1));
        previous.setDisable(page.number() <= 1);
        next.setDisable(page.number() >= page.count());
        return Ui.row(8, Ui.spacer(), previous,
                Ui.label(texts.get("pager.position", page.number(), page.count()), "small"), next);
    }
}
