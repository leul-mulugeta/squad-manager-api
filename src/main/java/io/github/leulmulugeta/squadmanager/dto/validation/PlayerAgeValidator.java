package io.github.leulmulugeta.squadmanager.dto.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDate;
import java.time.Period;

public class PlayerAgeValidator implements ConstraintValidator<ValidPlayerAge, LocalDate> {

    @Override
    public boolean isValid(LocalDate value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }

        int age = Period.between(value, LocalDate.now()).getYears();
        return age >= 5 && age <= 100;
    }
}
