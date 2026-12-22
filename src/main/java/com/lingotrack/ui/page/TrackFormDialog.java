package com.lingotrack.ui.page;

import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.ui.FormDialog;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Ui;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** Creating and editing of a learning track. */
@Component
class TrackFormDialog {

    private static final double WIDTH = 520;
    private static final LanguagePair SUGGESTED = new LanguagePair("tr", "en");

    private final LearningTrackService tracks;
    private final Choices choices;
    private final FormDialog dialogs;
    private final Texts texts;

    TrackFormDialog(LearningTrackService tracks, Choices choices, FormDialog dialogs, Texts texts) {
        this.tracks = tracks;
        this.choices = choices;
        this.dialogs = dialogs;
        this.texts = texts;
    }

    void add(Navigator navigator) {
        Fields fields = new Fields(
                new TrackDetails(tracks.suggestName(SUGGESTED), "", SUGGESTED, TrackGoals.DEFAULT), true);
        dialogs.open(navigator, texts.get("track.add"), WIDTH, fields.node, () -> {
            LearningTrack created = tracks.create(fields.read());
            finish(navigator, texts.get("track.created", texts.trackName(created.details())));
        });
    }

    void edit(Navigator navigator, LearningTrack track) {
        Fields fields = new Fields(track.details(), tracks.isEmpty(track.id()));
        dialogs.open(navigator, texts.get("track.edit"), WIDTH, fields.node, () -> {
            tracks.update(track.id(), fields.read());
            finish(navigator, texts.get("message.saved"));
        });
    }

    private static void finish(Navigator navigator, String message) {
        navigator.closeDialog();
        navigator.refresh();
        navigator.notify(message);
    }

    private final class Fields {

        private final TextField name;
        private final TextArea description;
        private final ComboBox<String> source;
        private final ComboBox<String> target;
        private final Spinner<Integer> dailyAnswers;
        private final Spinner<Integer> dailyNewWords;
        private final Node node;

        private Fields(TrackDetails details, boolean languagesCanChange) {
            name = new TextField(texts.trackName(details));
            description = new TextArea(details.description());
            description.setPrefRowCount(2);
            description.setWrapText(true);
            source = choices.language(details.languages().source());
            target = choices.language(details.languages().target());
            dailyAnswers = Choices.number(1, 200, details.goals().dailyAnswers());
            dailyNewWords = Choices.number(0, 100, details.goals().dailyNewWords());
            VBox column = Ui.column(14,
                    PageLayout.pair(Ui.field(texts.get("track.source"), source),
                            Ui.field(texts.get("track.target"), target)),
                    Ui.field(texts.get("track.name"), name),
                    Ui.field(texts.get("track.description"), description),
                    PageLayout.pair(Ui.field(texts.get("track.dailyAnswers"), dailyAnswers),
                            Ui.field(texts.get("track.dailyNewWords"), dailyNewWords)));
            if (languagesCanChange) {
                source.valueProperty().addListener((value, before, now) -> suggestName(before, target.getValue()));
                target.valueProperty().addListener((value, before, now) -> suggestName(source.getValue(), before));
            } else {
                source.setDisable(true);
                target.setDisable(true);
                column.getChildren().add(1, Ui.paragraph(texts.get("track.languagesLocked"), "soft", "small"));
            }
            node = column;
        }

        /** A name typed by the user stays, a suggested one follows the languages. */
        private void suggestName(String sourceBefore, String targetBefore) {
            boolean suggested = !sourceBefore.equals(targetBefore)
                    && name.getText().equals(texts.pair(new LanguagePair(sourceBefore, targetBefore)));
            if ((suggested || name.getText().isBlank()) && !source.getValue().equals(target.getValue())) {
                name.setText(texts.pair(new LanguagePair(source.getValue(), target.getValue())));
            }
        }

        private TrackDetails read() {
            LanguagePair languages = new LanguagePair(source.getValue(), target.getValue());
            // a suggested name is always stored in Turkish, so that it can follow the language of the menus
            boolean suggested = name.getText().equals(texts.pair(languages));
            return new TrackDetails(suggested ? tracks.suggestName(languages) : name.getText(), description.getText(),
                    languages,
                    new TrackGoals(dailyAnswers.getValue(), dailyNewWords.getValue()));
        }
    }
}
