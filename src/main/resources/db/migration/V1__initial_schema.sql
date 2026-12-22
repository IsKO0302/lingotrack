-- AUTOINCREMENT: номер удалённой записи не достаётся новой. Иначе старая вкладка с сессией 7
-- отправила бы ответ в другую сессию с тем же номером.

-- 1. Справочник языков
CREATE TABLE languages (
    code        TEXT PRIMARY KEY,
    name_tr     TEXT NOT NULL UNIQUE,
    native_name TEXT NOT NULL
) STRICT;

-- 2. Единственный локальный профиль
CREATE TABLE app_profile (
    id                   INTEGER PRIMARY KEY CHECK (id = 1),
    display_name         TEXT    NOT NULL CHECK (length(trim(display_name)) BETWEEN 1 AND 40),
    native_language_code TEXT    NOT NULL REFERENCES languages (code),
    theme                TEXT    NOT NULL DEFAULT 'LIGHT' CHECK (theme IN ('LIGHT', 'DARK')),
    created_at           TEXT    NOT NULL
) STRICT;

-- 3. Учебные треки (языковые пары)
CREATE TABLE learning_tracks (
    id                   INTEGER PRIMARY KEY AUTOINCREMENT,
    profile_id           INTEGER NOT NULL REFERENCES app_profile (id) ON DELETE CASCADE,
    source_language_code TEXT    NOT NULL REFERENCES languages (code),
    target_language_code TEXT    NOT NULL REFERENCES languages (code),
    name                 TEXT    NOT NULL CHECK (length(trim(name)) BETWEEN 1 AND 60),
    description          TEXT    NOT NULL DEFAULT '' CHECK (length(description) <= 300),
    daily_goal           INTEGER NOT NULL DEFAULT 10 CHECK (daily_goal BETWEEN 1 AND 200),
    daily_new_limit      INTEGER NOT NULL DEFAULT 10 CHECK (daily_new_limit BETWEEN 0 AND 100),
    is_active            INTEGER NOT NULL DEFAULT 0 CHECK (is_active IN (0, 1)),
    created_at           TEXT    NOT NULL,
    archived_at          TEXT,
    CHECK (source_language_code <> target_language_code),
    CHECK (is_active = 0 OR archived_at IS NULL),
    UNIQUE (profile_id, source_language_code, target_language_code)
) STRICT;

-- Активным может быть только один трек
CREATE UNIQUE INDEX ux_one_active_track
    ON learning_tracks (profile_id) WHERE is_active = 1;

-- 4. Категории внутри трека
CREATE TABLE categories (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    track_id        INTEGER NOT NULL REFERENCES learning_tracks (id) ON DELETE CASCADE,
    name            TEXT    NOT NULL CHECK (length(trim(name)) BETWEEN 1 AND 40),
    name_normalized TEXT    NOT NULL,
    color           TEXT    NOT NULL DEFAULT 'BLUE' CHECK (color IN ('BLUE', 'VIOLET', 'MINT', 'AMBER', 'CORAL')),
    -- ключ картинки внутри проекта, например categories/travel; пути и адреса сайтов не пройдут
    image_key       TEXT    CHECK (image_key GLOB '[a-z]*/[a-z0-9]*' AND image_key NOT GLOB '*[^a-z0-9/-]*'
                                  AND image_key NOT GLOB '*/*/*'),
    created_at      TEXT    NOT NULL,
    UNIQUE (track_id, name_normalized),
    UNIQUE (id, track_id)
) STRICT;

