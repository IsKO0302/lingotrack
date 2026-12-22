package com.lingotrack.ui;

import javafx.scene.Node;

/** A page of the side menu. It is built again at every visit, so it always shows the current data. */
public interface SectionPage {

    Section section();

    Node build(Navigator navigator);
}
