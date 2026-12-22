package com.lingotrack.ui;

import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.domain.InterfaceLanguage;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.domain.Theme;
import com.lingotrack.service.OnboardingService;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;

/** Every page opens in the real window with the demo words. */
class PagesTest extends WindowTest {

    @Autowired
    private OnboardingService onboarding;

    @Autowired
    private MainWindow window;

    @Autowired
    private Texts texts;

    @Test
    void firstStartAsksForANameAndOpensTheOverview() {
        settle();
        photograph("welcome");
        type("Adın", "Deniz");
        press("Örnek kelimelerle başla");

        assertThat(shownTexts()).contains("Merhaba, Deniz!", "Türkçe → Rusça", "10 kelimeyle başla");
        photograph("dashboard-first");
    }

    @ParameterizedTest
    @EnumSource(Section.class)
    void pageShowsItsTitleAndNoError(Section section) {
        openWithDemoWords(section, Theme.LIGHT);

        assertThat(shownTexts()).contains(texts.get(section.titleKey()))
                .doesNotContain(texts.get("error.unexpectedTitle"));
    }

    @ParameterizedTest
    @EnumSource(Section.class)
    void darkThemeIsTakenFromTheProfile(Section section) {
        openWithDemoWords(section, Theme.DARK);

        assertThat(brightnessOfTheBackground()).isLessThan(0.25);
    }

    private void openWithDemoWords(Section section, Theme theme) {
        onboarding.startDemo(new ProfileDetails("Deniz", "tr", theme, InterfaceLanguage.TR));
        onScreen(() -> {
            window.open(section);
            return null;
        });
        settle();
        waitForPictures();
        photograph("page-" + section.name().toLowerCase(Locale.ROOT) + "-" + theme.name().toLowerCase(Locale.ROOT));
    }
}
