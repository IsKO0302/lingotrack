<div class="cover">
<div class="logo">L</div>
<h1>LingoTrack</h1>
<p class="subtitle">Yabancı Dil Öğrenme ve Kelime Gelişim Takip Sistemi — Proje Tanıtımı</p>
<div class="facts">
<div class="fact"><b>Java 21 · JavaFX</b><span>masaüstü uygulaması, Windows</span></div>
<div class="fact"><b>SQLite</b><span>15 tablo, V1–V8 göçleri</span></div>
<div class="fact"><b>383 kelime · 427 görsel</b><span>Türkçe, İngilizce, Rusça</span></div>
<div class="fact"><b>96 ders · 576 alıştırma</b><span>Dil Bilgisi Akademisi, A1–B2</span></div>
</div>
<figure><img class="shot" src="../images/genel-bakis.webp" alt="LingoTrack Genel Bakış ekranı"></figure>
<div class="foot">Nesne Tabanlı Programlama dersi · Final projesi · Belge tarihi: 21.12.2026</div>
</div>

<!-- İÇİNDEKİLER -->

## 2. Proje Tanıtımı

LingoTrack, yabancı dil öğrenen bir kişinin kelimelerini ve dil bilgisi çalışmasını tek yerde tutan bir masaüstü programıdır. Kullanıcı kelime ekler, kartlarla ve testlerle çalışır; program her kelimenin ne zaman yeniden sorulacağını Leitner sistemine göre hesaplar. Bunun yanında Türkçe, İngilizce ve Rusça için A1’den B2’ye kadar sıralı bir dil bilgisi kursu vardır.

Program tek kullanıcı içindir, Windows bilgisayarda internet olmadan çalışır. Bütün veriler programın yanındaki tek bir SQLite dosyasında (`data/lingotrack.db`) durur. Kullanıcının kelimeleri hiçbir dış hizmete gönderilmez.

<div class="stat-row">
<div class="stat"><b>11</b><span>ana bölüm (sol menü)</span></div>
<div class="stat"><b>7</b><span>soru türü + karışık test</span></div>
<div class="stat"><b>3</b><span>arayüz dili: TR, EN, RU</span></div>
<div class="stat"><b>829</b><span>otomatik test, hepsi başarılı</span></div>
</div>

Sol menüdeki bölümler: **Genel Bakış**, **Dillerim**, **Görsel Sözlük**, **Kelimelerim**, **Kategoriler**, **Kelime Kartları**, **Alıştırma**, **Tekrar Planı**, **Dil Bilgisi**, **İlerlemem** ve **Ayarlar**. Her bölüm `SectionPage` arayüzünü uygulayan ayrı bir sınıftır.

## 3. Projenin Amacı

Yeni öğrenilen kelimeler, tekrar edilmezse birkaç gün içinde unutulur. Kâğıt kartlar ve basit listeler hangi kelimenin ne zaman tekrar edilmesi gerektiğini söylemez. LingoTrack bu sorunu çözmek için yazıldı.

Projenin hedefleri:

- Kelimeleri dil çiftlerine (öğrenme izlerine) ve kategorilere göre düzenli tutmak.
- Her kelimeyi doğru zamanda yeniden sormak: hatırlanan kelime daha geç, unutulan kelime hemen geri gelir.
- Öğrenmeyi farklı yollarla desteklemek: kartlar, yedi soru türü, resimli sorular ve dil bilgisi dersleri.
- İlerlemeyi görünür kılmak: günlük hedef, üst üste çalışılan günler, doğruluk oranı, başarılar.
- Verileri güvende tutmak: transaction, veritabanı kuralları, yedek alma ve geri yükleme.
- Ders açısından: nesne tabanlı programlamanın kavramlarını gerçek bir uygulamada, test edilmiş kodla göstermek.

## 4. Kullanılan Teknolojiler

| Teknoloji | Sürüm | Projede ne için |
|---|---|---|
| Java | hedef: 21 (`release 21`) | Bütün kod. Derleme ve testler JDK 25.0.5 ile çalıştırıldı |
| JavaFX (OpenJFX) | 21.0.13 | Masaüstü arayüzü: pencere, sayfalar, grafikler, hareketler |
| SQLite (sqlite-jdbc) | 3.55.0.0 | Gömülü veritabanı, tek dosya |
| Spring Boot | 4.2.1 | Yalnızca nesneleri bağlamak (bağımlılık enjeksiyonu) ve transaction için; web sunucusu yok |
| Spring JDBC (`JdbcClient`) | Spring Framework 7.1.1 | Parametreli SQL sorguları, repository sınıflarında |
| HikariCP | 7.1.0 | Tek bağlantılı bağlantı havuzu |
| Jackson | 3.1.9 | Dil bilgisi derslerini JSON dosyalarından okumak |
| Apache Commons CSV | 1.14.1 | Kelimeleri CSV olarak içe ve dışa aktarmak |
| TwelveMonkeys ImageIO WebP | 3.15.3 | JavaFX’in açamadığı WebP görsellerini okumak |
| JUnit Jupiter, AssertJ, Mockito | Spring Boot ile gelen sürümler | Otomatik testler |
| JaCoCo | 0.8.16 | Test kapsamı ölçümü, en az %80 kuralı |
| Maven Wrapper | — | Derleme; Maven’i ayrıca kurmak gerekmez |
| jpackage | JDK 25.0.5 | Kendi Java ortamını içeren Windows programı (`LingoTrack.exe`) |
| Manrope, Phosphor | SIL OFL 1.1, MIT | Yazı tipi ve simgeler, programın içinde (dış bağlantı yok) |

