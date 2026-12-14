package in.dicepay.reimbursement.config;

import jakarta.servlet.DispatcherType;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

import in.dicepay.reimbursement.security.JwtAuthFilter;

/**
 * Security Configuration for the application.
 * Configures Spring Security with:
 * - JWT-based stateless authentication
 * - CSRF protection disabled (for REST APIs)
 * - Public endpoints: /auth/login, /auth/register
 * - All other endpoints require authentication
 * - BCrypt password encoding
 * @author Nidhishaa
 */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class WebSecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(WebSecurityConfig.class);

    private final JwtAuthFilter jwtAuthFilter;

    public WebSecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    /**
     * Defines the security filter chain.
     *
     * Configuration:
     * 1. Disables CSRF (appropriate for stateless REST APIs)
     * 2. Enables JWT authentication filter before UsernamePasswordAuthenticationFilter
     * 3. Configures stateless session management (no session cookies)
     * 4. Permits public access to auth endpoints
     * 5. Requires authentication for all other endpoints
     * 6. Disables form login and HTTP basic auth
     *
     * @param http HttpSecurity configuration object
     * @return Configured SecurityFilterChain
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, CorsConfigurationSource corsConfigurationSource) throws Exception {
        http
                // Enable CORS with configuration from CorsConfigurationSource
                .cors(cors -> cors.configurationSource(corsConfigurationSource))

                // Disable CSRF for REST APIs (clients send tokens, not session cookies)
                .csrf(csrf -> csrf.disable())

                // Configure session management as STATELESS (no session cookies)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                // Configure authorization
                .authorizeHttpRequests(auth -> auth
                        // Allow ASYNC & ERROR dispatches (needed for StreamingResponseBody CSV export)
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()

                        // Allow CORS preflight requests
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // Public endpoints - no authentication required
                        .requestMatchers("/auth/login", "/auth/register", "/auth/logout", "/auth/refresh", "/auth/admin/login").permitAll()
                        
                        // 2FA endpoints - no authentication required
                        .requestMatchers("/auth/login-2fa", "/auth/admin/login-2fa", "/auth/verify-otp").permitAll()

                        // Swagger UI & OpenAPI docs
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()

                        // Actuator health endpoint — used by Docker/Rancher health checks
                        .requestMatchers("/actuator/health").permitAll()

                        // Admin endpoints — only ADMIN role allowed
                        .requestMatchers("/admin/**").hasRole("ADMIN")

                        // All other endpoints require authentication
                        .anyRequest().authenticated()
                )

                // Add JWT filter before username/password filter
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)

                // Disable form login (using JWT instead)
                .formLogin(form -> form.disable())

                // Disable HTTP basic authentication (using JWT instead)
                .httpBasic(basic -> basic.disable());

        log.info("Security filter chain configured — stateless JWT auth, CORS enabled, CSRF disabled");
        return http.build();
    }

    /**
     * Password encoder bean using BCrypt.
     * BCrypt automatically handles salt generation and is suitable for production use.
     *
     * Password strength: Uses default strength of 10
     *
     * @return BCryptPasswordEncoder instance
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        log.info("Initialising BCryptPasswordEncoder (default strength: 10)");
        return new BCryptPasswordEncoder();
    }
}
