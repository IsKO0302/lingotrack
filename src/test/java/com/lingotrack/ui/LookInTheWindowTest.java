package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.learning.WordSource;
import com.lingotrack.service.OnboardingService;
import com.lingotrack.service.ProfileService;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.PixelReader;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;

/** What makes the pages look like one product: the same sizes of texts, nothing that jumps, calm changes. */
class LookInTheWindowTest extends WindowTest {

    private static final double SMALLEST_TEXT = 13;
    private static final Offset<Double> ONE_PIXEL = Offset.offset(1.0);

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private ProfileService profiles;

    @Autowired
    private MainWindow window;

    @Autowired
    private Texts texts;

    @BeforeEach
    void startDemo() {
        onboarding.startDemo(new ProfileDetails("Deniz", "tr", Theme.LIGHT, InterfaceLanguage.TR));
        open(Section.DASHBOARD);
    }

    @AfterEach
    void allowMotionAgain() {
        profiles.update(profile().withReducedMotion(false));
        open(Section.DASHBOARD);
    }

    @ParameterizedTest
    @EnumSource(Section.class)
    void noTextIsTooSmall(Section section) {
        open(section);

        assertThat(onScreen(() -> all(Label.class).stream()
                .filter(label -> !label.getText().isBlank() && label.getFont().getSize() < SMALLEST_TEXT)
                .map(Label::getText).toList())).isEmpty();
    }

    /** A card that can be pressed is a button, and buttons are bold. Its explanation must not be. */
    @ParameterizedTest
    @EnumSource(value = Section.class, names = {"PRACTICE", "DICTIONARY", "DASHBOARD"})
    void explanationsInsideCardsAreNotBold(Section section) {
        open(section);

        List<String> fonts = onScreen(() -> all(Label.class).stream()
                .filter(label -> label.getStyleClass().contains("soft") && !label.getStyleClass().contains("strong"))
                .map(label -> label.getFont().getStyle()).distinct().toList());
        assertThat(fonts).isNotEmpty().noneMatch(style -> style.contains("Bold"));
    }

    /**
     * A gaussian shadow is computed again in every frame in which its node moves. On a scrolling page that made every
     * frame slow, so each surface with a shadow keeps a ready picture of itself, and scrolling only moves the picture.
     */
    @ParameterizedTest
    @EnumSource(Section.class)
    void shadowsOnScrollingPagesAreDrawnOnce(Section section) {
        open(section);

        List<String> drawnInEveryFrame = onScreen(() -> all(Node.class).stream()
                .filter(node -> node.getEffect() != null && insideScrollingArea(node) && !keptAsPicture(node))
                .map(node -> String.join(".", node.getStyleClass())).toList());
        assertThat(drawnInEveryFrame).isEmpty();
    }

    /** Inside what a scroll pane moves, not the scroll bars of the pane itself. */
    private static boolean insideScrollingArea(Node node) {
        for (Node step = node; step.getParent() != null; step = step.getParent()) {
            if (step.getParent().getStyleClass().contains("viewport")) {
                return true;
            }
        }
        return false;
    }

    /**
     * The node or a part of the page around it keeps a picture. The viewport of the scroll pane does not count: it
     * keeps a picture of everything it shows, but has to draw it again whenever the page moves.
     */
    private static boolean keptAsPicture(Node node) {
        for (Node step = node; step != null && !step.getStyleClass().contains("viewport"); step = step.getParent()) {
            if (step.isCache()) {
                return true;
            }
        }
        return false;
    }

    @Test
    void lowerHalfOfTheOverviewFitsToo() {
        onScreen(() -> {
            ((ScrollPane) lookup(".page-scroll")).setVvalue(1);
            return null;
        });
        waitForPictures();
        photograph("dashboard-lower");

        assertThat(textsOutsideTheWindow()).isEmpty();
    }

