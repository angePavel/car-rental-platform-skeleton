package com.carrental.platform.booking.adapter.in.web.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Contrainte Bean Validation au niveau de la CLASSE : la date de fin doit être après la date de début.
 *
 * ⚠️ Une contrainte de champ (@NotNull, @Future…) ne voit qu'UN champ. Comparer deux champs
 * demande une contrainte posée sur la classe entière, qui reçoit l'objet complet.
 *
 * Rôle : rejeter tôt (400, avec le champ fautif) une requête HTTP incohérente.
 * La règle reste AUSSI garantie par le domaine (BookingPeriod) pour tout autre point d'entrée.
 */
@Documented
@Constraint(validatedBy = ValidBookingPeriodValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidBookingPeriod {

    String message() default "La date de fin doit être strictement après la date de début";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
