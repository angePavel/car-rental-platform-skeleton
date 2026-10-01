package com.carrental.platform.booking.adapter.in.web.validation;

import com.carrental.platform.booking.adapter.in.web.dto.CreateBookingRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidBookingPeriodValidator implements ConstraintValidator<ValidBookingPeriod, CreateBookingRequest> {

    @Override
    public boolean isValid(CreateBookingRequest request, ConstraintValidatorContext context) {
        // Dates manquantes : déjà signalées par @NotNull, on ne double pas l'erreur
        if (request == null || request.startDate() == null || request.endDate() == null) {
            return true;
        }
        if (request.endDate().isAfter(request.startDate())) {
            return true;
        }

        // Rattache l'erreur au champ endDate (au lieu de l'objet entier) :
        // la réponse 400 indique alors { "errors": { "endDate": "..." } }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode("endDate")
                .addConstraintViolation();
        return false;
    }
}