    @Test
    void shortAndLongPagesStandAtTheSamePlace() {
        Set<Long> widths = new HashSet<>();
        for (Section section : Section.values()) {
            open(section);
            widths.add(Math.round(place(".page").getWidth()));
        }

        assertThat(widths).hasSize(1);
    }

    /** A button measures a text of several lines as if it had no width, and the tile becomes a tower. */
    @Test
    void tilesOfTheOverviewAreNotTallerThanWide() {
        Bounds tile = place(".action-card");

        assertThat(tile.getHeight()).isBetween(90.0, 140.0);
        assertThat(tile.getWidth()).isGreaterThan(tile.getHeight());
    }

    @Test
    void questionStaysWhereItIsWhenTheAnswerIsExplained() {
        start(PracticeMode.CHOOSE_TRANSLATION);
        Bounds before = place(".option");

        pressKey(KeyCode.DIGIT1);

        assertThat(shownTexts()).contains(texts.get("answer.next"));
        assertThat(place(".option").getMinY()).isCloseTo(before.getMinY(), ONE_PIXEL);
    }

    @Test
    void newThemeKeepsWhatWasTyped() {
        open(Section.SETTINGS);
        onScreen(() -> {
            all(TextField.class).getFirst().setText("Ayşe");
            return null;
        });

        press(texts.of(Theme.DARK));

        assertThat(brightnessOfTheBackground()).isLessThan(0.25);
        assertThat(onScreen(() -> all(TextField.class).getFirst().getText())).isEqualTo("Ayşe");
        press(texts.get("button.save"));
        assertThat(profile()).isEqualTo(
                new ProfileDetails("Ayşe", "tr", Theme.DARK, InterfaceLanguage.TR, false));
    }

    /** At the first moment the window looks as before: the old page is still seen, at the same place. */
    @Test
    void pageChangesWithoutAFlash() {
        open(Section.TRACKS);

        double difference = onScreen(() -> {
            Scene scene = all(Node.class).getFirst().getScene();
            Bounds page = place(".page");
            WritableImage before = scene.snapshot(null);
            window.open(Section.PRACTICE);
            return differentPixels(before, scene.snapshot(null), page);
        });

        assertThat(difference).isLessThan(0.01);
    }

    @Test
    void reducedMotionIsSavedAndWorksAtOnce() {
        open(Section.SETTINGS);
        onScreen(() -> {
            all(CheckBox.class).getFirst().fire();
            return null;
        });
        settle();
        assertThat(profile().reducedMotion()).isTrue();

        assertThat(onScreen(() -> {
            window.open(Section.PRACTICE);
            return lookup(".page-scroll").getOpacity();
        })).isEqualTo(1);
    }

    private static double differentPixels(WritableImage one, WritableImage other, Bounds place) {
        PixelReader first = one.getPixelReader();
        PixelReader second = other.getPixelReader();
        int all = 0;
        int different = 0;
        for (int x = (int) place.getMinX() + 1; x < one.getWidth() - 1; x += 3) {
            for (int y = 1; y < one.getHeight() - 1; y += 3) {
                all++;
                if (Math.abs(first.getColor(x, y).getBrightness() - second.getColor(x, y).getBrightness()) > 0.08) {
                    different++;
                }
            }
        }
        return (double) different / all;
    }

    private ProfileDetails profile() {
        return profiles.find().orElseThrow().details();
    }

    private Node lookup(String style) {
        return all(Node.class).getFirst().getScene().lookup(style);
    }

    private Bounds place(String style) {
        return onScreen(() -> {
            Node node = lookup(style);
            return node.localToScene(node.getLayoutBounds());
        });
    }

    private void start(PracticeMode mode) {
        onScreen(() -> {
            window.startSession(mode, WordSelection.of(WordSource.ALL, 3));
            return null;
        });
        settle();
    }

    private void open(Section section) {
        onScreen(() -> {
            window.open(section);
            return null;
        });
        settle();
    }
}
