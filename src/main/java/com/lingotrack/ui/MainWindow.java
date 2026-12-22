package com.lingotrack.ui;

import com.lingotrack.domain.AppProfile;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.exception.NotFoundException;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.service.ProfileService;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Motion;
import com.lingotrack.ui.component.Styles;
import com.lingotrack.ui.component.Ui;
import com.lingotrack.ui.page.DictionaryPage;
import com.lingotrack.ui.page.GrammarPage;
import com.lingotrack.ui.page.OnboardingPage;
import com.lingotrack.ui.page.VocabularyPage;
import com.lingotrack.ui.session.SessionView;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** The window around the pages: decides what is shown and catches every error of the interface. */
@Component
public class MainWindow implements Navigator {

    private static final Logger log = LoggerFactory.getLogger(MainWindow.class);
    private static final double DIALOG_WIDTH = 420;

    private final Map<Section, SectionPage> pages;
    private final OnboardingPage onboarding;
    private final VocabularyPage vocabulary;
    private final DictionaryPage dictionary;
    private final GrammarPage grammar;
    private final SessionView sessionView;
    private final Sidebar sidebar;
    private final ProfileService profiles;
    private final Texts texts;
    private final StartupLookFile startupLook;
    private final StackPane screen = new StackPane();
    /** The side menu and the page next to it. */
    private final BorderPane frame = new BorderPane();
    private final StackPane place = new StackPane();
    private Overlay overlay;
    private Section current = Section.DASHBOARD;
    /** The page on the screen. Null if there is none or a new one is being opened. */
    private Node shown;

    MainWindow(List<SectionPage> pages, OnboardingPage onboarding, VocabularyPage vocabulary,
               DictionaryPage dictionary, GrammarPage grammar, SessionView sessionView, Sidebar sidebar,
               ProfileService profiles, Texts texts, StartupLookFile startupLook) {
        this.pages = pages.stream().collect(Collectors.toUnmodifiableMap(SectionPage::section, Function.identity()));
        this.onboarding = onboarding;
        this.vocabulary = vocabulary;
        this.dictionary = dictionary;
        this.grammar = grammar;
        this.sessionView = sessionView;
        this.sidebar = sidebar;
        this.profiles = profiles;
        this.texts = texts;
        this.startupLook = startupLook;
    }

    /** Called once, when the services are ready. */
    public void showIn(StackPane root) {
        Thread.currentThread().setUncaughtExceptionHandler((thread, error) -> report(error));
        screen.getChildren().clear();
        frame.setCenter(place);
        root.getChildren().setAll(screen);
        overlay = new Overlay(root);
        refresh();
    }

    @Override
    public void open(Section section) {
        if (section == Section.VOCABULARY) {
            vocabulary.showEverything();
        } else if (section == Section.DICTIONARY) {
            dictionary.showEverything();
        } else if (section == Section.GRAMMAR) {
            grammar.showHome();
        }
        show(section);
    }

    @Override
    public void openVocabulary(VocabularyFilter filter) {
        vocabulary.showOnly(filter);
        show(Section.VOCABULARY);
    }

    @Override
    public void openGrammarLesson(String lessonId) {
        grammar.showLesson(lessonId);
        show(Section.GRAMMAR);
    }

    @Override
    public void reopen() {
        show(current);
    }

    /** Opened by the user, so it starts at the top. */
    private void show(Section section) {
        current = section;
        shown = null;
        refresh();
    }

    @Override
    public void startSession(PracticeMode mode, WordSelection selection) {
        show(sessionView.start(mode, selection, this));
    }

    @Override
    public void openSession(long sessionId) {
        show(sessionView.resume(sessionId, this));
    }

    @Override
    public void refresh() {
        AppProfile profile = profiles.find().orElse(null);
        if (profile == null) {
            show(onboarding.build(this));
            return;
        }
        startupLook.remember(profile.details());
        texts.switchTo(profile.details().interfaceLanguage());
        Motion.reduce(profile.details().reducedMotion());
        Styles.switchTo(screen.getScene(), profile.details().theme());
        if (shown == null) {
            openPage();
        } else {
            renewPage();
        }
    }

    /** The old page fades away, the new one comes in. The side menu stays if it was there. */
    private void openPage() {
        Node page = pages.get(current).build(this);
        frame.setLeft(sidebar.build(current, this));
        if (screen.getChildren().contains(frame)) {
            Motion.dissolve(place, Color.TRANSPARENT, () -> place.getChildren().setAll(page));
            Motion.appear(page);
        } else {
            place.getChildren().setAll(page);
            show(frame);
        }
        shown = page;
    }

    /** The same page with other data: it stays where it was scrolled and nothing moves. */
    private void renewPage() {
        double top = ScrollPlace.of(shown);
        Node page = Motion.withoutMotion(() -> pages.get(current).build(this));
        frame.setLeft(sidebar.build(current, this));
        place.getChildren().setAll(page);
        ScrollPlace.restore(page, top);
        shown = page;
    }

    @Override
    public void applyLook() {
        ProfileDetails look = profiles.find().orElseThrow().details();
        Motion.reduce(look.reducedMotion());
        Scene scene = screen.getScene();
        Motion.dissolve(screen, Styles.background(scene), () -> Styles.switchTo(scene, look.theme()));
    }

    @Override
    public void showDialog(Node content) {
        overlay.showDialog(content);
    }

    @Override
    public void closeDialog() {
        overlay.closeDialog();
    }

    @Override
    public void notify(String text) {
        overlay.notify(text);
    }

    private void show(Node content) {
        shown = null;
        Motion.dissolve(screen, Color.TRANSPARENT, () -> screen.getChildren().setAll(content));
        Motion.appear(content);
    }

    /** A broken rule is explained in one sentence. Anything else is our mistake and goes to the log. */
    private void report(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null && !(cause instanceof BusinessRuleException)) {
            cause = cause.getCause();
        }
        if (cause instanceof BusinessRuleException broken) {
            showMessage(texts.get("error.title"), texts.of(broken));
            return;
        }
        log.error("Unexpected error in the interface", error);
        showMessage(texts.get("error.unexpectedTitle"), cause instanceof NotFoundException
                ? texts.get("error.notFound")
                : texts.get("error.unexpected"));
    }

    private void showMessage(String title, String text) {
        VBox content = Ui.column(16,
                Icon.WARNING_CIRCLE.view(36),
                Ui.paragraph(title, "heading"),
                Ui.paragraph(text, "soft"),
                Ui.primary(texts.get("button.close"), null, this::closeDialog));
        content.setAlignment(Pos.CENTER_LEFT);
        content.setPrefWidth(DIALOG_WIDTH);
        showDialog(content);
    }
}
