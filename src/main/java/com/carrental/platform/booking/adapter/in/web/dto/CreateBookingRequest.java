package com.carrental.platform.booking.adapter.in.web.dto;

import com.carrental.platform.booking.adapter.in.web.validation.ValidBookingPeriod;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.UUID;

@ValidBookingPeriod
public record CreateBookingRequest(

        @NotNull(message = "L'ID du véhicule est obligatoire")
        UUID vehicleId,

        @NotNull(message = "L'ID du locataire est obligatoire")
        UUID renterId,

        @NotNull(message = "La date de début est obligatoire")
        @Future(message = "La date de début doit être dans le futur")
        LocalDateTime startDate,

        @NotNull(message = "La date de fin est obligatoire")
        @Future(message = "La date de fin doit être dans le futur")
        LocalDateTime endDate,

        @NotNull(message = "Le clientRequestId est obligatoire pour l'idempotence")
        UUID clientRequestId
) {}