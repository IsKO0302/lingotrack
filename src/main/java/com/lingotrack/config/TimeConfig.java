package com.lingotrack.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class TimeConfig {

    /** The demo mode brings its own clock. */
    @Bean
    @Profile("!demo")
    Clock clock() {
        return realTime();
    }

    /** Whole seconds only: the same moment looks identical in Java and in the database. */
    public static Clock realTime() {
        return Clock.tickSeconds(ZoneId.systemDefault());
    }
}
