package dev.riverbank.notifications.mapper;

import dev.riverbank.notifications.entity.Notice;
import dev.riverbank.notifications.dto.NoticeResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface NoticeMapper {
    NoticeResponse toResponse(Notice notice);
}
