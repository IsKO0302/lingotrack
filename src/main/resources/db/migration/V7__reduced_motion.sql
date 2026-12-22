-- V7: анимации можно выключить в настройках. У уже созданного профиля они остаются включёнными.
ALTER TABLE app_profile
    ADD COLUMN reduced_motion INTEGER NOT NULL DEFAULT 0 CHECK (reduced_motion IN (0, 1));
