package com.d2y.bank.common.validator;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.*;
import java.util.regex.Pattern;

@Documented
@Constraint(validatedBy = PhoneNumberValidator.Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface PhoneNumberValidator {

    String message() default "Invalid Indonesian phone number format";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<PhoneNumberValidator, String> {

        /**
         * Indonesian phone number:
         * - Starts with 08 or +62 or 62
         * - 10-15 digits total
         */
        private static final Pattern PHONE_PATTERN =
                Pattern.compile("^(\\+62|62|0)8[1-9][0-9]{7,11}$");

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            if (value == null || value.isBlank()) {
                return true; // let @NotBlank handle null
            }
            return PHONE_PATTERN.matcher(value.replaceAll("[\\s\\-]", "")).matches();
        }
    }
}
