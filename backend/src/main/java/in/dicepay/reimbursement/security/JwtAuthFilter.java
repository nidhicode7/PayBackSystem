package in.dicepay.reimbursement.security;

import in.dicepay.reimbursement.enums.UserRole;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import in.dicepay.reimbursement.util.JwtUtil;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

/**
 * JWT authentication filter that intercepts <b>every</b> HTTP request.
 *
 * <h3>Responsibilities</h3>
 * <ol>
 *   <li>Extracts the {@code Authorization: Bearer <accessToken>} header.</li>
 *   <li>Validates the <b>access</b> token via {@link JwtUtil}.</li>
 *   <li>Decodes userId (UUID) and role from the token claims.</li>
 *   <li>Builds a Spring Security {@code UsernamePasswordAuthenticationToken}
 *       with userId as principal and ROLE_xxx as authority.</li>
 *   <li>Places it in the {@code SecurityContextHolder} (thread-local).</li>
 * </ol>
 *
 * <h3>Important</h3>
 * <ul>
 *   <li>Only reads the <b>access token</b> from the Authorization header —
 *       never reads the refresh token cookie.</li>
 *   <li>Does NOT hit the database on every request — the JWT is self-contained.</li>
 *   <li>If the token is missing/invalid, the filter simply does not set any
 *       authentication — Spring Security will deny protected routes with 401.</li>
 * </ul>
 * @author Nidhishaa
 */
@Component
@Slf4j
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    public JwtAuthFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getRequestURI();
        // Strip context path if present (e.g., /api)
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty()) {
            path = path.substring(contextPath.length());
        }
        return path.startsWith("/auth/");
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        // 1. Extract the Authorization header
        String authHeader = request.getHeader(AUTHORIZATION_HEADER);

        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            // No Bearer token — continue as anonymous
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length());

        // 2. Validate it is a valid ACCESS token (not refresh)
        if (!jwtUtil.isValidAccessToken(token)) {
            log.warn("Invalid or expired access token for request: {} {}",
                    request.getMethod(), request.getRequestURI());
            filterChain.doFilter(request, response);
            return;
        }

        // 3. Extract claims — userId (UUID) and role
        UUID userId = jwtUtil.extractUserId(token);
        UserRole role = jwtUtil.extractRole(token);

        // 4. Build Authentication with userId as principal, ROLE_xxx as authority
        List<SimpleGrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + role.name())
        );

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(userId.toString(), null, authorities);
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

        // 5. Set in SecurityContext (thread-local — safe per request)
        SecurityContextHolder.getContext().setAuthentication(authentication);

        log.debug("JWT authenticated — userId: {}, role: {}, uri: {}",
                userId, role, request.getRequestURI());

        filterChain.doFilter(request, response);
    }
}
