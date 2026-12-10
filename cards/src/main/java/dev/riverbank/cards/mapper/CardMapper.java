package dev.riverbank.cards.mapper;

import dev.riverbank.cards.entity.Card;
import dev.riverbank.cards.dto.CardResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CardMapper {
    @Mapping(source = "accountId", target = "account")
    CardResponse toResponse(Card card);
}
