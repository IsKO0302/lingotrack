package com.lingotrack.config;

import com.lingotrack.learning.FillBlankFactory;
import com.lingotrack.learning.FlashcardFactory;
import com.lingotrack.learning.MultipleChoiceFactory;
import com.lingotrack.learning.PictureCardFactory;
import com.lingotrack.learning.PictureToWordFactory;
import com.lingotrack.learning.QuestionComposer;
import com.lingotrack.learning.TranslationFactory;
import com.lingotrack.learning.TrueFalseFactory;
import com.lingotrack.learning.WordToPictureFactory;
import com.lingotrack.review.LeitnerReviewStrategy;
import com.lingotrack.review.ReviewSchedulingStrategy;
import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Connects the plain Java rules with Spring: they do not know about it themselves. */
@Configuration
@EnableConfigurationProperties(ReviewProperties.class)
class LearningConfig {

    @Bean
    ReviewSchedulingStrategy reviewSchedulingStrategy(ReviewProperties properties) {
        return new LeitnerReviewStrategy(properties.daysByBox(), properties.againDelay());
    }

    @Bean
    RandomGenerator randomGenerator() {
        return new Random();
    }

    /** A new type of question is added here. */
    @Bean
    QuestionComposer questionComposer(RandomGenerator random) {
        return new QuestionComposer(List.of(
                new FlashcardFactory(),
                new MultipleChoiceFactory(),
                new TranslationFactory(),
                new FillBlankFactory(),
                new TrueFalseFactory(),
                new PictureCardFactory(),
                new PictureToWordFactory(),
                new WordToPictureFactory()), random);
    }
}
