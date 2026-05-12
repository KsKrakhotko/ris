package com.festival.backend.application.service;

import com.festival.backend.api.dto.ApplicationDecisionRequest;
import com.festival.backend.api.dto.FestivalApplicationRequest;
import com.festival.backend.api.dto.FestivalApplicationResponse;
import com.festival.backend.application.strategy.ApplicationDecisionStrategy;
import com.festival.backend.application.strategy.ApplicationDecisionStrategyFactory;
import com.festival.backend.domain.event.FestivalApplicationApprovedEvent;
import com.festival.backend.domain.event.FestivalDomainEventPublisher;
import com.festival.backend.domain.exception.ConflictException;
import com.festival.backend.domain.exception.ForbiddenOperationException;
import com.festival.backend.domain.exception.NotFoundException;
import com.festival.backend.domain.model.ApplicationStatus;
import com.festival.backend.domain.model.FestivalStatus;
import com.festival.backend.domain.model.RoleName;
import com.festival.backend.infrastructure.persistence.entity.FestivalApplicationEntity;
import com.festival.backend.infrastructure.persistence.entity.FestivalEntity;
import com.festival.backend.infrastructure.persistence.entity.UserEntity;
import com.festival.backend.infrastructure.persistence.repository.FestivalApplicationRepository;
import com.festival.backend.infrastructure.persistence.repository.FestivalRepository;
import com.festival.backend.infrastructure.persistence.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
public class FestivalApplicationService {

    private final FestivalApplicationRepository applicationRepository;
    private final FestivalRepository festivalRepository;
    private final UserRepository userRepository;
    private final ApplicationDecisionStrategyFactory decisionStrategyFactory;
    private final FestivalDomainEventPublisher eventPublisher;

    public FestivalApplicationService(
            FestivalApplicationRepository applicationRepository,
            FestivalRepository festivalRepository,
            UserRepository userRepository,
            ApplicationDecisionStrategyFactory decisionStrategyFactory,
            FestivalDomainEventPublisher eventPublisher) {
        this.applicationRepository = applicationRepository;
        this.festivalRepository = festivalRepository;
        this.userRepository = userRepository;
        this.decisionStrategyFactory = decisionStrategyFactory;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public FestivalApplicationResponse submit(long participantId, long festivalId, FestivalApplicationRequest request) {
        FestivalEntity festival = festivalRepository.findById(festivalId)
                .orElseThrow(() -> new NotFoundException("Фестиваль не найден"));
        if (festival.getStatus() != FestivalStatus.PUBLISHED && festival.getStatus() != FestivalStatus.ACTIVE) {
            throw new ForbiddenOperationException("Приём заявок только для фестивалей в статусе PUBLISHED или ACTIVE");
        }
        UserEntity user = userRepository.findById(participantId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        if (applicationRepository.existsByFestivalIdAndUserId(festivalId, participantId)) {
            throw new ConflictException("Заявка уже подана");
        }
        FestivalApplicationEntity entity = new FestivalApplicationEntity();
        entity.setFestival(festival);
        entity.setUser(user);
        entity.setStatus(ApplicationStatus.PENDING);
        entity.setMessage(request.message());
        return toResponse(applicationRepository.save(entity));
    }

    @Transactional(readOnly = true)
    public Optional<FestivalApplicationResponse> findOwnApplication(long userId, long festivalId) {
        return applicationRepository.findByFestivalIdAndUserId(festivalId, userId).map(FestivalApplicationService::toResponse);
    }

    @Transactional
    public void withdrawOwn(long userId, long applicationId) {
        FestivalApplicationEntity app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Заявка не найдена"));
        if (!app.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("Можно отозвать только свою заявку");
        }
        if (app.getStatus() != ApplicationStatus.PENDING) {
            throw new ForbiddenOperationException("Отозвать можно только заявку в статусе PENDING");
        }
        applicationRepository.delete(app);
    }

    @Transactional(readOnly = true)
    public Page<FestivalApplicationResponse> myApplications(long userId, Pageable pageable) {
        return applicationRepository.findByUserId(userId, pageable).map(FestivalApplicationService::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<FestivalApplicationResponse> festivalApplications(long actorId, long festivalId, Pageable pageable) {
        FestivalEntity festival = festivalRepository.findById(festivalId)
                .orElseThrow(() -> new NotFoundException("Фестиваль не найден"));
        assertOrganizerOrAdmin(actorId, festival);
        return applicationRepository.findByFestivalId(festivalId, pageable).map(FestivalApplicationService::toResponse);
    }

    @Transactional
    public FestivalApplicationResponse decide(long actorId, long applicationId, ApplicationDecisionRequest request) {
        if (request.decision() != ApplicationStatus.APPROVED && request.decision() != ApplicationStatus.REJECTED) {
            throw new ForbiddenOperationException("Решение должно быть APPROVED или REJECTED");
        }
        FestivalApplicationEntity app = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new NotFoundException("Заявка не найдена"));
        assertOrganizerOrAdmin(actorId, app.getFestival());
        ApplicationDecisionStrategy strategy = decisionStrategyFactory.forDecision(request.decision());
        strategy.validateTransition(app.getStatus());
        if (strategy.targetStatus() == ApplicationStatus.APPROVED) {
            FestivalStatus fs = app.getFestival().getStatus();
            if (fs == FestivalStatus.CANCELLED || fs == FestivalStatus.COMPLETED) {
                throw new ForbiddenOperationException("Нельзя подтвердить заявку на отменённый или завершённый фестиваль");
            }
        }
        app.setStatus(strategy.targetStatus());
        if (strategy.targetStatus() == ApplicationStatus.APPROVED) {
            eventPublisher.publish(new FestivalApplicationApprovedEvent(
                    app.getId(), app.getFestival().getId(), app.getUser().getId(), Instant.now()));
        }
        return toResponse(app);
    }

    private void assertOrganizerOrAdmin(long actorId, FestivalEntity festival) {
        if (festival.getOrganizer().getId().equals(actorId)) {
            return;
        }
        UserEntity actor = userRepository.findById(actorId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        boolean admin = actor.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ADMIN);
        if (!admin) {
            throw new ForbiddenOperationException("Нет прав на управление заявками");
        }
    }

    private static FestivalApplicationResponse toResponse(FestivalApplicationEntity a) {
        return new FestivalApplicationResponse(
                a.getId(),
                a.getFestival().getId(),
                a.getFestival().getName(),
                a.getUser().getId(),
                a.getUser().getEmail(),
                a.getStatus(),
                a.getMessage(),
                a.getCreatedAt());
    }
}
