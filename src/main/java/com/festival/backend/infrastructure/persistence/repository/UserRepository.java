package com.festival.backend.infrastructure.persistence.repository;

import com.festival.backend.infrastructure.persistence.entity.UserEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    @EntityGraph(attributePaths = "roles")
    Optional<UserEntity> findByEmail(String email);

    @EntityGraph(attributePaths = "roles")
    Optional<UserEntity> findByGoogleSub(String googleSub);

    boolean existsByEmail(String email);

    @EntityGraph(attributePaths = "roles")
    @Override
    Optional<UserEntity> findById(Long id);
}
