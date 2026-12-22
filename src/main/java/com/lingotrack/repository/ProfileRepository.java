package com.lingotrack.repository;

import com.lingotrack.domain.AppProfile;
import java.util.Optional;

public interface ProfileRepository {

    Optional<AppProfile> find();

    void insert(AppProfile profile);

    void update(AppProfile profile);
}
