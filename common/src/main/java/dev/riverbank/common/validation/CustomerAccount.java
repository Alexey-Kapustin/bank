package dev.riverbank.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** An account identifier that belongs to a customer rather than the treasury. */
@Documented
@Constraint(validatedBy = CustomerAccountValidator.class)
@Target({
    ElementType.FIELD,
    ElementType.METHOD,
    ElementType.PARAMETER,
    ElementType.ANNOTATION_TYPE,
    ElementType.RECORD_COMPONENT
})
@Retention(RetentionPolicy.RUNTIME)
public @interface CustomerAccount {
    String message() default "Выберите клиентский счёт";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
