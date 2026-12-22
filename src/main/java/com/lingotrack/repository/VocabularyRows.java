package com.lingotrack.repository;

import com.lingotrack.domain.Category;
import com.lingotrack.domain.CategoryColor;
import com.lingotrack.domain.CategoryDetails;
import com.lingotrack.domain.CefrLevel;
import com.lingotrack.domain.Example;
import com.lingotrack.domain.ImageKey;
import com.lingotrack.domain.ItemDetails;
import com.lingotrack.domain.ItemDraft;
import com.lingotrack.domain.ItemMetadata;
import com.lingotrack.domain.ItemType;
import com.lingotrack.domain.PartOfSpeech;
import com.lingotrack.domain.Pronunciation;
import com.lingotrack.domain.ReviewState;
import com.lingotrack.domain.VocabularyEntry;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;

/** Turns rows of the view vocabulary_overview into objects. */
final class VocabularyRows {

    private VocabularyRows() {
    }

    static VocabularyEntry toEntry(ResultSet row, int number) throws SQLException {
        ItemDraft contents = new ItemDraft(
                ItemType.valueOf(row.getString("item_type")), partOfSpeech(row), details(row));
        return new VocabularyEntry(contents.toItem(metadata(row), review(row)), category(row));
    }

    private static ItemDetails details(ResultSet row) throws SQLException {
        return new ItemDetails(
                row.getString("term"),
                row.getString("translation"),
                new Pronunciation(row.getString("pronunciation"), row.getString("ipa")),
                level(row),
                new Example(row.getString("example_sentence"), row.getString("example_translation")),
                row.getString("notes"),
                categoryId(row),
                image(row, "image_key"),
                row.getBoolean("is_favorite"));
    }

    private static ItemMetadata metadata(ResultSet row) throws SQLException {
        return new ItemMetadata(
                row.getLong("id"),
                row.getLong("track_id"),
                moment(row, "created_at"),
                moment(row, "updated_at"),
                moment(row, "archived_at"));
    }

    private static ReviewState review(ResultSet row) throws SQLException {
        return new ReviewState(
                row.getInt("box"),
                moment(row, "due_at"),
                moment(row, "introduced_at"),
                moment(row, "mastered_at"));
    }

    private static Category category(ResultSet row) throws SQLException {
        Long id = categoryId(row);
        if (id == null) {
            return null;
        }
        return new Category(id, row.getLong("track_id"), new CategoryDetails(
                row.getString("category_name"),
                CategoryColor.valueOf(row.getString("category_color")),
                image(row, "category_image_key")));
    }

    private static PartOfSpeech partOfSpeech(ResultSet row) throws SQLException {
        String name = row.getString("part_of_speech");
        return name == null ? null : PartOfSpeech.valueOf(name);
    }

    private static CefrLevel level(ResultSet row) throws SQLException {
        String name = row.getString("cefr_level");
        return name == null ? null : CefrLevel.valueOf(name);
    }

    private static Long categoryId(ResultSet row) throws SQLException {
        long id = row.getLong("category_id");
        return row.wasNull() ? null : id;
    }

    private static ImageKey image(ResultSet row, String column) throws SQLException {
        String key = row.getString(column);
        return key == null ? null : new ImageKey(key);
    }

    private static Instant moment(ResultSet row, String column) throws SQLException {
        String text = row.getString(column);
        return text == null ? null : Instant.parse(text);
    }
}