Java sürümü hakkında açık bilgi: kod Java 21 seviyesinde derlenir, yani derleyici Java 21’de olmayan hiçbir şeye izin vermez. Ancak bu bilgisayarda yalnızca JDK 25.0.5 kurulu olduğu için **testler JDK 25.0.5 üzerinde çalıştırıldı; gerçek bir JDK 21 üzerinde denenmedi.** Paketlenmiş `LingoTrack.exe` kendi Java 25.0.5 ortamını içerir.

## 5. Sistem Mimarisi

Program katmanlardan oluşur. Her katman yalnızca altındakini tanır. Kuralların bulunduğu paketler (`domain`, `learning`, `review`, `grammar`) ne pencereyi, ne SQL’i, ne de Spring’i bilir. Bu kural `ArchitectureTest` ile otomatik olarak denetlenir.

<figure class="diagram">
<img src="diagrams/architecture.svg" alt="Katmanlar">
<figcaption>Şekil 1. LingoTrack’in katmanları ve aralarındaki bağımlılıklar</figcaption>
</figure>

| Paket (`com.lingotrack.*`) | İçeriği |
|---|---|
| `domain` | `LearningTrack`, `AppProfile`, `Category`, `LearningItem`, `WordCard`, `PhraseCard`, `ReviewState`, `TextNormalizer`, `ImageKey` |
| `learning` | Sorular ve fabrikaları, `QuestionComposer`, `WordSelector`, oturum ve seri hesapları |
| `review` | `ReviewSchedulingStrategy`, `LeitnerReviewStrategy`, `ReviewSchedule` |
| `grammar` | `GrammarCourse`, `GrammarLesson`, `GrammarExercise`, `AnswerChecker`, `CoursePlan`, `PlacementTest` |
| `service` | Kullanım senaryoları: `StudySessionService`, `VocabularyService`, `GrammarService`, `BackupService` … |
| `repository` | Arayüzler ve `Jdbc…` sınıfları; SQL yalnızca burada |
| `config` | Veritabanı bağlantısı, `SchemaMigrator`, `LingoCollation`, `Clock`, Leitner ayarları |
| `ui`, `ui.page`, `ui.session`, `ui.component` | `MainWindow`, on bir sayfa, oturum ekranları, ortak bileşenler |

### JavaFX, Service, Repository ve SQLite birlikte nasıl çalışır

Kullanıcının bir cevabı şu yoldan geçer:

<figure class="diagram">
<img src="diagrams/answer-flow.svg" alt="Bir cevabın yolu">
<figcaption>Şekil 2. Kelime kartında verilen bir cevabın katmanlardan geçişi</figcaption>
</figure>

1. Oturum ekranı (JavaFX) yalnızca kullanıcının yazdığını ya da seçtiğini `StudySessionService.answer(...)` metoduna iletir. Arayüz SQL bilmez.
2. Servis bir transaction açar ve repository aracılığıyla soruyu ve kelimeyi SQLite’tan okur.
3. Sorunun türüne uygun fabrika soruyu yeniden kurar; servis `question.rate(answer)` çağırır. Hangi soru türü olduğunu bilmez (çok biçimlilik).
4. `LeitnerReviewStrategy.next(...)` yeni kutuyu ve tekrar tarihini hesaplar.
5. Repository cevabı ve yeni ilerlemeyi aynı transaction içinde yazar. Bir adım başarısız olursa her şey geri alınır.
6. Ekran sonucu gösterir: doğru mu, doğru cevap ne, kelime hangi kutudan hangi kutuya geçti.

Spring Boot burada bir web sunucusu değildir: hiçbir port açılmaz. Spring yalnızca nesneleri oluşturur, kurucu metotlarla birbirine verir ve `@Transactional` ile transaction açar.

## 6. Nesne Yönelimli Programlama

Aşağıdaki bütün sınıflar projede vardır. Her kavram için gerçek bir örnek verildi.

### Kapsülleme (Encapsulation)

`ReviewState` bir Java `record`’udur: alanları değiştirilemez ve kurucu metot verileri denetler. Kutu numarası 1–5 dışında olursa nesne hiç oluşmaz:

```
public record ReviewState(int box, Instant dueAt, Instant introducedAt, Instant masteredAt) {
    public ReviewState {
        if (box < FIRST_BOX || box > LAST_BOX) {
            throw new IllegalArgumentException("Box must be from 1 to 5, but was " + box);
        }
        ...
```

Aynı fikir `TrackDetails`, `GrammarExercise` (her alıştırma türünün kendi kuralları) ve `GrammarCourse` sınıflarında da uygulanır: geçersiz bir nesne, veriler nereden gelirse gelsin, oluşturulamaz.

### Soyutlama (Abstraction)

`LearningItem`, `Question` ve `TypedQuestion` soyut sınıflardır. “Sadece bir soru” oluşturulamaz; gerçekte çoktan seçmeli, boşluk doldurma ya da doğru/yanlış sorusu vardır. Servisler bu ayrıntıları bilmeden ortak metotlarla çalışır.

### Kalıtım (Inheritance)

