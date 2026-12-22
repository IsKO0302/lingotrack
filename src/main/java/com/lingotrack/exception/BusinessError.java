package com.lingotrack.exception;

/** Every rule the user can break, with the text any interface shows in this case. */
public enum BusinessError {

    PROFILE_NAME_INVALID("Ad 1–40 karakter olmalı."),
    PROFILE_ALREADY_EXISTS("Profil zaten oluşturulmuş."),

    LANGUAGE_UNKNOWN("Bu dil desteklenmiyor."),
    LANGUAGES_SAME("Ana dil ve öğrenilen dil farklı olmalı."),

    TRACK_NAME_INVALID("Parkur adı 1–60 karakter olmalı."),
    TRACK_DESCRIPTION_TOO_LONG("Açıklama en fazla 300 karakter olabilir."),
    TRACK_DAILY_GOAL_INVALID("Günlük hedef 1–200 arasında olmalı."),
    TRACK_NEW_WORD_LIMIT_INVALID("Günlük yeni kelime sınırı 0–100 arasında olmalı."),
    TRACK_PAIR_EXISTS("Bu dil çifti için zaten bir parkurun var."),
    TRACK_PAIR_ARCHIVED("Bu dil çifti arşivde. Oradan geri yükleyebilirsin."),
    TRACK_ARCHIVED("Parkur arşivde. Önce geri yükle."),
    TRACK_LANGUAGES_LOCKED("Kelimesi veya çalışma geçmişi olan bir parkurun dilleri değiştirilemez. "
            + "Yeni bir parkur oluşturabilirsin."),
    TRACK_NOT_EMPTY("Kelimesi veya çalışma geçmişi olan bir parkur silinemez. Arşivleyebilirsin."),
    TRACK_LAST_ONE("Son parkurunu arşivleyemez veya silemezsin. Önce yeni bir parkur ekle."),

    CATEGORY_NAME_INVALID("Kategori adı 1–40 karakter olmalı."),
    CATEGORY_EXISTS("Bu kategori zaten var."),
    CATEGORY_OF_ANOTHER_TRACK("Kategori bu parkura ait değil."),

    WORD_TERM_INVALID("Kelime 1–200 karakter olmalı."),
    WORD_TRANSLATION_INVALID("Çeviri 1–300 karakter olmalı."),
    WORD_TEXT_TOO_LONG("Bu alan en fazla 500 karakter olabilir."),
    WORD_EXAMPLE_MARK_INVALID("Örnekte yalnızca bir [kelime] köşeli parantez içinde olabilir."),
    WORD_EXISTS("Bu kelime zaten var."),
    WORD_ARCHIVED("Bu kelime arşivde. Oradan geri yükleyebilirsin."),

    READY_WORDS_UNAVAILABLE("Bu dil çifti için hazır kelime seti yok."),

    SESSION_SIZE_INVALID("Soru sayısı 1–100 arasında olmalı."),
    SESSION_CATEGORY_MISSING("Bir kategori seç."),
    SESSION_NO_WORDS("Bu seçim için çalışılacak kelime yok."),
    SESSION_MODE_UNAVAILABLE("Bu mod için kelimelerde yeterli bilgi yok. Başka bir mod seç veya kelime ekle."),
    SESSION_FINISHED("Bu çalışma zaten tamamlandı."),
    ANSWER_INVALID("Geçersiz cevap."),
    ANSWER_ALREADY_GIVEN("Bu soru zaten cevaplandı."),
    ANSWER_WORD_GONE("Bu kelime silindi veya arşivlendi, soru atlandı."),

    GRAMMAR_UNAVAILABLE("Bu dil için henüz dil bilgisi kursu yok."),
    GRAMMAR_LESSON_UNKNOWN("Bu ders kursta yok."),
    GRAMMAR_ATTEMPT_FINISHED("Bu alıştırma zaten bitti. Yeniden başlayabilirsin."),

    IMAGE_KEY_INVALID("Görsel anahtarı geçersiz."),
    IMAGE_UNKNOWN("Bu görsel kütüphanede yok."),
    IMAGE_NOT_FOR_WORDS("Kategori görseli bir kelimenin görseli olamaz."),
    IMAGE_IN_USE("Bu görsel başka bir kelimeye ait. Her kelimenin kendi görseli olur."),
    IMAGE_FILE_INVALID("Bu dosya resim olarak açılamadı. PNG, JPG veya WebP seç."),
    IMAGE_FILE_TOO_BIG("Resim çok büyük: en fazla 20 MB ve 50 megapiksel olabilir."),

    FILE_NOT_WRITABLE("Dosya kaydedilemedi. Başka bir programda açık olabilir."),
    IMPORT_FILE_TOO_BIG("Dosya çok büyük: en fazla 2 MB ve 5000 satır olabilir."),
    IMPORT_FILE_UNREADABLE("Dosya okunamadı. Bir CSV tablosu seç."),
    IMPORT_NOT_UTF8("Dosyayı Excel’de “CSV UTF-8” olarak kaydet ve yeniden dene."),
    IMPORT_COLUMNS_MISSING("İlk satırda “term” ve “translation” sütunları olmalı."),
    IMPORT_VALUE_UNKNOWN("Tür veya sözcük türü tanınmadı."),
    BACKUP_INVALID("Bu dosya sağlam bir LingoTrack yedeği değil."),
    BACKUP_TOO_NEW("Bu yedek daha yeni bir LingoTrack sürümüyle oluşturulmuş.");

    private final String message;

    BusinessError(String message) {
        this.message = message;
    }

    public String message() {
        return message;
    }
}
