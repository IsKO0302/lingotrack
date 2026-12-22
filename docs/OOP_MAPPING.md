# LingoTrack: где здесь ООП

Здесь только классы, которые есть в проекте. Диаграмма показывает главное, без вспомогательных классов.

## 1. Диаграмма классов

```mermaid
classDiagram
    class LearningItem {
        <<abstract>>
        -ItemMetadata metadata
        -ItemDetails details
        +accepts(answer, expected, locale) boolean
        #comparable(text, locale)* String
        +type()* ItemType
        +status() LearningStatus
    }
    class WordCard {
        -PartOfSpeech partOfSpeech
        #comparable(text, locale) String
    }
    class PhraseCard {
        #comparable(text, locale) String
    }
    LearningItem <|-- WordCard
    LearningItem <|-- PhraseCard
    LearningItem *-- ReviewState

    class Question {
        <<abstract>>
        -QuestionContent content
        +isCorrect(answer)* boolean
        +type()* QuestionType
        +options() List
        +rate(answer) Rating
    }
    Question <|-- FlashcardQuestion
    Question <|-- MultipleChoiceQuestion
    class TypedQuestion {
        <<abstract>>
        -Locale answerLanguage
        +isCorrect(answer) boolean
    }
    Question <|-- TypedQuestion
    TypedQuestion <|-- TranslationQuestion
    TypedQuestion <|-- FillBlankQuestion
    Question <|-- TrueFalseQuestion
    Question --> LearningItem : о слове

    class QuestionFactory {
        <<interface>>
        +type() QuestionType
        +create(item, context) Optional~Question~
        +restore(item, content, languages) Question
    }
    QuestionFactory <|.. FlashcardFactory
    QuestionFactory <|.. MultipleChoiceFactory
    QuestionFactory <|.. TranslationFactory
    QuestionFactory <|.. FillBlankFactory
    QuestionFactory <|.. TrueFalseFactory
    QuestionFactory <|.. PictureCardFactory
    class PictureChoiceFactory {
        <<abstract>>
        #promptOf(details)* String
        #optionOf(details)* String
    }
    QuestionFactory <|.. PictureChoiceFactory
    PictureChoiceFactory <|-- PictureToWordFactory
    PictureChoiceFactory <|-- WordToPictureFactory
    QuestionFactory ..> Question : создаёт

    class ReviewSchedulingStrategy {
        <<interface>>
        +next(state, rating, now) ReviewState
    }
    ReviewSchedulingStrategy <|.. LeitnerReviewStrategy
    class ReviewState {
        <<record>>
        +int box
        +Instant dueAt
        +Instant introducedAt
        +Instant masteredAt
    }
    class QuestionComposer {
        +compose(mode, words, size, vocabulary, languages) List
        +restore(type, item, content, languages) Question
    }
    QuestionComposer o-- QuestionFactory : восемь фабрик
    StudySessionService --> QuestionComposer
    StudySessionService --> ReviewSchedulingStrategy
    StudySessionService --> VocabularyRepository
    class VocabularyRepository {
        <<interface>>
    }
    VocabularyRepository <|.. JdbcVocabularyRepository
```

`context` — направление, языки, остальные слова трека и источник случайности. `content` — текст вопроса, варианты и правильный ответ: именно они сохраняются в базе.

## 2. Что открыть на защите

Все классы с диаграммы уже есть в коде. Если преподаватель попросит показать код, начни с этих файлов:

| Понятие | Где | Что сказать |
|---|---|---|
| Наследование, шаблонный метод | [LearningItem](../src/main/java/com/lingotrack/domain/LearningItem.java), [PhraseCard](../src/main/java/com/lingotrack/domain/PhraseCard.java) | Порядок проверки ответа описан в родителе, наследник решает только, как сравнивать текст |
| Полиморфизм | [Question](../src/main/java/com/lingotrack/learning/Question.java), [TrueFalseQuestion](../src/main/java/com/lingotrack/learning/TrueFalseQuestion.java) | `rate()` у каждого вопроса свой, сервис этого не замечает |
| Фабрика | [QuestionFactory](../src/main/java/com/lingotrack/learning/QuestionFactory.java), [QuestionComposer](../src/main/java/com/lingotrack/learning/QuestionComposer.java) | Новый тип вопроса добавляется новой фабрикой |
| Шаблонный метод у фабрик | [PictureChoiceFactory](../src/main/java/com/lingotrack/learning/PictureChoiceFactory.java), [WordToPictureFactory](../src/main/java/com/lingotrack/learning/WordToPictureFactory.java) | Порядок шагов в родителе, наследник говорит только, что спрашивать и что предлагать |
| Стратегия | [LeitnerReviewStrategy](../src/main/java/com/lingotrack/review/LeitnerReviewStrategy.java) | Весь алгоритм повторений в одном классе |
| Инкапсуляция | [ReviewState](../src/main/java/com/lingotrack/domain/ReviewState.java), [LearningTrack](../src/main/java/com/lingotrack/domain/LearningTrack.java) | Неправильное состояние не создаст даже конструктор |
| Композиция | [LearningTrack](../src/main/java/com/lingotrack/domain/LearningTrack.java) → `TrackDetails` → `LanguagePair`, `TrackGoals` | Трек **имеет** описание, пару языков и цели, каждый объект проверяет себя сам |
| Интерфейс | [VocabularyRepository](../src/main/java/com/lingotrack/repository/VocabularyRepository.java) | Сервис не знает, что данные лежат в SQLite |
| Переопределение чужого класса | [LingoCollation](../src/main/java/com/lingotrack/config/LingoCollation.java) | Расширяет `Collation` из библиотеки SQLite, чтобы `ç` стояла после `c` |
| Внедрение зависимостей | [StudySessionService](../src/main/java/com/lingotrack/service/StudySessionService.java) | Репозитории, стратегия и `Clock` приходят через конструктор |