- `WordCard` ve `PhraseCard`, `LearningItem` sınıfından türer. Cevap denetiminin sırası (`accepts()`: cevabı `;` ile bölmek, seçenekleri karşılaştırmak) üst sınıfta bir kez yazılmıştır. Alt sınıf yalnızca metnin nasıl karşılaştırılacağını (`comparable()`) belirler. Bu, Şablon Metot (Template Method) desenidir. İfadelerde noktalama önemsizdir: “Nasılsın?” = “nasılsın”.
- `Question` sınıfından beş soru türü türer: `FlashcardQuestion`, `MultipleChoiceQuestion`, `TrueFalseQuestion` ve `TypedQuestion` üzerinden `TranslationQuestion`, `FillBlankQuestion`.
- Arayüzde `PictureFlashcard extends Flashcard`; `DesktopApplication` ise JavaFX’in `Application` sınıfını genişletip `start()` ve `stop()` metotlarını yeniden tanımlar.
- `LingoCollation`, SQLite kütüphanesindeki `Collation` sınıfını genişletir; böylece sıralamada `ç`, `c` harfinden sonra gelir.

### Çok Biçimlilik (Polymorphism)

Servis yalnızca şunu yazar:

```
Question question = composer.restore(step.type(), item, step.content(), track.details().languages());
Rating rating = question.rate(text);   // doğru metodu Java çalışma anında seçer
```

| Sınıf | `rate()` ne yapar |
|---|---|
| `MultipleChoiceQuestion`, `TranslationQuestion`, `FillBlankQuestion` | Doğru → GOOD, yanlış → AGAIN (`Question` içindeki ortak davranış) |
| `TrueFalseQuestion` | Doğru cevap yalnızca HARD sayılır, çünkü tahmin edilebilir |
| `FlashcardQuestion` | Kullanıcının kendi seçtiği değerlendirmeyi döndürür |

Yeni bir soru türü eklendiğinde `StudySessionService` değişmez.

### Arayüzler (Interfaces)

- `ReviewSchedulingStrategy`: tek metot, `next(state, rating, now)`. Leitner algoritması `LeitnerReviewStrategy` sınıfındadır; başka bir algoritma servise dokunmadan `LearningConfig` içinde bağlanabilir.
- `QuestionFactory`: her soru türü için bir fabrika (`FlashcardFactory`, `MultipleChoiceFactory`, `TranslationFactory`, `FillBlankFactory`, `TrueFalseFactory`, `PictureCardFactory` ve `PictureChoiceFactory` üzerinden `PictureToWordFactory`, `WordToPictureFactory`).
- Repository arayüzleri: `VocabularyRepository`, `GrammarProgressRepository` … Servis verinin SQLite’ta durduğunu bilmez; gerçek sınıflar `JdbcVocabularyRepository` gibi adlar taşır.
- `SectionPage`: on bir sayfanın ortak arayüzü. `MainWindow` yalnızca `build()` çağırır, hangi sayfayı açtığını bilmez.

### Bileşim (Composition)

`LearningItem` bir `ReviewState` içerir: kelimenin bir tekrar durumu **vardır**, kelime bir tekrar durumu **değildir**. `LearningTrack` → `TrackDetails` → `LanguagePair` ve `TrackGoals` zinciri de bileşimdir; her nesne kendi kurallarını kendisi denetler. `QuestionComposer`, bütün fabrikaları bir `Map<QuestionType, QuestionFactory>` içinde tutar, bu yüzden türlere göre `switch` gerekmez.

### Bağımlılık Enjeksiyonu (Dependency Injection)

`StudySessionService` ihtiyaç duyduğu nesneleri kendisi oluşturmaz; Spring onları kurucu metotla verir:

```
StudySessionService(StudySessionRepository sessions, VocabularyRepository vocabulary,
                    LearningTrackService tracks, WordSelectionService words,
                    QuestionComposer composer, ReviewSchedulingStrategy strategy, Clock clock)
```

Bunun yararı testlerde görülür: `Clock` dışarıdan geldiği için testler saati durdurup ileri alabilir ve bir kelimenin 27 günlük yolunu bir anda deneyebilir.

### Diğer kavramlar ve desenler

| Kavram | Projedeki yeri |
|---|---|
| Strateji deseni | `ReviewSchedulingStrategy` → `LeitnerReviewStrategy` |
| Fabrika deseni | `QuestionFactory` uygulamaları, `QuestionComposer` |
| Şablon metot | `LearningItem.accepts()`, `PictureChoiceFactory` |
| Repository deseni | `repository` paketi |
| Mühürlü arayüz (sealed) | `GrammarPlace`: Dil Bilgisi bölümünün beş ekranı, beş `record` |
| Aşırı yükleme (overload) | `LingoSqliteDataSource.getConnection()` ve `getConnection(username, password)` |
| Değişmez nesneler | `LessonProgress.after()`, `CourseState.startingAt()` yeni nesne döndürür |

## 7. Veritabanı Tasarımı

Veritabanı SQLite’tır ve 15 tablodan oluşur. Tablolar `STRICT` modundadır: bir sütuna yanlış türde değer yazılamaz. Yabancı anahtarlar her bağlantıda açılır.

<figure class="diagram">
<img src="diagrams/erd.svg" alt="ER diyagramı">
<figcaption>Şekil 3. Varlık-ilişki diyagramı (ERD): 15 tablo ve aralarındaki ilişkiler</figcaption>
</figure>

