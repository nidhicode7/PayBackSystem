package in.dicepay.reimbursement.security;

import in.dicepay.reimbursement.enums.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * @author Nidhishaa
 */
@DisplayName("SecurityUtils Tests")
class SecurityUtilsTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private void setAuthentication(UUID userId, UserRole role) {
        List<SimpleGrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + role.name()));
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userId.toString(), null, authorities);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @Test @DisplayName("getCurrentUserId - Returns valid UUID")
    void testGetCurrentUserId() {
        UUID userId = UUID.randomUUID();
        setAuthentication(userId, UserRole.EMPLOYEE);

        assertThat(SecurityUtils.getCurrentUserId()).isEqualTo(userId);
    }

    @Test @DisplayName("getAuthenticatedUserId - Delegates to getCurrentUserId")
    void testGetAuthenticatedUserId() {
        UUID userId = UUID.randomUUID();
        setAuthentication(userId, UserRole.EMPLOYEE);

        assertThat(SecurityUtils.getAuthenticatedUserId()).isEqualTo(userId);
    }

    @Test @DisplayName("getCurrentUserRole - Returns EMPLOYEE")
    void testGetCurrentUserRole_Employee() {
        setAuthentication(UUID.randomUUID(), UserRole.EMPLOYEE);

        assertThat(SecurityUtils.getCurrentUserRole()).isEqualTo(UserRole.EMPLOYEE);
    }

    @Test @DisplayName("getCurrentUserRole - Returns ADMIN")
    void testGetCurrentUserRole_Admin() {
        setAuthentication(UUID.randomUUID(), UserRole.ADMIN);

        assertThat(SecurityUtils.getCurrentUserRole()).isEqualTo(UserRole.ADMIN);
    }

    @Test @DisplayName("hasRole - True for matching role")
    void testHasRole_True() {
        setAuthentication(UUID.randomUUID(), UserRole.ADMIN);

        assertThat(SecurityUtils.hasRole(UserRole.ADMIN)).isTrue();
    }

    @Test @DisplayName("hasRole - False for non-matching role")
    void testHasRole_False() {
        setAuthentication(UUID.randomUUID(), UserRole.EMPLOYEE);

        assertThat(SecurityUtils.hasRole(UserRole.ADMIN)).isFalse();
    }

    @Test @DisplayName("isAdmin - True for ADMIN role")
    void testIsAdmin_True() {
        setAuthentication(UUID.randomUUID(), UserRole.ADMIN);

        assertThat(SecurityUtils.isAdmin()).isTrue();
    }

    @Test @DisplayName("isAdmin - False for EMPLOYEE role")
    void testIsAdmin_False() {
        setAuthentication(UUID.randomUUID(), UserRole.EMPLOYEE);

        assertThat(SecurityUtils.isAdmin()).isFalse();
    }

    @Test @DisplayName("getCurrentUserId - No authentication throws IllegalStateException")
    void testGetCurrentUserId_NoAuth() {
        assertThatThrownBy(SecurityUtils::getCurrentUserId)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No authenticated user found");
    }

    @Test @DisplayName("getCurrentUserId - Null principal throws IllegalStateException")
    void testGetCurrentUserId_NullPrincipal() {
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(null, null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertThatThrownBy(SecurityUtils::getCurrentUserId)
                .isInstanceOf(IllegalStateException.class);
    }

    @Test @DisplayName("getCurrentUserId - Invalid UUID principal throws IllegalStateException")
    void testGetCurrentUserId_InvalidUUID() {
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken("not-a-uuid", null,
                        List.of(new SimpleGrantedAuthority("ROLE_EMPLOYEE")));
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertThatThrownBy(SecurityUtils::getCurrentUserId)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not a valid UUID");
    }

    @Test @DisplayName("getCurrentUserRole - No authorities throws IllegalStateException")
    void testGetCurrentUserRole_NoAuthorities() {
        UUID userId = UUID.randomUUID();
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userId.toString(), null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertThatThrownBy(SecurityUtils::getCurrentUserRole)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No role found");
    }

    @Test @DisplayName("getCurrentUserRole - Invalid role throws IllegalStateException")
    void testGetCurrentUserRole_InvalidRole() {
        UUID userId = UUID.randomUUID();
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(userId.toString(), null,
                        List.of(new SimpleGrantedAuthority("ROLE_INVALID")));
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertThatThrownBy(SecurityUtils::getCurrentUserRole)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid role");
    }

    @Test @DisplayName("getCurrentUserRole - Null authorities throws IllegalStateException")
    void testGetCurrentUserRole_NullAuthorities() {
        UUID userId = UUID.randomUUID();
        // Create authentication with null authorities
        Authentication auth = new Authentication() {
            @Override public Collection<? extends GrantedAuthority> getAuthorities() { return null; }
            @Override public Object getCredentials() { return null; }
            @Override public Object getDetails() { return null; }
            @Override public Object getPrincipal() { return userId.toString(); }
            @Override public boolean isAuthenticated() { return true; }
            @Override public void setAuthenticated(boolean isAuthenticated) {}
            @Override public String getName() { return userId.toString(); }
        };
        SecurityContextHolder.getContext().setAuthentication(auth);

        assertThatThrownBy(SecurityUtils::getCurrentUserRole)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No role found");
    }
}