-- 5. Слова и выражения. Трек, в котором есть слова, база удалить не даст
CREATE TABLE vocabulary_items (
    id                     INTEGER PRIMARY KEY AUTOINCREMENT,
    track_id               INTEGER NOT NULL REFERENCES learning_tracks (id),
    category_id            INTEGER,
    item_type              TEXT    NOT NULL CHECK (item_type IN ('WORD', 'PHRASE')),
    term                   TEXT    NOT NULL CHECK (length(trim(term)) BETWEEN 1 AND 200),
    term_normalized        TEXT    NOT NULL,
    translation            TEXT    NOT NULL CHECK (length(trim(translation)) BETWEEN 1 AND 300),
    translation_normalized TEXT    NOT NULL,
    pronunciation          TEXT,
    part_of_speech         TEXT    CHECK (part_of_speech IN
                             ('NOUN', 'VERB', 'ADJECTIVE', 'ADVERB', 'PRONOUN', 'NUMERAL', 'OTHER')),
    example_sentence       TEXT,
    example_translation    TEXT,
    notes                  TEXT,
    image_key              TEXT    CHECK (image_key GLOB '[a-z]*/[a-z0-9]*' AND image_key NOT GLOB '*[^a-z0-9/-]*'
                                  AND image_key NOT GLOB '*/*/*'),
    is_favorite            INTEGER NOT NULL DEFAULT 0 CHECK (is_favorite IN (0, 1)),
    created_at             TEXT    NOT NULL,
    updated_at             TEXT    NOT NULL,
    archived_at            TEXT,
    UNIQUE (track_id, term_normalized),
    CHECK (item_type = 'WORD' OR part_of_speech IS NULL),
    -- категория обязана принадлежать тому же треку, что и слово
    FOREIGN KEY (category_id, track_id) REFERENCES categories (id, track_id)
) STRICT;
CREATE INDEX ix_items_category ON vocabulary_items (category_id, track_id);

-- 6. Состояние повторения, 1:1 со словом
CREATE TABLE review_progress (
    vocabulary_item_id INTEGER PRIMARY KEY REFERENCES vocabulary_items (id) ON DELETE CASCADE,
    box                INTEGER NOT NULL DEFAULT 1 CHECK (box BETWEEN 1 AND 5),
    due_at             TEXT    NOT NULL,
    introduced_at      TEXT,
    mastered_at        TEXT,
    CHECK (mastered_at IS NULL OR introduced_at IS NOT NULL)
) STRICT;
CREATE INDEX ix_progress_due ON review_progress (due_at);

-- 7. Учебные сессии. Трек, в котором есть история, база удалить не даст
CREATE TABLE study_sessions (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    track_id     INTEGER NOT NULL REFERENCES learning_tracks (id),
    session_type TEXT    NOT NULL CHECK (session_type IN ('FLASHCARD', 'QUIZ')),
    started_at   TEXT    NOT NULL,
    completed_at TEXT
) STRICT;
CREATE INDEX ix_sessions_track ON study_sessions (track_id, started_at);

-- 8. Карточки и вопросы сессии вместе с ответами (неизменяемый снимок)
CREATE TABLE session_answers (
    id                 INTEGER PRIMARY KEY,
    session_id         INTEGER NOT NULL REFERENCES study_sessions (id) ON DELETE CASCADE,
    vocabulary_item_id INTEGER REFERENCES vocabulary_items (id) ON DELETE SET NULL,
    position           INTEGER NOT NULL CHECK (position >= 1),
    question_type      TEXT    NOT NULL CHECK (question_type IN
                         ('FLASHCARD', 'MULTIPLE_CHOICE', 'TRANSLATION', 'FILL_BLANK', 'TRUE_FALSE')),
    direction          TEXT    NOT NULL CHECK (direction IN ('TARGET_TO_NATIVE', 'NATIVE_TO_TARGET')),
    prompt             TEXT    NOT NULL,
    prompt_detail      TEXT, -- TRUE_FALSE: предложенный перевод; FILL_BLANK: перевод примера
    expected_answer    TEXT    NOT NULL,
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
CREATE INDEX ix_answers_day  ON session_answers (answered_on);
CREATE INDEX ix_answers_item ON session_answers (vocabulary_item_id);

-- 9. Определения достижений
CREATE TABLE achievements (
    code           TEXT    PRIMARY KEY,
    metric         TEXT    NOT NULL CHECK (metric IN ('WORDS', 'SESSIONS', 'REVIEWS', 'STREAK', 'MASTERED')),
    threshold      INTEGER NOT NULL CHECK (threshold > 0),
    title_tr       TEXT    NOT NULL,
    description_tr TEXT    NOT NULL,
    UNIQUE (metric, threshold)
) STRICT;

-- 10. Полученные достижения
CREATE TABLE earned_achievements (
    achievement_code TEXT    NOT NULL REFERENCES achievements (code),
    profile_id       INTEGER NOT NULL REFERENCES app_profile (id) ON DELETE CASCADE,
    earned_at        TEXT    NOT NULL,
    PRIMARY KEY (achievement_code, profile_id)
) STRICT;

-- Статус слова вычисляется, а не хранится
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
