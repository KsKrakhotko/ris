package com.festival.backend.infrastructure.persistence.repository;

import com.festival.backend.infrastructure.persistence.entity.ProgramItemFavoriteEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProgramItemFavoriteRepository extends JpaRepository<ProgramItemFavoriteEntity, Long> {

    boolean existsByProgramItemIdAndUserId(Long programItemId, Long userId);

    Optional<ProgramItemFavoriteEntity> findByProgramItemIdAndUserId(Long programItemId, Long userId);

    void deleteByProgramItemIdAndUserId(Long programItemId, Long userId);
}
