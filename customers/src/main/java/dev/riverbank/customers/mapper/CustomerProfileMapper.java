package dev.riverbank.customers.mapper;

import dev.riverbank.customers.entity.CustomerProfile;
import dev.riverbank.customers.dto.ProfileResponse;
import dev.riverbank.customers.dto.ProfileUpdateRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CustomerProfileMapper {
    ProfileResponse toResponse(CustomerProfile profile);

    @Mapping(target = "customerId", ignore = true)
    CustomerProfile toEntity(ProfileUpdateRequest request);
}
