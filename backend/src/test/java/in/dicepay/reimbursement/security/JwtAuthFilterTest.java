package in.dicepay.reimbursement.security;

import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * @author Nidhishaa
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("JwtAuthFilter Tests")
@SuppressWarnings("null")
class JwtAuthFilterTest {

    @Mock private JwtUtil jwtUtil;
    @Mock private FilterChain filterChain;

    @InjectMocks private JwtAuthFilter jwtAuthFilter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test @DisplayName("shouldNotFilter returns true for /auth/ paths")
    void testShouldNotFilter_AuthPath() {
        request.setRequestURI("/auth/login");
        assertThat(jwtAuthFilter.shouldNotFilter(request)).isTrue();
    }

    @Test @DisplayName("shouldNotFilter returns true for /auth/register")
    void testShouldNotFilter_RegisterPath() {
        request.setRequestURI("/auth/register");
        assertThat(jwtAuthFilter.shouldNotFilter(request)).isTrue();
    }

    @Test @DisplayName("shouldNotFilter returns false for /api/ paths")
    void testShouldNotFilter_ApiPath() {
        request.setRequestURI("/api/claims");
        assertThat(jwtAuthFilter.shouldNotFilter(request)).isFalse();
    }

    @Test @DisplayName("shouldNotFilter strips context path")
    void testShouldNotFilter_WithContextPath() {
        request.setContextPath("/app");
        request.setRequestURI("/app/auth/login");
        assertThat(jwtAuthFilter.shouldNotFilter(request)).isTrue();
    }

    @Test @DisplayName("doFilterInternal - No Authorization header")
    void testDoFilter_NoAuthHeader() throws ServletException, IOException {
        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test @DisplayName("doFilterInternal - Non-Bearer header")
    void testDoFilter_NonBearerHeader() throws ServletException, IOException {
        request.addHeader("Authorization", "Basic abc123");

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test @DisplayName("doFilterInternal - Invalid token")
    void testDoFilter_InvalidToken() throws ServletException, IOException {
        request.addHeader("Authorization", "Bearer invalid-token");
        when(jwtUtil.isValidAccessToken("invalid-token")).thenReturn(false);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test @DisplayName("doFilterInternal - Valid token sets authentication")
    void testDoFilter_ValidToken() throws ServletException, IOException {
        UUID userId = UUID.randomUUID();
        String token = "valid-token";

        request.addHeader("Authorization", "Bearer " + token);
        when(jwtUtil.isValidAccessToken(token)).thenReturn(true);
        when(jwtUtil.extractUserId(token)).thenReturn(userId);
        when(jwtUtil.extractRole(token)).thenReturn(UserRole.EMPLOYEE);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        verify(filterChain).doFilter(request, response);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        assertThat(SecurityContextHolder.getContext().getAuthentication().getPrincipal())
                .isEqualTo(userId.toString());
        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
                .anyMatch(a -> a.getAuthority().equals("ROLE_EMPLOYEE"));
    }

    @Test @DisplayName("doFilterInternal - Valid token with ADMIN role")
    void testDoFilter_ValidToken_AdminRole() throws ServletException, IOException {
        UUID userId = UUID.randomUUID();
        String token = "admin-token";

        request.addHeader("Authorization", "Bearer " + token);
        when(jwtUtil.isValidAccessToken(token)).thenReturn(true);
        when(jwtUtil.extractUserId(token)).thenReturn(userId);
        when(jwtUtil.extractRole(token)).thenReturn(UserRole.ADMIN);

        jwtAuthFilter.doFilterInternal(request, response, filterChain);

        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    @Test @DisplayName("shouldNotFilter returns false for /api/admin paths")
    void testShouldNotFilter_AdminApiPath() {
        request.setRequestURI("/api/admin/claims");
        assertThat(jwtAuthFilter.shouldNotFilter(request)).isFalse();
    }
}
