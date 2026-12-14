package com.user_service.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "user_credentials")
@Getter
@Setter
public class UserCredential {

    @Id
    private UUID userId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private Instant passwordUpdatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        passwordUpdatedAt = Instant.now();
    }
}
