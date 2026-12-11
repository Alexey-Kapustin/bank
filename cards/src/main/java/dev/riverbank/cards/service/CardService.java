package dev.riverbank.cards.service;

import dev.riverbank.cards.client.AccountsClient;
import dev.riverbank.cards.dto.CardResponse;
import dev.riverbank.cards.dto.CardSettingsRequest;
import dev.riverbank.cards.dto.IssueCardRequest;
import dev.riverbank.cards.dto.PurchaseRequest;
import dev.riverbank.cards.entity.Card;
import dev.riverbank.cards.entity.Purchase;
import dev.riverbank.cards.mapper.CardMapper;
import dev.riverbank.cards.repository.CardRepository;
import dev.riverbank.cards.repository.PurchaseRepository;
import dev.riverbank.common.event.Movement;
import dev.riverbank.common.rules.Rules;
import dev.riverbank.platform.Outbox;
import dev.riverbank.platform.RequestKeys;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CardService {
    private final CardRepository cards;
    private final PurchaseRepository purchases;
    private final RequestKeys keys;
    private final Outbox outbox;
    private final AccountsClient accountsClient;
    private final CardMapper cardMapper;

    @Transactional(readOnly = true)
    public List<CardResponse> list(String owner) {
        return cards.findByCustomerIdOrderById(owner).stream()
                .map(cardMapper::toResponse)
                .toList();
    }

    @Transactional
    public UUID issue(String owner, String bearer, UUID key, IssueCardRequest body) {
        return keys.once(owner, key, body.toString(), id -> {
            var owned = accountsClient.list(bearer);
            Rules.require(
                    owned != null && owned.stream().anyMatch(a -> a.id().equals(body.account())), "Счёт недоступен");
            String digits = "%04d".formatted(Math.floorMod(id.hashCode(), 10000));
            cards.save(new Card(id, owner, body.account(), digits, BigDecimal.valueOf(5_000)));
        });
    }

    @Transactional
    public void settings(String owner, UUID id, CardSettingsRequest body) {
        Card card = cards.findByIdAndCustomerId(id, owner).orElse(null);
        Rules.require(card != null, "Карта недоступна");
        card.setBlocked(body.blocked());
        card.setPurchaseLimit(body.limit());
    }

    @Transactional
    public UUID purchase(String owner, UUID id, UUID key, PurchaseRequest body) {
        return keys.once(
                owner, key, id + "/purchase/" + body.amount().setScale(2).toPlainString(), op -> {
                    Card card = cards.lockOwned(id, owner).orElse(null);
                    Rules.require(card != null, "Карта недоступна");
                    Rules.require(!card.isBlocked(), "Карта заблокирована");
                    Rules.require(body.amount().compareTo(card.getPurchaseLimit()) <= 0, "Превышен лимит покупки");
                    purchases.save(new Purchase(op, id, body.amount(), "PROCESSING"));
                    outbox.append(
                            Movement.COMMANDS,
                            Movement.request(
                                    op, id, "PURCHASE", owner, card.getAccountId(), Movement.TREASURY, body.amount()));
                });
    }

    @Transactional
    public void finish(String payload) {
        var result = outbox.decode(payload);
        if (result.kind().equals("PURCHASE")) {
            purchases.finishProcessing(result.operation(), result.status());
        }
    }
}