| Tablo | Görevi |
|---|---|
| `languages` | Dil listesi: kod, Türkçe ve kendi dilindeki adı |
| `app_profile` | Tek profil (`CHECK (id = 1)`): ad, ana dil, tema, arayüz dili, “hareketi azalt” |
| `learning_tracks` | Dil çiftleri: ad, açıklama, günlük hedef, yeni kelime sınırı, etkin/arşiv |
| `categories` | İz içindeki kategoriler; renk ve görsel |
| `vocabulary_items` | Kelimeler ve ifadeler: çeviri, okunuş, IPA, tür, CEFR seviyesi, örnek, not, görsel |
| `review_progress` | Leitner kutusu (1–5) ve tekrar tarihi; her kelime için tek satır |
| `study_sessions`, `session_answers` | Çalışma oturumları ve her sorunun cevabı |
| `achievements`, `earned_achievements` | 12 başarının koşulu (gösterge ve eşik) ve kazanılanlar |
| `own_pictures` | Kullanıcının kendi dosyasından eklediği görseller, veritabanının içinde |
| `grammar_course_state`, `grammar_lesson_progress`, `grammar_attempts`, `grammar_answers` | Dil bilgisi kursundaki yer, ders sonuçları, denemeler ve cevaplar |

### Veritabanının kendisinin koruduğu kurallar

- Aynı izde aynı kelime iki kez olamaz: `UNIQUE (track_id, term_normalized)`.
- Yalnızca bir iz etkin olabilir: kısmi benzersiz indeks `ux_one_active_track`.
- Kelimenin kategorisi aynı izden olmalıdır: bileşik yabancı anahtar `(category_id, track_id)`.
- Kutu 1–5 arasındadır; tür, seviye, değerlendirme ve soru türü yalnızca listeden seçilir (`CHECK`).
- Geçmişi olan bir iz silinemez, yalnızca arşivlenebilir (yabancı anahtarlarda `CASCADE` yok).
- Görsel alanına yalnızca proje içi kısa anahtar yazılabilir: `C:\photo.png`, `../secret` ya da `https://…` kabul edilmez.

Şemada toplam 59 `CHECK` ve 17 yabancı anahtar vardır.

### Göçler (migrations)

Şema numaralı SQL dosyalarıyla adım adım kurulur: `V1__initial_schema.sql`, `V2__languages.sql`, `V3__interface_language.sql`, `V4__achievements.sql`, `V5__visual_dictionary.sql`, `V6__own_pictures.sql`, `V7__reduced_motion.sql`, `V8__grammar_academy.sql`. Son uygulanan göçün numarası SQLite’ın kendi `PRAGMA user_version` değerinde durur. `SchemaMigrator` her göçü ayrı bir transaction içinde çalıştırır ve numarayı aynı transaction içinde günceller; hata olursa göç geri alınır. Eski bir veritabanı açıldığında eksik göçler sırayla uygulanır ve veriler korunur. Bu, `SchemaUpgradeTest` ile denenir.

### Neden MySQL değil SQLite?

| Ölçüt | SQLite | MySQL |
|---|---|---|
| Kurulum | Kurulum yok, kütüphane programın içinde | Ayrı bir sunucu kurulmalı ve çalışıyor olmalı |
| Kullanıcı sayısı | Tek kullanıcılı masaüstü programı için yeterli | Çok kullanıcılı sunucu sistemleri için tasarlanmış |
| Yedek | Tek dosya; yedek de tek dosya | Döküm (dump) ve sunucu araçları gerekir |
| İnternet ve ağ | Gerekmez, port açmaz | Ağ bağlantısı ve kullanıcı/şifre yönetimi gerekir |
| Bütünlük | Transaction, yabancı anahtar, `CHECK`, `STRICT` tablolar | Benzer özellikler |

LingoTrack tek kişinin bilgisayarında, internetsiz çalışan bir programdır. Bu durumda ayrı bir veritabanı sunucusu yalnızca kurulum zorluğu ve güvenlik yükü getirirdi. SQLite aynı güvenceleri (transaction, kısıtlar) tek dosyada sağlar.

Türkçeye özgü bir sorun da çözüldü: SQLite, `İ/i` ve `I/ı` harflerini doğru karşılaştırmaz. Bu yüzden metinler Java’da, her dilin kendi kuralıyla normalleştirilir (`TextNormalizer`) ve sıralama için `LingoCollation` kullanılır.

## 8. Kullanıcı Profili ve Dil Öğrenme İzleri

İlk açılışta kullanıcı kısa bir tanışma ekranından geçer: adını, ana dilini, arayüz dilini ve temayı seçer ya da “Örnek kelimelerle başla” diyerek hazır koleksiyonla başlar. Profil tek satırlık `app_profile` tablosunda durur.

Bir **öğrenme izi** (`LearningTrack`), bir dil çiftidir: örneğin “Türkçe → İngilizce”. Her izin kendi kelimeleri, kategorileri, günlük hedefi, yeni kelime sınırı ve dil bilgisi ilerlemesi vardır. Bir anda yalnızca bir iz etkindir; diğer izler bekler veya arşivlenir. Kelimesi ya da geçmişi olan bir iz silinemez, yalnızca arşivlenebilir. Böylece öğrenme geçmişi kaybolmaz.

**Dillerim** sayfasında izler eklenir, düzenlenir, etkinleştirilir ve arşivlenir. Hazır koleksiyonlar (`LanguagePackService`) yeni bir izi tek adımda doldurur: Türkçe 128, Rusça 128 ve İngilizce 127 kelime ve ifade.

## 9. Kelime Yönetimi

**Kelimelerim** sayfası bir izdeki bütün kelimeleri ve ifadeleri gösterir. Arama, kategori, seviye, durum ve favori filtreleri vardır.

Bir kayıt (`vocabulary_items`) şunları tutar: kelime veya ifade, çeviri (birden çok anlam `;` ile ayrılır), okunuş, IPA, kelime türü (yalnızca kelimelerde), CEFR seviyesi, örnek cümle ve çevirisi, not, görsel ve favori işareti. Silmek yerine arşivlemek önerilir: arşivlenen kelime tekrarlardan çıkar, ilerlemesi saklanır.

