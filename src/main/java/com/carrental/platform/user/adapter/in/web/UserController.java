package com.carrental.platform.user.adapter.in.web;

import com.carrental.platform.shared.adapter.in.web.PageResponse;
import com.carrental.platform.shared.domain.pagination.PageQuery;
import com.carrental.platform.user.adapter.in.web.dto.CreateUserRequest;
import com.carrental.platform.user.adapter.in.web.dto.UserResponse;
import com.carrental.platform.user.adapter.in.web.mapper.UserWebMapper;
import com.carrental.platform.user.application.port.in.CreateUserCommand;
import com.carrental.platform.user.application.port.in.CreateUserUseCase;
import com.carrental.platform.user.application.port.in.UserQueryUseCase;
import com.carrental.platform.user.domain.exception.UserNotFoundException;
import com.carrental.platform.user.domain.model.User;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.UUID;

/**
 * Adapter d'entrée HTTP pour le module user.
 *
 * ⚠️ Ce controller est MINCE (thin controller) :
 *   - Il ne contient AUCUNE logique métier
 *   - Il délègue tout au UserService via les Ports IN
 *   - Il convertit uniquement DTO ↔ Command ↔ Domain
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final CreateUserUseCase createUserUseCase;
    private final UserQueryUseCase userQueryUseCase;
    private final UserWebMapper mapper;

    public UserController(CreateUserUseCase createUserUseCase,
                          UserQueryUseCase userQueryUseCase,
                          UserWebMapper mapper) {
        this.createUserUseCase = createUserUseCase;
        this.userQueryUseCase = userQueryUseCase;
        this.mapper = mapper;
    }

    /**
     * POST /api/users
     * Crée un nouvel utilisateur.
     * Retourne 201 Created + le user créé + header Location.
     */
    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody CreateUserRequest request) {
        // 1. DTO web → Commande applicative
        CreateUserCommand command = mapper.toCommand(request);

        // 2. Appel du UseCase (Port IN)
        User createdUser = createUserUseCase.createUser(command);

        // 3. Domaine → DTO sortant
        UserResponse response = mapper.toResponse(createdUser);

        // 4. Retour 201 avec Location header (REST best practice)
        URI location = URI.create("/api/users/" + response.id());
        return ResponseEntity.created(location).body(response);
    }

    /**
     * GET /api/users/{id}
     * Récupère un utilisateur par son ID.
     */
    @GetMapping("/{id}")
    public UserResponse getUserById(@PathVariable UUID id) {
        User user = userQueryUseCase.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        return mapper.toResponse(user);
    }

    /**
     * GET /api/users
     * Paginé : ?page=0&size=20 (size max {@value PageQuery#MAX_SIZE}).
     */
    @GetMapping
    public PageResponse<UserResponse> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + PageQuery.DEFAULT_SIZE) int size) {
        return PageResponse.from(userQueryUseCase.findAll(new PageQuery(page, size)), mapper::toResponse);
    }
}