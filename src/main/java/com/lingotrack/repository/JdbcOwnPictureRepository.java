package com.lingotrack.repository;

import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.OwnPicture;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcOwnPictureRepository implements OwnPictureRepository {

    private final JdbcClient jdbc;

    JdbcOwnPictureRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<OwnPicture> find(ImageKey key) {
        return jdbc.sql("SELECT width, height, length(content) AS bytes FROM own_pictures WHERE image_key = :key")
                .param("key", key.value())
                .query((row, number) -> new OwnPicture(
                        key, row.getInt("width"), row.getInt("height"), row.getInt("bytes")))
                .optional();
    }

    @Override
    public Optional<byte[]> readContent(ImageKey key) {
        return jdbc.sql("SELECT content FROM own_pictures WHERE image_key = :key")
                .param("key", key.value())
                .query((row, number) -> row.getBytes("content"))
                .optional();
    }

    @Override
    public void save(OwnPicture picture, byte[] content, Instant moment) {
        jdbc.sql("""
                INSERT INTO own_pictures (image_key, width, height, content, created_at)
                VALUES (:key, :width, :height, :content, :moment)
                ON CONFLICT (image_key) DO NOTHING
                """)
                .param("key", picture.key().value())
                .param("width", picture.width())
                .param("height", picture.height())
                .param("content", content)
                .param("moment", moment.toString())
                .update();
    }

    @Override
    public void deleteUnused() {
        jdbc.sql("""
                DELETE FROM own_pictures
                WHERE image_key NOT IN (SELECT image_key FROM vocabulary_items WHERE image_key IS NOT NULL)
                """).update();
    }
}
