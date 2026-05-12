package com.festival.backend.application.service;

import com.festival.backend.api.dto.ReviewCreateRequest;
import com.festival.backend.api.dto.ReviewListResponse;
import com.festival.backend.api.dto.ReviewResponse;
import com.festival.backend.domain.exception.NotFoundException;
import com.festival.backend.infrastructure.persistence.entity.ServiceReviewEntity;
import com.festival.backend.infrastructure.persistence.entity.UserEntity;
import com.festival.backend.infrastructure.persistence.repository.ServiceReviewRepository;
import com.festival.backend.infrastructure.persistence.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ServiceReviewService {

    private final ServiceReviewRepository reviewRepository;
    private final UserRepository userRepository;

    public ServiceReviewService(ServiceReviewRepository reviewRepository, UserRepository userRepository) {
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public ReviewListResponse list() {
        List<ServiceReviewEntity> rows = reviewRepository.findTop50ByOrderByCreatedAtDesc();
        List<ReviewResponse> reviews = rows.stream().map(ServiceReviewService::toDto).toList();
        long total = reviewRepository.count();
        double avg = total == 0 ? 0.0 : reviewRepository.averageStars().orElse(0.0);
        return new ReviewListResponse(reviews, avg, total);
    }

    @Transactional
    public ReviewResponse create(long userId, ReviewCreateRequest request) {
        UserEntity user = userRepository.findById(userId).orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        ServiceReviewEntity e = new ServiceReviewEntity();
        e.setUser(user);
        e.setStars(request.stars());
        e.setComment(request.comment().trim());
        ServiceReviewEntity saved = reviewRepository.save(e);
        return toDto(saved);
    }

    private static ReviewResponse toDto(ServiceReviewEntity e) {
        UserEntity u = e.getUser();
        String display = maskAuthor(u.getFirstName(), u.getLastName());
        return new ReviewResponse(e.getId(), display, e.getStars(), e.getComment(), e.getCreatedAt());
    }

    private static String maskAuthor(String first, String last) {
        String f = first == null ? "" : first.trim();
        String l = last == null ? "" : last.trim();
        if (f.isEmpty() && l.isEmpty()) {
            return "Участник";
        }
        if (l.isEmpty()) {
            return f;
        }
        String initial = l.substring(0, 1) + ".";
        if (f.isEmpty()) {
            return initial;
        }
        return f + " " + initial;
    }
}
