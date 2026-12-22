-- V8: Grammar Academy. Сами уроки лежат в файлах grammar/*.json внутри программы, в базе только то, что сделал
-- пользователь. Всё привязано к треку: у «Русский → Турецкий» и «Турецкий → Английский» свой прогресс.
-- Урок назван строкой из файла, например tr.a1.plural: эти имена не меняются между версиями содержания.

-- 1. Где трек стоит в курсе: выбранный уровень, итог проверочного теста, последний и следующий урок
CREATE TABLE grammar_course_state (
    track_id          INTEGER PRIMARY KEY REFERENCES learning_tracks (id) ON DELETE CASCADE,
    course_language   TEXT    NOT NULL CHECK (length(course_language) BETWEEN 2 AND 3),
    start_level       TEXT    NOT NULL CHECK (start_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    placement_level   TEXT    CHECK (placement_level IN ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    placement_correct INTEGER CHECK (placement_correct >= 0),
    placement_total   INTEGER CHECK (placement_total > 0),
    placement_at      TEXT,
    last_lesson_id    TEXT,
    next_lesson_id    TEXT,
    updated_at        TEXT    NOT NULL,
    -- итог теста есть целиком или его нет совсем
    CHECK ((placement_level IS NULL) = (placement_at IS NULL)
       AND (placement_level IS NULL) = (placement_correct IS NULL)
       AND (placement_level IS NULL) = (placement_total IS NULL)),
    CHECK (placement_correct IS NULL OR placement_correct <= placement_total)
) STRICT;

-- 2. Итог каждого урока: сколько попыток, лучший и последний результат, когда впервые пройден
CREATE TABLE grammar_lesson_progress (
    track_id        INTEGER NOT NULL REFERENCES learning_tracks (id) ON DELETE CASCADE,
    lesson_id       TEXT    NOT NULL CHECK (length(lesson_id) BETWEEN 5 AND 80),
    attempts        INTEGER NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    best_correct    INTEGER NOT NULL DEFAULT 0,
    best_total      INTEGER NOT NULL DEFAULT 0,
    last_correct    INTEGER NOT NULL DEFAULT 0,
    last_total      INTEGER NOT NULL DEFAULT 0,
    completed_at    TEXT,
    last_attempt_at TEXT,
    PRIMARY KEY (track_id, lesson_id),
    CHECK (best_correct BETWEEN 0 AND best_total AND last_correct BETWEEN 0 AND last_total)
) STRICT;

-- 3. Попытка — один проход по упражнениям урока. Пока finished_at пуст, урок можно продолжить после перезапуска
CREATE TABLE grammar_attempts (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    track_id        INTEGER NOT NULL REFERENCES learning_tracks (id) ON DELETE CASCADE,
    lesson_id       TEXT    NOT NULL CHECK (length(lesson_id) BETWEEN 5 AND 80),
    content_version INTEGER NOT NULL CHECK (content_version >= 1),
    started_at      TEXT    NOT NULL,
    finished_at     TEXT,
    correct         INTEGER CHECK (correct >= 0),
    total           INTEGER CHECK (total > 0),
    CHECK ((finished_at IS NULL) = (correct IS NULL) AND (finished_at IS NULL) = (total IS NULL)),
    CHECK (correct IS NULL OR correct <= total)
) STRICT;
CREATE INDEX ix_grammar_attempts_lesson ON grammar_attempts (track_id, lesson_id, started_at);

-- 4. Ответ на одно упражнение. Первый ответ остаётся: повтор возможен только новой попыткой
CREATE TABLE grammar_answers (
    attempt_id  INTEGER NOT NULL REFERENCES grammar_attempts (id) ON DELETE CASCADE,
    exercise_id TEXT    NOT NULL CHECK (length(exercise_id) BETWEEN 7 AND 90),
    answer      TEXT    NOT NULL CHECK (length(answer) <= 500),
    is_correct  INTEGER NOT NULL CHECK (is_correct IN (0, 1)),
    answered_at TEXT    NOT NULL,
    PRIMARY KEY (attempt_id, exercise_id)
) STRICT;
