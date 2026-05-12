package com.festival.backend.infrastructure.security.oauth;

import com.festival.backend.domain.model.RoleName;
import com.festival.backend.infrastructure.persistence.entity.RoleEntity;
import com.festival.backend.infrastructure.persistence.entity.UserEntity;
import com.festival.backend.infrastructure.persistence.repository.RoleRepository;
import com.festival.backend.infrastructure.persistence.repository.UserRepository;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class CustomOidcUserService extends OidcUserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;

    public CustomOidcUserService(UserRepository userRepository, RoleRepository roleRepository) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
    }

    @Override
    @Transactional
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = super.loadUser(userRequest);
        String sub = oidcUser.getSubject();
        String email = oidcUser.getEmail();
        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException("email_missing");
        }
        String given = oidcUser.getGivenName() != null ? oidcUser.getGivenName() : "User";
        String family = oidcUser.getFamilyName() != null ? oidcUser.getFamilyName() : "";

        Optional<UserEntity> bySub = userRepository.findByGoogleSub(sub);
        if (bySub.isPresent()) {
            return oidcUser;
        }

        Optional<UserEntity> byEmail = userRepository.findByEmail(email);
        if (byEmail.isPresent()) {
            UserEntity user = byEmail.get();
            user.setGoogleSub(sub);
            userRepository.save(user);
            return oidcUser;
        }

        UserEntity user = new UserEntity();
        user.setEmail(email);
        user.setGoogleSub(sub);
        user.setFirstName(given);
        user.setLastName(family);
        user.setPasswordHash(null);
        user.setEnabled(true);
        RoleEntity role = roleRepository.findByName(RoleName.PARTICIPANT)
                .orElseThrow(() -> new OAuth2AuthenticationException("role_not_found"));
        user.getRoles().add(role);
        userRepository.save(user);
        return oidcUser;
    }
}
