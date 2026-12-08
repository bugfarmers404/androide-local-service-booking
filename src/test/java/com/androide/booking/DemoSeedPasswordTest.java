package com.androide.booking;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class DemoSeedPasswordTest {
    @Test void demoSeedHashMatchesDocumentedPassword() {
        String hash = "$2a$10$pabnV/J1GgOBl/VhicY2Iuv7qnARfxVNWoCaDap2P7YS6dRAQp3rC";
        assertTrue(new BCryptPasswordEncoder().matches("DevPass123", hash));
    }
}
