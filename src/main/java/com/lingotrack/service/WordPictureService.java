package com.lingotrack.service;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.repository.OwnPictureRepository;
import com.lingotrack.repository.VocabularyRepository;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Where the picture of a word can come from: the library or a file of the user. */
@Service
public class WordPictureService {

    private final ImageCatalog catalog;
    private final OwnPictureRepository ownPictures;
    private final VocabularyRepository vocabulary;
    private final LearningTrackService tracks;
    private final Clock clock;

    WordPictureService(ImageCatalog catalog, OwnPictureRepository ownPictures, VocabularyRepository vocabulary,
                       LearningTrackService tracks, Clock clock) {
        this.catalog = catalog;
        this.ownPictures = ownPictures;
        this.vocabulary = vocabulary;
        this.tracks = tracks;
        this.clock = clock;
    }

    /** Pictures of the library that no word of the track has yet. The ones of its language come first. */
    public List<ImageAsset> findFree(long trackId) {
        String language = tracks.get(trackId).details().languages().target();
        Set<ImageKey> taken = vocabulary.findImages(trackId);
        return Stream.of(ImageKey.VOCABULARY + "/" + language, ImageKey.VOCABULARY)
                .flatMap(folder -> catalog.findIn(folder).stream())
                .filter(image -> !taken.contains(image.key()))
                .toList();
    }

    /** Stores the file. It stays only if a word is saved with it: the next added picture removes unused ones. */
    @Transactional
    public ImageKey add(Path file) {
        PictureFile read = PictureFile.read(file);
        ownPictures.deleteUnused();
        ownPictures.save(read.picture(), read.content(), clock.instant());
        return read.picture().key();
    }
}
