package in.dicepay.reimbursement.security;

import in.dicepay.reimbursement.enums.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

/**
 * Thread-safe utility for extracting the authenticated user's credentials
 * from the {@link SecurityContextHolder}.
 *
 * <p>The {@link JwtAuthFilter} stores the userId (as a {@code String}) in
 * {@code Authentication.principal} and the role as a {@code ROLE_xxx}
 * granted authority.  This class provides convenient, null-safe accessors
 * so that controllers never touch the SecurityContext directly.</p>
 *
 * <h3>Usage in controllers</h3>
 * <pre>{@code
 *   UUID userId = SecurityUtils.getCurrentUserId();
 *   UserRole role = SecurityUtils.getCurrentUserRole();
 * }</pre>
 * @author Nidhishaa
 */
public final class SecurityUtils {

    private static final Logger log = LoggerFactory.getLogger(SecurityUtils.class);

    private SecurityUtils() {
        // utility class — no instances
    }

    /**
     * Returns the authenticated user's UUID.
     *
     * @throws IllegalStateException if there is no authenticated user
     */
    public static UUID getCurrentUserId() {
        Authentication auth = getAuthentication();
        // getAuthentication() guarantees auth and auth.getPrincipal() are non-null
        Object principal = auth.getPrincipal();
        try {
            UUID userId = UUID.fromString(principal.toString());
            log.debug("Resolved current userId: {}", userId);
            return userId;
        } catch (IllegalArgumentException e) {
            log.error("Principal is not a valid UUID: {}", principal);
            throw new IllegalStateException(
                    "Principal is not a valid UUID: " + principal, e);
        }
    }

    /**
     * Alias for {@link #getCurrentUserId()} — used by controllers.
     */
    public static UUID getAuthenticatedUserId() {
        return getCurrentUserId();
    }

    /**
     * Returns the authenticated user's role.
     *
     * @throws IllegalStateException if there is no authenticated user or no role
     */
    public static UserRole getCurrentUserRole() {
        Authentication auth = getAuthentication();
        if (auth.getAuthorities() == null || auth.getAuthorities().isEmpty()) {
            log.error("No role found in SecurityContext for principal: {}", auth.getPrincipal());
            throw new IllegalStateException("No role found in SecurityContext");
        }
        return auth.getAuthorities().stream()
                .findFirst()
                .map(a -> {
                    try {
                        UserRole role = UserRole.valueOf(a.getAuthority().replace("ROLE_", ""));
                        log.debug("Resolved current user role: {}", role);
                        return role;
                    } catch (IllegalArgumentException e) {
                        log.error("Invalid role in SecurityContext: {}", a.getAuthority());
                        throw new IllegalStateException(
                                "Invalid role in SecurityContext: " + a.getAuthority(), e);
                    }
                })
                .orElseThrow(() -> {
                    log.error("No role authority found in SecurityContext");
                    return new IllegalStateException("No role found in SecurityContext");
                });
    }

    /**
     * Checks whether the current user has the given role.
     */
    public static boolean hasRole(UserRole role) {
        return getCurrentUserRole() == role;
    }

    /**
     * Shorthand — returns {@code true} when the caller is an ADMIN.
     */
    public static boolean isAdmin() {
        return hasRole(UserRole.ADMIN);
    }

    // ----------------------------------------------------------------
    // Internal helper
    // ----------------------------------------------------------------

    private static Authentication getAuthentication() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getPrincipal() == null) {
            log.warn("Attempted to access SecurityContext without authentication");
            throw new IllegalStateException(
                    "No authenticated user found in SecurityContext");
        }
        return auth;
    }
}
