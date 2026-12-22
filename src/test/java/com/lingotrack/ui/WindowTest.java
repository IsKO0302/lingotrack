package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.DatabaseTest;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Labeled;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.ImageView;
import javafx.scene.image.PixelFormat;
import javafx.scene.image.WritableImage;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Base for tests that open the real window on a throwaway database and use it like a person: press buttons, type
 * texts and read what is shown. The window stands outside the visible part of the screen.
 */
abstract class WindowTest extends DatabaseTest {

    private static final int SECONDS_TO_WAIT = 20;
    private static final double OUTSIDE = -10_000;
    private static final double WIDTH = 1280;
    private static final double HEIGHT = 820;
    private static final long ANIMATIONS = 450;

    @Autowired
    private MainWindow window;

    private Stage stage;

    @BeforeAll
    static void startJavaFx() throws Exception {
        CompletableFuture<Void> started = new CompletableFuture<>();
        try {
            Platform.startup(() -> started.complete(null));
        } catch (IllegalStateException alreadyStarted) {
            started.complete(null);
        }
        Platform.setImplicitExit(false);
        started.get(SECONDS_TO_WAIT, TimeUnit.SECONDS);
    }

    @BeforeEach
    void openWindow() {
        onScreen(() -> {
            StackPane root = new StackPane();
            Scene scene = DesktopApplication.createScene(root, WIDTH, HEIGHT);
            stage = new Stage();
            stage.setX(OUTSIDE);
            stage.setScene(scene);
            stage.show();
            window.showIn(root);
            return null;
        });
        settle();
    }

    @AfterEach
    void closeWindow() {
        onScreen(() -> {
            // the next test uses the same MainWindow, which must not stay locked by a dialog
            window.closeDialog();
            stage.close();
            return null;
        });
    }

