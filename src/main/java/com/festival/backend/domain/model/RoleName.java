package com.festival.backend.domain.model;

public enum RoleName {
    ADMIN,
    ORGANIZER,
    PARTICIPANT;

    public String authority() {
        return "ROLE_" + name();
    }
}
