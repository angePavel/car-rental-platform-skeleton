package com.carrental.platform.vehicle.application.service;

import com.carrental.platform.vehicle.application.service.fake.FakeUserLookup;
import com.carrental.platform.vehicle.application.service.fake.FakeVehicleRepository;
import com.carrental.platform.vehicle.domain.model.Vehicle;
import com.carrental.platform.vehicle.domain.model.VehicleStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("VehicleService - VehicleQueryUseCase")
class VehicleServiceQueryTest {

    private FakeVehicleRepository vehicleRepository;
    private VehicleService vehicleService;

    private UUID ownerId;
    private UUID availableVehicleId;
    private UUID rentedVehicleId;

    @BeforeEach
    void setUp() {
        vehicleRepository = new FakeVehicleRepository();
        vehicleService = new VehicleService(vehicleRepository, new FakeUserLookup());

        ownerId = UUID.randomUUID();

        Vehicle available = vehicleRepository.save(new Vehicle(
                null, ownerId, "Peugeot", "208", 2023, "AB-001-CD",
                new BigDecimal("49.99"), "Paris", 48.85, 2.35, VehicleStatus.AVAILABLE
        ));
        Vehicle rented = vehicleRepository.save(new Vehicle(
                null, ownerId, "Renault", "Clio", 2022, "AB-002-CD",
                new BigDecimal("39.99"), "Lyon", 45.75, 4.85, VehicleStatus.RENTED
        ));

        availableVehicleId = available.id();
        rentedVehicleId = rented.id();
    }

    @Nested
    @DisplayName("findById")
    class FindById {

        @Test
        @DisplayName("Doit retourner le véhicule quand il existe")
        void should_return_vehicle_when_exists() {
            assertThat(vehicleService.findById(availableVehicleId))
                    .isPresent()
                    .get()
                    .extracting(Vehicle::licensePlate)
                    .isEqualTo("AB-001-CD");
        }

        @Test
        @DisplayName("Doit retourner un Optional vide quand le véhicule n'existe pas")
        void should_return_empty_when_not_exists() {
            assertThat(vehicleService.findById(UUID.randomUUID())).isEmpty();
        }
    }

    @Nested
    @DisplayName("findByOwnerId")
    class FindByOwnerId {

        @Test
        @DisplayName("Doit retourner tous les véhicules d'un propriétaire")
        void should_return_vehicles_by_owner() {
            assertThat(vehicleService.findByOwnerId(ownerId)).hasSize(2);
        }

        @Test
        @DisplayName("Doit retourner une liste vide pour un owner inconnu")
        void should_return_empty_for_unknown_owner() {
            assertThat(vehicleService.findByOwnerId(UUID.randomUUID())).isEmpty();
        }
    }

    @Nested
    @DisplayName("findByCity")
    class FindByCity {

        @Test
        @DisplayName("Doit trouver les véhicules par ville (insensible à la casse)")
        void should_find_vehicles_by_city_case_insensitive() {
            assertThat(vehicleService.findByCity("paris")).hasSize(1);
            assertThat(vehicleService.findByCity("PARIS")).hasSize(1);
        }

        @Test
        @DisplayName("Doit retourner une liste vide pour une ville inconnue")
        void should_return_empty_for_unknown_city() {
            assertThat(vehicleService.findByCity("Marseille")).isEmpty();
        }
    }

    @Nested
    @DisplayName("isAvailable")
    class IsAvailable {

        @Test
        @DisplayName("Doit retourner TRUE pour un véhicule AVAILABLE")
        void should_return_true_for_available_vehicle() {
            assertThat(vehicleService.isAvailable(availableVehicleId)).isTrue();
        }

        @Test
        @DisplayName("Doit retourner FALSE pour un véhicule RENTED")
        void should_return_false_for_rented_vehicle() {
            assertThat(vehicleService.isAvailable(rentedVehicleId)).isFalse();
        }

        @Test
        @DisplayName("Doit retourner FALSE pour un véhicule inconnu")
        void should_return_false_for_unknown_vehicle() {
            assertThat(vehicleService.isAvailable(UUID.randomUUID())).isFalse();
        }
    }
}