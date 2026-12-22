package com.lingotrack.ui.session;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.learning.PracticeMode;
import com.lingotrack.learning.QuestionContent;
import com.lingotrack.learning.QuestionType;
import com.lingotrack.learning.SessionStep;
import com.lingotrack.learning.SessionType;
import com.lingotrack.learning.WordSelection;
import com.lingotrack.service.AnswerResult;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.StartedSession;
import com.lingotrack.service.StudySessionService;
import com.lingotrack.service.VocabularyService;
import com.lingotrack.ui.Navigator;
import com.lingotrack.ui.Section;
import com.lingotrack.ui.Texts;
import com.lingotrack.ui.component.Icon;
import com.lingotrack.ui.component.Motion;
import com.lingotrack.ui.component.Pictures;
import com.lingotrack.ui.component.Ui;
import java.time.Clock;
import java.util.Optional;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import org.springframework.stereotype.Component;

/** A round of questions without the side menu, so that nothing distracts. The answers are checked by the service. */
@Component
public class SessionView {

    private static final double QUESTION_WIDTH = 680;
    /** Three lines of the explanation after an answer. */
    private static final double FEEDBACK_HEIGHT = 98;
    private static final double PROMPT_WIDTH = 320;
    private static final double PROMPT_HEIGHT = 290;
    /** Four pictures stand next to each other. */
    private static final double PICTURES_WIDTH = 920;

    private final StudySessionService sessions;
    private final LearningTrackService tracks;
    private final VocabularyService vocabulary;
    private final SummaryView summary;
    private final Pictures pictures;
    private final Clock clock;
    private final Texts texts;

    SessionView(StudySessionService sessions, LearningTrackService tracks, VocabularyService vocabulary,
                SummaryView summary, Pictures pictures, Clock clock, Texts texts) {
        this.sessions = sessions;
        this.tracks = tracks;
        this.vocabulary = vocabulary;
        this.summary = summary;
        this.pictures = pictures;
        this.clock = clock;
        this.texts = texts;
    }

    public Node start(PracticeMode mode, WordSelection selection, Navigator navigator) {
        long trackId = tracks.findActive().orElseThrow().id();
        return new Round(sessions.start(trackId, mode, selection), mode, navigator).build();
    }

    public Node resume(long sessionId, Navigator navigator) {
        StartedSession started = sessions.get(sessionId);
        return new Round(started, modeLike(started), navigator).build();
    }

    /** The mode itself is not saved, so mistakes are repeated in the one that resembles the interrupted round. */
    private static PracticeMode modeLike(StartedSession started) {
        if (started.session().type() == SessionType.QUIZ) {
            return PracticeMode.MIXED;
        }
        boolean withPictures = started.steps().stream().anyMatch(step -> step.type() == QuestionType.PICTURE_CARD);
        return withPictures ? PracticeMode.VISUAL_REVIEW : PracticeMode.FLASHCARDS;
    }

    /** The state of one round on the screen. The answers themselves are in the database. */
    private final class Round {

        private final long id;
        private final int size;
        private final PracticeMode mode;
        private final Navigator navigator;
        private final BorderPane root = new BorderPane();
        private final StackPane stage = new StackPane();
        private final ProgressBar progress = new ProgressBar();
        private final Label position = Ui.label("", "strong");
        private QuestionCard card;
        /** Keeps the place for the explanation, so the question does not jump when it appears. */
        private final StackPane feedbackPlace = new StackPane();
        private boolean answered;

        private Round(StartedSession started, PracticeMode mode, Navigator navigator) {
            this.id = started.session().id();
            this.size = started.steps().size();
            this.mode = mode;
            this.navigator = navigator;
        }

        private Node build() {
            progress.setMaxWidth(Double.MAX_VALUE);
            HBox top = Ui.row(20,
                    Ui.iconButton(texts.get("session.leave"), Icon.X, () -> navigator.open(Section.DASHBOARD)),
                    Ui.grow(progress), position);
            root.setTop(top);
            root.setCenter(stage);
            root.getStyleClass().add("page");
            root.setFocusTraversable(true);
            root.addEventFilter(KeyEvent.KEY_PRESSED, this::onKey);
            showNext();
            return root;
        }

        private void onKey(KeyEvent event) {
            if (event.getCode() == KeyCode.ESCAPE) {
                navigator.open(Section.DASHBOARD);
                event.consume();
            } else if (card != null && !answered && card.onKey(event.getCode())) {
                event.consume();
            }
        }

        private void showNext() {
            StartedSession started = sessions.get(id);
            Optional<SessionStep> next = started.current();
            if (next.isEmpty()) {
                finish();
                return;
            }
            long done = started.steps().stream().filter(step -> !step.isOpen()).count();
            Motion.moveTo(progress, progress.progressProperty(), (double) done / size);
            position.setText(texts.get("session.position", done + 1, size));
            show(next.get());
        }

