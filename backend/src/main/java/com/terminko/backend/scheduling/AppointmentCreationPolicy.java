package com.terminko.backend.scheduling;

import com.terminko.backend.scheduling.entity.AppointmentSource;
import com.terminko.backend.shared.exception.BusinessValidationException;
import org.springframework.security.core.Authentication;

/** Determines the persisted source from the authenticated caller's role. */
public final class AppointmentCreationPolicy {
    private AppointmentCreationPolicy() {
    }

    public static AppointmentSource resolveSource(AppointmentSource requested, Authentication authentication) {
        var admin = hasRole(authentication, "ROLE_ADMIN");
        var agent = hasRole(authentication, "ROLE_AGENT");
        if (requested == null) {
            if (admin) return AppointmentSource.ADMIN;
            if (agent) return AppointmentSource.AI_CALL;
        } else if ((requested == AppointmentSource.ADMIN || requested == AppointmentSource.API) && admin) {
            return requested;
        } else if (requested == AppointmentSource.AI_CALL && agent) {
            return requested;
        }
        throw new BusinessValidationException("Appointment source is not allowed for caller role.");
    }

    private static boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> role.equals(authority.getAuthority()));
    }
}
