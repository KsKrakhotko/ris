package com.festival.backend.infrastructure.persistence.spec;

import com.festival.backend.domain.model.FestivalStatus;
import com.festival.backend.infrastructure.persistence.entity.FestivalEntity;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public final class FestivalSpecifications {

    private FestivalSpecifications() {
    }

    public static Specification<FestivalEntity> hasStatus(FestivalStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<FestivalEntity> startsOnOrAfter(LocalDate from) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("startDate"), from);
    }
}
