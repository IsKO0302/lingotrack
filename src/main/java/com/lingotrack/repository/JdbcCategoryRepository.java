package com.lingotrack.repository;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.CategoryDetails;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.TextNormalizer;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
class JdbcCategoryRepository implements CategoryRepository {

    /** Category names belong to the Turkish interface, not to the language being learned. */
    private static final Locale INTERFACE_LANGUAGE = Locale.forLanguageTag("tr");

    private static final String SELECT = "SELECT id, track_id, name, color, image_key FROM categories ";

    private final JdbcClient jdbc;

    JdbcCategoryRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Category> findByTrack(long trackId) {
        return jdbc.sql(SELECT + "WHERE track_id = :track ORDER BY name COLLATE LINGO")
                .param("track", trackId)
                .query(JdbcCategoryRepository::toCategory)
                .list();
    }

    @Override
    public Optional<Category> findById(long id) {
        return jdbc.sql(SELECT + "WHERE id = :id")
                .param("id", id)
                .query(JdbcCategoryRepository::toCategory)
                .optional();
    }

    @Override
    public Optional<Category> findByName(long trackId, String name) {
        return jdbc.sql(SELECT + "WHERE track_id = :track AND name_normalized = :name")
                .param("track", trackId)
                .param("name", normalized(name))
                .query(JdbcCategoryRepository::toCategory)
                .optional();
    }

    @Override
    public Category insert(long trackId, CategoryDetails details, Instant createdAt) {
        KeyHolder generated = new GeneratedKeyHolder();
        jdbc.sql("""
                INSERT INTO categories (track_id, name, name_normalized, color, image_key, created_at)
                VALUES (:track, :name, :normalized, :color, :image, :createdAt)
                """)
                .param("track", trackId)
                .param("name", details.name())
                .param("normalized", normalized(details.name()))
                .param("color", details.color().name())
                .param("image", imageOrNull(details))
                .param("createdAt", createdAt.toString())
                .update(generated);
        return new Category(generated.getKey().longValue(), trackId, details);
    }

    @Override
    public void update(Category category) {
        CategoryDetails details = category.details();
        jdbc.sql("""
                UPDATE categories SET name = :name, name_normalized = :normalized, color = :color, image_key = :image
                WHERE id = :id
                """)
                .param("name", details.name())
                .param("normalized", normalized(details.name()))
                .param("color", details.color().name())
                .param("image", imageOrNull(details))
                .param("id", category.id())
                .update();
    }

    @Override
    @Transactional
    public void deleteAndKeepWords(long id) {
        jdbc.sql("UPDATE vocabulary_items SET category_id = NULL WHERE category_id = :id").param("id", id).update();
        jdbc.sql("DELETE FROM categories WHERE id = :id").param("id", id).update();
    }

    private static String normalized(String name) {
        return TextNormalizer.normalize(name, INTERFACE_LANGUAGE);
    }

    private static String imageOrNull(CategoryDetails details) {
        return details.image() == null ? null : details.image().value();
    }

    private static Category toCategory(ResultSet row, int number) throws SQLException {
        String image = row.getString("image_key");
        return new Category(row.getLong("id"), row.getLong("track_id"), new CategoryDetails(
                row.getString("name"),
                CategoryColor.valueOf(row.getString("color")),
                image == null ? null : new ImageKey(image)));
    }
}
