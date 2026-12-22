package com.lingotrack.ui;

import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.LoadingBar;
import com.lingotrack.ui.component.Motion;
import com.lingotrack.ui.component.PictureDecoder;
import com.lingotrack.ui.component.Ui;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The first screen: it is shown at once, while Spring opens the database in the background. It speaks the language and
 * wears the theme of the last session, tells the stage that is really running and gives a way out of a failed start.
 */
final class SplashScreen extends StackPane {

    private static final Logger log = LoggerFactory.getLogger(SplashScreen.class);
    private static final String SLOGAN = "Learn. Remember. Improve.";
    private static final String PICTURE = "/assets/images/core/hero-learning.webp";
    private static final double PICTURE_WIDTH = 360;
    private static final double PICTURE_HEIGHT = 202;
    private static final double PICTURE_CORNER = 28;
    private static final double LOGO = 64;
    private static final double TEXT_WIDTH = 520;
    /** Where the soft coloured lights stand, as parts of the width and height, their size and their way. */
    private static final double[][] LIGHTS = {{0.16, 0.2, 260, 26, 18, 9}, {0.86, 0.28, 220, -22, 24, 11},
        {0.72, 0.88, 240, 18, -20, 10}};
    private static final String[] LIGHT_COLOURS = {"glow-blue", "glow-violet", "glow-mint"};
    /** Usually the window is ready after 2-5 seconds; after this time the user deserves an explanation. */
    private static final Duration SLOW = Duration.seconds(12);

    private final Texts texts = new Texts();
    private final Pane lights = new Pane();
    private final VBox content = new VBox();
    private final LoadingBar bar = new LoadingBar();
    private final Label status = Ui.label("", "splash-status");
    private final Label slowHint = Ui.paragraph("", "splash-hint", "splash-centered");
    private final PauseTransition slowTimer = new PauseTransition(SLOW);
    private final StackPane picture = pictureFrame();
    private final List<Animation> drifting = new ArrayList<>();
    private StartupStage stage = StartupStage.PREPARING;

    SplashScreen(StartupLook look) {
        texts.switchTo(look.language());
        Motion.reduce(look.reducedMotion());
        getStyleClass().add("splash");
        lights.setMouseTransparent(true);
        for (String colour : LIGHT_COLOURS) {
            lights.getChildren().add(Ui.styled(new Circle(), "glow", colour));
        }
        content.setAlignment(Pos.CENTER);
        content.setMaxWidth(TEXT_WIDTH);
        slowTimer.setOnFinished(event -> noteSlowStart());
        getChildren().setAll(lights, content);
        showLoading();
        loadPicture();
    }

    /** The logo of LingoTrack, also used at the top of the side menu. */
    static StackPane logo(double size) {
        StackPane logo = new StackPane(Icon.TRANSLATE.view(size * 0.6));
        logo.getStyleClass().add("logo");
        logo.setMinSize(size, size);
        logo.setMaxSize(size, size);
        return logo;
    }

    /** Shows what the program does now. A stage that was already passed changes nothing. */
    void show(StartupStage next) {
        if (next.compareTo(stage) <= 0) {
            return;
        }
        stage = next;
        status.setText(texts.get(next.key()));
        Motion.change(status);
    }

    /** Says that the start takes long and why it may be so: the bar alone would look as if the program hung. */
    void noteSlowStart() {
        slowHint.setText(texts.get("startup.slow"));
        slowHint.setVisible(true);
        Motion.appear(slowHint);
    }

    StartupStage stage() {
        return stage;
    }

    /** The database is not touched here: the text tells what to do, the log file tells the details. */
    void fail(Throwable error, Runnable tryAgain, Runnable close) {
        stopMoving();
        TextArea details = Ui.styled(new TextArea(reasonOf(error)), "splash-details");
        details.setEditable(false);
        details.setWrapText(true);
        details.setPrefRowCount(3);
        Node buttons = Ui.row(12,
                Ui.primary(texts.get("startup.retry"), Icon.ARROW_COUNTER_CLOCKWISE, () -> {
                    retry();
                    tryAgain.run();
                }),
                Ui.quiet(texts.get("button.close"), Icon.X, close));
        ((javafx.scene.layout.HBox) buttons).setAlignment(Pos.CENTER);
        List<Node> parts = List.of(Ui.roundIcon(Icon.WARNING_CIRCLE, "color-coral", LOGO),
                Ui.paragraph(texts.get("startup.failed"), "title", "splash-centered"),
                Ui.paragraph(texts.get("startup.failedText"), "soft", "splash-centered"), details, buttons);
        content.setSpacing(16);
        content.getChildren().setAll(parts);
        for (int i = 0; i < parts.size(); i++) {
            Motion.enter(parts.get(i), i);
        }
    }

