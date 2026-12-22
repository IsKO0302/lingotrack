<div align="center">

<img src="docs/images/logo.png" width="96" alt="LingoTrack simgesi">

# LingoTrack

### Learn. Remember. Improve.

**Yabancı Dil Öğrenme ve Kelime Gelişim Takip Sistemi**
<br>Nesne Tabanlı Programlama dersi final projesi

![Java 21](https://img.shields.io/badge/Java-21-4F6BED)
![JavaFX 21](https://img.shields.io/badge/JavaFX-21-7C6BEA)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4-3F9E6E)
![SQLite](https://img.shields.io/badge/SQLite-yerel-3B7EA1)
![829 test](https://img.shields.io/badge/test-829-2E9E7A)
![Windows](https://img.shields.io/badge/platform-Windows-5B6475)

[Özellikler](#özellikler) · [Çalıştırma](#çalıştırma-windows) · [Teknolojiler](#kullanılan-teknolojiler) · [Proje yapısı](#proje-yapısı) · [Belgeler](#belgeler)

</div>

LingoTrack, öğrendiğin kelimeleri unutmadan önce sana yeniden soran bir masaüstü programıdır. Kelimelerini eklersin, kartlarla ve testlerle çalışırsın. Her kelimenin ne zaman tekrar edileceğini program hesaplar.

> **In English:** LingoTrack is an offline desktop app for learning Turkish, English and Russian: 383 illustrated words, 96 grammar lessons and spaced repetition with the Leitner system. Built with Java, JavaFX, Spring Boot and SQLite. The interface is available in all three languages.

![Genel Bakış: Leitner rafı, günlük hedef ve kelime sayıları](docs/images/genel-bakis.webp)

| Kelime kartı | Tekrar planı | İlerleme |
|---|---|---|
| ![Kelime kartının arka yüzü](docs/images/kelime-karti.webp) | ![Beş kutu ve önümüzdeki günler](docs/images/tekrar-plani.webp) | ![Doğruluk, son yedi gün ve başarılar](docs/images/ilerlemem.webp) |

## Görsel Sözlük

Üç dilin her biri için hazır bir koleksiyon var: 128 Türkçe, 128 Rusça ve 127 İngilizce kelime ve ifade. Her kelimenin kendi resmi, okunuşu, fonetik yazımı, seviyesi ve örnek cümlesi bulunur.

![Görsel Sözlük sayfası: resimli kelime kartları ve filtreler](docs/images/visual-dictionary-screen.webp)

| Kelime ayrıntıları | Resimden kelime | Kelimeden resim |
|---|---|---|
| ![Büyük kart: resim, okunuş, örnek cümle](docs/images/kelime-ayrintilari.webp) | ![Resme bakıp doğru kelimeyi seçme](docs/images/resimden-kelime.webp) | ![Kelimeye bakıp doğru resmi seçme](docs/images/kelimeden-resim.webp) |

| Türkçe koleksiyon | Rusça koleksiyon | İngilizce koleksiyon |
|---|---|---|
| ![Türkçe koleksiyondan resimler](docs/images/visual-library-tr.webp) | ![Rusça koleksiyondan resimler](docs/images/visual-library-ru.webp) | ![İngilizce koleksiyondan resimler](docs/images/visual-library-en.webp) |

## Dil Bilgisi Akademisi

Her dil için A1’den B2’ye 32 ders: kural, örnekler, tablolar ve alıştırmalar.

| Dil Bilgisi: ders haritası | Ders | Alıştırma |
|---|---|---|
| ![A1 seviyesinin sekiz dersi kart olarak, koyu tema](docs/images/dil-bilgisi-harita.webp) | ![Rusça dersi: kural, yapı ve biçimler tablosu](docs/images/dil-bilgisi-ders.webp) | ![Doğru cevap ve kısa açıklama](docs/images/dil-bilgisi-alistirma.webp) |

Ekran görüntülerindeki sayılar `demo.cmd` ile oluşturulan örnek verilerdir.

## Özellikler

- **Birden çok dil:** her dil çiftinin kendi kelimeleri, hedefi ve istatistiği var.
- **Görsel Sözlük:** üç dilde 383 resimli kelime ve ifade; kategori, tür, CEFR seviyesi ve duruma göre filtre.
- **Kelimelerim:** kendi kelimelerin ve ifadelerin, okunuş, örnek cümle, kategori, arama. Her kelimenin kendi görseli olur: kütüphaneden ya da kendi dosyandan.
- **Kelime kartları:** ön yüzde kelime, çeviri veya resim. Kartı çevir, ne kadar hatırladığını seç.
- **Test:** resimden kelime, kelimeden resim, çeviriyi veya kelimeyi seçme, çeviriyi yazma, boşluk doldurma, doğru/yanlış ve karışık.
- **Leitner sistemi:** beş kutu, 1, 2, 4, 7 ve 14 gün aralıklar. Tekrar kartlarla, resimlerle veya testle yapılabilir.
- **Dil Bilgisi Akademisi:** Türkçe, İngilizce ve Rusça için A1’den B2’ye 96 ders ve 576 alıştırma (seçme, boşluk doldurma, cümle kurma, hata düzeltme, çeviri). Sıfırdan başla, seviyeni seç ya da seviye testi yap; ilerleme her dil için ayrı kaydedilir.
- **İstatistik:** günlük hedef, üst üste çalışılan günler, doğruluk oranı, son yedi gün, 12 başarı.
- **Veriler:** CSV ile içe ve dışa aktarma, yedek alma ve geri yükleme.
- **Görünüm:** açık ve koyu tema; Türkçe, İngilizce ve Rusça arayüz; fare tekerleğiyle yumuşak kaydırma ("Hareketi azalt" açıkken animasyonsuz).

Program internete bağlanmaz. Bütün veriler bilgisayardaki tek bir SQLite dosyasında durur.

## Çalıştırma (Windows)

**Hazır program:** [LingoTrack-Windows-x64.zip](https://github.com/IsKO0302/lingotrack/releases/latest) dosyasını indir, aç ve `LingoTrack.exe` dosyasını çalıştır. Java gerekmez.

**Kaynak koddan:** gerekli olan: [JDK 21 veya daha yenisi](https://adoptium.net). Kod Java 21 seviyesinde derlenir (`release 21`); testler yalnızca JDK 25 ile çalıştırıldı, JDK 21 ile denenmedi. Maven kurmak gerekmez. İlk derlemede kütüphaneler indirilir, bu yüzden bir kez internet gerekir.

| Dosya | Ne yapar? |
|---|---|
| `start.cmd` | Programı açar, gerekiyorsa önce derler |
| `demo.cmd` | Programı örnek verilerle açar. Kendi kelimelerin ayrı dosyada kalır |
| `build.cmd` | Programı derler ve bütün testleri çalıştırır |
| `package.cmd` | Java kurulu olmayan bilgisayarda da çalışan `dist\LingoTrack\LingoTrack.exe` dosyasını oluşturur |

Dosyaya çift tıklamak yeterlidir. Kendi verilerin `data\lingotrack.db`, örnek veriler `data\demo.db` dosyasındadır.

> Klasörün yolunda Windows kod sayfasında olmayan bir harf varsa (örneğin Rusça Windows'ta `ı`), Maven doğrudan çalışmaz. Yukarıdaki dosyalar bu sorunu kendileri çözer. Yalnızca `LingoTrack.exe` böyle bir klasörden açılmaz, çünkü içindeki Java kendi kütüphanelerini bu yoldan yükleyemiyor. Klasörün kısa adı da işe yaramıyor: `dist\LingoTrack` klasörünü örneğin `C:\LingoTrack` olarak kopyala. Türkçe Windows'ta böyle bir sorun beklenmez.

## Kullanılan teknolojiler

| Teknoloji | Görevi |
|---|---|
| Java 21 | Programın tamamı |
| JavaFX 21 | Pencere ve sayfalar |
| SQLite | Veritabanı |
| Jackson | Dil bilgisi derslerini JSON dosyalarından okur |
| Spring Boot 4 | Nesneleri birbirine bağlama, transaction yönetimi. Web sunucusu yoktur |
| JUnit 5, AssertJ | Testler |
| Maven | Derleme |

**Neden SQLite?** Program tek kişinin bilgisayarında çalışır. SQLite ayrı bir sunucu istemez, bütün veriler tek bir dosyada durur ve bu dosyayı kopyalamak yedek almak için yeterlidir. Tablolar, yabancı anahtarlar, kısıtlar ve transaction'lar yine de gerçek bir ilişkisel veritabanındaki gibi çalışır. MySQL kullanılmıyor.

## Proje yapısı

```text
src/main/java/com/lingotrack/
  domain/      kelime, dil, kategori, tekrar durumu
  grammar/     dil bilgisi dersleri, alıştırmalar ve cevap kontrolü
  learning/    soru türleri ve oturum kuralları
  review/      Leitner algoritması
  service/     kullanım senaryoları
  repository/  SQL sorguları
  ui/          JavaFX sayfaları
  config/      veritabanı ve sürüm yönetimi
  demo/        sunum için örnek geçmiş
src/main/resources/
  db/migration/    numaralı SQL dosyaları
  packs/           üç dilin hazır kelimeleri
  grammar/         üç dilin dil bilgisi dersleri (JSON)
  assets/images/   427 görsel ve kaynak listesi
  ui/              renkler, yazı tipi, çeviriler
```

## Belgeler

- [Proje raporu](docs/FINAL_REPORT_TR.md)
- [PDF belgeleri](docs/PDF_DOCUMENTATION.md): proje tanıtımı ve ilk dil bilgisi dersi (bilgisayar ve telefon için), `python tools/pdf/build_pdfs.py` ile `dist/documents` klasörüne üretilir
- Geliştirme belgeleri Rusçadır: [mimari](docs/ARCHITECTURE.md), [veritabanı](docs/DATABASE_DESIGN.md), [ER diyagramı](docs/ERD.md), [nesne tabanlı yapı](docs/OOP_MAPPING.md), [testler](docs/TESTING.md), [son denetim raporu](docs/FINAL_QA_AUDIT.md), [arayüz iyileştirmeleri](docs/UI_POLISH_REPORT.md), [yumuşak kaydırma](docs/SMOOTH_SCROLL_REPORT.md), [kaydırma performansı](docs/PERFORMANCE_OPTIMIZATION_REPORT.md), [kelime koleksiyonları](docs/LANGUAGE_PACKS.md), [dil bilgisi akademisi](docs/GRAMMAR_ACADEMY.md), [dil bilgisi programı](docs/GRAMMAR_CURRICULUM.md), [dil bilgisi kaynakları](docs/GRAMMAR_CONTENT_SOURCES.md), [görseller](docs/ASSET_GENERATION_GUIDE.md)

## Kaynaklar

- Kütüphaneler: [Spring Boot](https://spring.io/projects/spring-boot), [OpenJFX](https://openjfx.io), [sqlite-jdbc](https://github.com/xerial/sqlite-jdbc), [Apache Commons CSV](https://commons.apache.org/proper/commons-csv/), [TwelveMonkeys ImageIO](https://github.com/haraldk/TwelveMonkeys)
- Yazı tipi: Manrope (SIL OFL 1.1). Simgeler: Phosphor (MIT)
- 427 görselin hepsi bu bilgisayarda yapay zekâ modeli [FLUX.2 [klein] 4B](https://huggingface.co/black-forest-labs/FLUX.2-klein-4B) (Apache 2.0) ile üretildi. Liste: [manifest.tsv](src/main/resources/assets/images/manifest.tsv)
- Kod ve belgeler hazırlanırken yapay zekâ yardımcısından (Claude) yararlanıldı.
