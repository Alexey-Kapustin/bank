package dev.riverbank.flow;

import dev.riverbank.payments.dto.TransferRequest;
import dev.riverbank.common.event.Movement;
import dev.riverbank.users.dto.ProfileUpdateRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidationTest {
    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void transferRejectsTreasuryAndZeroAmount() {
        var request = new TransferRequest(Movement.TREASURY, UUID.randomUUID(), 0);
        assertEquals(Set.of("source", "amount"), fields(request));
    }

    @Test
    void profileRejectsBlankNameAndLongContact() {
        var request = new ProfileUpdateRequest(" ", "x".repeat(151));
        assertEquals(Set.of("displayName", "contact"), fields(request));
    }

    @Test
    void validTransferPasses() {
        var request = new TransferRequest(UUID.randomUUID(), UUID.randomUUID(), 50000);
        assertTrue(validator.validate(request).isEmpty());
    }

    private Set<String> fields(Object request) {
        return validator.validate(request).stream()
                .map(violation -> violation.getPropertyPath().toString())
                .collect(Collectors.toSet());
    }
}
