# LingoTrack: ER-диаграмма

Показаны ключи и главные колонки. Полное описание: [DATABASE_DESIGN.md](DATABASE_DESIGN.md).

```mermaid
erDiagram
    languages ||--o{ app_profile : "родной язык"
    languages ||--o{ learning_tracks : "с какого языка"
    languages ||--o{ learning_tracks : "какой изучаем"
    app_profile ||--o{ learning_tracks : "имеет"
    learning_tracks ||--o{ categories : "содержит"
    learning_tracks ||--o{ vocabulary_items : "содержит"
    learning_tracks ||--o{ study_sessions : "содержит"
    categories |o--o{ vocabulary_items : "группирует"
    vocabulary_items ||--|| review_progress : "прогресс"
    study_sessions ||--o{ session_answers : "состоит из"
    vocabulary_items |o--o{ session_answers : "о каком слове"
    achievements ||--o{ earned_achievements : "условие"
    app_profile ||--o{ earned_achievements : "получил"
    learning_tracks ||--o| grammar_course_state : "место в курсе"
    learning_tracks ||--o{ grammar_lesson_progress : "итоги уроков"
    learning_tracks ||--o{ grammar_attempts : "попытки"
    grammar_attempts ||--o{ grammar_answers : "ответы"

    languages {
        TEXT code PK
        TEXT name_tr UK
        TEXT native_name
    }
    app_profile {
        INTEGER id PK "всегда 1"
        TEXT display_name
        TEXT native_language_code FK
        TEXT theme
        TEXT interface_language "TR, EN или RU"
        INTEGER reduced_motion "0 или 1"
    }
    learning_tracks {
        INTEGER id PK
        INTEGER profile_id FK
        TEXT source_language_code FK
        TEXT target_language_code FK
        TEXT name "название трека"
        TEXT description "может быть пустым"
        INTEGER daily_goal
        INTEGER daily_new_limit
        INTEGER is_active
        TEXT archived_at
    }
    categories {
        INTEGER id PK
        INTEGER track_id FK
        TEXT name
        TEXT name_normalized
        TEXT color
        TEXT image_key "может быть пустым"
    }
    vocabulary_items {
        INTEGER id PK
        INTEGER track_id FK
        INTEGER category_id FK "может быть пустым"
        TEXT item_type "WORD или PHRASE"
        TEXT part_of_speech "только у WORD"
        TEXT term
        TEXT term_normalized
        TEXT translation
        TEXT pronunciation "как читается"
        TEXT ipa "транскрипция"
        TEXT cefr_level "от A1 до C2 или пусто"
        TEXT example_sentence
        TEXT image_key "может быть пустым"
        INTEGER is_favorite
        TEXT archived_at
    }
    review_progress {
        INTEGER vocabulary_item_id PK, FK
        INTEGER box "от 1 до 5"
        TEXT due_at
        TEXT introduced_at
        TEXT mastered_at
    }
    study_sessions {
        INTEGER id PK
        INTEGER track_id FK
        TEXT session_type
        TEXT started_at
        TEXT completed_at
    }
    session_answers {
        INTEGER id PK
        INTEGER session_id FK
        INTEGER vocabulary_item_id FK "пусто, если слово удалено"
        INTEGER position
        TEXT question_type
        TEXT direction
        TEXT prompt "текст или ключ картинки"
        TEXT expected_answer "текст или ключ картинки"
        TEXT given_answer
        INTEGER is_correct
        TEXT rating
        TEXT answered_on
    }
    own_pictures {
        TEXT image_key PK "own/ и контрольная сумма"
        INTEGER width
        INTEGER height
        BLOB content
        TEXT created_at
    }
    achievements {
        TEXT code PK
        TEXT metric
        INTEGER threshold
    }
    earned_achievements {
        TEXT achievement_code PK, FK
        INTEGER profile_id PK, FK
        TEXT earned_at
    }
    grammar_course_state {
        INTEGER track_id PK, FK
        TEXT course_language "tr, en или ru"
        TEXT start_level "A1–C2"
        TEXT placement_level "итог теста или пусто"
        INTEGER placement_correct
        INTEGER placement_total
        TEXT last_lesson_id
        TEXT next_lesson_id
        TEXT updated_at
    }
    grammar_lesson_progress {
        INTEGER track_id PK, FK
        TEXT lesson_id PK "например tr.a1.plural"
        INTEGER attempts
        INTEGER best_correct
        INTEGER best_total
        INTEGER last_correct
        INTEGER last_total
        TEXT completed_at
        TEXT last_attempt_at
    }
    grammar_attempts {
        INTEGER id PK
        INTEGER track_id FK
        TEXT lesson_id
        INTEGER content_version
        TEXT started_at
        TEXT finished_at "пусто, пока не закончена"
        INTEGER correct
        INTEGER total
    }
    grammar_answers {
        INTEGER attempt_id PK, FK
        TEXT exercise_id PK "например tr.a1.plural.3"
        TEXT answer
        INTEGER is_correct
        TEXT answered_at
    }
```

## Как читать

| Связь | Тип | Смысл |
|---|---|---|
| `learning_tracks` → `vocabulary_items` | 1 : N | У трека много слов, слово принадлежит одному треку |
| `vocabulary_items` → `review_progress` | 1 : 1 | Внешний ключ одновременно первичный, поэтому второй строки быть не может |
| `learning_tracks` → `study_sessions` | 1 : N | Трек, в котором есть слова или сессии, база удалить не даст |
| `categories` → `vocabulary_items` | 0..1 : N | Слово может быть без категории |
| `study_sessions` → `session_answers` | 1 : N | Сессия состоит из вопросов |
| `own_pictures` → `vocabulary_items` | 1 : 0..N | Связь по `image_key` без внешнего ключа: в той же колонке стоят и ключи готовых картинок, их в базе нет. Внутри трека картинка принадлежит одному слову |
| `achievements` ↔ `app_profile` | N : M | Связь через таблицу `earned_achievements` |
| `learning_tracks` → `grammar_course_state` | 1 : 0..1 | Внешний ключ одновременно первичный: у трека одно место в курсе грамматики |
| `learning_tracks` → `grammar_lesson_progress`, `grammar_attempts` | 1 : N | Прогресс грамматики у каждого трека свой и удаляется вместе с треком (`ON DELETE CASCADE`) |
| `grammar_attempts` → `grammar_answers` | 1 : N | Составной ключ (попытка, упражнение): на упражнение в попытке один ответ |

Уроки и упражнения в базе не лежат: `lesson_id` и `exercise_id` — имена из файлов `grammar/<язык>/*.json`, поэтому внешних ключей на них нет.
