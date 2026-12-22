package com.lingotrack.ui;

import java.util.Locale;

/** What the program is really doing while the first screen is shown, in the order it happens. */
public enum StartupStage {
    /** The window is open, Spring starts. */
    PREPARING,
    /** The SQLite file is opened and brought to the newest version. */
    DATABASE,
    /** The services read the language packs, the list of pictures and the texts. */
    RESOURCES,
    /** The first page is built in the window. */
    WORKSPACE,
    /** Everything is there: the first screen goes away. */
    READY;

    String key() {
        return "startup." + name().toLowerCase(Locale.ROOT);
    }
}
