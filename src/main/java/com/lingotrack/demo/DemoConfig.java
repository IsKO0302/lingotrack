package com.lingotrack.demo;

import com.lingotrack.config.TimeConfig;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Started by demo.cmd. The mode has its own database, so the words of the user stay untouched. */
@Configuration
@Profile(DemoConfig.DEMO)
class DemoConfig {

    static final String DEMO = "demo";

    @Bean
    DemoClock clock() {
        return new DemoClock(TimeConfig.realTime());
    }

    @Bean
    ApplicationRunner exampleHistory(DemoHistory history) {
        return arguments -> history.writeIfEmpty();
    }
}
