package com.lingotrack.ui;

import java.io.File;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;
import javafx.scene.Node;
import javafx.stage.FileChooser;
import javafx.stage.FileChooser.ExtensionFilter;
import org.springframework.stereotype.Component;

/** The file windows of the operating system. Empty results mean that the user changed their mind. */
@Component
public class FileDialogs {

    /**
     * @param near       any part of the window that asks
     * @param extension  such as "csv"
     */
    public Optional<Path> chooseExisting(Node near, String title, String extension) {
        return toPath(createChooser(title, extension).showOpenDialog(near.getScene().getWindow()));
    }

    public Optional<Path> choosePicture(Node near, String title) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().setAll(
                new ExtensionFilter("PNG, JPG, WebP", "*.png", "*.jpg", "*.jpeg", "*.webp"));
        return toPath(chooser.showOpenDialog(near.getScene().getWindow()));
    }

    public Optional<Path> chooseNew(Node near, String title, String name, String extension) {
        FileChooser chooser = createChooser(title, extension);
        chooser.setInitialFileName(name);
        return toPath(chooser.showSaveDialog(near.getScene().getWindow()));
    }

    private static FileChooser createChooser(String title, String extension) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        chooser.getExtensionFilters().setAll(new ExtensionFilter(extension.toUpperCase(Locale.ROOT),
                "*." + extension));
        return chooser;
    }

    private static Optional<Path> toPath(File file) {
        return Optional.ofNullable(file).map(File::toPath);
    }
}
