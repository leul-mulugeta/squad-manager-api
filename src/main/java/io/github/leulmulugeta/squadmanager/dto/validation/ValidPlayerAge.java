package io.github.leulmulugeta.squadmanager.dto.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = PlayerAgeValidator.class)
@Documented
public @interface ValidPlayerAge {

    String message() default "L'âge doit être compris entre 5 et 100 ans.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
