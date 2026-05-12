package com.festival.backend.infrastructure.persistence.repository;

import com.festival.backend.infrastructure.persistence.entity.FestivalEntity;
import com.festival.backend.domain.model.FestivalStatus;
import jakarta.annotation.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface FestivalRepository extends JpaRepository<FestivalEntity, Long>, JpaSpecificationExecutor<FestivalEntity> {

    @EntityGraph(attributePaths = "organizer")
    @Override
    Page<FestivalEntity> findAll(@Nullable Specification<FestivalEntity> spec, Pageable pageable);

    @EntityGraph(attributePaths = "organizer")
    @Override
    java.util.Optional<FestivalEntity> findById(Long id);

    long countByStatus(FestivalStatus status);
}
