package in.dicepay.reimbursement.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Simple protected endpoint for testing JWT authentication end-to-end.
 * Returns the authenticated user's principal (email) and authorities.
 * @author Nidhishaa
 */
@RestController
@RequestMapping("/api")
public class ProtectedController {

    private static final Logger log = LoggerFactory.getLogger(ProtectedController.class);

    @GetMapping("/protected")
    public ResponseEntity<Map<String, Object>> protectedEndpoint(Authentication authentication) {
        if (authentication == null) {
            log.warn("Protected endpoint accessed without authentication");
            return ResponseEntity.status(401).body(Map.of("error", "Unauthorized"));
        }

        log.info("Protected endpoint accessed by principal: {}", authentication.getPrincipal());

        return ResponseEntity.ok(Map.of(
                "principal", authentication.getPrincipal(),
                "authorities", authentication.getAuthorities()
        ));
    }
}

