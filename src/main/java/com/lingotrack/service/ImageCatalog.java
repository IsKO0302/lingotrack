package com.lingotrack.service;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.OwnPicture;
import com.lingotrack.domain.VocabularyEntry;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.repository.OwnPictureRepository;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Finds every picture by its key. Illustrations shipped with the application are listed in the manifest, and every
 * file is checked at start: a missing or damaged one is left out, so a screen shows a plain tile instead of a broken
 * picture. Pictures added by the user lie in the database.
 */
@Service
public class ImageCatalog {

    static final String FOLDER = "/assets/images/";
    static final String MANIFEST = FOLDER + "manifest.tsv";

    private static final Logger log = LoggerFactory.getLogger(ImageCatalog.class);
    private static final String EXTENSION = ".webp";
    private static final int SIGNATURE_LENGTH = 12;

    private final Map<ImageKey, ImageAsset> images;
    private final OwnPictureRepository ownPictures;

    @Autowired
    ImageCatalog(OwnPictureRepository ownPictures) {
        this(TsvFile.read(MANIFEST), ownPictures);
    }

    ImageCatalog(List<Map<String, String>> manifest, OwnPictureRepository ownPictures) {
        this.ownPictures = ownPictures;
        Map<ImageKey, ImageAsset> found = new LinkedHashMap<>();
        for (Map<String, String> row : manifest) {
            ImageAsset image = toAsset(row);
            if (isIntact(image)) {
                found.put(image.key(), image);
            } else {
                log.warn("Illustration {} is missing or damaged and will not be shown", image.key().value());
            }
        }
        this.images = Collections.unmodifiableMap(found);
    }

    /** Every usable illustration of the library in the order of the manifest. */
    public List<ImageAsset> all() {
        return List.copyOf(images.values());
    }

    /** Pictures that stand directly in this folder: "vocabulary" does not include "vocabulary/tr". */
    public List<ImageAsset> findIn(String folder) {
        return images.values().stream().filter(image -> image.key().folder().equals(folder)).toList();
    }

    public Optional<ImageAsset> find(ImageKey key) {
        return key.isOwn() ? ownPictures.find(key).map(ImageCatalog::toAsset) : Optional.ofNullable(images.get(key));
    }

    public Optional<ImageAsset> find(ScreenIllustration place) {
        return find(place.key());
    }

    /** Only the word's own picture: the one of its category would teach a wrong meaning. */
    public Optional<ImageAsset> findFor(VocabularyEntry entry) {
        ItemDetails word = entry.item().details();
        return Optional.ofNullable(word.image()).flatMap(this::find)
                .map(image -> image.description().isEmpty() ? image.describedAs(word.term()) : image);
    }

    /** Content of the file. */
    public byte[] read(ImageKey key) {
        requireKnown(key);
        return (key.isOwn() ? ownPictures.readContent(key) : load(key))
                .orElseThrow(() -> new IllegalStateException("The picture disappeared: " + key.value()));
    }

    /** Nothing to check when no illustration is chosen. */
    void requireKnown(ImageKey keyOrNull) {
        if (keyOrNull != null && find(keyOrNull).isEmpty()) {
            throw new BusinessRuleException(BusinessError.IMAGE_UNKNOWN);
        }
    }

    private static ImageAsset toAsset(OwnPicture picture) {
        return new ImageAsset(picture.key(), "", picture.width(), picture.height(), picture.bytes());
    }

    private static ImageAsset toAsset(Map<String, String> row) {
        String[] size = row.get("dimensions").split("x");
        return new ImageAsset(new ImageKey(row.get("relative_key")), row.get("description"),
                Integer.parseInt(size[0]), Integer.parseInt(size[1]), Integer.parseInt(row.get("file_size")));
    }

    private static boolean isIntact(ImageAsset image) {
        return load(image.key())
                .filter(content -> content.length == image.bytes() && isWebp(content))
                .isPresent();
    }

    /** Every WebP file begins with "RIFF", four bytes of length and "WEBP". */
    private static boolean isWebp(byte[] content) {
        if (content.length < SIGNATURE_LENGTH) {
            return false;
        }
        String start = new String(content, 0, SIGNATURE_LENGTH, StandardCharsets.ISO_8859_1);
        return start.startsWith("RIFF") && start.endsWith("WEBP");
    }

    private static Optional<byte[]> load(ImageKey key) {
        String path = FOLDER + key.value() + EXTENSION;
        try (InputStream file = ImageCatalog.class.getResourceAsStream(path)) {
            return file == null ? Optional.empty() : Optional.of(file.readAllBytes());
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + path, e);
        }
    }
}
