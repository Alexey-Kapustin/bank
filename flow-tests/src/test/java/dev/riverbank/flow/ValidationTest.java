package dev.riverbank.flow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.riverbank.common.event.Movement;
import dev.riverbank.customers.dto.ProfileUpdateRequest;
import dev.riverbank.payments.dto.TransferRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ValidationTest {
    private final Validator validator =
            Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void transferRejectsTreasuryAndZeroAmount() {
        var request = new TransferRequest(Movement.TREASURY, UUID.randomUUID(), BigDecimal.ZERO);
        assertEquals(Set.of("source", "amount"), fields(request));
    }

    @Test
    void profileRejectsBlankNameAndLongContact() {
        var request = new ProfileUpdateRequest(" ", "x".repeat(151));
        assertEquals(Set.of("displayName", "contact"), fields(request));
    }

    @Test
    void validTransferPasses() {
        var request = new TransferRequest(UUID.randomUUID(), UUID.randomUUID(), new BigDecimal("0.01"));
        assertTrue(validator.validate(request).isEmpty());
    }

    @Test
    void rejectsMissingAmountAndFractionsOfAMinorUnit() {
        var source = UUID.randomUUID();
        var target = UUID.randomUUID();
        assertEquals(Set.of("amount"), fields(new TransferRequest(source, target, null)));
        assertEquals(Set.of("amount"), fields(new TransferRequest(source, target, new BigDecimal("1.001"))));
        assertEquals(Set.of("amount"), fields(new TransferRequest(source, target, new BigDecimal("1000000.01"))));
    }

    private Set<String> fields(Object request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
