package dev.riverbank.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** A positive amount in rubles, limited by the demo tariff. */
@Documented
@Constraint(validatedBy = {})
@ReportAsSingleViolation
@NotNull
@DecimalMin("0.01")
@DecimalMax("1000000.00")
@Digits(integer = 7, fraction = 2)
@Target({
    ElementType.FIELD,
    ElementType.METHOD,
    ElementType.PARAMETER,
    ElementType.ANNOTATION_TYPE,
    ElementType.RECORD_COMPONENT
})
@Retention(RetentionPolicy.RUNTIME)
public @interface Amount {
    String message() default "Сумма должна быть от 0,01 до 1 000 000 ₽";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
