package com.terminko.backend.scheduling;

import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.shared.exception.BusinessValidationException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AppointmentCreationPolicyTest {
    private static UsernamePasswordAuthenticationToken caller(String role) {
        return new UsernamePasswordAuthenticationToken(
                "test", "", List.of(new SimpleGrantedAuthority(role)));
    }

    @Test
    void defaultsSourceFromCallerRole() {
        assertEquals(AppointmentSource.ADMIN,
                AppointmentCreationPolicy.resolveSource(null, caller("ROLE_ADMIN")));
        assertEquals(AppointmentSource.AI_CALL,
                AppointmentCreationPolicy.resolveSource(null, caller("ROLE_AGENT")));
    }

    @Test
    void rejectsSourceFromAnotherRole() {
        assertThrows(BusinessValidationException.class,
                () -> AppointmentCreationPolicy.resolveSource(AppointmentSource.AI_CALL, caller("ROLE_ADMIN")));
        assertThrows(BusinessValidationException.class,
                () -> AppointmentCreationPolicy.resolveSource(AppointmentSource.ADMIN, caller("ROLE_AGENT")));
        assertThrows(BusinessValidationException.class,
                () -> AppointmentCreationPolicy.resolveSource(AppointmentSource.API, caller("ROLE_AGENT")));
    }

    @Test
    void acceptsExplicitSourceWithinRole() {
        assertEquals(AppointmentSource.ADMIN,
                AppointmentCreationPolicy.resolveSource(AppointmentSource.ADMIN, caller("ROLE_ADMIN")));
        assertEquals(AppointmentSource.API,
                AppointmentCreationPolicy.resolveSource(AppointmentSource.API, caller("ROLE_ADMIN")));
        assertEquals(AppointmentSource.AI_CALL,
                AppointmentCreationPolicy.resolveSource(AppointmentSource.AI_CALL, caller("ROLE_AGENT")));
    }
}