- **Çift kayıt engeli.** “кот” varken “КОТ” eklenemez: karşılaştırma, dile göre normalleştirilmiş metinle yapılır.
- **Kategoriler.** Her izin kendi kategorileri vardır; renk ve görsel seçilebilir. Bir kategori silinirse kelimeleri silinmez, kategorisiz kalır.
- **CSV.** Kelimeler CSV olarak dışa aktarılır ve içe alınır. İçe aktarma sonunda bir rapor çıkar: eklenen, zaten var olan ve hatalı satırlar.

<div class="two">
<figure><img src="../images/kelime-ayrintilari.webp" alt="Kelime ayrıntıları"><figcaption>Şekil 4. Kelime ayrıntıları: görsel, okunuş, örnek cümle</figcaption></figure>
<figure><img src="../images/kelime-karti.webp" alt="Kelime kartı"><figcaption>Şekil 5. Kelime kartının arka yüzü</figcaption></figure>
</div>

## 10. Görsel Sözlük

**Görsel Sözlük**, hazır koleksiyonlardaki 383 kelimeyi resimli kartlar olarak gösterir. Dil, kategori, tür ve CEFR seviyesine göre filtrelenir ve sayfalara bölünür. Bir karta tıklanınca büyük kart açılır: görsel, okunuş, fonetik yazım, seviye ve örnek cümle.

Her kelimenin **kendi** görseli vardır. Kategori görseli hiçbir zaman bir kelimenin görseli yerine geçmez; bu kural `ItemDetails`, `VocabularyService` ve veritabanındaki `CHECK` ile üç yerde korunur. Kullanıcı kendi kelimesine kendi dosyasından görsel ekleyebilir; görsel 800 piksele küçültülür ve `own_pictures` tablosunda saklanır, böylece yedek tek dosya olarak kalır.

Resimli çalışma türleri: **Resimden kelime** (görsel ve dört kelime), **Kelimeden resim** (kelime ve dört görsel), **Resimli kartlar** ve **Resimlerle tekrar**.

<figure><img src="../images/visual-dictionary-screen.webp" alt="Görsel Sözlük"><figcaption>Şekil 6. Görsel Sözlük: resimli kartlar ve filtreler</figcaption></figure>

## 11. Dil Bilgisi Akademisi

**Dil Bilgisi** bölümü, kelime çalışmasının yanında sıralı bir dil bilgisi kursu sunar. Üç kurs vardır: Türkçe, İngilizce ve Rusça. Her kursta A1, A2, B1 ve B2 seviyeleri, her seviyede 8 ders bulunur: toplam **96 ders** ve **576 alıştırma**.

| Kurs | Öğretilen dil | Açıklamaların dili | Örnek konular |
|---|---|---|---|
| `grammar/tr` | Türkçe | İngilizce, Rusça | Ünlü uyumu, ekler, haller, sıfat-fiiller |
| `grammar/en` | İngilizce | Türkçe, Rusça | Zamanlar, kip fiilleri, koşul cümleleri, edilgen |
| `grammar/ru` | Rusça | Türkçe, İngilizce | Haller, fiil görünüşü, hareket fiilleri |

Kullanıcı üç yoldan başlar: **Sıfırdan başla** (A1’in ilk dersi), **Seviyeni seç** veya **Seviye testi** (her seviyeden 4, toplam 16 soru; sonuç yalnızca öneridir). Bir derste amaç, açıklama, yapı, biçimler tablosu, çevirili örnekler, sık yapılan hatalar ve özet vardır. Ardından beş türde 6 alıştırma gelir: seçme, boşluk doldurma, cümle kurma, hata düzeltme ve çeviri. %70 ve üzeri doğru cevapla ders tamamlanır.

Ders içerikleri programın içindeki JSON dosyalarındadır (yalnızca okunur); SQLite’a yalnızca kullanıcının yaptıkları yazılır. Her cevap hemen kaydedilir: program kapatılsa bile alıştırma kaldığı yerden devam eder. Dil bilgisi ilerlemesi kelime istatistiğinden ayrı tutulur.

<div class="two">
<figure><img src="../images/dil-bilgisi-harita.webp" alt="Ders haritası"><figcaption>Şekil 7. A1 seviyesinin ders haritası (koyu tema)</figcaption></figure>
<figure><img src="../images/dil-bilgisi-ders.webp" alt="Ders"><figcaption>Şekil 8. Ders: kural, yapı ve biçimler tablosu</figcaption></figure>
</div>

## 12. Flashcard Sistemi

**Kelime Kartları** bölümünde ön yüzde kelime (veya çeviri ya da görsel) görünür. Kullanıcı kartı çevirir ve ne kadar hatırladığını kendisi seçer: **Tekrar** (AGAIN), **Zor** (HARD), **İyi** (GOOD), **Kolay** (EASY). Bu değerlendirme doğrudan Leitner kutusunu değiştirir.

- Klavye ile çalışılabilir: boşluk veya Enter kartı çevirir, 1–4 değerlendirmeyi seçer, Esc oturumu kapatır.
- Oturumun soruları başlangıçta oluşturulur ve cevapsız olarak `session_answers` tablosuna yazılır. Program oturumun ortasında kapanırsa, Genel Bakış aynı sorudan devam etmeyi önerir.
- Kartlar teknik olarak da bir sorudur: `FlashcardQuestion`. Böylece kartlar ve testler aynı yoldan geçer.

