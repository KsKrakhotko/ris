package com.festival.backend.api.dto;

import com.festival.backend.domain.model.RoleName;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record UpdateUserRolesRequest(@NotEmpty Set<RoleName> roles) {
}
