package com.festival.backend.api.dto;

import com.festival.backend.domain.model.RoleName;

import java.util.Set;

public record UserProfileResponse(long id, String email, String firstName, String lastName, Set<RoleName> roles) {
}
