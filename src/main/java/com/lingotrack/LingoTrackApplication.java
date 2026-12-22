package com.lingotrack;

import com.lingotrack.ui.DesktopApplication;
import javafx.application.Application;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Entry point. Spring connects the services, JavaFX shows the window. */
@SpringBootApplication
public class LingoTrackApplication {

    public static void main(String[] args) {
        Application.launch(DesktopApplication.class, args);
    }
}
