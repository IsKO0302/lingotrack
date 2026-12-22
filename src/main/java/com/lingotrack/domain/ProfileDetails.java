package com.lingotrack.domain;

import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import java.util.Objects;

/**
 * The part of the profile that the user fills in and can edit.
 *
 * @param reducedMotion the interface changes at once, without animations
 */
public record ProfileDetails(String displayName, String nativeLanguage, Theme theme,
                             InterfaceLanguage interfaceLanguage, boolean reducedMotion) {

    private static final int MAX_NAME_LENGTH = 40;

    public ProfileDetails {
        displayName = TextRules.required(displayName, MAX_NAME_LENGTH, BusinessError.PROFILE_NAME_INVALID);
        if (nativeLanguage == null) {
            throw new BusinessRuleException(BusinessError.LANGUAGE_UNKNOWN);
        }
        Objects.requireNonNull(theme, "theme");
        Objects.requireNonNull(interfaceLanguage, "interfaceLanguage");
    }

    /** A profile with animations. */
    public ProfileDetails(String displayName, String nativeLanguage, Theme theme,
                          InterfaceLanguage interfaceLanguage) {
        this(displayName, nativeLanguage, theme, interfaceLanguage, false);
    }

    /** A profile with the Turkish interface. */
    public ProfileDetails(String displayName, String nativeLanguage, Theme theme) {
        this(displayName, nativeLanguage, theme, InterfaceLanguage.TR);
    }

    public ProfileDetails withPerson(String changedName, String changedLanguage) {
        return new ProfileDetails(changedName, changedLanguage, theme, interfaceLanguage, reducedMotion);
    }

    public ProfileDetails withTheme(Theme changed) {
        return new ProfileDetails(displayName, nativeLanguage, changed, interfaceLanguage, reducedMotion);
    }

    public ProfileDetails withInterfaceLanguage(InterfaceLanguage changed) {
        return new ProfileDetails(displayName, nativeLanguage, theme, changed, reducedMotion);
    }

    public ProfileDetails withReducedMotion(boolean changed) {
        return new ProfileDetails(displayName, nativeLanguage, theme, interfaceLanguage, changed);
    }
}
