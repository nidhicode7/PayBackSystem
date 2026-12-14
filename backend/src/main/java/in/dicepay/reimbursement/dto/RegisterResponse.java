package in.dicepay.reimbursement.dto;

/**
 * DTO for registration endpoint response.
 * Returns a success message without JWT token.
 * @author Nidhishaa
 */
public class RegisterResponse {
    private String message;

    public RegisterResponse() {}

    public RegisterResponse(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    @Override
    public String toString() {
        return "RegisterResponse{" +
                "message='" + message + '\'' +
                '}';
    }
}
