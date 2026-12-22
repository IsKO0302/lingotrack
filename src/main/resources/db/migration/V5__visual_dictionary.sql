-- SQLite не умеет менять CHECK, поэтому таблица создаётся заново под временным именем, строки переносятся с теми же
-- номерами, старая удаляется. Внешние ключи на время скрипта выключены и проверяются после него.
DROP VIEW vocabulary_overview;

-- 1. Слова: транскрипция IPA, уровень CEFR и ключи из трёх частей, например vocabulary/tr/kitap
CREATE TABLE vocabulary_items_new (
    id                     INTEGER PRIMARY KEY AUTOINCREMENT,
    track_id               INTEGER NOT NULL REFERENCES learning_tracks (id),
    category_id            INTEGER,
    item_type              TEXT    NOT NULL CHECK (item_type IN ('WORD', 'PHRASE')),
    term                   TEXT    NOT NULL CHECK (length(trim(term)) BETWEEN 1 AND 200),
    term_normalized        TEXT    NOT NULL,
    translation            TEXT    NOT NULL CHECK (length(trim(translation)) BETWEEN 1 AND 300),
    translation_normalized TEXT    NOT NULL,
    pronunciation          TEXT,
    ipa                    TEXT    CHECK (length(ipa) <= 500),
    part_of_speech         TEXT    CHECK (part_of_speech IN
                             ('NOUN', 'VERB', 'ADJECTIVE', 'ADVERB', 'PRONOUN', 'NUMERAL', 'OTHER')),
    cefr_level             TEXT    CHECK (cefr_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    example_sentence       TEXT,
    example_translation    TEXT,
    notes                  TEXT,
    -- одна или две папки и имя; пути, адреса сайтов и расширения файлов не пройдут
    image_key              TEXT    CHECK (image_key GLOB '[a-z]*/[a-z0-9]*' AND image_key NOT GLOB '*[^a-z0-9/-]*'
                                  AND image_key NOT GLOB '*/*/*/*' AND image_key NOT GLOB '*/'
                                  AND image_key NOT GLOB '*/[/-]*'),
    is_favorite            INTEGER NOT NULL DEFAULT 0 CHECK (is_favorite IN (0, 1)),
    created_at             TEXT    NOT NULL,
    updated_at             TEXT    NOT NULL,
    archived_at            TEXT,
    UNIQUE (track_id, term_normalized),
    CHECK (item_type = 'WORD' OR part_of_speech IS NULL),
    FOREIGN KEY (category_id, track_id) REFERENCES categories (id, track_id)
) STRICT;

INSERT INTO vocabulary_items_new (id, track_id, category_id, item_type, term, term_normalized, translation,
                                  translation_normalized, pronunciation, part_of_speech, example_sentence,
                                  example_translation, notes, image_key, is_favorite, created_at, updated_at,
                                  archived_at)
SELECT id, track_id, category_id, item_type, term, term_normalized, translation,
       translation_normalized, pronunciation, part_of_speech, example_sentence,
       example_translation, notes, image_key, is_favorite, created_at, updated_at,
       archived_at
FROM vocabulary_items;

-- Счётчик номеров переезжает вместе с таблицей: номер удалённого слова не достанется новому
DELETE FROM sqlite_sequence WHERE name = 'vocabulary_items_new';
INSERT INTO sqlite_sequence (name, seq)
SELECT 'vocabulary_items_new', seq FROM sqlite_sequence WHERE name = 'vocabulary_items';

DROP TABLE vocabulary_items;
ALTER TABLE vocabulary_items_new RENAME TO vocabulary_items;
CREATE INDEX ix_items_category ON vocabulary_items (category_id, track_id);

-- 2. Ответы: три новых вида вопросов с картинками
CREATE TABLE session_answers_new (
    id                 INTEGER PRIMARY KEY,
    session_id         INTEGER NOT NULL REFERENCES study_sessions (id) ON DELETE CASCADE,
    vocabulary_item_id INTEGER REFERENCES vocabulary_items (id) ON DELETE SET NULL,
    position           INTEGER NOT NULL CHECK (position >= 1),
    question_type      TEXT    NOT NULL CHECK (question_type IN
                         ('FLASHCARD', 'MULTIPLE_CHOICE', 'TRANSLATION', 'FILL_BLANK', 'TRUE_FALSE',
                          'PICTURE_CARD', 'PICTURE_TO_WORD', 'WORD_TO_PICTURE')),
    direction          TEXT    NOT NULL CHECK (direction IN ('TARGET_TO_NATIVE', 'NATIVE_TO_TARGET')),
    prompt             TEXT    NOT NULL, -- PICTURE_CARD и PICTURE_TO_WORD: ключ картинки
    prompt_detail      TEXT,             -- TRUE_FALSE: предложенный перевод; FILL_BLANK: перевод примера
    expected_answer    TEXT    NOT NULL, -- WORD_TO_PICTURE: ключ картинки
    options_json       TEXT,
    given_answer       TEXT,
    is_correct         INTEGER CHECK (is_correct IN (0, 1)),
    rating             TEXT    CHECK (rating IN ('AGAIN', 'HARD', 'GOOD', 'EASY')),
    box_before         INTEGER,
    box_after          INTEGER,
    duration_seconds   INTEGER CHECK (duration_seconds BETWEEN 0 AND 60),
    answered_at        TEXT,
    answered_on        TEXT,
    UNIQUE (session_id, position),
    CHECK ((answered_at IS NULL) = (is_correct IS NULL)
       AND (answered_at IS NULL) = (rating IS NULL)
       AND (answered_at IS NULL) = (answered_on IS NULL))
) STRICT;

INSERT INTO session_answers_new (id, session_id, vocabulary_item_id, position, question_type, direction, prompt,
                                 prompt_detail, expected_answer, options_json, given_answer, is_correct, rating,
                                 box_before, box_after, duration_seconds, answered_at, answered_on)
SELECT id, session_id, vocabulary_item_id, position, question_type, direction, prompt,
       prompt_detail, expected_answer, options_json, given_answer, is_correct, rating,
       box_before, box_after, duration_seconds, answered_at, answered_on
FROM session_answers;

DROP TABLE session_answers;
ALTER TABLE session_answers_new RENAME TO session_answers;
CREATE INDEX ix_answers_day  ON session_answers (answered_on);
CREATE INDEX ix_answers_item ON session_answers (vocabulary_item_id);

-- 3. Представление строится заново и видит новые столбцы
CREATE VIEW vocabulary_overview AS
SELECT v.*,
       c.name AS category_name,
       c.color AS category_color,
       c.image_key AS category_image_key,
       p.box, p.due_at, p.introduced_at, p.mastered_at,
       CASE
           WHEN v.archived_at   IS NOT NULL THEN 'ARCHIVED'
           WHEN p.mastered_at   IS NOT NULL THEN 'MASTERED'
           WHEN p.introduced_at IS NOT NULL THEN 'LEARNING'
           ELSE 'NEW'
       END AS status
FROM vocabulary_items v
JOIN review_progress p ON p.vocabulary_item_id = v.id
LEFT JOIN categories c ON c.id = v.category_id;
