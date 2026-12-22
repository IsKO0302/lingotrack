package com.lingotrack.service;

import com.lingotrack.learning.Accuracy;
import com.lingotrack.learning.DayActivity;
import com.lingotrack.learning.SessionOverview;
import java.util.List;

/**
 * Everything on the first screen.
 *
 * @param streak       days in a row with an answer in any track
 * @param week         the last seven days, today is the last one
 * @param lastSessions the latest first
 */
public record Dashboard(TrackOverview overview, int streak, Accuracy accuracy, int completedSessions,
                        List<DayActivity> week, List<SessionOverview> lastSessions) {

    public Dashboard {
        week = List.copyOf(week);
        lastSessions = List.copyOf(lastSessions);
    }
}
