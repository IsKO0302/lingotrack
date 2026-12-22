package com.lingotrack.ui.component;

import javafx.scene.Parent;
import javafx.scene.layout.Region;
import javafx.scene.transform.Scale;

/**
 * Shows its content smaller when the window has less place than the pages need, for example on a small laptop on
 * which Windows enlarges everything. The pages themselves always get enough place and know nothing about it.
 */
public final class ShrinkToFit extends Region {

    private static final double NEEDED_WIDTH = 1280;
    private static final double NEEDED_HEIGHT = 690;

    private final Parent content;
    private final Scale scale = new Scale(1, 1, 0, 0);

    public ShrinkToFit(Parent content) {
        this.content = content;
        content.getTransforms().add(scale);
        getChildren().add(content);
    }

    @Override
    protected void layoutChildren() {
        double factor = Math.min(1, Math.min(getWidth() / NEEDED_WIDTH, getHeight() / NEEDED_HEIGHT));
        if (factor <= 0) {
            return; // the window has no size yet
        }
        scale.setX(factor);
        scale.setY(factor);
        content.resizeRelocate(0, 0, getWidth() / factor, getHeight() / factor);
    }
}
