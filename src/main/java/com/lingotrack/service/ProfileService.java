package com.lingotrack.service;

import com.lingotrack.domain.AppProfile;
import com.lingotrack.domain.ProfileDetails;
import com.lingotrack.exception.BusinessError;
import com.lingotrack.exception.BusinessRuleException;
import com.lingotrack.exception.NotFoundException;
import com.lingotrack.repository.ProfileRepository;
import java.time.Clock;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final ProfileRepository profiles;
    private final LanguageService languages;
    private final Clock clock;

    ProfileService(ProfileRepository profiles, LanguageService languages, Clock clock) {
        this.profiles = profiles;
        this.languages = languages;
        this.clock = clock;
    }

    /** Empty until the first start is completed. */
    public Optional<AppProfile> find() {
        return profiles.find();
    }

    @Transactional
    public AppProfile update(ProfileDetails details) {
        AppProfile current = profiles.find()
                .orElseThrow(() -> new NotFoundException("The profile has not been created yet"));
        languages.requireSupported(details.nativeLanguage());
        AppProfile changed = current.withDetails(details);
        profiles.update(changed);
        return changed;
    }

    /** Only for {@link OnboardingService}, which also creates the first track. */
    AppProfile create(ProfileDetails details) {
        if (profiles.find().isPresent()) {
            throw new BusinessRuleException(BusinessError.PROFILE_ALREADY_EXISTS);
        }
        languages.requireSupported(details.nativeLanguage());
        AppProfile profile = new AppProfile(details, clock.instant());
        profiles.insert(profile);
        return profile;
    }
}
