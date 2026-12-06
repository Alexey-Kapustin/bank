package dev.riverbank.users.service;

import dev.riverbank.users.dto.ProfileResponse;
import dev.riverbank.users.dto.ProfileUpdateRequest;
import dev.riverbank.users.entity.UserProfile;
import dev.riverbank.users.mapper.UserProfileMapper;
import dev.riverbank.users.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileService {
    private final UserProfileRepository profiles;
    private final UserProfileMapper mapper;

    @Transactional(readOnly = true)
    public ProfileResponse me(String ownerId, String preferredUsername) {
        return profiles.findById(ownerId)
                .map(mapper::toResponse)
                .orElseGet(() -> new ProfileResponse(preferredUsername, ""));
    }

    @Transactional
    public void edit(String ownerId, ProfileUpdateRequest request) {
        UserProfile profile = profiles.findById(ownerId)
                .orElseGet(() -> mapper.toEntity(request));
        profile.setOwnerId(ownerId);
        profile.setDisplayName(request.displayName().strip());
        profile.setContact(request.contact().strip());
        profiles.save(profile);
    }
}