### ООП в Grammar Academy

| Понятие | Где | Что сказать |
|---|---|---|
| Неизменяемые объекты (record) | [LessonProgress](../src/main/java/com/lingotrack/grammar/LessonProgress.java), [CourseState](../src/main/java/com/lingotrack/grammar/CourseState.java) | `after()` и `startingAt()` не меняют объект, а возвращают новый с изменением |
| Инкапсуляция и проверка в конструкторе | [GrammarExercise](../src/main/java/com/lingotrack/grammar/GrammarExercise.java), [GrammarCourse](../src/main/java/com/lingotrack/grammar/GrammarCourse.java) | Упражнение без пропуска или с ответом не из вариантов, урок раньше своих основ — такой объект не создастся |
| Перечисление с поведением по типу | [ExerciseType](../src/main/java/com/lingotrack/grammar/ExerciseType.java), [GrammarTask](../src/main/java/com/lingotrack/ui/page/GrammarTask.java) | Пять видов упражнений, `switch` по типу выбирает, как вводить ответ |
| Запечатанный интерфейс и сопоставление с образцом | [GrammarPlace](../src/main/java/com/lingotrack/ui/page/GrammarPlace.java), [GrammarPage](../src/main/java/com/lingotrack/ui/page/GrammarPage.java) | Пять экранов раздела — пять record; компилятор проверяет, что `switch` обрабатывает каждый |
| Интерфейс хранилища | [GrammarProgressRepository](../src/main/java/com/lingotrack/repository/GrammarProgressRepository.java) | `GrammarService` не знает про SQL; модель `grammar` не зависит ни от Spring, ни от базы (проверяет `ArchitectureTest`) |

### ООП в интерфейсе

| Понятие | Где | Что сказать |
|---|---|---|
| Интерфейс и полиморфизм | [SectionPage](../src/main/java/com/lingotrack/ui/SectionPage.java), [MainWindow](../src/main/java/com/lingotrack/ui/MainWindow.java) | Одиннадцать разделов (с «Dil Bilgisi») реализуют один интерфейс. Окно вызывает `build()` и не знает, какой раздел открывает |
| Абстрактный класс | [QuestionCard](../src/main/java/com/lingotrack/ui/session/QuestionCard.java) | Общее для карточки, выбора и ввода — в родителе, вид вопроса — в наследниках |
| Наследование ради одного отличия | [PictureChoiceCard](../src/main/java/com/lingotrack/ui/session/PictureChoiceCard.java), [PictureFlashcard](../src/main/java/com/lingotrack/ui/session/PictureFlashcard.java) | Всё поведение от обычных карточек, переопределено только то, как выглядят варианты или лицевая сторона |
| Наследование от класса библиотеки | [DesktopApplication](../src/main/java/com/lingotrack/ui/DesktopApplication.java) | Расширяет `Application` из JavaFX и переопределяет `start()` и `stop()` |

## 3. Понятия

### Инкапсуляция (Kapsülleme)
- **Где:** `LearningItem`, `ReviewState`.
- **Как:** поля закрыты, объект не меняется после создания. Конструктор проверяет данные: `new ReviewState(99, …)` выбросит исключение.
- **Польза:** неправильного состояния просто не может существовать, откуда бы ни пришли данные.
- 🇹🇷 *«Nesne oluşturulduktan sonra değişmiyor. Kurucu metot geçersiz kutu numarasını kabul etmiyor.»*
- 🇷🇺 После создания объект не меняется. Конструктор не принимает неверный номер коробки.

### Наследование (Kalıtım)
- **Где:** `WordCard` и `PhraseCard` расширяют `LearningItem`. Ещё пример: у двух вопросов с вводом текста общий родитель `TypedQuestion`.
- **Как:** общий порядок проверки описан один раз в родителе: `accepts()` делит ответ по `;` и сравнивает варианты. Наследник решает только, в каком виде их сравнивать, в методе `comparable()`. Это шаблонный метод (Template Method).
- **В чём разница:** в выражении не важны знаки препинания («Nasılsın?» = «nasılsın»). У слова проверка строже и есть часть речи.
- 🇹🇷 *«Kelime ve ifade ortak özelliklere sahip, ama cevabı farklı şekilde kontrol ediyor.»*
- 🇷🇺 У слова и выражения общие свойства, но ответ они проверяют по-разному.

