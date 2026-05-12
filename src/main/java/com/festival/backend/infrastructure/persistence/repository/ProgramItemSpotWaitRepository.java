package com.festival.backend.infrastructure.persistence.repository;

import com.festival.backend.infrastructure.persistence.entity.ProgramItemSpotWaitEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProgramItemSpotWaitRepository extends JpaRepository<ProgramItemSpotWaitEntity, Long> {

    boolean existsByProgramItemIdAndUserId(Long programItemId, Long userId);

    Optional<ProgramItemSpotWaitEntity> findFirstByProgramItem_IdOrderByCreatedAtAsc(Long programItemId);

    void deleteByProgramItemIdAndUserId(Long programItemId, Long userId);
}
