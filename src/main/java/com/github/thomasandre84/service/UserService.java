package com.github.thomasandre84.service;

import com.github.thomasandre84.domain.User;
import com.github.thomasandre84.repository.UserRepository;
import io.quarkus.elytron.security.common.BcryptUtil;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class UserService {

    private final UserRepository userRepository;

    @Inject
    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Legt den Benutzer mit bcrypt-gehashtem Passwort an, falls es ihn noch nicht gibt.
     * Ein bestehender Benutzer wird nicht verändert.
     *
     * @return {@code true}, wenn der Benutzer neu angelegt wurde
     */
    @Transactional
    public boolean createUserIfMissing(String username, String plainPassword) {
        if (username == null || username.isBlank() || plainPassword == null || plainPassword.isBlank()) {
            throw new IllegalArgumentException("username and password must not be blank");
        }
        if (userRepository.findByUsername(username).isPresent()) {
            return false;
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(BcryptUtil.bcryptHash(plainPassword));
        userRepository.persist(user);
        return true;
    }
}
