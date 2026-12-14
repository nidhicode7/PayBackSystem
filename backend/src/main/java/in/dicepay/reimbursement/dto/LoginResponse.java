package in.dicepay.reimbursement.dto;

/**
 * DTO returned on successful authentication.
 *
 * <p>Contains the short-lived access token, its TTL, and basic user
 * profile data so the frontend can display the user's name/role without
 * a separate round-trip.</p>
 *
 * <p>The refresh token is <b>never</b> included in the body — it travels
 * exclusively as an HttpOnly cookie.</p>
 * @author Nidhishaa
 */
public class LoginResponse {

    private String accessToken;
    private long expiresIn;
    private String userId;
    private String name;
    private String email;
    private String role;

    public LoginResponse() {}

    public LoginResponse(String accessToken, long expiresIn,
                         String userId, String name, String email, String role) {
        this.accessToken = accessToken;
        this.expiresIn = expiresIn;
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.role = role;
    }

    public String getAccessToken() { return accessToken; }
    public void setAccessToken(String accessToken) { this.accessToken = accessToken; }

    public long getExpiresIn() { return expiresIn; }
    public void setExpiresIn(long expiresIn) { this.expiresIn = expiresIn; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String accessToken;
        private long expiresIn;
        private String userId;
        private String name;
        private String email;
        private String role;

        public Builder accessToken(String accessToken) { this.accessToken = accessToken; return this; }
        public Builder expiresIn(long expiresIn) { this.expiresIn = expiresIn; return this; }
        public Builder userId(String userId) { this.userId = userId; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder email(String email) { this.email = email; return this; }
        public Builder role(String role) { this.role = role; return this; }

        public LoginResponse build() {
            return new LoginResponse(accessToken, expiresIn, userId, name, email, role);
        }
    }
}
