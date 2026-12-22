package com.lingotrack.ui.component;

import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.service.ImageAsset;
import com.lingotrack.service.ImageCatalog;
import com.lingotrack.service.ScreenIllustration;
import jakarta.annotation.PreDestroy;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiConsumer;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Illustrations as nodes of JavaFX. A missing picture becomes a coloured tile with a letter: the interface never has
 * a hole. Pages with many pictures use the methods "later": the window stays quick while the files are decoded.
 */
@Component
public class Pictures {

    private static final Paint COMES_OUT = new LinearGradient(0, 0, 0.22, 0, true, CycleMethod.NO_CYCLE,
            new Stop(0, Color.TRANSPARENT), new Stop(1, Color.BLACK));
    private static final Logger log = LoggerFactory.getLogger(Pictures.class);
    /** Windows often shows everything enlarged, so a picture keeps twice as many pixels as it needs. */
    private static final int PIXELS_PER_UNIT = 2;
    private static final long MEMORY = 96L * 1024 * 1024;
    private static final int DECODING_THREADS = 3;

    private final ImageCatalog catalog;
    private final PictureCache cache = new PictureCache(MEMORY);
    private final ExecutorService decoding = Executors.newFixedThreadPool(DECODING_THREADS,
            Thread.ofPlatform().daemon().name("pictures-", 1).factory());

    Pictures(ImageCatalog catalog) {
        this.catalog = catalog;
    }

    @PreDestroy
    void stop() {
        decoding.shutdownNow();
    }

    /** Fills the whole frame, what does not fit is cut off. Empty if there is no such picture. */
    public Optional<Node> find(ImageKey key, double width, double height, double corner) {
        return catalog.find(key).map(asset -> frame(asset, width, height, corner, Pos.CENTER, this::showNow));
    }

    public Optional<Node> find(ScreenIllustration place, double width, double height, double corner) {
        return find(place.key(), width, height, corner);
    }

    /** The frame appears at once, the picture a moment later. */
    public Optional<Node> findLater(ImageKey key, double width, double height, double corner) {
        return catalog.find(key).map(asset -> frame(asset, width, height, corner, Pos.CENTER, this::showLater));
    }

    /** For a narrow frame: the main objects of a wide illustration stand on its right side. */
    public Optional<Node> rightPart(ScreenIllustration place, double width, double height, double corner) {
        return catalog.find(place)
                .map(asset -> frame(asset, width, height, corner, Pos.CENTER_RIGHT, this::showNow));
    }

    /** Own picture of the word or a tile with its first letter in the colour of its category. */
    public Node ofWord(VocabularyEntry entry, double width, double height, double corner) {
        return ofWord(entry, width, height, corner, this::showNow);
    }

    /** The same for a page with many words. */
    public Node ofWordLater(VocabularyEntry entry, double width, double height, double corner) {
        return ofWord(entry, width, height, corner, this::showLater);
    }

    /**
     * A picture inside a question. Its own description would tell the answer to a screen reader, so it gets a neutral
     * name. If the file was removed after the question had been asked, a question mark stands in its place.
     */
    public Node inQuestion(ImageKey key, String neutralName, double width, double height, double corner) {
        return catalog.find(key)
                .map(asset -> asset.describedAs(neutralName))
                .map(asset -> frame(asset, width, height, corner, Pos.CENTER, this::showNow))
                .orElseGet(() -> tile("?", CategoryColor.VIOLET, width, height, corner));
    }

    /** A coloured tile with the first letter. */
    public Node tile(String text, CategoryColor color, double width, double height, double corner) {
        String letter = text.substring(0, text.offsetByCodePoints(0, 1));
        StackPane tile = new StackPane(Ui.label(letter, "tile-letter"));
        tile.getStyleClass().addAll("tile", "color-" + color.name().toLowerCase(Locale.ROOT));
        fix(tile, width, height);
        tile.setClip(rounded(width, height, corner));
        return tile;
    }