## 13. Quiz ve Alıştırmalar

**Alıştırma** bölümünde yedi soru türü ve bunların karışımı vardır:

| Tür | Ne sorulur | Sınıflar |
|---|---|---|
| Resimden kelime | Görsel ve dört kelime | `PictureToWordFactory` → `MultipleChoiceQuestion` |
| Kelimeden resim | Kelime ve dört görsel | `WordToPictureFactory` → `MultipleChoiceQuestion` |
| Çeviriyi seç / Kelimeyi seç | İki yönde çoktan seçmeli | `MultipleChoiceFactory` → `MultipleChoiceQuestion` |
| Çeviriyi yaz | Çeviri klavyeyle yazılır | `TranslationFactory` → `TranslationQuestion` |
| Boşluk doldurma | Örnek cümledeki eksik kelime | `FillBlankFactory` → `FillBlankQuestion` |
| Doğru / Yanlış | Verilen çeviri doğru mu | `TrueFalseFactory` → `TrueFalseQuestion` |
| Karışık | Yukarıdakilerin karışımı | `QuestionComposer` |

Kelimeler `WordSelector` ile seçilir: önce tekrar zamanı gelenler, sonra bilinen diğerleri, sonra yeni kelimeler. Yanlış seçenekler mümkünse başka kategorilerden alınır, böylece elmanın yanında neredeyse aynı görünen armut çıkmaz. Ekran doğru cevabı soru sırasında almaz; cevabı servis denetler. Bir cevap için süre en fazla 60 saniye sayılır, unutulan açık pencere istatistiği bozmaz.

<div class="two">
<figure><img src="../images/resimden-kelime.webp" alt="Resimden kelime"><figcaption>Şekil 9. Resimden kelime sorusu</figcaption></figure>
<figure><img src="../images/kelimeden-resim.webp" alt="Kelimeden resim"><figcaption>Şekil 10. Kelimeden resim sorusu</figcaption></figure>
</div>

## 14. Leitner Tekrar Sistemi

Her kelime beş kutudan birindedir. Kutu numarası ne kadar büyükse kelime o kadar seyrek sorulur. Aralıklar `application.properties` içinde durur: `lingotrack.review.days-by-box=1,2,4,7,14`.

| Değerlendirme | Kutu | Bir sonraki gösterim |
|---|---|---|
| AGAIN (Tekrar) | 1. kutuya döner | 10 dakika sonra |
| HARD (Zor) | değişmez | aralığın yarısı, en az 1 gün: 1, 1, 2, 3 veya 7 gün |
| GOOD (İyi) | bir üst kutu, en fazla 5 | yeni kutunun tam aralığı |
| EASY (Kolay) | iki üst kutu, en fazla 5 | yeni kutunun tam aralığı |

Testte doğru cevap GOOD, yanlış cevap AGAIN sayılır; Doğru/Yanlış sorusundaki doğru cevap ise yalnızca HARD sayılır. Ek kurallar:

- Zamanından önce tekrar edilen kelime yerinden oynamaz; yalnızca AGAIN her zaman etkilidir.
- Gün sayısıyla verilen tarih, yerel günün başında gelir: akşam tekrar edilen kelime ertesi sabah hazırdır.
- 5. kutuda ve zamanında GOOD veya EASY alan kelime **öğrenilmiş** sayılır. En hızlı yol 18 günde 3 cevap, yalnızca GOOD ile 27 günde 5 cevaptır.

**Tekrar Planı** sayfası beş kutuyu ve önümüzdeki günlerin yükünü gösterir.

<figure><img src="../images/tekrar-plani.webp" alt="Tekrar planı"><figcaption>Şekil 11. Tekrar Planı: beş kutu ve önümüzdeki günler</figcaption></figure>

## 15. İstatistikler ve Başarımlar

**İlerlemem** sayfası şunları gösterir: günlük hedef (cevap sayısı), üst üste çalışılan günler, doğruluk oranı, son yedi günün grafiği, öğrenilen kelimeler ve **12 başarı**. Başarıların koşulları (gösterge ve eşik) `achievements` tablosunda veri olarak durur; her başarı için ayrı bir sınıf yazılmadı, çünkü yalnızca gösterge ve eşikleri farklıdır. Kazanılan başarı `earned_achievements` tablosuna bir kez yazılır (bileşik birincil anahtar).

Yalnızca AGAIN, geçmişte yanlış cevap sayılır. Tarih sınırlarını SQL değil Java hesaplar: İstanbul’da 21 Aralık gece yarısı, veritabanında `2026-12-20T21:00:00Z` olarak durur; SQL’in `date()` fonksiyonu burada bir gün yanılırdı.

<figure><img src="../images/ilerlemem.webp" alt="İlerlemem"><figcaption>Şekil 12. İlerlemem: doğruluk, son yedi gün ve başarılar</figcaption></figure>

## 16. Kullanıcı Arayüzü

Arayüz JavaFX ile yazıldı. Görünüm üç CSS dosyasındadır (`theme.css`, `controls.css`, `pages.css`); renkler mavi, mor ve nane yeşili tonlarından oluşur. Yazı tipi Manrope ve simgeler Phosphor’dur; ikisi de programın içindedir, internetten yüklenmez.

