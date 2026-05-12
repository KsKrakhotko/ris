package com.festival.backend.infrastructure.persistence.repository;

import com.festival.backend.domain.model.ApplicationStatus;
import com.festival.backend.infrastructure.persistence.entity.FestivalApplicationEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FestivalApplicationRepository extends JpaRepository<FestivalApplicationEntity, Long> {

    boolean existsByFestivalIdAndUserId(Long festivalId, Long userId);

    @EntityGraph(attributePaths = {"festival", "user"})
    Optional<FestivalApplicationEntity> findByFestivalIdAndUserId(Long festivalId, Long userId);

    long countByFestivalIdAndStatus(Long festivalId, ApplicationStatus status);
    long countByStatus(ApplicationStatus status);

    @EntityGraph(attributePaths = {"festival", "user"})
    @Override
    Optional<FestivalApplicationEntity> findById(Long id);

    @EntityGraph(attributePaths = {"festival"})
    Page<FestivalApplicationEntity> findByUserId(Long userId, Pageable pageable);

    List<FestivalApplicationEntity> findByFestivalId(Long festivalId);

    @EntityGraph(attributePaths = {"user", "festival"})
    Page<FestivalApplicationEntity> findByFestivalId(Long festivalId, Pageable pageable);
}