    private Node ofWord(VocabularyEntry entry, double width, double height, double corner,
                        BiConsumer<ImageView, PictureCache.Size> show) {
        CategoryColor color = entry.category() == null ? CategoryColor.BLUE : entry.category().details().color();
        return catalog.findFor(entry)
                .map(asset -> frame(asset, width, height, corner, Pos.CENTER, show))
                .orElseGet(() -> tile(entry.item().details().term(), color, width, height, corner));
    }

    private Node frame(ImageAsset asset, double width, double height, double corner, Pos visiblePart,
                       BiConsumer<ImageView, PictureCache.Size> show) {
        double scale = Math.max(width / asset.width(), height / asset.height());
        int pixels = Math.min(asset.width(), (int) Math.ceil(asset.width() * scale * PIXELS_PER_UNIT));
        ImageView view = new ImageView();
        view.setFitWidth(asset.width() * scale);
        view.setFitHeight(asset.height() * scale);
        view.setSmooth(true);
        view.setAccessibleText(asset.description());
        show.accept(view, new PictureCache.Size(asset.key(), pixels));
        StackPane frame = new StackPane(view);
        frame.getStyleClass().add("picture-frame");
        frame.setAlignment(visiblePart);
        fix(frame, width, height);
        frame.setClip(rounded(width, height, corner));
        return frame;
    }

    private void showNow(ImageView view, PictureCache.Size picture) {
        view.setImage(cache.find(picture).orElseGet(() -> load(picture)));
    }

    private void showLater(ImageView view, PictureCache.Size picture) {
        Optional<Image> ready = cache.find(picture);
        if (ready.isPresent()) {
            view.setImage(ready.get());
            return;
        }
        CompletableFuture.supplyAsync(() -> cache.find(picture).orElseGet(() -> load(picture)), decoding)
                .whenComplete((image, error) -> {
                    if (error != null) {
                        log.warn("Illustration {} cannot be shown", picture.key().value(), error);
                    } else {
                        Platform.runLater(() -> {
                            view.setImage(image);
                            Motion.reveal(view);
                        });
                    }
                });
    }

    private Image load(PictureCache.Size picture) {
        Image image = PictureDecoder.decode(catalog.read(picture.key()), picture.width());
        cache.put(picture, image);
        return image;
    }

    /**
     * A picture that is one part of a card: on the {@code side} where the card goes on its corners are not rounded.
     * On the left, where the text stands, it also comes softly out of the card.
     */
    public static Node joined(Node picture, Side side) {
        Region shape = (Region) picture.getClip();
        double corner = shape.getBackground().getFills().getFirst().getRadii().getTopLeftHorizontalRadius();
        double top = side == Side.TOP ? 0 : corner;
        double right = side == Side.RIGHT ? 0 : corner;
        double bottom = side == Side.BOTTOM ? 0 : corner;
        double left = side == Side.LEFT ? 0 : corner;
        CornerRadii corners = new CornerRadii(Math.min(top, left), Math.min(top, right),
                Math.min(bottom, right), Math.min(bottom, left), false);
        shape.setBackground(side == Side.LEFT ? filled(COMES_OUT, corners) : filled(Color.BLACK, corners));
        return picture;
    }

    private static void fix(StackPane pane, double width, double height) {
        pane.setMinSize(width, height);
        pane.setPrefSize(width, height);
        pane.setMaxSize(width, height);
    }

    /** Cuts the picture: only what lies under this shape is seen. */
    private static Region rounded(double width, double height, double corner) {
        Region shape = new Region();
        shape.resize(width, height);
        shape.setBackground(filled(Color.BLACK, new CornerRadii(corner)));
        return shape;
    }

    private static Background filled(Paint paint, CornerRadii corners) {
        return new Background(new BackgroundFill(paint, corners, Insets.EMPTY));
    }
}
