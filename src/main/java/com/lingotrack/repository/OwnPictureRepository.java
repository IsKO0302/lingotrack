package com.lingotrack.repository;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.OwnPicture;
import java.time.Instant;
import java.util.Optional;

/** Pictures of words that come from files of the user. */
public interface OwnPictureRepository {

    Optional<OwnPicture> find(ImageKey key);

    Optional<byte[]> readContent(ImageKey key);

    /** The same picture is stored once. */
    void save(OwnPicture picture, byte[] content, Instant moment);

    /** Deletes the pictures that belong to no word of any track. */
    void deleteUnused();
}