        private void show(SessionStep step) {
            answered = false;
            card = createCard(step);
            VBox question = Ui.column(18);
            if (!(card instanceof Flashcard)) {
                question.getChildren().addAll(Ui.label(texts.get("question." + step.type()), "soft", "strong"),
                        prompt(step));
            }
            question.getChildren().add(card.build());
            if (card.needsFeedback()) {
                feedbackPlace.getChildren().clear();
                feedbackPlace.setMinHeight(FEEDBACK_HEIGHT);
                question.getChildren().add(feedbackPlace);
            }
            question.setAlignment(Pos.CENTER);
            question.setMaxWidth(step.type() == QuestionType.WORD_TO_PICTURE ? PICTURES_WIDTH : QUESTION_WIDTH);
            Motion.dissolve(stage, Color.TRANSPARENT, () -> stage.getChildren().setAll(question));
            Motion.appear(question);
            root.requestFocus();
        }

        private QuestionCard createCard(SessionStep step) {
            return switch (step.type()) {
                case FLASHCARD -> new Flashcard(step, this::check, backgroundOf(step), pictures, texts);
                case PICTURE_CARD -> new PictureFlashcard(step, this::check, backgroundOf(step), pictures, texts);
                case MULTIPLE_CHOICE, TRUE_FALSE, PICTURE_TO_WORD -> new ChoiceCard(step, this::check, texts);
                case WORD_TO_PICTURE -> new PictureChoiceCard(step, this::check, pictures, texts);
                case TRANSLATION, FILL_BLANK -> new TypedCard(step, this::check, texts);
            };
        }

        private Flashcard.Background backgroundOf(SessionStep step) {
            return new Flashcard.Background(
                    vocabulary.get(step.itemId()), sessions.previewReviews(step.itemId()), clock.instant());
        }

        private Node prompt(SessionStep step) {
            QuestionContent content = step.content();
            if (step.type().asksWithPicture()) {
                return Ui.row(0, Ui.spacer(), pictures.inQuestion(new ImageKey(content.prompt()),
                        texts.get("question.picture"), PROMPT_WIDTH, PROMPT_HEIGHT, 24), Ui.spacer());
            }
            VBox prompt = Ui.column(10, Ui.paragraph(content.prompt(), "word", "long"));
            if (!content.promptDetail().isEmpty()) {
                prompt.getChildren().add(Ui.paragraph(step.type() == QuestionType.TRUE_FALSE
                        ? "= " + content.promptDetail()
                        : content.promptDetail(), "soft", "heading"));
            }
            prompt.setAlignment(Pos.CENTER);
            prompt.getStyleClass().add("card");
            prompt.setMinHeight(150);
            return prompt;
        }

        private void check(String answer) {
            if (answered || answer.isBlank()) {
                return;
            }
            AnswerResult result = sessions.answer(id, card.step().position(), answer);
            answered = true;
            card.reveal(result);
            if (card.needsFeedback()) {
                Node feedback = feedback(result);
                feedbackPlace.getChildren().setAll(feedback);
                Motion.appear(feedback);
            } else {
                showNext();
            }
        }

        private Node feedback(AnswerResult result) {
            boolean right = result.isCorrect();
            VBox words = Ui.column(3, Ui.label(texts.get(right ? "answer.right" : "answer.wrong"), "subheading"),
                    Ui.paragraph(explanation(result), "small"),
                    Ui.label(movement(result), "soft", "small"));
            Button next = Ui.primary(texts.get("answer.next"), Icon.ARROW_RIGHT, this::showNext);
            next.setDefaultButton(true);
            HBox feedback = Ui.row(16, Ui.styled((right ? Icon.CHECK_CIRCLE_FILL : Icon.X_CIRCLE_FILL).view(34), "mark"),
                    Ui.grow(words), next);
            feedback.getStyleClass().addAll("feedback", right ? "right" : "wrong");
            return feedback;
        }

        private String explanation(AnswerResult result) {
            QuestionContent content = result.step().content();
            String term = result.item().details().term();
            return result.step().type() == QuestionType.FILL_BLANK
                    ? content.expectedAnswer() + " – " + content.promptDetail()
                    : term + " – " + result.item().details().translation();
        }

        private String movement(AnswerResult result) {
            int before = result.step().answer().boxBefore();
            int after = result.step().answer().boxAfter();
            String returns = texts.until(result.item().review().dueAt(), clock.instant());
            return before == after
                    ? texts.get("answer.boxSame", after, returns)
                    : texts.get("answer.boxMoved", before, after, returns);
        }

        private void finish() {
            card = null;
            Node results = summary.build(sessions.finish(id), mode, navigator);
            Motion.dissolve(root, Color.TRANSPARENT, () -> {
                root.setTop(null);
                // The summary scrolls up to the edges of the window and brings its own margins
                root.getStyleClass().remove("page");
                stage.getChildren().setAll(results);
            });
            Motion.appear(results);
        }
    }

    /** Needed by the summary too: a deleted word has no entry any more. */
    static Optional<VocabularyEntry> entryOf(VocabularyService vocabulary, SessionStep step) {
        return Optional.ofNullable(step.itemId()).map(vocabulary::get);
    }
}
