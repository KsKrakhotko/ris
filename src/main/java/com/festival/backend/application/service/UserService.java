package com.festival.backend.application.service;

import com.festival.backend.api.dto.ChangePasswordRequest;
import com.festival.backend.api.dto.ConfirmEmailChangeRequest;
import com.festival.backend.api.dto.AdminStatsResponse;
import com.festival.backend.api.dto.SendEmailChangeCodeRequest;
import com.festival.backend.api.dto.UpdateProfileRequest;
import com.festival.backend.api.dto.UpdateUserRolesRequest;
import com.festival.backend.api.dto.UserProfileResponse;
import com.festival.backend.domain.exception.DomainException;
import com.festival.backend.domain.exception.NotFoundException;
import com.festival.backend.domain.model.ApplicationStatus;
import com.festival.backend.domain.model.FestivalStatus;
import com.festival.backend.domain.model.RoleName;
import com.festival.backend.infrastructure.persistence.entity.RoleEntity;
import com.festival.backend.infrastructure.persistence.entity.UserEntity;
import com.festival.backend.infrastructure.persistence.repository.FestivalApplicationRepository;
import com.festival.backend.infrastructure.persistence.repository.FestivalRepository;
import com.festival.backend.infrastructure.persistence.repository.ProgramItemRepository;
import com.festival.backend.infrastructure.persistence.repository.ProgramRegistrationRepository;
import com.festival.backend.infrastructure.persistence.repository.RoleRepository;
import com.festival.backend.infrastructure.persistence.repository.ServiceReviewRepository;
import com.festival.backend.infrastructure.persistence.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final EmailChangeVerificationService emailChangeVerificationService;
    private final PasswordEncoder passwordEncoder;
    private final FestivalRepository festivalRepository;
    private final FestivalApplicationRepository festivalApplicationRepository;
    private final ProgramItemRepository programItemRepository;
    private final ProgramRegistrationRepository programRegistrationRepository;
    private final ServiceReviewRepository serviceReviewRepository;

    public UserService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            EmailChangeVerificationService emailChangeVerificationService,
            PasswordEncoder passwordEncoder,
            FestivalRepository festivalRepository,
            FestivalApplicationRepository festivalApplicationRepository,
            ProgramItemRepository programItemRepository,
            ProgramRegistrationRepository programRegistrationRepository,
            ServiceReviewRepository serviceReviewRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.emailChangeVerificationService = emailChangeVerificationService;
        this.passwordEncoder = passwordEncoder;
        this.festivalRepository = festivalRepository;
        this.festivalApplicationRepository = festivalApplicationRepository;
        this.programItemRepository = programItemRepository;
        this.programRegistrationRepository = programRegistrationRepository;
        this.serviceReviewRepository = serviceReviewRepository;
    }

    @Transactional(readOnly = true)
    public UserProfileResponse me(long userId) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        return toProfile(user);
    }

    @Transactional(readOnly = true)
    public Page<UserProfileResponse> listAll(Pageable pageable) {
        return userRepository.findAll(pageable).map(UserService::toProfile);
    }

    @Transactional
    public UserProfileResponse updateRoles(long userId, UpdateUserRolesRequest request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        Set<RoleEntity> roles = new HashSet<>();
        for (RoleName name : request.roles()) {
            RoleEntity role = roleRepository.findByName(name)
                    .orElseThrow(() -> new NotFoundException("Роль не найдена: " + name));
            roles.add(role);
        }
        user.getRoles().clear();
        user.getRoles().addAll(roles);
        userRepository.save(user);
        return toProfile(user);
    }

    @Transactional
    public UserProfileResponse updateProfile(long userId, UpdateProfileRequest request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        user.setFirstName(request.firstName().trim());
        user.setLastName(request.lastName().trim());
        userRepository.save(user);
        return toProfile(user);
    }

    @Transactional(readOnly = true)
    public void sendEmailChangeCode(long userId, SendEmailChangeCodeRequest request) {
        emailChangeVerificationService.sendCode(userId, request.newEmail());
    }

    @Transactional
    public UserProfileResponse confirmEmailChange(long userId, ConfirmEmailChangeRequest request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        String newEmail = emailChangeVerificationService.verifyAndConsume(userId, request.newEmail(), request.verificationCode());
        user.setEmail(newEmail.toLowerCase(Locale.ROOT));
        userRepository.save(user);
        return toProfile(user);
    }

    @Transactional
    public void changePassword(long userId, ChangePasswordRequest request) {
        UserEntity user = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        String currentHash = user.getPasswordHash();
        if (currentHash == null || currentHash.isBlank()) {
            throw new DomainException("Для этого аккаунта нельзя сменить пароль через текущий пароль");
        }
        if (!passwordEncoder.matches(request.currentPassword(), currentHash)) {
            throw new DomainException("Текущий пароль неверный");
        }
        if (passwordEncoder.matches(request.newPassword(), currentHash)) {
            throw new DomainException("Новый пароль должен отличаться от текущего");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public AdminStatsResponse adminStats() {
        return new AdminStatsResponse(
                userRepository.count(),
                festivalRepository.count(),
                festivalRepository.countByStatus(FestivalStatus.DRAFT),
                festivalRepository.countByStatus(FestivalStatus.PUBLISHED),
                festivalRepository.countByStatus(FestivalStatus.ACTIVE),
                festivalRepository.countByStatus(FestivalStatus.COMPLETED),
                festivalRepository.countByStatus(FestivalStatus.CANCELLED),
                festivalApplicationRepository.count(),
                festivalApplicationRepository.countByStatus(ApplicationStatus.PENDING),
                festivalApplicationRepository.countByStatus(ApplicationStatus.APPROVED),
                festivalApplicationRepository.countByStatus(ApplicationStatus.REJECTED),
                programItemRepository.count(),
                programRegistrationRepository.count(),
                serviceReviewRepository.count());
    }

    private static UserProfileResponse toProfile(UserEntity user) {
        Set<RoleName> names = user.getRoles().stream().map(RoleEntity::getName).collect(Collectors.toSet());
        return new UserProfileResponse(user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(), names);
    }
}