### Полиморфизм (Çok biçimlilik)
- **Где:** `Question` и пять его наследников.
- **Как:** сервис пишет `question.rate(answer)` и не знает, какой это вопрос.

```java
Question question = composer.restore(step.type(), item, step.content(), languages);
Rating rating = question.rate(text);   // нужный метод выбирает Java
```

| Класс | Что делает `rate()` |
|---|---|
| `MultipleChoiceQuestion`, `TranslationQuestion`, `FillBlankQuestion` | Верно — GOOD, неверно — AGAIN (общий вариант из `Question`) |
| `TrueFalseQuestion` | Верно — только HARD, потому что ответ можно угадать |
| `FlashcardQuestion` | Возвращает оценку, которую выбрал сам пользователь |

Для картинок новый класс вопроса не понадобился. «Выбери слово по картинке» — тот же `MultipleChoiceQuestion`: сравниваются две строки, и неважно, слово это или ключ картинки. Отличается только составление вопроса, поэтому появились новые фабрики.

- **Польза:** сервис не меняется, когда появляется новый тип вопроса. Добавить нужно фабрику, иногда класс вопроса, значение в перечислении и в `CHECK`, а также вид вопроса в интерфейсе. Так появились три вида вопросов с картинками: `StudySessionService` для них не менялся.
- 🇹🇷 *«Servis sorunun türünü bilmiyor. Java, çalışma anında doğru metodu seçiyor.»*
- 🇷🇺 Сервис не знает тип вопроса, нужный метод Java выбирает во время работы.

### Абстракция (Soyutlama)
- **Где:** `LearningItem`, `Question` и `TypedQuestion` — абстрактные классы.
- **Как:** создать «просто вопрос» нельзя, но с ним можно работать через общие методы.
- 🇹🇷 *«Soru soyut bir kavram. Gerçekte çoktan seçmeli ya da boşluk doldurma sorusu var.»*
- 🇷🇺 «Вопрос» — абстрактное понятие, на деле есть вопрос с выбором или с пропуском.

### Интерфейс (Arayüz)
- **Где:** `ReviewSchedulingStrategy`, `QuestionFactory`, репозитории.
- **Почему у стратегии одна реализация:** интерфейс отделяет правило от сервиса. Другой алгоритм можно подключить в `LearningConfig`, не трогая сервис.
- 🇹🇷 *«Arayüz ne yapılacağını söyler, sınıf nasıl yapılacağını. Algoritmayı servise dokunmadan değiştirebilirim.»*
- 🇷🇺 Интерфейс говорит, что делать, а класс — как. Алгоритм меняется без правки сервиса.

### Переопределение и перегрузка (Override / Overload)
- **Переопределение:** `isCorrect()` в типах вопросов, `rate()` в `TrueFalseQuestion` и `FlashcardQuestion`, `comparable()` в карточках.
- **Перегрузка:** `getConnection()` и `getConnection(username, password)` в `LingoSqliteDataSource`: одно имя, разные параметры. Первый метод вызывает второй.

### Композиция (Bileşim)
- **Где:** `LearningItem` содержит `ReviewState`.
- **Почему не наследование:** слово **имеет** состояние повторения, а не **является** им.
- 🇹🇷 *«Kelimenin bir tekrar durumu var, kelime bir tekrar durumu değil.»*
- 🇷🇺 У слова есть состояние повторения, но само оно состоянием не является.

### Внедрение зависимостей (Bağımlılık enjeksiyonu)
- **Где:** конструкторы сервисов.
- **Как:** `StudySessionService` получает `QuestionComposer`, стратегию, репозитории и `Clock` через конструктор. Объекты создаёт и передаёт Spring.
- 🇹🇷 *«Servis ihtiyaç duyduğu nesneleri kendisi oluşturmuyor, Spring kurucu metot ile veriyor.»*
- 🇷🇺 Сервис не создаёт нужные объекты сам, их передаёт Spring через конструктор.

## 4. SOLID на примерах

| Принцип | Пример |
|---|---|
| S — одна ответственность | Фабрика составляет вопрос, стратегия считает срок, репозиторий пишет SQL |
| O — открыт для расширения | Новый тип вопроса не требует менять `StudySessionService` |
| L — подстановка | `WordCard` и `PhraseCard` работают везде, где ждут `LearningItem` |
| I — узкие интерфейсы | В `ReviewSchedulingStrategy` один метод, статистика отделена от словаря в `ProgressRepository` |
| D — зависимость от абстракций | Сервис знает `VocabularyRepository`, а не `JdbcVocabularyRepository` |

## 5. Чего намеренно нет

- **`SimpleReviewStrategy`.** Второй настоящий алгоритм сейчас не нужен.
- **Классов-наследников для достижений.** Они отличаются только показателем и порогом, поэтому это данные в таблице.
- **Отдельного класса для направления квиза.** Çeviriyi seç и Kelimeyi seç — один `MultipleChoiceQuestion` с разным направлением.
