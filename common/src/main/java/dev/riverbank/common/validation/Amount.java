package dev.riverbank.common.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** A positive amount in kopecks, limited by the demo tariff. */
@Documented
@Constraint(validatedBy = {})
@ReportAsSingleViolation
@Min(1)
@Max(100_000_000L)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER,
        ElementType.ANNOTATION_TYPE, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface Amount {
    String message() default "Сумма должна быть от 0,01 до 1 000 000 ₽";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
