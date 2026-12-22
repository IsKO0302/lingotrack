package com.lingotrack.ui.page;

import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.domain.TrackGoals;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.ProfileService;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.SectionPage;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** The profile, the look of the application and the goals of the active track. */
@Component
class SettingsPage implements SectionPage {

    private final ProfileService profiles;
    private final LearningTrackService tracks;
    private final Choices choices;
    private final DataCards data;
    private final Texts texts;

    SettingsPage(ProfileService profiles, LearningTrackService tracks, Choices choices, DataCards data,
                 Texts texts) {
        this.profiles = profiles;
        this.tracks = tracks;
        this.choices = choices;
        this.data = data;
        this.texts = texts;
    }

    @Override
    public Section section() {
        return Section.SETTINGS;
    }

    @Override
    public Node build(Navigator navigator) {
        ProfileDetails profile = profile();
        LearningTrack track = tracks.findActive().orElseThrow();
        return PageLayout.page(
                PageLayout.header(texts.get("section.SETTINGS"), texts.get("settings.intro")),
                PageLayout.equal(person(profile, navigator), look(profile, navigator)),
                PageLayout.equal(study(track, navigator), data.backup(navigator)),
                PageLayout.equal(data.table(track, navigator), about()));
    }

    /** Read again before each change: the theme may have been changed while the page was open. */
    private ProfileDetails profile() {
        return profiles.find().orElseThrow().details();
    }

    private VBox person(ProfileDetails profile, Navigator navigator) {
        TextField name = new TextField(profile.displayName());
        ComboBox<String> nativeLanguage = choices.language(profile.nativeLanguage());
        return PageLayout.section(texts.get("settings.profile"),
                Ui.field(texts.get("profile.name"), name),
                Ui.field(texts.get("profile.nativeLanguage"), nativeLanguage),
                Ui.spacer(),
                Ui.primary(texts.get("button.save"), Icon.FLOPPY_DISK, () -> {
                    profiles.update(profile().withPerson(name.getText(), nativeLanguage.getValue()));
                    navigator.refresh();
                    navigator.notify(texts.get("message.saved"));
                }));
    }

    /** These choices work at once, without a save button. */
    private VBox look(ProfileDetails profile, Navigator navigator) {
        ComboBox<InterfaceLanguage> language = Choices.list(InterfaceLanguage::ownName);
        language.getItems().setAll(InterfaceLanguage.values());
        language.setValue(profile.interfaceLanguage());
        language.valueProperty().addListener((value, before, now) -> {
            // UI Automation and some screen readers first take the choice away, then make the new one
            if (now == null || now == before) {
                return;
            }
            profiles.update(profile().withInterfaceLanguage(now));
            navigator.refresh();
            navigator.notify(texts.get("message.saved"));
        });
        return PageLayout.section(texts.get("settings.look"),
                Ui.field(texts.get("settings.language"), language),
                Ui.field(texts.get("settings.theme"), themes(profile, navigator)),
                motion(profile, navigator),
                Ui.paragraph(texts.get("settings.lookHint"), "soft", "small"));
    }

    private Node themes(ProfileDetails profile, Navigator navigator) {
        ToggleGroup group = new ToggleGroup();
        ToggleButton light = WordChooser.chip(group, Theme.LIGHT, texts.of(Theme.LIGHT), profile.theme() == Theme.LIGHT);
        ToggleButton dark = WordChooser.chip(group, Theme.DARK, texts.of(Theme.DARK), profile.theme() == Theme.DARK);
        light.setGraphic(Icon.SUN.view(18));
        dark.setGraphic(Icon.MOON.view(18));
        group.selectedToggleProperty().addListener((value, before, now) -> {
            if (now != null) {
                profiles.update(profile().withTheme((Theme) now.getUserData()));
                navigator.applyLook();
            }
        });
        return Ui.row(8, light, dark);
    }

    private Node motion(ProfileDetails profile, Navigator navigator) {
        CheckBox reduced = Ui.styled(new CheckBox(texts.get("settings.reducedMotion")), "switch");
        reduced.setSelected(profile.reducedMotion());
        reduced.selectedProperty().addListener((value, before, now) -> {
            profiles.update(profile().withReducedMotion(now));
            navigator.applyLook();
        });
        return Ui.column(6, reduced, Ui.paragraph(texts.get("settings.reducedMotionHint"), "soft", "small"));
    }

    private VBox study(LearningTrack track, Navigator navigator) {
        TrackDetails details = track.details();
        Spinner<Integer> answers = Choices.number(1, 200, details.goals().dailyAnswers());
        Spinner<Integer> newWords = Choices.number(0, 100, details.goals().dailyNewWords());
        return PageLayout.section(texts.get("settings.study", texts.trackName(details)),
                PageLayout.pair(Ui.field(texts.get("track.dailyAnswers"), answers),
                        Ui.field(texts.get("track.dailyNewWords"), newWords)),
                Ui.paragraph(texts.get("settings.studyHint"), "soft", "small"),
                Ui.spacer(),
                Ui.primary(texts.get("button.save"), Icon.FLOPPY_DISK, () -> {
                    tracks.update(track.id(), new TrackDetails(details.name(), details.description(),
                            details.languages(), new TrackGoals(answers.getValue(), newWords.getValue())));
                    navigator.refresh();
                    navigator.notify(texts.get("message.saved"));
                }));
    }

    private VBox about() {
        return PageLayout.section(texts.get("settings.about"),
                Ui.paragraph(texts.get("settings.private")),
                Ui.paragraph(texts.get("settings.licences"), "soft", "small"));
    }
}
