-- Тексты достижений лежат в файлах перевода, в таблице остаются только условия
ALTER TABLE achievements DROP COLUMN title_tr;
ALTER TABLE achievements DROP COLUMN description_tr;

-- WORDS считает слова, которые пользователь уже начал учить
INSERT INTO achievements (code, metric, threshold) VALUES
    ('FIRST_SESSION', 'SESSIONS', 1),
    ('TEN_SESSIONS',  'SESSIONS', 10),
    ('WORDS_10',      'WORDS',    10),
    ('WORDS_50',      'WORDS',    50),
    ('WORDS_100',     'WORDS',    100),
    ('ANSWERS_100',   'REVIEWS',  100),
    ('ANSWERS_500',   'REVIEWS',  500),
    ('STREAK_3',      'STREAK',   3),
    ('STREAK_7',      'STREAK',   7),
    ('STREAK_30',     'STREAK',   30),
    ('FIRST_MASTERED','MASTERED', 1),
    ('MASTERED_25',   'MASTERED', 25);
