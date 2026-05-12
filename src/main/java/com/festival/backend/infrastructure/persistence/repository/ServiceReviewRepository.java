package com.festival.backend.infrastructure.persistence.repository;

import com.festival.backend.infrastructure.persistence.entity.ServiceReviewEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ServiceReviewRepository extends JpaRepository<ServiceReviewEntity, Long> {

    List<ServiceReviewEntity> findTop50ByOrderByCreatedAtDesc();

    @Query("SELECT AVG(r.stars + 0.0) FROM ServiceReviewEntity r")
    Optional<Double> averageStars();
}
