package dev.riverbank.customers.service;

import dev.riverbank.customers.dto.ProfileResponse;
import dev.riverbank.customers.dto.ProfileUpdateRequest;
import dev.riverbank.customers.entity.CustomerProfile;
import dev.riverbank.customers.mapper.CustomerProfileMapper;
import dev.riverbank.customers.repository.CustomerProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CustomerProfileService {
    private final CustomerProfileRepository profiles;
    private final CustomerProfileMapper mapper;

    @Transactional(readOnly = true)
    public ProfileResponse me(String customerId, String preferredUsername) {
        return profiles.findById(customerId)
                .map(mapper::toResponse)
                .orElseGet(() -> new ProfileResponse(preferredUsername, ""));
    }

    @Transactional
    public void edit(String customerId, ProfileUpdateRequest request) {
        CustomerProfile profile = profiles.findById(customerId)
                .orElseGet(() -> mapper.toEntity(request));
        profile.setCustomerId(customerId);
        profile.setDisplayName(request.displayName().strip());
        profile.setContact(request.contact().strip());
        profiles.save(profile);
    }
}
