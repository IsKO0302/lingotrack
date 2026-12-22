package com.lingotrack.service;

import com.lingotrack.grammar.GrammarCourse;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * The grammar courses that come with the program. A course is read when it is needed for the first time, so the
 * program starts as fast as before.
 */
@Service
public class GrammarCatalog {

    /** Languages with a grammar course, in the order of the language packs. */
    public static final List<String> LANGUAGES = List.of("tr", "en", "ru");

    private static final Logger log = LoggerFactory.getLogger(GrammarCatalog.class);

    private final GrammarContentReader reader = new GrammarContentReader();
    private final Map<String, GrammarCourse> courses = new ConcurrentHashMap<>();

    /** Empty when the language has no course. */
    public Optional<GrammarCourse> courseOf(String language) {
        if (!LANGUAGES.contains(language)) {
            return Optional.empty();
        }
        return Optional.of(courses.computeIfAbsent(language, this::read));
    }

    private GrammarCourse read(String language) {
        long start = System.nanoTime();
        GrammarCourse course = reader.read(language);
        log.info("Grammar course {} version {}: {} lessons read in {} ms", language, course.version(),
                course.lessons().size(), (System.nanoTime() - start) / 1_000_000);
        return course;
    }
}
