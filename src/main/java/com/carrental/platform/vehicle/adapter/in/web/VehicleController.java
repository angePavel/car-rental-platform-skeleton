package com.carrental.platform.vehicle.adapter.in.web;

import com.carrental.platform.shared.adapter.in.web.PageResponse;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.vehicle.adapter.in.web.dto.CreateVehicleRequest;
import com.carrental.platform.vehicle.adapter.in.web.dto.VehicleResponse;
import com.carrental.platform.vehicle.application.port.in.CreateVehicleCommand;
import com.carrental.platform.vehicle.application.port.in.CreateVehicleUseCase;
import com.carrental.platform.vehicle.application.port.in.VehicleQueryUseCase;
import com.carrental.platform.vehicle.domain.exception.VehicleNotFoundException;
import com.carrental.platform.vehicle.domain.model.Vehicle;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * Adapter d'entrée HTTP pour le module vehicle.
 * Thin controller : aucune logique métier.
 */
@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final CreateVehicleUseCase createVehicleUseCase;
    private final VehicleQueryUseCase vehicleQueryUseCase;
    private final VehicleWebMapper mapper;

    public VehicleController(CreateVehicleUseCase createVehicleUseCase,
                             VehicleQueryUseCase vehicleQueryUseCase,
                             VehicleWebMapper mapper) {
        this.createVehicleUseCase = createVehicleUseCase;
        this.vehicleQueryUseCase = vehicleQueryUseCase;
        this.mapper = mapper;
    }

    /**
     * POST /api/vehicles
     * Crée un nouveau véhicule.
     */
    @PostMapping
    public ResponseEntity<VehicleResponse> createVehicle(@Valid @RequestBody CreateVehicleRequest request) {
        CreateVehicleCommand command = mapper.toCommand(request);
        Vehicle created = createVehicleUseCase.createVehicle(command);
        VehicleResponse response = mapper.toResponse(created);

        URI location = URI.create("/api/vehicles/" + response.id());
        return ResponseEntity.created(location).body(response);
    }

    /**
     * GET /api/vehicles/{id}
     */
    @GetMapping("/{id}")
    public VehicleResponse getVehicleById(@PathVariable UUID id) {
        Vehicle vehicle = vehicleQueryUseCase.findById(id)
                .orElseThrow(() -> new VehicleNotFoundException(id));
        return mapper.toResponse(vehicle);
    }

    /**
     * GET /api/vehicles
     * Paginé : ?page=0&size=20 (size max {@value PageQuery#MAX_SIZE}).
     */
    @GetMapping
    public PageResponse<VehicleResponse> getAllVehicles(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + PageQuery.DEFAULT_SIZE) int size) {
        return PageResponse.from(vehicleQueryUseCase.findAll(new PageQuery(page, size)), mapper::toResponse);
    }

    /**
     * GET /api/vehicles?ownerId=xxx
     * Liste les véhicules d'un propriétaire.
     */
    @GetMapping(params = "ownerId")
    public List<VehicleResponse> getVehiclesByOwner(@RequestParam UUID ownerId) {
        return vehicleQueryUseCase.findByOwnerId(ownerId)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }

    /**
     * GET /api/vehicles?city=Paris
     */
    @GetMapping(params = "city")
    public List<VehicleResponse> getVehiclesByCity(@RequestParam String city) {
        return vehicleQueryUseCase.findByCity(city)
                .stream()
                .map(mapper::toResponse)
                .toList();
    }
}
