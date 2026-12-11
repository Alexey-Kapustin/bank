package dev.riverbank.notifications.mapper;

import dev.riverbank.notifications.dto.NoticeResponse;
import dev.riverbank.notifications.entity.Notice;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NoticeMapper {
    NoticeResponse toResponse(Notice notice);
}
