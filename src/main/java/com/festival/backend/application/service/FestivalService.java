package com.festival.backend.application.service;

import com.festival.backend.api.dto.FestivalCreateRequest;
import com.festival.backend.api.dto.FestivalResponse;
import com.festival.backend.api.dto.FestivalStatsResponse;
import com.festival.backend.api.dto.FestivalUpdateRequest;
import com.festival.backend.domain.exception.ForbiddenOperationException;
import com.festival.backend.domain.exception.NotFoundException;
import com.festival.backend.domain.model.ApplicationStatus;
import com.festival.backend.domain.model.FestivalStatus;
import com.festival.backend.domain.model.RoleName;
import com.festival.backend.infrastructure.persistence.entity.FestivalEntity;
import com.festival.backend.infrastructure.persistence.entity.UserEntity;
import com.festival.backend.infrastructure.persistence.repository.FestivalApplicationRepository;
import com.festival.backend.infrastructure.persistence.repository.FestivalRepository;
import com.festival.backend.infrastructure.persistence.repository.ProgramItemRepository;
import com.festival.backend.infrastructure.persistence.repository.ProgramRegistrationRepository;
import com.festival.backend.infrastructure.persistence.repository.UserRepository;
import com.festival.backend.infrastructure.persistence.spec.FestivalSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

@Service
public class FestivalService {

    private final FestivalRepository festivalRepository;
    private final UserRepository userRepository;
    private final FestivalApplicationRepository applicationRepository;
    private final ProgramRegistrationRepository programRegistrationRepository;
    private final ProgramItemRepository programItemRepository;

    public FestivalService(
            FestivalRepository festivalRepository,
            UserRepository userRepository,
            FestivalApplicationRepository applicationRepository,
            ProgramRegistrationRepository programRegistrationRepository,
            ProgramItemRepository programItemRepository) {
        this.festivalRepository = festivalRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.programRegistrationRepository = programRegistrationRepository;
        this.programItemRepository = programItemRepository;
    }

    @Transactional
    public FestivalResponse create(long actorId, FestivalCreateRequest request) {
        UserEntity organizer = userRepository.findById(actorId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        validateDateOrder(request.startDate(), request.endDate());
        FestivalEntity festival = new FestivalEntity();
        apply(festival, request, organizer);
        return toResponse(festivalRepository.save(festival));
    }

    @Transactional
    public FestivalResponse update(long actorId, long festivalId, FestivalUpdateRequest request) {
        FestivalEntity festival = festivalRepository.findById(festivalId)
                .orElseThrow(() -> new NotFoundException("Фестиваль не найден"));
        assertCanManage(actorId, festival);
        if (!isAdmin(actorId) && (festival.getStatus() == FestivalStatus.CANCELLED
                || festival.getStatus() == FestivalStatus.COMPLETED)) {
            throw new ForbiddenOperationException("Нельзя редактировать отменённый или завершённый фестиваль");
        }
        validateDateOrder(request.startDate(), request.endDate());
        festival.setName(request.name());
        festival.setDescription(request.description());
        festival.setLocation(request.location());
        festival.setStartDate(request.startDate());
        festival.setEndDate(request.endDate());
        festival.setStatus(request.status());
        return toResponse(festival);
    }

    @Transactional(readOnly = true)
    public Page<FestivalResponse> list(Optional<FestivalStatus> status, Optional<LocalDate> fromDate, Pageable pageable) {
        Specification<FestivalEntity> spec = (root, query, cb) -> cb.conjunction();
        if (status.isPresent()) {
            spec = spec.and(FestivalSpecifications.hasStatus(status.get()));
        }
        if (fromDate.isPresent()) {
            spec = spec.and(FestivalSpecifications.startsOnOrAfter(fromDate.get()));
        }
        return festivalRepository.findAll(spec, pageable).map(FestivalService::toResponse);
    }

    @Transactional
    public FestivalResponse get(long id) {
        FestivalEntity festival = festivalRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Фестиваль не найден"));
        if (festival.getStatus() == FestivalStatus.PUBLISHED || festival.getStatus() == FestivalStatus.ACTIVE) {
            festival.setViewCount(festival.getViewCount() + 1L);
        }
        return toResponse(festival);
    }

    @Transactional(readOnly = true)
    public FestivalStatsResponse stats(long actorId, long festivalId) {
        FestivalEntity festival = festivalRepository.findById(festivalId)
                .orElseThrow(() -> new NotFoundException("Фестиваль не найден"));
        assertCanManage(actorId, festival);
        long pending = applicationRepository.countByFestivalIdAndStatus(festivalId, ApplicationStatus.PENDING);
        long approved = applicationRepository.countByFestivalIdAndStatus(festivalId, ApplicationStatus.APPROVED);
        long rejected = applicationRepository.countByFestivalIdAndStatus(festivalId, ApplicationStatus.REJECTED);
        long registrations = programRegistrationRepository.countByFestivalId(festivalId);
        long programs = programItemRepository.countByFestivalId(festivalId);
        return new FestivalStatsResponse(pending, approved, rejected, registrations, programs);
    }

    private boolean isAdmin(long actorId) {
        return userRepository.findById(actorId)
                .map(u -> u.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ADMIN))
                .orElse(false);
    }

    private static void validateDateOrder(LocalDate start, LocalDate end) {
        if (end.isBefore(start)) {
            throw new ForbiddenOperationException("Дата окончания не может быть раньше даты начала");
        }
    }

    private void assertCanManage(long actorId, FestivalEntity festival) {
        if (festival.getOrganizer().getId().equals(actorId)) {
            return;
        }
        UserEntity actor = userRepository.findById(actorId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        boolean admin = actor.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ADMIN);
        if (!admin) {
            throw new ForbiddenOperationException("Нет прав на изменение фестиваля");
        }
    }

    private static void apply(FestivalEntity festival, FestivalCreateRequest request, UserEntity organizer) {
        festival.setName(request.name());
        festival.setDescription(request.description());
        festival.setLocation(request.location());
        festival.setStartDate(request.startDate());
        festival.setEndDate(request.endDate());
        festival.setStatus(request.status());
        festival.setOrganizer(organizer);
    }

    private static FestivalResponse toResponse(FestivalEntity f) {
        return new FestivalResponse(
                f.getId(),
                f.getName(),
                f.getDescription(),
                f.getLocation(),
                f.getStartDate(),
                f.getEndDate(),
                f.getStatus(),
                f.getOrganizer().getId(),
                f.getViewCount(),
                f.getCreatedAt());
    }
}
