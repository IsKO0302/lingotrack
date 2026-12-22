package com.lingotrack.ui;

import com.lingotrack.domain.VocabularyFilter;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.WordSelection;
import javafx.scene.Node;

/** What a page may ask from the window around it. */
public interface Navigator {

    void open(Section section);

    /** Opens the vocabulary with a filter that is already filled in. */
    void openVocabulary(VocabularyFilter filter);

    void startSession(PracticeMode mode, WordSelection selection);

    /** Opens a grammar lesson of the active track. */
    void openGrammarLesson(String lessonId);

    /** Builds the current page again from the top, as a new page: for the screens inside one menu item. */
    void reopen();

    /** Continues a session that was interrupted. */
    void openSession(long sessionId);

    /** Builds the current page and the side menu again after a change of data. */
    void refresh();

    /** Shows the theme and the kind of motion from the profile. The page stays as it is with everything typed in it. */
    void applyLook();

    void showDialog(Node content);

    void closeDialog();

    /** A short message that disappears by itself. */
    void notify(String text);
}