    /** Presses the button with this text or name. Fails if it is not there or cannot be pressed. */
    void press(String name) {
        onScreen(() -> {
            // a page under a dialog is disabled, so its buttons do not count
            ButtonBase button = all(ButtonBase.class).stream()
                    .filter(candidate -> name.equals(candidate.getText()) || name.equals(candidate.getAccessibleText()))
                    .filter(candidate -> !candidate.isDisabled())
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("No enabled button “" + name + "” among " + shownTexts()));
            // in its own turn, as a real click: an error then reaches the window and not this test
            Platform.runLater(button::fire);
            return null;
        });
        settle();
    }

    /** Presses a key of the keyboard where the focus is now. */
    void pressKey(KeyCode key) {
        onScreen(() -> {
            Node target = stage.getScene().getFocusOwner() == null
                    ? stage.getScene().getRoot()
                    : stage.getScene().getFocusOwner();
            Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", key, false, false, false, false));
            return null;
        });
        settle();
    }

    /** Types into the field with this name above it. */
    void type(String fieldName, String text) {
        onScreen(() -> {
            field(fieldName, TextInputControl.class).setText(text);
            return null;
        });
    }

    /** Chooses in the list with this name above it. */
    @SuppressWarnings("unchecked")
    <T> void choose(String fieldName, T value) {
        onScreen(() -> {
            ComboBox<T> list = field(fieldName, ComboBox.class);
            assertThat(list.getItems()).contains(value);
            Platform.runLater(() -> list.setValue(value));
            return null;
        });
        settle();
    }

    private <T extends Node> T field(String name, Class<T> type) {
        return all(Label.class).stream()
                .filter(label -> name.equals(label.getText()))
                .map(Label::getLabelFor)
                .filter(type::isInstance)
                .map(type::cast)
                .findFirst()
                .orElseThrow(() -> new AssertionError("No field “" + name + "” among " + shownTexts()));
    }

    /** Every text that is visible now, also on buttons. */
    Set<String> shownTexts() {
        return onScreen(() -> all(Labeled.class).stream()
                .map(Labeled::getText)
                .filter(text -> text != null && !text.isBlank())
                .collect(Collectors.toSet()));
    }

    <T> List<T> all(Class<T> type) {
        List<Node> found = new ArrayList<>();
        collect(stage.getScene().getRoot(), found);
        return found.stream().filter(type::isInstance).map(type::cast).toList();
    }

    private static void collect(Node node, List<Node> found) {
        if (!node.isVisible()) {
            return;
        }
        found.add(node);
        if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> collect(child, found));
        }
    }

    /** Runs on the thread of JavaFX, where the window may be touched, and waits for the result. */
    <T> T onScreen(Callable<T> action) {
        if (Platform.isFxApplicationThread()) {
            return call(action);
        }
        AtomicReference<T> result = new AtomicReference<>();
        CompletableFuture<Void> done = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.set(action.call());
                done.complete(null);
            } catch (Throwable e) {
                done.completeExceptionally(e);
            }
        });
        try {
            done.get(SECONDS_TO_WAIT, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            throw e.getCause() instanceof AssertionError failure ? failure : new AssertionError(e.getCause());
        } catch (Exception e) {
            throw new AssertionError("The window does not answer", e);
        }
        return result.get();
    }

    private static <T> T call(Callable<T> action) {
        try {
            return action.call();
        } catch (Exception e) {
            throw new AssertionError(e);
        }
    }

    /** Waits until short animations are over. */
    void settle() {
        sleep(ANIMATIONS);
        onScreen(() -> null);
    }

    private static void sleep(long milliseconds) {
        try {
            Thread.sleep(milliseconds);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Pages with many pictures decode them in the background. */
    void waitForPictures() {
        for (int i = 0; i < SECONDS_TO_WAIT * 10; i++) {
            if (onScreen(() -> all(ImageView.class).stream().allMatch(view -> view.getImage() != null))) {
                return;
            }
            sleep(100);
        }
        throw new AssertionError("Some pictures were never shown");
    }

    /** Gives the inside of the window this size. */
    void resize(double width, double height) {
        onScreen(() -> {
            stage.setWidth(width + stage.getWidth() - stage.getScene().getWidth());
            stage.setHeight(height + stage.getHeight() - stage.getScene().getHeight());
            return null;
        });
        settle();
    }

    /** Texts that nobody can reach: beyond the side of the window, or beyond its bottom without a scroll bar. */
    List<String> textsOutsideTheWindow() {
        return onScreen(() -> {
            Scene scene = stage.getScene();
            return all(Labeled.class).stream().filter(label -> label.getText() != null && !label.getText().isBlank())
                    .filter(label -> {
                        Bounds place = label.localToScene(label.getLayoutBounds());
                        boolean tooWide = place.getMinX() < -1 || place.getMaxX() > scene.getWidth() + 1;
                        boolean tooHigh = place.getMinY() < -1 || place.getMaxY() > scene.getHeight() + 1;
                        return tooWide || tooHigh && !scrolls(label);
                    })
                    .map(Labeled::getText).toList();
        });
    }

    private static boolean scrolls(Node node) {
        for (Node parent = node.getParent(); parent != null; parent = parent.getParent()) {
            if (parent instanceof ScrollPane) {
                return true;
            }
        }
        return false;
    }

    /** Texts that end with three dots because they had too little place. */
    List<String> cutTexts() {
        return onScreen(() -> all(Labeled.class).stream()
                .filter(label -> label.lookup(".text") instanceof Text drawn && drawn.getText().endsWith("...")
                        && !label.getText().endsWith("..."))
                .map(Labeled::getText).toList());
    }

    /** 0 is black, 1 is white. Measured in the upper right corner, where no page has a card. */
    double brightnessOfTheBackground() {
        return onScreen(() -> {
            WritableImage image = stage.getScene().snapshot(null);
            return image.getPixelReader().getColor((int) WIDTH - 20, 4).getBrightness();
        });
    }

    /** Saves a picture of the window to "target/screenshots", so that a person can look at the pages too. */
    void photograph(String name) {
        WritableImage image = onScreen(() -> stage.getScene().snapshot(null));
        int width = (int) image.getWidth();
        int height = (int) image.getHeight();
        int[] pixels = new int[width * height];
        image.getPixelReader().getPixels(0, 0, width, height, PixelFormat.getIntArgbInstance(), pixels, 0, width);
        BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        picture.setRGB(0, 0, width, height, pixels, 0, width);
        File file = new File("target/screenshots/" + name + ".png");
        assertThat(file.getParentFile().isDirectory() || file.getParentFile().mkdirs()).isTrue();
        try {
            ImageIO.write(picture, "png", file);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
    }
}
