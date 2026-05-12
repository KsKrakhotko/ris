package com.festival.backend.infrastructure.persistence.repository;

import com.festival.backend.infrastructure.persistence.entity.ProgramItemEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProgramItemRepository extends JpaRepository<ProgramItemEntity, Long> {

    List<ProgramItemEntity> findByFestivalIdOrderByStartsAtAsc(Long festivalId);

    long countByFestivalId(Long festivalId);
}
