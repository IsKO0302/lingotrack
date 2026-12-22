-- Язык интерфейса выбирается в настройках. У уже созданного профиля остаётся турецкий.
ALTER TABLE app_profile
    ADD COLUMN interface_language TEXT NOT NULL DEFAULT 'TR' CHECK (interface_language IN ('TR', 'EN', 'RU'));
