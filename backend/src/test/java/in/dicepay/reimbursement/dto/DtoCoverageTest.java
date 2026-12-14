package in.dicepay.reimbursement.dto;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * @author Nidhishaa
 */
@DisplayName("DTO Coverage Tests")
class DtoCoverageTest {

    // ---- AuthResponse ----

    @Test
    @DisplayName("AuthResponse - All-args constructor and getters")
    void testAuthResponse_AllArgs() {
        UUID userId = UUID.randomUUID();
        AuthResponse resp = new AuthResponse("token", "refresh", "a@b.com",
                "EMPLOYEE", "John", userId, "Success");

        assertThat(resp.getToken()).isEqualTo("token");
        assertThat(resp.getRefreshToken()).isEqualTo("refresh");
        assertThat(resp.getEmail()).isEqualTo("a@b.com");
        assertThat(resp.getRole()).isEqualTo("EMPLOYEE");
        assertThat(resp.getName()).isEqualTo("John");
        assertThat(resp.getUserId()).isEqualTo(userId);
        assertThat(resp.getMessage()).isEqualTo("Success");
    }
/**
 * @author Nidhishaa
 */
    @Test
    @DisplayName("AuthResponse - No-args constructor and setters")
    void testAuthResponse_NoArgs() {
        AuthResponse resp = new AuthResponse();
        UUID userId = UUID.randomUUID();

        resp.setToken("t");
        resp.setRefreshToken("r");
        resp.setEmail("e@e.com");
        resp.setRole("ADMIN");
        resp.setName("Jane");
        resp.setUserId(userId);
        resp.setMessage("msg");

        assertThat(resp.getToken()).isEqualTo("t");
        assertThat(resp.getRefreshToken()).isEqualTo("r");
        assertThat(resp.getEmail()).isEqualTo("e@e.com");
        assertThat(resp.getRole()).isEqualTo("ADMIN");
        assertThat(resp.getName()).isEqualTo("Jane");
        assertThat(resp.getUserId()).isEqualTo(userId);
        assertThat(resp.getMessage()).isEqualTo("msg");
    }

    @Test
    @DisplayName("AuthResponse - Builder")
    void testAuthResponse_Builder() {
        UUID userId = UUID.randomUUID();
        AuthResponse resp = AuthResponse.builder()
                .token("t").refreshToken("r").email("e@e.com")
                .role("ADMIN").name("Jane").userId(userId).message("ok")
                .build();

        assertThat(resp.getToken()).isEqualTo("t");
        assertThat(resp.getRefreshToken()).isEqualTo("r");
        assertThat(resp.getUserId()).isEqualTo(userId);
    }

    @Test
    @DisplayName("AuthResponse - equals and hashCode")
    void testAuthResponse_EqualsHashCode() {
        AuthResponse a = AuthResponse.builder().token("t").email("e@e.com").build();
        AuthResponse b = AuthResponse.builder().token("t").email("e@e.com").build();
        AuthResponse c = AuthResponse.builder().token("x").email("y@y.com").build();

        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(c);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
        assertThat(a).isEqualTo(a); // same object
        assertThat(a).isNotEqualTo(null);
        assertThat(a).isNotEqualTo("string");
    }

    // ---- LoginResponse ----

    @Test
    @DisplayName("LoginResponse - All-args constructor and getters")
    void testLoginResponse_AllArgs() {
        LoginResponse resp = new LoginResponse("access", 3600, "uid", "John", "j@j.com", "EMPLOYEE");

        assertThat(resp.getAccessToken()).isEqualTo("access");
        assertThat(resp.getExpiresIn()).isEqualTo(3600);
        assertThat(resp.getUserId()).isEqualTo("uid");
        assertThat(resp.getName()).isEqualTo("John");
        assertThat(resp.getEmail()).isEqualTo("j@j.com");
        assertThat(resp.getRole()).isEqualTo("EMPLOYEE");
    }

    @Test
    @DisplayName("LoginResponse - No-args constructor and setters")
    void testLoginResponse_NoArgs() {
        LoginResponse resp = new LoginResponse();
        resp.setAccessToken("at");
        resp.setExpiresIn(7200);
        resp.setUserId("u");
        resp.setName("Jane");
        resp.setEmail("jane@test.com");
        resp.setRole("ADMIN");

        assertThat(resp.getAccessToken()).isEqualTo("at");
        assertThat(resp.getExpiresIn()).isEqualTo(7200);
        assertThat(resp.getUserId()).isEqualTo("u");
        assertThat(resp.getName()).isEqualTo("Jane");
        assertThat(resp.getEmail()).isEqualTo("jane@test.com");
        assertThat(resp.getRole()).isEqualTo("ADMIN");
    }

    @Test
    @DisplayName("LoginResponse - Builder")
    void testLoginResponse_Builder() {
        LoginResponse resp = LoginResponse.builder()
                .accessToken("at").expiresIn(1000).userId("u")
                .name("N").email("e").role("R").build();

        assertThat(resp.getAccessToken()).isEqualTo("at");
        assertThat(resp.getExpiresIn()).isEqualTo(1000);
    }

    // ---- RegisterResponse ----

    @Test
    @DisplayName("RegisterResponse - Constructor")
    void testRegisterResponse_Constructor() {
        RegisterResponse resp = new RegisterResponse("Success");
        assertThat(resp.getMessage()).isEqualTo("Success");
    }

    @Test
    @DisplayName("RegisterResponse - No-args + setter")
    void testRegisterResponse_NoArgs() {
        RegisterResponse resp = new RegisterResponse();
        resp.setMessage("Done");
        assertThat(resp.getMessage()).isEqualTo("Done");
    }

    @Test
    @DisplayName("RegisterResponse - toString")
    void testRegisterResponse_ToString() {
        RegisterResponse resp = new RegisterResponse("Hello");
        String str = resp.toString();
        assertThat(str).contains("Hello");
    }
}
