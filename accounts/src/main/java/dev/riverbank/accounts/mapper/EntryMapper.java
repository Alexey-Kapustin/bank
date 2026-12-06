package dev.riverbank.accounts.mapper;

import dev.riverbank.accounts.dto.EntryResponse;
import dev.riverbank.accounts.entity.Entry;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface EntryMapper {
    EntryResponse toResponse(Entry entry);
}
