package in.dicepay.reimbursement.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * CORS Configuration for cross-origin requests from frontend.
 * Origins come from {@code app.cors.allowed-origins} (env {@code CORS_ALLOWED_ORIGINS},
 * comma-separated); defaults to the Vue dev server on port 5173.
 * @author Nidhishaa
 */
@Configuration(proxyBeanMethods = false)
public class CorsConfig {

    private static final Logger log = LoggerFactory.getLogger(CorsConfig.class);

    static final String DEFAULT_ALLOWED_ORIGINS = "http://localhost:5173";

    private final List<String> allowedOrigins;

    public CorsConfig() {
        this(DEFAULT_ALLOWED_ORIGINS);
    }

    @Autowired
    public CorsConfig(@Value("${app.cors.allowed-origins:" + DEFAULT_ALLOWED_ORIGINS + "}") String allowedOrigins) {
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toList();
    }

    /**
     * Configure CORS settings to allow frontend requests.
     * Allows:
     * - Origins: the configured allowed origins
     * - Methods: GET, POST, PUT, PATCH, DELETE, OPTIONS
     * - Headers: All
     * - Credentials: Cookies/auth headers allowed
     *
     * @return CorsConfigurationSource with configured CORS policies
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        
        // Allow frontend origins
        configuration.setAllowedOrigins(allowedOrigins);
        
        // Allow all common HTTP methods
        configuration.setAllowedMethods(Arrays.asList(
            "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"
        ));
        
        // Allow all headers
        configuration.setAllowedHeaders(Arrays.asList("*"));
        
        // Allow credentials (cookies, authorization headers)
        configuration.setAllowCredentials(true);
        
        // Allow exposing custom headers like Authorization and Set-Cookie
        configuration.setExposedHeaders(Arrays.asList(
            "Authorization",
            "Content-Type",
            "Set-Cookie"
        ));
        
        // Cache CORS preflight for 1 hour
        configuration.setMaxAge(3600L);
        
        // Apply to all endpoints
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        
        log.info("CORS configured — allowedOrigins: {}, credentials: true, maxAge: 3600s",
                configuration.getAllowedOrigins());
        return source;
    }
}
