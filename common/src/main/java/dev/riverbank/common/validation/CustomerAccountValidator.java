package dev.riverbank.common.validation;

import dev.riverbank.common.event.Movement;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.UUID;

public class CustomerAccountValidator implements ConstraintValidator<CustomerAccount, UUID> {
    @Override
    public boolean isValid(UUID value, ConstraintValidatorContext context) {
        return value != null && !Movement.TREASURY.equals(value);
    }
}
