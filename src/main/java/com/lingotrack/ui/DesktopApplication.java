package com.lingotrack.ui;

import com.lingotrack.LingoTrackApplication;
import com.lingotrack.ui.component.Reactions;
import com.lingotrack.ui.component.ShrinkToFit;
import com.lingotrack.ui.component.Styles;
import java.nio.file.Path;
import java.util.List;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.StackPane;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Life cycle of the window. The database and the services start in the background, so the window appears at once
 * with the first screen, which tells what is really happening.
 */
public class DesktopApplication extends Application {

    private static final Logger log = LoggerFactory.getLogger(DesktopApplication.class);
    private static final double WIDTH = 1280;
    private static final double HEIGHT = 820;
    private static final double MIN_WIDTH = 900;
    private static final double MIN_HEIGHT = 560;
    /** The title bar and the borders that Windows draws around the content. */
    private static final double FRAME = 40;

    private ConfigurableApplicationContext context;

    @Override
    public void start(Stage stage) {
        List<String> arguments = getParameters().getRaw();
        Path database = StartupLook.databaseBeforeStart(System.getProperty("lingotrack.home", "."), arguments);
        StartupLook look = StartupLook.read(StartupLook.fileOf(database));
        SplashScreen splash = new SplashScreen(look);
        StackPane root = new StackPane(splash);
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        boolean fits = fitsInto(screen);
        Scene scene = createScene(root, fits ? WIDTH : screen.getWidth() - 2 * FRAME,
                fits ? HEIGHT : screen.getHeight() - 2 * FRAME);
        stage.setTitle("LingoTrack");
        stage.getIcons().add(new Image(DesktopApplication.class.getResourceAsStream("/ui/icon.png")));
        stage.setMinWidth(MIN_WIDTH);
        stage.setMinHeight(MIN_HEIGHT);
        stage.setScene(scene);
        stage.setMaximized(!fits);
        Styles.switchTo(scene, look.theme());
        stage.show();
        startServices(stage, root, splash);
    }

    @Override
    public void stop() {
        if (context != null) {
            context.close();
        }
    }

    static Scene createScene(StackPane root, double width, double height) {
        Scene scene = new Scene(new ShrinkToFit(root), width, height);
        Styles.applyTo(scene);
        Reactions.installIn(scene);
        return scene;
    }

    /** Windows may enlarge everything, then even a Full HD screen has too little place for the window. */
    static boolean fitsInto(Rectangle2D screen) {
        return WIDTH + FRAME <= screen.getWidth() && HEIGHT + FRAME <= screen.getHeight();
    }

    private void startServices(Stage stage, StackPane root, SplashScreen splash) {
        StartupProgress progress = new StartupProgress(next -> Platform.runLater(() -> splash.show(next)));
        Task<ConfigurableApplicationContext> start = new Task<>() {
            @Override
            protected ConfigurableApplicationContext call() {
                return new SpringApplicationBuilder(LingoTrackApplication.class)
                        .web(WebApplicationType.NONE)
                        .headless(false)
                        .initializers(starting -> starting.getBeanFactory().addBeanPostProcessor(progress))
                        .run(getParameters().getRaw().toArray(String[]::new));
            }
        };
        start.setOnSucceeded(event -> {
            context = start.getValue();
            stage.setTitle(context.getEnvironment().getRequiredProperty("lingotrack.window.title"));
            openWorkspace(root, splash);
        });
        start.setOnFailed(event -> {
            log.error("LingoTrack could not start", start.getException());
            splash.fail(start.getException(), () -> startServices(stage, root, splash), Platform::exit);
        });
        Thread thread = new Thread(start, "startup");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * "Preparing your workspace" is drawn once before the first page is built, then the page is built under the first
     * screen, which fades away over it.
     */
    private void openWorkspace(StackPane root, SplashScreen splash) {
        splash.show(StartupStage.WORKSPACE);
        Scene scene = root.getScene();
        Runnable[] once = new Runnable[1];
        once[0] = () -> {
            scene.removePostLayoutPulseListener(once[0]);
            Platform.runLater(() -> {
                context.getBean(MainWindow.class).showIn(root);
                root.getChildren().add(splash);
                splash.show(StartupStage.READY);
                splash.leave(() -> root.getChildren().remove(splash));
            });
        };
        scene.addPostLayoutPulseListener(once[0]);
        Platform.requestNextPulse();
    }
}
