package com.festival.backend.application.service;

import com.festival.backend.api.dto.ProgramItemRequest;
import com.festival.backend.api.dto.ProgramItemResponse;
import com.festival.backend.domain.exception.ConflictException;
import com.festival.backend.domain.exception.ForbiddenOperationException;
import com.festival.backend.domain.exception.NotFoundException;
import com.festival.backend.domain.model.ApplicationStatus;
import com.festival.backend.domain.model.FestivalStatus;
import com.festival.backend.domain.model.RoleName;
import com.festival.backend.infrastructure.mail.SpotNotificationMailSender;
import com.festival.backend.infrastructure.persistence.entity.FestivalEntity;
import com.festival.backend.infrastructure.persistence.entity.ProgramItemEntity;
import com.festival.backend.infrastructure.persistence.entity.ProgramItemFavoriteEntity;
import com.festival.backend.infrastructure.persistence.entity.ProgramItemSpotWaitEntity;
import com.festival.backend.infrastructure.persistence.entity.ProgramRegistrationEntity;
import com.festival.backend.infrastructure.persistence.entity.UserEntity;
import com.festival.backend.infrastructure.persistence.repository.FestivalApplicationRepository;
import com.festival.backend.infrastructure.persistence.repository.FestivalRepository;
import com.festival.backend.infrastructure.persistence.repository.ProgramItemFavoriteRepository;
import com.festival.backend.infrastructure.persistence.repository.ProgramItemRepository;
import com.festival.backend.infrastructure.persistence.repository.ProgramItemSpotWaitRepository;
import com.festival.backend.infrastructure.persistence.repository.ProgramRegistrationRepository;
import com.festival.backend.infrastructure.persistence.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

@Service
public class ProgramService {

    private final ProgramItemRepository programItemRepository;
    private final ProgramRegistrationRepository registrationRepository;
    private final FestivalRepository festivalRepository;
    private final UserRepository userRepository;
    private final FestivalApplicationRepository applicationRepository;
    private final ProgramItemFavoriteRepository favoriteRepository;
    private final ProgramItemSpotWaitRepository spotWaitRepository;
    private final SpotNotificationMailSender spotNotificationMailSender;

    public ProgramService(
            ProgramItemRepository programItemRepository,
            ProgramRegistrationRepository registrationRepository,
            FestivalRepository festivalRepository,
            UserRepository userRepository,
            FestivalApplicationRepository applicationRepository,
            ProgramItemFavoriteRepository favoriteRepository,
            ProgramItemSpotWaitRepository spotWaitRepository,
            SpotNotificationMailSender spotNotificationMailSender) {
        this.programItemRepository = programItemRepository;
        this.registrationRepository = registrationRepository;
        this.festivalRepository = festivalRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.favoriteRepository = favoriteRepository;
        this.spotWaitRepository = spotWaitRepository;
        this.spotNotificationMailSender = spotNotificationMailSender;
    }

