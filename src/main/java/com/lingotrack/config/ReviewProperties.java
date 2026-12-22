package com.lingotrack.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the Leitner system.
 *
 * @param daysByBox  how many days a word waits in each box
 * @param againDelay when a forgotten word returns
 */
@ConfigurationProperties("lingotrack.review")
public record ReviewProperties(List<Integer> daysByBox, Duration againDelay) {
}
