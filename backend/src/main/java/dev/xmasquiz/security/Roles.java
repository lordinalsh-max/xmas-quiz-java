package dev.xmasquiz.security;

import java.util.Arrays;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Application roles. In {@code @PreAuthorize} expressions they're written without the
 * prefix, e.g. {@code hasRole('ADMIN')}.
 */
public enum Roles {
    ADMIN,
    HOST,
    PLAYER;

    public String authority() {
        return "ROLE_" + name();
    }

    /**
     * True if the current caller has any of the given roles. Used for field-level checks that
     * should return {@code null} instead of an error. {@code @PreAuthorize} would fail the
     * field with a top-level error.
     */
    public static boolean currentUserHasAny(Roles... roles) {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) {
            return false;
        }
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(granted -> Arrays.stream(roles).anyMatch(role -> role.authority().equals(granted)));
    }
}