- **Açık ve koyu tema.** Tema değişince sayfa yeniden kurulur, yazılan metin kaybolmaz.
- **Üç arayüz dili.** Bütün metinler `tr.properties`, `en.properties` ve `ru.properties` dosyalarındadır. Dil **Ayarlar** sayfasından anında değiştirilir.
- **Hareket.** Geçişler 120, 180 ve 260 ms sürer, sıçrama yoktur. **Hareketi azalt** ayarı açıkken her şey hemen yerine gelir.
- **Yumuşak kaydırma.** Fare tekerleği sayfayı akıcı biçimde kaydırır (`SmoothScroll`); dokunmatik yüzey sayfayı olduğu gibi hemen kaydırır. İç içe alanlarda önce içteki alan kayar.
- **Küçük ekranlar.** `SmallScreensTest`, 900 × 520’den 1920 × 1000’e dört pencere boyutunda, üç dilde, yazıların kesilmediğini denetler.
- **Uzun işler arka planda.** Görseller üç arka plan iş parçacığında açılır; görsel önbelleği 96 MB ile sınırlıdır. Pencere donmaz.

<div class="two">
<figure><img src="../images/dil-bilgisi-alistirma.webp" alt="Alıştırma"><figcaption>Şekil 13. Dil bilgisi alıştırması: doğru cevap ve kısa açıklama</figcaption></figure>
<figure><img src="../images/genel-bakis.webp" alt="Genel Bakış"><figcaption>Şekil 14. Genel Bakış: Leitner rafı, günlük hedef, kelime sayıları</figcaption></figure>
</div>

## 17. Yapay Zekâ Destekli Görseller

Programdaki **427 görselin** hepsi, bu projenin geliştirildiği bilgisayarda yerel olarak çalışan **FLUX.2 [klein] 4B** modeliyle üretildi (lisans: Apache 2.0). İnternetten hiçbir görsel indirilmedi; ücretli bir hizmet kullanılmadı.

| Klasör | Sayı | Boyut | Kullanıldığı yer |
|---|---|---|---|
| `core/` | 8 | 800×800, 1280×720, 1024×768 | Karşılama, boş sayfalar, başarılar |
| `categories/` | 20 | 800×600 | Yalnızca kategoriler |
| `vocabulary/` | 16 | 640×640 | Kullanıcının kendi kelimeleri için seçilebilir görseller |
| `vocabulary/tr/`, `ru/`, `en/` | 128 + 128 + 127 | 640×640 | Hazır koleksiyonlar, Görsel Sözlük, resimli sorular |

Görseller WebP biçimindedir ve hepsi birlikte 5,6 MB tutar. Her görselin kaynağı, lisansı ve boyutu `assets/images/manifest.tsv` dosyasında yazılıdır. Veritabanında dosya yolu değil kısa bir anahtar durur (`vocabulary/tr/kitap`); böylece dosya biçimi veriye dokunmadan değiştirilebilir. Görsellerin varlığı, boyutu ve yeri `ImageCatalogTest` ile denetlenir.

## 18. Güvenlik ve Veri Bütünlüğü

- **Transaction.** Bir cevap, kutu güncellemesi olmadan kaydedilemez; kelime ve ilerlemesi aynı transaction içinde oluşturulur. Hata olursa her şey geri alınır.
- **Çift cevap koruması.** `UPDATE … WHERE … AND answered_at IS NULL`: aynı soruya ikinci cevap `ANSWER_ALREADY_GIVEN` hatasıyla reddedilir.
- **Veritabanı kısıtları.** 59 `CHECK`, 17 yabancı anahtar, benzersiz indeksler ve `STRICT` tablolar; kod hatası olsa bile bozuk veri yazılamaz.
- **SQL enjeksiyonu yok.** Bütün sorgular parametrelidir (`JdbcClient`).
- **Göçler.** Her göç ayrı bir transaction’dır; eski veritabanı verileri korunarak güncellenir.
- **Yedek alma ve geri yükleme.** Yedek, SQLite’ın yedekleme API’si ile alınır. Geri yüklemeden önce dosya denetlenir (`integrity_check`, sürüm, gerekli tablolar); mevcut veriler önce `data/backups` klasörüne kopyalanır. Kullanılamaz bir dosya hiçbir şeyi değiştirmez.
- **Dosya yolları.** CSV ve görseller yalnızca kullanıcının sistem penceresinde seçtiği dosyalardan okunur; veritabanına dış yol ya da internet adresi yazılamaz.
- **Ağ yok.** Program port açmaz ve internete bağlanmaz. Şifre ya da gizli anahtar tutulmaz.
- **Demo modu.** `demo.cmd` ayrı bir veritabanı (`data/demo.db`) kullanır; kullanıcının kendi verilerine dokunmaz.

## 19. Test ve Kalite Kontrolü

Son tam derleme 21.12.2026’da `build.cmd` (içinde `mvnw clean verify`) ile yapıldı:

<div class="stat-row">
<div class="stat"><b>829</b><span>test, 0 hata, 0 atlanan</span></div>
<div class="stat"><b>%93,6</b><span>satır kapsamı (JaCoCo)</span></div>
<div class="stat"><b>%80</b><span>zorunlu en düşük kapsam, sağlandı</span></div>
<div class="stat"><b>JDK 25.0.5</b><span>testlerin çalıştığı Java</span></div>
</div>

| Grup | Test | Ne denetler |
|---|---|---|
| Kurallar (saf Java) | 289 | Leitner, sorular, metin karşılaştırma, dil bilgisi içeriği, mimari kuralları, kaydırma hesabı |
| Veritabanı ve servisler | 344 | Geçici bir dosyada gerçek SQLite: kısıtlar, göçler, CSV, yedek, demo verisi |
| JavaFX penceresi | 196 | Gerçek pencerede sayfalar, oturumlar, temalar, diller, küçük ekranlar, kaydırma |

