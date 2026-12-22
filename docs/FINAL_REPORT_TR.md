# LingoTrack

**Yabancı Dil Öğrenme ve Kelime Gelişim Takip Sistemi**

| | |
|---|---|
| Ders | Nesne Tabanlı Programlama |
| Ad Soyad | *(doldurulacak)* |
| Öğrenci No | *(doldurulacak)* |
| GitHub | *(doldurulacak)* |

## Amaç

Yabancı dil öğrenirken yeni kelimeler çabuk unutulur. LingoTrack, her kelimenin ne zaman tekrar edileceğini hesaplar ve kullanıcıyı kartlarla ve testlerle çalıştırır. Program tek kullanıcı içindir, Windows bilgisayarda internet olmadan çalışır.

## Ne yapabiliyor?

- Birden çok dil çifti, kategoriler, kelimeler ve ifadeler; arama, filtre, görsel ve örnek cümle.
- Görsel Sözlük: Türkçe, Rusça ve İngilizce için 383 resimli kelime ve ifade; kategori, tür ve CEFR seviyesine göre filtre.
- Kelime kartları ve yedi test türü: resimden kelime, kelimeden resim, iki yönde çoktan seçmeli, çeviriyi yazma, boşluk doldurma, doğru/yanlış.
- Leitner sistemi: hatırlanan kelime bir üst kutuya geçer ve 1, 2, 4, 7 veya 14 gün sonra geri gelir. Unutulan kelime ilk kutuya döner.
- Günlük hedef, üst üste çalışılan günler, doğruluk oranı, son yedi gün ve 12 başarı.
- CSV ile içe ve dışa aktarma, yedek alma, açık ve koyu tema, üç arayüz dili.
- Dil Bilgisi Akademisi: Türkçe, İngilizce ve Rusça için A1’den B2’ye 96 ders ve 576 alıştırma. Beş alıştırma türü var: seçme, boşluk doldurma, cümle kurma, hata düzeltme ve çeviri. Kullanıcı sıfırdan başlayabilir, seviyesini seçebilir ya da seviye testi yapabilir. Dil bilgisi ilerlemesi kelime istatistiğinden ayrı kaydedilir.

## Teknolojiler ve yapı

Java 21, JavaFX, SQLite, Spring Boot (yalnızca nesneleri bağlamak ve transaction için), JUnit 5 ve Maven kullanıldı. Program üç katmandan oluşur: arayüz gösterir, servis kuralları uygular, repository veritabanıyla konuşur. Kuralların bulunduğu paketler arayüzü ve SQL'i bilmez. Veritabanında on beş tablo vardır. Dersler JSON dosyalarındadır, ilerleme SQLite'a yazılır. Yapı değişiklikleri numaralı SQL dosyalarıyla yapılır.

## Nesne tabanlı programlama

| Kavram | Projedeki yeri |
|---|---|
| Soyut sınıf ve kalıtım | `WordCard` ve `PhraseCard`, `LearningItem` sınıfından; soru türleri `Question` sınıfından türer |
| Çok biçimlilik | Servis `question.rate(answer)` metodunu çağırır, hangi soru türü olduğunu bilmez |
| Kapsülleme | Alanlar kapalıdır. `ReviewState` geçersiz kutu numarasıyla oluşturulamaz |
| Arayüz | `ReviewSchedulingStrategy` tekrar algoritmasını, `SectionPage` on bir sayfayı ortak hâle getirir |
| Tasarım desenleri | Strateji, fabrika, şablon metot, repository |

## Testler

829 otomatik test var ve hepsi başarılı. Testler kuralları, gerçek SQLite veritabanını (geçici dosyada) ve JavaFX penceresini kontrol eder. Kural, servis ve repository paketlerinde satırların en az %97'si test edildi. Testlerin işe yaradığını görmek için kod 56 farklı yerde bilerek bozuldu. Kaçan hatalar için yeni testler yazıldı, şimdi testler hepsini yakalıyor.

## Karşılaşılan sorunlar

- SQLite, Türkçe `İ` ve `ı` harflerini doğru karşılaştırmıyor. Metinler her dilin kuralına göre Java'da karşılaştırılıyor.
- Maven, yolunda `ı` bulunan klasörde Rusça Windows'ta çalışmıyordu. Başlatma dosyaları klasörün kısa adını kullanarak bunu çözüyor.
- JavaFX, WebP görsellerini açmıyor. Görseller ek bir kütüphaneyle okunuyor.
- JavaFX sayfaları fare tekerleğiyle sıçrayarak kaydırıyordu. Her kaydırma alanına yumuşak kaydırma eklendi: tekerlek sayfayı akıcı taşır, dokunmatik yüzey ise sayfayı olduğu gibi hemen kaydırır. "Hareketi azalt" açıksa sayfa animasyonsuz kayar.
- Paketlenmiş `LingoTrack.exe`, yolunda Windows kod sayfasında olmayan bir harf bulunan klasörden açılmıyor: Java kendi kütüphanesini yükleyemiyor. Program bu yüzden `C:\LingoTrack` gibi bir klasöre kopyalanmalı.
- Yüzlerce görsel pencereyi yavaşlatabilirdi. Yalnızca görünen sayfanın görselleri arka planda açılıyor ve bellek sınırı var.

## Kaynaklar

- Spring Boot, OpenJFX, sqlite-jdbc, Apache Commons CSV, TwelveMonkeys ImageIO, JUnit 5, AssertJ
- Manrope yazı tipi (SIL OFL 1.1), Phosphor simgeleri (MIT)
- Görseller: FLUX.2 [klein] 4B (Apache 2.0), 427 görselin hepsi bu bilgisayarda üretildi
- Kod, testler ve belgeler hazırlanırken yapay zekâ yardımcısı Claude kullanıldı.
