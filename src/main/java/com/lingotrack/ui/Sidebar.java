package com.lingotrack.ui;

import com.lingotrack.domain.LearningTrack;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Ui;
import java.util.Arrays;
import java.util.List;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import org.springframework.stereotype.Component;

/** The menu on the left: sections and the track that is studied now. */
@Component
class Sidebar {

    private static final double WIDTH = 256;
    private static final double LOGO = 40;
    private static final double MENU_ICON = 20;

    private final LearningTrackService tracks;
    private final Texts texts;

    Sidebar(LearningTrackService tracks, Texts texts) {
        this.tracks = tracks;
        this.texts = texts;
    }

    Node build(Section current, Navigator navigator) {
        HBox header = Ui.row(12, SplashScreen.logo(LOGO), Ui.label("LingoTrack", "logo-text"));
        header.setStyle("-fx-padding: 0 0 20px 6px;");
        VBox sidebar = Ui.column(4, header);
        Arrays.stream(Section.values())
                .map(section -> menuButton(section, section == current, navigator))
                .forEach(sidebar.getChildren()::add);
        sidebar.getChildren().add(Ui.spacer());
        tracks.findActive().map(track -> trackSwitch(track, navigator)).ifPresent(sidebar.getChildren()::add);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setMinWidth(WIDTH);
        sidebar.setPrefWidth(WIDTH);
        return sidebar;
    }

    private Button menuButton(Section section, boolean current, Navigator navigator) {
        Button button = new Button(texts.get(section.titleKey()), section.icon().view(MENU_ICON));
        button.getStyleClass().add("menu-button");
        if (current) {
            button.getStyleClass().add("current");
        }
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> navigator.open(section));
        return button;
    }

    /** Shows the active track. A press opens the list of the others. */
    private Button trackSwitch(LearningTrack active, Navigator navigator) {
        VBox names = Ui.column(2,
                Ui.label(texts.get("sidebar.activeTrack"), "soft", "small"),
                // "Турецкий → Английский" does not fit into one line of the menu
                Ui.paragraph(texts.trackName(active.details()), "strong"));
        Button button = new Button();
        button.setGraphic(Ui.row(8, Ui.grow(names), Icon.SWAP.view(18)));
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setAccessibleText(texts.get("sidebar.activeTrack") + ": " + texts.trackName(active.details()));
        button.getStyleClass().add("track-switch");
        button.setMaxWidth(Double.MAX_VALUE);
        ((HBox) button.getGraphic()).setPrefWidth(WIDTH - 64);
        button.setOnAction(event -> trackMenu(navigator).show(button, Side.TOP, 0, -8));
        return button;
    }

    private ContextMenu trackMenu(Navigator navigator) {
        List<MenuItem> items = tracks.findAll().stream()
                .filter(track -> !track.isArchived() && !track.active())
                .map(track -> menuItem(track, navigator))
                .toList();
        ContextMenu menu = new ContextMenu();
        menu.getItems().addAll(items);
        MenuItem manage = new MenuItem(texts.get("sidebar.manageTracks"), Icon.PLUS.view(16));
        manage.setOnAction(event -> navigator.open(Section.TRACKS));
        menu.getItems().add(manage);
        return menu;
    }

    private MenuItem menuItem(LearningTrack track, Navigator navigator) {
        MenuItem item = new MenuItem(texts.trackName(track.details()), Icon.TRANSLATE.view(16));
        item.setOnAction(event -> {
            tracks.activate(track.id());
            navigator.refresh();
            navigator.notify(texts.get("track.activated", texts.trackName(track.details())));
        });
        return item;
    }
}
