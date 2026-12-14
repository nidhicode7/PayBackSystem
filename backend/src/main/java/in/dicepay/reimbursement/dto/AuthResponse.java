package in.dicepay.reimbursement.dto;

import java.util.Objects;
import java.util.UUID;

/**
 * Internal DTO for authentication response.
 * Used between AuthService and AuthController.
 *
 * <p>Contains both access token and refresh token. The controller
 * decides what goes in the response body (access token) vs.
 * the HttpOnly cookie (refresh token).</p>
 * @author Nidhishaa
 */
public class AuthResponse {
    private String token;
    private String refreshToken;
    private String email;
    private String role;
    private String name;
    private UUID userId;
    private String message;

    public AuthResponse() {}

    public AuthResponse(String token, String refreshToken, String email, String role,
                        String name, UUID userId, String message) {
        this.token = token;
        this.refreshToken = refreshToken;
        this.email = email;
        this.role = role;
        this.name = name;
        this.userId = userId;
        this.message = message;
    }

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    // Builder helper
    public static Builder builder() { return new Builder(); }
    public static class Builder {
        private String token;
        private String refreshToken;
        private String email;
        private String role;
        private String name;
        private UUID userId;
        private String message;

        public Builder token(String token) { this.token = token; return this; }
        public Builder refreshToken(String refreshToken) { this.refreshToken = refreshToken; return this; }
        public Builder email(String email) { this.email = email; return this; }
        public Builder role(String role) { this.role = role; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder userId(UUID userId) { this.userId = userId; return this; }
        public Builder message(String message) { this.message = message; return this; }
        public AuthResponse build() {
            return new AuthResponse(token, refreshToken, email, role, name, userId, message);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AuthResponse)) return false;
        AuthResponse that = (AuthResponse) o;
        return Objects.equals(token, that.token) && Objects.equals(email, that.email);
    }

    @Override
    public int hashCode() {
        return Objects.hash(token, email);
    }
}
