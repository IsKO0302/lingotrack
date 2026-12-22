package com.lingotrack.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.config.DatabaseProperties;
import com.lingotrack.domain.LearningTrack;
import com.lingotrack.service.AchievementProgress;
import com.lingotrack.service.AchievementService;
import com.lingotrack.service.Dashboard;
import com.lingotrack.service.LearningTrackService;
import com.lingotrack.service.ProgressService;
import com.lingotrack.service.TrackOverview;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

/** The program in demo mode: the example history is already there when the window opens. */
@SpringBootTest(properties = "lingotrack.database.path=target/test-db/demo-${random.uuid}.db")
@ActiveProfiles("demo")
class DemoModeTest {

    @Autowired
    private LearningTrackService tracks;
    @Autowired
    private ProgressService progress;
    @Autowired
    private AchievementService achievements;
    @Autowired
    private DemoHistory history;
    @Autowired
    private DemoClock clock;
    @Autowired
    private DatabaseProperties database;
    @Autowired
    private JdbcClient jdbc;

    @Test
    void testsDoNotTouchTheDemoDatabaseOfTheUser() {
        assertThat(database.file().getParent()).endsWithRaw(Path.of("target", "test-db"));
    }

    @Test
    void theFirstScreenHasSomethingToShow() {
        LearningTrack track = tracks.findActive().orElseThrow();

        Dashboard dashboard = progress.getDashboard(track.id());

        assertThat(dashboard.streak()).isEqualTo(9);
        assertThat(dashboard.lastSessions()).isNotEmpty();
        assertThat(dashboard.accuracy().percent()).isPresent();
        assertThat(dashboard.overview().ready()).as("enough for a round of cards").isBetween(5, 20);
        assertThat(dashboard.overview().answeredToday()).as("the goal is still ahead").isZero();
        assertThat(progress.getShelf(track.id()).boxes()).as("words on every level")
                .hasSize(5).allMatch(words -> words > 0);
    }

    @Test
    void everyLanguageHasAHistory() {
        assertThat(progress.getTracks()).hasSize(3).allSatisfy(this::hasSessions);
    }

    @Test
    void nothingLiesInTheFuture() {
        Instant latestAnswer = Instant.parse(
                jdbc.sql("SELECT MAX(answered_at) FROM session_answers").query(String.class).single());

        assertThat(latestAnswer).isBefore(Instant.now());
        assertThat(Duration.between(clock.instant(), Instant.now()).abs()).isLessThan(Duration.ofSeconds(5));
    }

    @Test
    void earnedAchievementsAreSaved() {
        assertThat(achievements.findAll()).filteredOn(AchievementProgress::isEarned).hasSizeGreaterThan(3);
        assertThat(achievements.collectNew()).as("no medals for yesterday after the start").isEmpty();
    }

    @Test
    void theSecondStartChangesNothing() {
        long before = countAnswers();

        history.writeIfEmpty();

        assertThat(countAnswers()).isEqualTo(before).isPositive();
        assertThat(tracks.findAll()).hasSize(3);
    }

    private void hasSessions(TrackOverview overview) {
        assertThat(progress.getHistory(overview.track().id(), 1)).isNotEmpty();
    }

    private long countAnswers() {
        return jdbc.sql("SELECT COUNT(*) FROM session_answers WHERE answered_at IS NOT NULL").query(Long.class).single();
    }
}