    @Transactional
    public ProgramItemResponse create(long actorId, long festivalId, ProgramItemRequest request) {
        FestivalEntity festival = festivalRepository.findById(festivalId)
                .orElseThrow(() -> new NotFoundException("Фестиваль не найден"));
        assertCanManageFestival(actorId, festival);
        assertFestivalAllowsProgramChanges(festival, actorId);
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new ForbiddenOperationException("Время окончания должно быть позже начала");
        }
        assertProgramWithinFestivalDates(festival, request.startsAt(), request.endsAt());
        ProgramItemEntity item = new ProgramItemEntity();
        item.setFestival(festival);
        item.setTitle(request.title());
        item.setDescription(request.description());
        item.setStartsAt(request.startsAt());
        item.setEndsAt(request.endsAt());
        item.setVenue(request.venue());
        item.setCapacity(request.capacity());
        ProgramItemEntity saved = programItemRepository.save(item);
        return toResponse(saved, Optional.empty());
    }

    @Transactional
    public ProgramItemResponse update(long actorId, long programItemId, ProgramItemRequest request) {
        ProgramItemEntity item = programItemRepository.findById(programItemId)
                .orElseThrow(() -> new NotFoundException("Пункт программы не найден"));
        FestivalEntity festival = item.getFestival();
        assertCanManageFestival(actorId, festival);
        assertFestivalAllowsProgramChanges(festival, actorId);
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new ForbiddenOperationException("Время окончания должно быть позже начала");
        }
        assertProgramWithinFestivalDates(festival, request.startsAt(), request.endsAt());
        item.setTitle(request.title());
        item.setDescription(request.description());
        item.setStartsAt(request.startsAt());
        item.setEndsAt(request.endsAt());
        item.setVenue(request.venue());
        item.setCapacity(request.capacity());
        return toResponse(item, Optional.empty());
    }

    @Transactional
    public void delete(long actorId, long programItemId) {
        ProgramItemEntity item = programItemRepository.findById(programItemId)
                .orElseThrow(() -> new NotFoundException("Пункт программы не найден"));
        assertCanManageFestival(actorId, item.getFestival());
        assertFestivalAllowsProgramChanges(item.getFestival(), actorId);
        registrationRepository.deleteByProgramItemId(programItemId);
        programItemRepository.delete(item);
    }

    @Transactional(readOnly = true)
    public List<ProgramItemResponse> schedule(long festivalId, Optional<Long> viewerUserId) {
        if (!festivalRepository.existsById(festivalId)) {
            throw new NotFoundException("Фестиваль не найден");
        }
        return programItemRepository.findByFestivalIdOrderByStartsAtAsc(festivalId).stream()
                .map(item -> toResponse(item, viewerUserId))
                .toList();
    }

    @Transactional
    public ProgramItemResponse register(long userId, long programItemId) {
        ProgramItemEntity item = programItemRepository.findById(programItemId)
                .orElseThrow(() -> new NotFoundException("Пункт программы не найден"));
        FestivalEntity festival = item.getFestival();
        if (festival.getStatus() != FestivalStatus.PUBLISHED && festival.getStatus() != FestivalStatus.ACTIVE) {
            throw new ForbiddenOperationException("Запись на программу доступна только для фестивалей PUBLISHED или ACTIVE");
        }
        long festivalId = festival.getId();
        assertApprovedParticipant(userId, festivalId);
        if (Instant.now().isAfter(item.getEndsAt())) {
            throw new ForbiddenOperationException("Нельзя записаться на уже завершившееся мероприятие");
        }
        if (registrationRepository.existsByProgramItemIdAndUserId(programItemId, userId)) {
            throw new ConflictException("Уже записаны на это мероприятие");
        }
        long count = registrationRepository.countByProgramItemId(programItemId);
        if (count >= item.getCapacity()) {
            throw new ConflictException("Нет свободных мест");
        }
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        ProgramRegistrationEntity reg = new ProgramRegistrationEntity();
        reg.setProgramItem(item);
        reg.setUser(user);
        registrationRepository.save(reg);
        spotWaitRepository.deleteByProgramItemIdAndUserId(programItemId, userId);
        return toResponse(item, Optional.of(userId));
    }

    @Transactional
    public void cancelRegistration(long userId, long programItemId) {
        ProgramRegistrationEntity reg = registrationRepository
                .findByProgramItemIdAndUserId(programItemId, userId)
                .orElseThrow(() -> new NotFoundException("Запись не найдена"));
        ProgramItemEntity item = reg.getProgramItem();
        if (Instant.now().isAfter(item.getStartsAt())) {
            throw new ForbiddenOperationException("Нельзя отменить запись после начала мероприятия");
        }
        registrationRepository.delete(reg);
        notifyNextSpotWaitIfRoom(programItemId);
    }

    @Transactional
    public void addFavorite(long userId, long programItemId) {
        ProgramItemEntity item = programItemRepository.findById(programItemId)
                .orElseThrow(() -> new NotFoundException("Пункт программы не найден"));
        if (favoriteRepository.existsByProgramItemIdAndUserId(programItemId, userId)) {
            throw new ConflictException("Уже в избранном");
        }
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        ProgramItemFavoriteEntity fav = new ProgramItemFavoriteEntity();
        fav.setUser(user);
        fav.setProgramItem(item);
        favoriteRepository.save(fav);
    }

    @Transactional
    public void removeFavorite(long userId, long programItemId) {
        if (!favoriteRepository.existsByProgramItemIdAndUserId(programItemId, userId)) {
            throw new NotFoundException("Нет в избранном");
        }
        favoriteRepository.deleteByProgramItemIdAndUserId(programItemId, userId);
    }

    @Transactional
    public void requestSpotNotification(long userId, long programItemId) {
        ProgramItemEntity item = programItemRepository.findById(programItemId)
                .orElseThrow(() -> new NotFoundException("Пункт программы не найден"));
        FestivalEntity festival = item.getFestival();
        if (festival.getStatus() != FestivalStatus.PUBLISHED && festival.getStatus() != FestivalStatus.ACTIVE) {
            throw new ForbiddenOperationException("Очередь уведомлений недоступна для этого фестиваля");
        }
        assertApprovedParticipant(userId, festival.getId());
        if (Instant.now().isAfter(item.getEndsAt())) {
            throw new ForbiddenOperationException("Мероприятие уже завершилось");
        }
        if (registrationRepository.existsByProgramItemIdAndUserId(programItemId, userId)) {
            throw new ConflictException("Вы уже записаны на это мероприятие");
        }
        long count = registrationRepository.countByProgramItemId(programItemId);
        if (count < item.getCapacity()) {
            throw new ForbiddenOperationException("Есть свободные места — запишитесь напрямую");
        }
        if (spotWaitRepository.existsByProgramItemIdAndUserId(programItemId, userId)) {
            throw new ConflictException("Вы уже в очереди на уведомление");
        }
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        ProgramItemSpotWaitEntity w = new ProgramItemSpotWaitEntity();
        w.setUser(user);
        w.setProgramItem(item);
        spotWaitRepository.save(w);
    }

    @Transactional
    public void cancelSpotNotification(long userId, long programItemId) {
        if (!spotWaitRepository.existsByProgramItemIdAndUserId(programItemId, userId)) {
            throw new NotFoundException("Нет активного запроса уведомления");
        }
        spotWaitRepository.deleteByProgramItemIdAndUserId(programItemId, userId);
    }

    private void notifyNextSpotWaitIfRoom(long programItemId) {
        ProgramItemEntity item = programItemRepository.findById(programItemId).orElse(null);
        if (item == null) {
            return;
        }
        long registered = registrationRepository.countByProgramItemId(programItemId);
        if (registered >= item.getCapacity()) {
            return;
        }
        spotWaitRepository.findFirstByProgramItem_IdOrderByCreatedAtAsc(programItemId).ifPresent(wait -> {
            FestivalEntity fest = wait.getProgramItem().getFestival();
            spotNotificationMailSender.sendSpotAvailable(
                    wait.getUser().getEmail(),
                    wait.getProgramItem().getTitle(),
                    fest.getName(),
                    fest.getId(),
                    wait.getProgramItem().getId());
            spotWaitRepository.delete(wait);
        });
    }

    private void assertApprovedParticipant(long userId, long festivalId) {
        boolean approved = applicationRepository.findByFestivalId(festivalId).stream()
                .filter(a -> a.getUser().getId().equals(userId))
                .anyMatch(a -> a.getStatus() == ApplicationStatus.APPROVED);
        if (!approved) {
            throw new ForbiddenOperationException("Нужна подтверждённая заявка на фестиваль");
        }
    }

    private void assertFestivalAllowsProgramChanges(FestivalEntity festival, long actorId) {
        if (isAdmin(actorId)) {
            return;
        }
        if (festival.getStatus() == FestivalStatus.CANCELLED || festival.getStatus() == FestivalStatus.COMPLETED) {
            throw new ForbiddenOperationException("Нельзя менять программу отменённого или завершённого фестиваля");
        }
    }

    private boolean isAdmin(long actorId) {
        return userRepository.findById(actorId)
                .map(u -> u.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ADMIN))
                .orElse(false);
    }

    private static void assertProgramWithinFestivalDates(FestivalEntity festival, Instant programStart, Instant programEnd) {
        Instant festivalStart = festival.getStartDate().atStartOfDay(ZoneOffset.UTC).toInstant();
        Instant festivalEnd = festival.getEndDate().atTime(23, 59, 59).toInstant(ZoneOffset.UTC);
        if (programStart.isBefore(festivalStart) || programEnd.isAfter(festivalEnd)) {
            throw new ForbiddenOperationException("Время мероприятия должно полностью входить в даты фестиваля");
        }
    }

    private void assertCanManageFestival(long actorId, FestivalEntity festival) {
        if (festival.getOrganizer().getId().equals(actorId)) {
            return;
        }
        UserEntity actor = userRepository.findById(actorId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        boolean admin = actor.getRoles().stream().anyMatch(r -> r.getName() == RoleName.ADMIN);
        if (!admin) {
            throw new ForbiddenOperationException("Нет прав на управление программой");
        }
    }

    private ProgramItemResponse toResponse(ProgramItemEntity item, Optional<Long> viewerUserId) {
        long registered = registrationRepository.countByProgramItemId(item.getId());
        boolean favorite = viewerUserId.filter(uid -> favoriteRepository.existsByProgramItemIdAndUserId(item.getId(), uid))
                .isPresent();
        boolean spotWait = viewerUserId.filter(uid -> spotWaitRepository.existsByProgramItemIdAndUserId(item.getId(), uid))
                .isPresent();
        boolean registeredByMe = viewerUserId
                .filter(uid -> registrationRepository.existsByProgramItemIdAndUserId(item.getId(), uid))
                .isPresent();
        return new ProgramItemResponse(
                item.getId(),
                item.getFestival().getId(),
                item.getTitle(),
                item.getDescription(),
                item.getStartsAt(),
                item.getEndsAt(),
                item.getVenue(),
                item.getCapacity(),
                registered,
                favorite,
                spotWait,
                registeredByMe);
    }
}
