package in.dicepay.reimbursement.config;

import in.dicepay.reimbursement.security.JwtAuthFilter;
import in.dicepay.reimbursement.util.JwtUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.*;

/**
 * @author Nidhishaa
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("WebSecurityConfig Tests")
class WebSecurityConfigTest {

    @Mock private JwtUtil jwtUtil;

    @Test
    @DisplayName("passwordEncoder returns BCryptPasswordEncoder")
    void testPasswordEncoder_IsBCrypt() {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        WebSecurityConfig config = new WebSecurityConfig(filter);

        PasswordEncoder encoder = config.passwordEncoder();

        assertThat(encoder).isInstanceOf(BCryptPasswordEncoder.class);
        String encoded = encoder.encode("testPassword123");
        assertThat(encoded).startsWith("$2a$");
        assertThat(encoder.matches("testPassword123", encoded)).isTrue();
        assertThat(encoder.matches("wrongPassword", encoded)).isFalse();
    }

    @Test
    @DisplayName("WebSecurityConfig accepts JwtAuthFilter via constructor")
    void testConstructor() {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        WebSecurityConfig config = new WebSecurityConfig(filter);
        assertThat(config).isNotNull();
    }

    @Test
    @DisplayName("passwordEncoder produces different hashes for same input")
    void testPasswordEncoder_DifferentHashes() {
        JwtAuthFilter filter = new JwtAuthFilter(jwtUtil);
        WebSecurityConfig config = new WebSecurityConfig(filter);
        PasswordEncoder encoder = config.passwordEncoder();

        String hash1 = encoder.encode("password");
        String hash2 = encoder.encode("password");

        assertThat(hash1).isNotEqualTo(hash2); // BCrypt uses random salt
        assertThat(encoder.matches("password", hash1)).isTrue();
        assertThat(encoder.matches("password", hash2)).isTrue();
    }
}
