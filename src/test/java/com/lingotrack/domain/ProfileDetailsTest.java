package com.lingotrack.domain;

import static com.lingotrack.ErrorAssert.assertRule;
import static org.assertj.core.api.Assertions.assertThat;

import com.lingotrack.exception.BusinessError;
import org.junit.jupiter.api.Test;

class ProfileDetailsTest {

    @Test
    void nameIsTrimmedRequiredAndLimited() {
        assertThat(new ProfileDetails(" Ayşe ", "ru", Theme.LIGHT).displayName()).isEqualTo("Ayşe");
        assertRule(BusinessError.PROFILE_NAME_INVALID, () -> new ProfileDetails(" ", "ru", Theme.LIGHT));
        assertRule(BusinessError.PROFILE_NAME_INVALID, () -> new ProfileDetails("a".repeat(41), "ru", Theme.LIGHT));
    }

    @Test
    void nativeLanguageIsRequired() {
        assertRule(BusinessError.LANGUAGE_UNKNOWN, () -> new ProfileDetails("Ayşe", null, Theme.LIGHT));
    }
}
