-- V6: у каждого слова только своя картинка

-- 1. Картинка раздела или экрана показывает не слово, а целую тему. Раньше её можно было выбрать для слова
UPDATE vocabulary_items SET image_key = NULL WHERE image_key NOT GLOB 'vocabulary/*';

-- 2. Картинки из файлов пользователя. Лежат в базе, чтобы резервная копия оставалась одним файлом.
--    Ключ состоит из контрольной суммы содержимого: один и тот же файл нельзя сохранить дважды под разными именами
CREATE TABLE own_pictures (
    image_key  TEXT    PRIMARY KEY CHECK (image_key GLOB 'own/[0-9a-f]*' AND image_key NOT GLOB 'own/*[^0-9a-f]*'),
    width      INTEGER NOT NULL CHECK (width BETWEEN 1 AND 800),
    height     INTEGER NOT NULL CHECK (height BETWEEN 1 AND 800),
    content    BLOB    NOT NULL CHECK (length(content) BETWEEN 1 AND 2000000),
    created_at TEXT    NOT NULL
);
