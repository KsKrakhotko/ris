package com.festival.backend.infrastructure.security;

import com.festival.backend.domain.model.RoleName;
import com.festival.backend.infrastructure.persistence.entity.RoleEntity;
import com.festival.backend.infrastructure.persistence.entity.UserEntity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.stream.Collectors;

public record AppUserDetails(
        Long userId,
        String email,
        String password,
        Collection<? extends GrantedAuthority> authorities) implements UserDetails {

    public static AppUserDetails from(UserEntity user) {
        Collection<GrantedAuthority> auths = user.getRoles().stream()
                .map(RoleEntity::getName)
                .map(RoleName::authority)
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
        return new AppUserDetails(user.getId(), user.getEmail(), user.getPasswordHash(), auths);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
