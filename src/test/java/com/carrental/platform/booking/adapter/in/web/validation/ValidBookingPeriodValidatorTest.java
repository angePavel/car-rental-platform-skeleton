package com.carrental.platform.booking.adapter.in.web.validation;

import com.carrental.platform.booking.adapter.in.web.dto.CreateBookingRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * On passe par un vrai Validator (Hibernate Validator) : on teste l'annotation
 * TELLE QUE Spring l'appliquera, pas seulement la méthode isValid().
 */
@DisplayName("@ValidBookingPeriod sur CreateBookingRequest")
class ValidBookingPeriodValidatorTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    private final LocalDateTime start = LocalDateTime.now().plusDays(5);

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    @DisplayName("Accepte une fin après le début")
    void should_accept_valid_period() {
        assertThat(validator.validate(request(start, start.plusDays(2)))).isEmpty();
    }

    @Test
    @DisplayName("Rejette une fin avant le début, en rattachant l'erreur au champ endDate")
    void should_reject_end_before_start_on_end_date_field() {
        Set<ConstraintViolation<CreateBookingRequest>> violations =
                validator.validate(request(start, start.minusHours(1)));

        assertThat(violations).singleElement().satisfies(v -> {
            assertThat(v.getPropertyPath()).hasToString("endDate");
            assertThat(v.getMessage()).contains("strictement après");
        });
    }

    @Test
    @DisplayName("Ne double pas l'erreur @NotNull quand une date manque")
    void should_leave_missing_date_to_not_null() {
        Set<ConstraintViolation<CreateBookingRequest>> violations = validator.validate(request(start, null));

        assertThat(violations).singleElement()
                .satisfies(v -> assertThat(v.getMessage()).contains("obligatoire"));
    }

    private CreateBookingRequest request(LocalDateTime startDate, LocalDateTime endDate) {
        return new CreateBookingRequest(UUID.randomUUID(), UUID.randomUUID(), startDate, endDate, UUID.randomUUID());
    }
}
