package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.Theme;
import com.lingotrack.ui.component.Motion;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Labeled;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.TextInputControl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The first thing anybody sees of LingoTrack: no spinning circle, true stages, a way out of a failed start. */
class SplashScreenTest {

    private static final StartupLook LIGHT = new StartupLook(Theme.LIGHT, InterfaceLanguage.TR, false);
    private static final long LEAVING = 600;

    @BeforeAll
    static void startJavaFx() throws Exception {
        CompletableFuture<Void> started = new CompletableFuture<>();
        try {
            Platform.startup(() -> started.complete(null));
        } catch (IllegalStateException alreadyStarted) {
            started.complete(null);
        }
        Platform.setImplicitExit(false);
        started.get(20, TimeUnit.SECONDS);
    }

    @AfterEach
    void allowMotionAgain() throws Exception {
        onScreen(() -> Motion.reduce(false));
    }

    @Test
    void thinBarTakesThePlaceOfTheSpinningCircle() throws Exception {
        SplashScreen splash = onScreen(() -> shown(new SplashScreen(LIGHT)));

        assertThat(onScreen(() -> all(splash, ProgressIndicator.class))).isEmpty();
        assertThat(onScreen(() -> splash.lookup(".loading-bar"))).isNotNull();
        assertThat(texts(splash)).contains("LingoTrack", "Learn. Remember. Improve.");
        assertThat(onScreen(() -> splash.lookup(".splash-picture"))).isNotNull();
    }

    @ParameterizedTest
    @CsvSource({
        "TR, Öğrenme alanın hazırlanıyor, Yerel veritabanı kontrol ediliyor",
        "RU, Готовим место для учёбы, Проверяем локальную базу данных",
        "EN, Preparing your learning space, Checking the local database"})
    void stageSpeaksTheLanguageOfTheLastSession(InterfaceLanguage language, String first, String database)
            throws Exception {
        SplashScreen splash = onScreen(() -> shown(new SplashScreen(new StartupLook(Theme.LIGHT, language, false))));
        assertThat(texts(splash)).anyMatch(text -> text.startsWith(first));

        onScreen(() -> splash.show(StartupStage.DATABASE));

        assertThat(texts(splash)).anyMatch(text -> text.startsWith(database))
                .noneMatch(text -> text.startsWith(first));
    }

    @Test
    void stagesOnlyGoForward() throws Exception {
        SplashScreen splash = onScreen(() -> shown(new SplashScreen(LIGHT)));

        onScreen(() -> splash.show(StartupStage.RESOURCES));
        onScreen(() -> splash.show(StartupStage.DATABASE));

        assertThat(onScreen(splash::stage)).isEqualTo(StartupStage.RESOURCES);
        assertThat(texts(splash)).contains("Dil kaynakları yükleniyor…");
    }

    @Test
    void barMovesWhileWaitingAndEverythingStopsWhenTheWindowIsReady() throws Exception {
        SplashScreen splash = onScreen(() -> shown(new SplashScreen(LIGHT)));
        AtomicInteger gone = new AtomicInteger();
        assertThat(onScreen(splash::isMoving)).isTrue();

        onScreen(() -> splash.leave(gone::incrementAndGet));
        Thread.sleep(LEAVING);

        assertThat(gone).hasValue(1);
        assertThat(onScreen(splash::isMoving)).isFalse();
        assertThat(onScreen(splash::getOpacity)).isZero();
    }

    @Test
    void reducedMotionKeepsEverythingStill() throws Exception {
        SplashScreen splash = onScreen(() -> shown(new SplashScreen(new StartupLook(Theme.DARK, InterfaceLanguage.EN,
                true))));
        AtomicInteger gone = new AtomicInteger();

        assertThat(onScreen(splash::isMoving)).isFalse();
        onScreen(() -> splash.leave(gone::incrementAndGet));

        assertThat(gone).as("leaves at once").hasValue(1);
    }

    @Test
    void slowStartIsExplainedInsteadOfLookingHung() throws Exception {
        SplashScreen splash = onScreen(() -> shown(new SplashScreen(LIGHT)));
        assertThat(texts(splash)).noneMatch(text -> text.startsWith("Bu sefer"));

        onScreen(splash::noteSlowStart);

        assertThat(texts(splash)).anyMatch(text -> text.startsWith("Bu sefer biraz uzun sürüyor"));
        assertThat(onScreen(splash::isMoving)).as("the bar keeps going").isTrue();
    }

    @Test
    void failedStartOffersToTryAgainOrToClose() throws Exception {
        SplashScreen splash = onScreen(() -> shown(new SplashScreen(LIGHT)));
        AtomicInteger again = new AtomicInteger();
        AtomicInteger closed = new AtomicInteger();

        onScreen(() -> splash.fail(new IllegalStateException("outer", new IllegalStateException("database is locked")),
                again::incrementAndGet, closed::incrementAndGet));

        assertThat(texts(splash)).contains("LingoTrack açılamadı", "Yeniden dene", "Kapat");
        assertThat(onScreen(() -> all(splash, TextInputControl.class).getFirst().getText()))
                .contains("database is locked");
        assertThat(onScreen(splash::isMoving)).isFalse();
        Button tryAgain = onScreen(() -> button(splash, "Yeniden dene"));
        Button close = onScreen(() -> button(splash, "Kapat"));
        onScreen(close::fire);
        onScreen(tryAgain::fire);
        assertThat(again).hasValue(1);
        assertThat(closed).hasValue(1);
    }

    @Test
    void secondAttemptStartsWithTheFirstStageAgain() throws Exception {
        SplashScreen splash = onScreen(() -> shown(new SplashScreen(LIGHT)));
        onScreen(() -> splash.fail(new IllegalStateException("x"), () -> { }, () -> { }));

        onScreen(splash::retry);

        assertThat(onScreen(splash::stage)).isEqualTo(StartupStage.PREPARING);
        assertThat(texts(splash)).contains("Öğrenme alanın hazırlanıyor…").doesNotContain("Yeniden dene");
        assertThat(onScreen(splash::isMoving)).isTrue();
    }

    private static SplashScreen shown(SplashScreen splash) {
        new Scene(splash, 1280, 820);
        splash.applyCss();
        splash.layout();
        return splash;
    }

    private static List<String> texts(Parent root) throws Exception {
        return onScreen(() -> all(root, Labeled.class).stream().map(Labeled::getText).toList());
    }

    private static Button button(Parent root, String text) {
        return all(root, Button.class).stream().filter(button -> text.equals(button.getText())).findFirst()
                .orElseThrow();
    }

    private static <T> List<T> all(Parent root, Class<T> type) {
        List<T> found = new ArrayList<>();
        collect(root, type, found);
        return found;
    }

    private static <T> void collect(Node node, Class<T> type, List<T> found) {
        if (type.isInstance(node)) {
            found.add(type.cast(node));
        }
        if (node instanceof Parent parent) {
            parent.getChildrenUnmodifiable().forEach(child -> collect(child, type, found));
        }
    }

    private static void onScreen(Runnable action) throws Exception {
        onScreen(() -> {
            action.run();
            return null;
        });
    }

    private static <T> T onScreen(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(20, TimeUnit.SECONDS);
    }
}
