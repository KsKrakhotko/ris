package com.festival.backend.infrastructure.persistence.repository;

import com.festival.backend.infrastructure.persistence.entity.ProgramRegistrationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProgramRegistrationRepository extends JpaRepository<ProgramRegistrationEntity, Long> {

    boolean existsByProgramItemIdAndUserId(Long programItemId, Long userId);

    Optional<ProgramRegistrationEntity> findByProgramItemIdAndUserId(Long programItemId, Long userId);

    long countByProgramItemId(Long programItemId);

    @Query("SELECT COUNT(r) FROM ProgramRegistrationEntity r WHERE r.programItem.festival.id = :festivalId")
    long countByFestivalId(@Param("festivalId") Long festivalId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM ProgramRegistrationEntity r WHERE r.programItem.id = :programItemId")
    void deleteByProgramItemId(@Param("programItemId") Long programItemId);
}