    /** After a failure: the same screen as at the start, from the first stage. */
    void retry() {
        stage = StartupStage.PREPARING;
        showLoading();
    }

    /** The window behind is ready: the first screen fades away and then {@code afterwards} removes it. */
    void leave(Runnable afterwards) {
        stopMoving();
        Motion.fadeAway(this, afterwards);
    }

    boolean isMoving() {
        return bar.isMoving() || !drifting.isEmpty();
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        for (int i = 0; i < LIGHTS.length; i++) {
            Circle light = (Circle) lights.getChildren().get(i);
            light.setRadius(LIGHTS[i][2]);
            light.setCenterX(getWidth() * LIGHTS[i][0]);
            light.setCenterY(getHeight() * LIGHTS[i][1]);
        }
    }

    private void showLoading() {
        stopMoving();
        status.setText(texts.get(stage.key()));
        Label title = Ui.label("LingoTrack", "splash-title");
        Label slogan = Ui.label(SLOGAN, "splash-slogan");
        slowHint.setVisible(false);
        slowHint.setText("");
        VBox waiting = Ui.column(12, bar, status, slowHint);
        waiting.setAlignment(Pos.CENTER);
        VBox.setMargin(picture, new Insets(0, 0, 18, 0));
        VBox.setMargin(waiting, new Insets(26, 0, 0, 0));
        List<Node> parts = List.of(logo(LOGO), title, slogan, waiting);
        content.setSpacing(10);
        content.getChildren().setAll(picture);
        content.getChildren().addAll(parts);
        for (int i = 0; i < parts.size(); i++) {
            Motion.enter(parts.get(i), i + 1);
        }
        bar.start();
        slowTimer.playFromStart();
        for (int i = 0; i < LIGHTS.length; i++) {
            Optional<Animation> drift = Motion.drift(lights.getChildren().get(i), LIGHTS[i][3], LIGHTS[i][4],
                    Duration.seconds(LIGHTS[i][5]));
            drift.ifPresent(drifting::add);
        }
    }

    private void stopMoving() {
        bar.stop();
        slowTimer.stop();
        drifting.forEach(Animation::stop);
        drifting.clear();
    }

    /** The frame keeps its place from the start, so nothing jumps when the picture arrives. */
    private static StackPane pictureFrame() {
        ImageView view = new ImageView();
        view.setFitWidth(PICTURE_WIDTH);
        view.setFitHeight(PICTURE_HEIGHT);
        view.setPreserveRatio(true);
        StackPane frame = Ui.styled(new StackPane(view), "splash-picture");
        frame.setMinSize(PICTURE_WIDTH, PICTURE_HEIGHT);
        frame.setMaxSize(PICTURE_WIDTH, PICTURE_HEIGHT);
        Rectangle corners = new Rectangle(PICTURE_WIDTH, PICTURE_HEIGHT);
        corners.setArcWidth(PICTURE_CORNER);
        corners.setArcHeight(PICTURE_CORNER);
        frame.setClip(corners);
        frame.setOpacity(0);
        return frame;
    }

    /** WebP is decoded on its own thread: the window must not wait for a picture. */
    private void loadPicture() {
        Thread loading = new Thread(() -> {
            try (InputStream file = SplashScreen.class.getResourceAsStream(PICTURE)) {
                Image image = PictureDecoder.decode(file.readAllBytes(), (int) PICTURE_WIDTH * 2);
                Platform.runLater(() -> {
                    ((ImageView) picture.getChildren().getFirst()).setImage(image);
                    Motion.enter(picture, 0);
                });
            } catch (IOException | RuntimeException e) {
                log.debug("The picture of the first screen is not shown", e);
            }
        }, "splash-picture");
        loading.setDaemon(true);
        loading.start();
    }

    /** The first cause says more than the long chain of Spring around it. */
    private static String reasonOf(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getClass().getSimpleName() + ": " + cause.getMessage();
    }
}
