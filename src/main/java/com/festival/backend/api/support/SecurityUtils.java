package com.festival.backend.api.support;

import com.festival.backend.domain.exception.ForbiddenOperationException;
import com.festival.backend.infrastructure.security.AppUserDetails;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AppUserDetails details)) {
            throw new ForbiddenOperationException("Требуется аутентификация");
        }
        return details.userId();
    }

    public static AppUserDetails currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AppUserDetails details)) {
            throw new ForbiddenOperationException("Требуется аутентификация");
        }
        return details;
    }

    public static Optional<Long> optionalUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return Optional.empty();
        }
        if (auth.getPrincipal() instanceof AppUserDetails details) {
            return Optional.of(details.userId());
        }
        return Optional.empty();
    }
}
