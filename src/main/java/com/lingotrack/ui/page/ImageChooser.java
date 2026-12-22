package com.lingotrack.ui.page;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.service.ImageAsset;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.FlowPane;
import org.springframework.stereotype.Component;

/** Small pictures next to each other. One of them or none can be chosen. */
@Component
class ImageChooser {

    private static final double WIDTH = 76;
    private static final double HEIGHT = 58;
    private static final double CORNER = 9;

    /** @param value has the chosen {@link ImageKey} as its user data, null for "no picture" */
    record Choice(Node node, ToggleGroup value) {

        ImageKey read() {
            return value.getSelectedToggle() == null ? null : (ImageKey) value.getSelectedToggle().getUserData();
        }
    }

    private final Pictures pictures;
    private final Texts texts;

    ImageChooser(Pictures pictures, Texts texts) {
        this.pictures = pictures;
        this.texts = texts;
    }

    Choice build(List<ImageAsset> offered, ImageKey selected) {
        ToggleGroup value = new ToggleGroup();
        FlowPane grid = new FlowPane(8, 8);
        grid.getChildren().add(option(value, null, Icon.X.view(22), texts.get("image.none"), selected == null));
        offered.forEach(asset -> pictures.findLater(asset.key(), WIDTH, HEIGHT, CORNER).ifPresent(picture ->
                grid.getChildren().add(option(value, asset.key(), picture, asset.description(),
                        asset.key().equals(selected)))));
        return new Choice(grid, value);
    }

    private static Node option(ToggleGroup group, ImageKey key, Node picture, String description, boolean selected) {
        ToggleButton option = new ToggleButton("", picture);
        option.getStyleClass().add("image-option");
        option.setUserData(key);
        option.setToggleGroup(group);
        option.setSelected(selected);
        option.setMinSize(WIDTH + 10, HEIGHT + 10);
        option.setAccessibleText(description);
        Ui.hint(option, description);
        return option;
    }
}
