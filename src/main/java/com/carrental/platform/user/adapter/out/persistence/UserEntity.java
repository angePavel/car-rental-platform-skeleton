package com.carrental.platform.user.adapter.out.persistence;


import com.carrental.platform.user.domain.model.KycStatus;
import com.carrental.platform.user.domain.model.UserRole;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.*;
import lombok.*;
import java.util.UUID;

@Entity
@Table(name = "users") // "user" est un mot réservé en SQL, on utilise "users"
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID) // UUID est préférable à int pour du distribué
    private UUID id;

    @Column(unique = true, nullable = false)
    private String username;

    @Column(nullable = false)
    private String firstname;

    @Column(nullable = false)
    private String lastname;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(nullable = false)
    private String password; // Toujours hashé (BCrypt)

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private UserRole role; // OWNER, RENTER, BOTH

    @Enumerated(EnumType.STRING)
    private KycStatus kycStatus; // PENDING, VERIFIED, REJECTED

    @Version
    private Long version;
}
