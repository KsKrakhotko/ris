package com.festival.backend.infrastructure.persistence.repository;

import com.festival.backend.domain.model.RoleName;
import com.festival.backend.infrastructure.persistence.entity.RoleEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<RoleEntity, Long> {

    Optional<RoleEntity> findByName(RoleName name);
}
