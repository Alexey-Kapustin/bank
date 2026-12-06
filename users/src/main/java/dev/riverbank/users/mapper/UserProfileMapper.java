package dev.riverbank.users.mapper;

import dev.riverbank.users.entity.UserProfile;
import dev.riverbank.users.dto.ProfileResponse;
import dev.riverbank.users.dto.ProfileUpdateRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface UserProfileMapper {
    ProfileResponse toResponse(UserProfile profile);

    @Mapping(target = "ownerId", ignore = true)
    UserProfile toEntity(ProfileUpdateRequest request);
}
