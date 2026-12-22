package com.lingotrack.ui.page;

import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.service.LanguagePackService;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.OnboardingService;
import com.lingotrack.service.ScreenIllustration;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import java.util.function.Supplier;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** The first start: a name and either the demo tracks or an own one. */
@Component
public class OnboardingPage {

    private static final double PICTURE_WIDTH = 470;
    /** As high as the form with all its fields. */
    private static final double PICTURE_HEIGHT = 612;
    private static final double FORM_WIDTH = 430;

    private final OnboardingService onboarding;
    private final LearningTrackService tracks;
    private final LanguagePackService packs;
    private final Choices choices;
    private final Pictures pictures;
    private final Texts texts;

    OnboardingPage(OnboardingService onboarding, LearningTrackService tracks, LanguagePackService packs,
                   Choices choices, Pictures pictures, Texts texts) {
        this.onboarding = onboarding;
        this.tracks = tracks;
        this.packs = packs;
        this.choices = choices;
        this.pictures = pictures;
        this.texts = texts;
    }

    public Node build(Navigator navigator) {
        HBox welcome = new HBox(new StackPane(new Form(navigator).build()));
        welcome.getStyleClass().add("welcome");
        welcome.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        pictures.rightPart(ScreenIllustration.DASHBOARD_HERO, PICTURE_WIDTH, PICTURE_HEIGHT, 30)
                .ifPresent(picture -> welcome.getChildren().addFirst(Pictures.joined(picture, Side.RIGHT)));
        return new StackPane(welcome);
    }

    /** The fields of one visit. */
    private final class Form {

        private final Navigator navigator;
        private final TextField name = new TextField();
        private final ComboBox<String> source = choices.language("tr");
        private final ComboBox<String> target = choices.language("ru");
        private final CheckBox withWords = new CheckBox(texts.get("welcome.withWords"));
        private final Label error = Ui.paragraph("", "form-error");

        private Form(Navigator navigator) {
            this.navigator = navigator;
            name.setPromptText(texts.get("welcome.namePrompt"));
            withWords.setSelected(true);
            withWords.setWrapText(true);
            withWords.setMinHeight(Region.USE_PREF_SIZE);
            show(error, false);
        }

        private Node build() {
            Button start = Ui.primary(texts.get("welcome.start"), Icon.ARROW_RIGHT, () -> submit(this::startOwn));
            VBox own = ownTrack(start);
            show(own, false);
            Button demo = Ui.primary(texts.get("welcome.demo"), Icon.SPARKLE, () -> submit(this::startDemo));
            demo.setMaxWidth(Double.MAX_VALUE);
            demo.setDefaultButton(true);
            Button openOwn = Ui.secondary(texts.get("welcome.own"), Icon.TRANSLATE, () -> {
                show(own, !own.isVisible());
                // Enter presses the button of the form that is open
                demo.setDefaultButton(!own.isVisible());
                start.setDefaultButton(own.isVisible());
            });
            openOwn.setMaxWidth(Double.MAX_VALUE);
            VBox form = Ui.column(14,
                    Ui.paragraph(texts.get("welcome.title"), "title"),
                    Ui.paragraph(texts.get("welcome.text"), "soft"),
                    Ui.field(texts.get("profile.name"), name),
                    error, demo, Ui.paragraph(texts.get("welcome.demoHint"), "soft", "small"), openOwn, own);
            form.setAlignment(Pos.CENTER_LEFT);
            form.setPrefWidth(FORM_WIDTH);
            form.setStyle("-fx-padding: 26px 40px;");
            return form;
        }

        private VBox ownTrack(Button start) {
            return Ui.column(12,
                    PageLayout.pair(Ui.field(texts.get("track.source"), source),
                            Ui.field(texts.get("track.target"), target)),
                    withWords, start);
        }

        private LearningTrack startDemo() {
            return onboarding.startDemo(profile("tr"));
        }

        private LearningTrack startOwn() {
            LanguagePair pair = new LanguagePair(source.getValue(), target.getValue());
            TrackDetails track = new TrackDetails(tracks.suggestName(pair), "", pair, TrackGoals.DEFAULT);
            return onboarding.start(profile(pair.source()), track,
                    withWords.isSelected() && packs.isAvailableFor(pair));
        }

        private ProfileDetails profile(String nativeLanguage) {
            return new ProfileDetails(name.getText(), nativeLanguage, Theme.LIGHT, InterfaceLanguage.TR);
        }

        private void submit(Supplier<LearningTrack> start) {
            try {
                LearningTrack track = start.get();
                navigator.open(Section.DASHBOARD);
                navigator.notify(texts.get("welcome.ready", texts.trackName(track.details())));
            } catch (BusinessRuleException e) {
                error.setText(texts.of(e));
                show(error, true);
                name.requestFocus();
            }
        }

        private static void show(Node node, boolean visible) {
            node.setVisible(visible);
            node.setManaged(visible);
        }
    }
}
