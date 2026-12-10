package dev.riverbank.accounts.mapper;

import dev.riverbank.accounts.dto.EntryResponse;
import dev.riverbank.accounts.entity.Entry;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface EntryMapper {
    @Mapping(source = "accountId", target = "account")
    EntryResponse toResponse(Entry entry);
}
