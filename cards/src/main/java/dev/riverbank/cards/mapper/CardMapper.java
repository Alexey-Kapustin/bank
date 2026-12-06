package dev.riverbank.cards.mapper;

import dev.riverbank.cards.entity.Card;
import dev.riverbank.cards.dto.CardResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface CardMapper {
    CardResponse toResponse(Card card);
}
