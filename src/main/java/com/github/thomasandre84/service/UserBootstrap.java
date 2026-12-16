package com.github.thomasandre84.service;

import io.quarkus.logging.Log;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Optional;

/**
 * Legt beim Start optional einen Benutzer an (z. B. {@code demo/demo} im Dev-Modus).
 * Konfiguration: {@code logbook.bootstrap-user.username} und {@code logbook.bootstrap-user.password}
 * bzw. die Umgebungsvariablen {@code LOGBOOK_BOOTSTRAP_USER_USERNAME} / {@code LOGBOOK_BOOTSTRAP_USER_PASSWORD}.
 */
@ApplicationScoped
public class UserBootstrap {

    @ConfigProperty(name = "logbook.bootstrap-user.username")
    Optional<String> username;

    @ConfigProperty(name = "logbook.bootstrap-user.password")
    Optional<String> password;

    void onStart(@Observes StartupEvent event, UserService userService) {
        if (username.isEmpty() || password.isEmpty()) {
            return;
        }
        if (userService.createUserIfMissing(username.get(), password.get())) {
            Log.infof("Bootstrap user '%s' created", username.get());
        }
    }
}
