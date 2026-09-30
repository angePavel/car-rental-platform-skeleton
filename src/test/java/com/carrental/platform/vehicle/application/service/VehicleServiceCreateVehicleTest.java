package com.carrental.platform.vehicle.application.service;

import com.carrental.platform.vehicle.application.port.in.CreateVehicleCommand;
import com.carrental.platform.vehicle.application.service.fake.FakeUserLookup;
import com.carrental.platform.vehicle.application.service.fake.FakeVehicleRepository;
import com.carrental.platform.vehicle.domain.exception.InvalidOwnerException;
import com.carrental.platform.vehicle.domain.exception.LicensePlateAlreadyUsedException;
import com.carrental.platform.vehicle.domain.exception.VehicleValidationException;
import com.carrental.platform.vehicle.domain.model.Vehicle;
import com.carrental.platform.vehicle.domain.model.VehicleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("VehicleService - CreateVehicleUseCase")
class VehicleServiceCreateVehicleTest {

    private FakeVehicleRepository vehicleRepository;
    private FakeUserLookup userLookup;
    private VehicleService vehicleService;

    private UUID validOwnerId;

    @BeforeEach
    void setUp() {
        vehicleRepository = new FakeVehicleRepository();
        userLookup = new FakeUserLookup();
        vehicleService = new VehicleService(vehicleRepository, userLookup);

        validOwnerId = UUID.randomUUID();
        userLookup.registerValidOwner(validOwnerId);
    }

    private CreateVehicleCommand defaultCommand() {
        return new CreateVehicleCommand(
                validOwnerId,
                "Peugeot", "208", 2023, "AB-123-CD",
                new BigDecimal("49.99"), "Paris", 48.85, 2.35
        );
    }

    @Nested
    @DisplayName("Création réussie")
    class SuccessfulCreation {

        @Test
        @DisplayName("Doit créer un véhicule avec un ID généré et statut AVAILABLE")
        void should_create_vehicle_with_generated_id() {
            Vehicle created = vehicleService.createVehicle(defaultCommand());

            assertThat(created.id()).isNotNull();
            assertThat(created.brand()).isEqualTo("Peugeot");
            assertThat(created.model()).isEqualTo("208");
            assertThat(created.status()).isEqualTo(VehicleStatus.AVAILABLE);
        }

        @Test
        @DisplayName("Doit persister le véhicule dans le repository")
        void should_persist_vehicle() {
            Vehicle created = vehicleService.createVehicle(defaultCommand());

            assertThat(vehicleRepository.findById(created.id()))
                    .isPresent()
                    .get()
                    .extracting(Vehicle::licensePlate)
                    .isEqualTo("AB-123-CD");
        }
    }

    @Nested
    @DisplayName("Propriétaire invalide")
    class InvalidOwner {

        @Test
        @DisplayName("Doit lever InvalidOwnerException si le owner ne peut pas posséder")
        void should_throw_when_owner_cannot_own() {
            UUID invalidOwner = UUID.randomUUID();
            userLookup.registerExistingUser(invalidOwner);  // existe mais ne peut pas posséder

            CreateVehicleCommand command = new CreateVehicleCommand(
                    invalidOwner, "Peugeot", "208", 2023, "AB-123-CD",
                    new BigDecimal("49.99"), "Paris", 48.85, 2.35
            );

            assertThatThrownBy(() -> vehicleService.createVehicle(command))
                    .isInstanceOf(InvalidOwnerException.class)
                    .hasMessageContaining(invalidOwner.toString());
        }

        @Test
        @DisplayName("Ne doit PAS persister en cas de propriétaire invalide")
        void should_not_persist_when_invalid_owner() {
            UUID invalidOwner = UUID.randomUUID();
            CreateVehicleCommand command = new CreateVehicleCommand(
                    invalidOwner, "Peugeot", "208", 2023, "AB-123-CD",
                    new BigDecimal("49.99"), "Paris", 48.85, 2.35
            );

            try {
                vehicleService.createVehicle(command);
            } catch (InvalidOwnerException ignored) {}

            assertThat(vehicleRepository.findAll()).isEmpty();
        }
    }

    @Nested
    @DisplayName("Plaque déjà utilisée")
    class LicensePlateAlreadyUsed {

        @Test
        @DisplayName("Doit lever LicensePlateAlreadyUsedException")
        void should_throw_when_license_plate_taken() {
            vehicleService.createVehicle(defaultCommand());

            // Deuxième véhicule avec la même plaque mais un autre modèle
            CreateVehicleCommand duplicate = new CreateVehicleCommand(
                    validOwnerId, "Renault", "Clio", 2022, "AB-123-CD",
                    new BigDecimal("39.99"), "Lyon", 45.75, 4.85
            );

            assertThatThrownBy(() -> vehicleService.createVehicle(duplicate))
                    .isInstanceOf(LicensePlateAlreadyUsedException.class)
                    .hasMessageContaining("AB-123-CD");
        }
    }

    @Nested
    @DisplayName("Validation des invariants métier")
    class Validation {

        @Test
        @DisplayName("Doit rejeter une année antérieure à 1900")
        void should_reject_invalid_year() {
            CreateVehicleCommand command = new CreateVehicleCommand(
                    validOwnerId, "Peugeot", "208", 1850, "AB-123-CD",
                    new BigDecimal("49.99"), "Paris", 48.85, 2.35
            );

            assertThatThrownBy(() -> vehicleService.createVehicle(command))
                    .isInstanceOf(VehicleValidationException.class)
                    .hasMessageContaining("Année invalide");
        }

        @Test
        @DisplayName("Doit rejeter un prix négatif")
        void should_reject_negative_price() {
            CreateVehicleCommand command = new CreateVehicleCommand(
                    validOwnerId, "Peugeot", "208", 2023, "AB-123-CD",
                    new BigDecimal("-10.00"), "Paris", 48.85, 2.35
            );

            assertThatThrownBy(() -> vehicleService.createVehicle(command))
                    .isInstanceOf(VehicleValidationException.class)
                    .hasMessageContaining("Prix journalier invalide");
        }

        @Test
        @DisplayName("Doit rejeter des coordonnées GPS invalides")
        void should_reject_invalid_coordinates() {
            CreateVehicleCommand command = new CreateVehicleCommand(
                    validOwnerId, "Peugeot", "208", 2023, "AB-123-CD",
                    new BigDecimal("49.99"), "Paris", 200.0, 2.35   // latitude > 90
            );

            assertThatThrownBy(() -> vehicleService.createVehicle(command))
                    .isInstanceOf(VehicleValidationException.class)
                    .hasMessageContaining("Coordonnées GPS invalides");
        }
    }
}