package com.github.thomasandre84.service;

import com.github.thomasandre84.domain.User;
import com.github.thomasandre84.repository.UserRepository;
import io.quarkus.security.UnauthorizedException;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * Liefert den in der aktuellen Anfrage angemeldeten Benutzer als Entity.
 */
@ApplicationScoped
public class CurrentUserService {

    private final SecurityIdentity securityIdentity;
    private final UserRepository userRepository;

    @Inject
    public CurrentUserService(SecurityIdentity securityIdentity, UserRepository userRepository) {
        this.securityIdentity = securityIdentity;
        this.userRepository = userRepository;
    }

    public User getCurrentUser() {
        if (securityIdentity.isAnonymous()) {
            throw new UnauthorizedException();
        }
        return userRepository.findByUsername(securityIdentity.getPrincipal().getName())
                .orElseThrow(UnauthorizedException::new);
    }
}
