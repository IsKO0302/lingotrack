package com.lingotrack.ui;

import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.LanguagePair;
import com.lingotrack.domain.TrackDetails;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Properties;
import org.springframework.stereotype.Component;

/** Every text of the interface. The pages know only keys, the words stand in "ui/texts". */
@Component
public class Texts {

    private static final String DAY = "d MMMM";
    private static final String DAY_AND_TIME = "d MMMM, HH:mm";

    private InterfaceLanguage language;
    private Properties texts;

    public Texts() {
        switchTo(InterfaceLanguage.TR);
    }

    public void switchTo(InterfaceLanguage next) {
        if (next != language) {
            texts = read(next);
            language = next;
        }
    }

    /** {@code {0}}, {@code {1}} … in the text are replaced with the values. */
    public String get(String key, Object... values) {
        String text = texts.getProperty(key);
        if (text == null) {
            throw new IllegalArgumentException("No text with the key " + key + " in " + language);
        }
        for (int i = 0; i < values.length; i++) {
            text = text.replace("{" + i + "}", String.valueOf(values[i]));
        }
        return text;
    }

    /** Name of a constant: "Rating.GOOD" → "İyi". */
    public String of(Enum<?> constant) {
        return get(constant.getDeclaringClass().getSimpleName() + "." + constant.name());
    }

    /** The rules themselves speak Turkish, other languages translate them. */
    public String of(BusinessError broken) {
        return language == InterfaceLanguage.TR ? broken.message() : get("BusinessError." + broken.name());
    }

    public String of(BusinessRuleException broken) {
        return of(broken.error());
    }

    public Locale locale() {
        return language.locale();
    }

    /** "ru" → "Rusça", "Russian" or "Русский". */
    public String language(String code) {
        String name = languageInSentence(code);
        return name.substring(0, 1).toUpperCase(locale()) + name.substring(1);
    }

    /** "ru" → "русский": inside a Russian sentence the names of languages have a small letter. */
    public String languageInSentence(String code) {
        return Locale.forLanguageTag(code).getDisplayLanguage(locale());
    }

    /** "Русский → Турецкий" */
    public String pair(LanguagePair pair) {
        return language(pair.source()) + " → " + language(pair.target());
    }

    /**
     * A name that the program itself gave is stored in Turkish, but shown in the language of the menus. A name that
     * the user has written is never changed.
     */
    public String trackName(TrackDetails track) {
        LanguagePair pair = track.languages();
        return track.name().equals(turkish(pair.source()) + " → " + turkish(pair.target()))
                ? pair(pair)
                : track.name();
    }

    private static String turkish(String code) {
        return Locale.forLanguageTag(code).getDisplayLanguage(InterfaceLanguage.TR.locale());
    }

    /** How long to wait: "10 dk", "yarın", "4 gün". */
    public String until(Instant due, Instant now) {
        long days = ChronoUnit.DAYS.between(dateOf(now), dateOf(due));
        if (days > 1) {
            return get("time.days", days);
        }
        if (days == 1) {
            return get("time.tomorrow");
        }
        long minutes = ChronoUnit.MINUTES.between(now, due);
        return minutes <= 0 ? get("time.now") : get("time.minutes", minutes);
    }

    public String day(LocalDate day) {
        return format(DAY).format(day);
    }

    public String moment(Instant moment) {
        return format(DAY_AND_TIME).format(moment.atZone(ZoneId.systemDefault()));
    }

    public DateTimeFormatter format(String pattern) {
        return DateTimeFormatter.ofPattern(pattern, locale());
    }

    private static LocalDate dateOf(Instant moment) {
        return moment.atZone(ZoneId.systemDefault()).toLocalDate();
    }

    static Properties read(InterfaceLanguage language) {
        String file = "/ui/texts/" + language.name().toLowerCase(Locale.ROOT) + ".properties";
        Properties texts = new Properties();
        try (InputStream stream = Texts.class.getResourceAsStream(file);
                Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            texts.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + file, e);
        }
        return texts;
    }
}