Testlerin gerçekten hata yakaladığını görmek için kod 56 farklı yerde bilerek bozuldu; kaçan hatalar için yeni testler yazıldı.

**Elle yapılan denetimler.** Program, Windows’un UI Automation arayüzüyle yönetilen bir betikle 30 adımlık bir öğrenme senaryosunda baştan sona denendi: profil, kelime ekleme, kendi görseli, kartlar, testler, tema ve dil değişimi, CSV, yedek ve geri yükleme. `LingoTrack.exe` paketi, kullanıcı veritabanının **kopyası** üzerinde açıldı; on bir bölümün hepsi açıldı ve veritabanı sürüm 7’den 8’e kayıpsız güncellendi.

**Açıkça belirtilmesi gerekenler:**

- Testler JDK 25.0.5 ile çalıştı; hedef sürüm Java 21’dir, gerçek bir JDK 21 üzerinde denenmedi.
- Program başka bir bilgisayarda denenmedi.
- Elle denetimler betikle yapıldı; fare tekerleği gerçek bir fareyle değil, Windows’un tekerlek mesajlarıyla denendi.
- Üç tam derlemeden birinde, kaydırmayla ilgisi olmayan eski bir pencere testi bir kez başarısız oldu ve tek başına çalıştırıldığında geçti. Bu durum test belgelerinde not edildi.

## 20. Kurulum ve Çalıştırma

**Hazır Windows programı.** `package.cmd` komutu `dist\LingoTrack` klasörünü oluşturur (yaklaşık 148 MB). İçinde `LingoTrack.exe` ve kendi Java ortamı vardır, bilgisayarda Java kurulu olması gerekmez.

1. `dist\LingoTrack` klasörünü yolunda yalnızca Latin harfleri bulunan bir yere kopyala, örneğin `C:\LingoTrack`.
2. `LingoTrack.exe` dosyasını aç. İlk açılışta tanışma ekranı gelir.
3. Veriler `C:\LingoTrack\data\lingotrack.db` dosyasına, günlük kayıtları `logs` klasörüne yazılır.

::: dikkat Önemli
Klasörün yolunda Windows kod sayfasında olmayan bir harf varsa (örneğin Rusça Windows’ta `ı`), `LingoTrack.exe` açılmaz: içindeki Java kendi kütüphanesini bu yoldan yükleyemez. Klasörün kısa adı da işe yaramaz. Bu yüzden program `C:\LingoTrack` gibi bir klasörden çalıştırılmalıdır. Türkçe Windows’ta bu sorun beklenmez.
:::

**Kaynak koddan.** Gerekli olan: JDK 21 veya daha yenisi. Maven kurmak gerekmez.

| Komut | Ne yapar |
|---|---|
| `build.cmd` | Derler, bütün testleri çalıştırır, kapsamı denetler |
| `start.cmd` | Programı kendi veritabanıyla açar |
| `demo.cmd` | Örnek verilerle açar (`data\demo.db`); `demo.cmd yeni` verileri bugüne göre yeniden hazırlar |
| `package.cmd` | `dist\LingoTrack` Windows paketini oluşturur |

## 21. Projenin Genel Değerlendirmesi

LingoTrack, ders kapsamında istenen bir kelime takip sisteminin ötesine geçip tam bir öğrenme aracına dönüştü: üç dil için hazır, resimli kelime koleksiyonları; Leitner sistemiyle çalışan kartlar ve yedi soru türü; 96 derslik bir dil bilgisi kursu; istatistikler ve başarılar. Kod, nesne tabanlı programlamanın kavramlarını gerçek ihtiyaçlar üzerinden gösterir: soyut sınıflar ve kalıtım cevap denetimini, çok biçimlilik soru türlerini, arayüzler algoritmayı ve veri erişimini, bileşim ve bağımlılık enjeksiyonu nesnelerin ilişkisini düzenler.

Güçlü yanlar: katmanlar arasında net sınırlar (testle denetlenir), veritabanı düzeyinde korunan kurallar, 829 otomatik test ve internet gerektirmeyen tek dosyalı veri saklama.

Bilinen sınırlar: program yalnızca bir Windows bilgisayarda denendi; gerçek JDK 21 ile denenmedi; dil bilgisi derslerinin metinleri yapay zekâ yardımıyla yazıldı ve otomatik olarak denetlendi, ancak bir ana dil konuşuru ya da öğretmen tarafından okunmadı; paketlenmiş program yolunda bazı harfler bulunan klasörlerden açılmıyor.

Geliştirme fikirleri:

- Derslerin ve örnek cümlelerin ana dil konuşurlarınca gözden geçirilmesi.
- Kelimelerin sesli okunuşu (çevrimdışı bir ses motoruyla).
- Başka bir bilgisayarda ve gerçek Java 21 ile deneme; gerekirse Windows yükleyicisi.
- İsteğe bağlı olarak cihazlar arası yedek eşitleme (şu an bilerek yok: program çevrimdışıdır).

::: not Kaynaklar
Spring Boot, OpenJFX, sqlite-jdbc, HikariCP, Jackson, Apache Commons CSV, TwelveMonkeys ImageIO, JUnit, AssertJ, Mockito, JaCoCo · Manrope yazı tipi (SIL OFL 1.1), Phosphor simgeleri (MIT) · Görseller: FLUX.2 [klein] 4B (Apache 2.0) · Kod, testler ve belgeler hazırlanırken yapay zekâ yardımcısı Claude kullanıldı.
:::
