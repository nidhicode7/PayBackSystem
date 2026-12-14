package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.dto.UserResponseDTO;

import java.util.UUID;

/**
 * Service contract for user-profile operations.
 *
 * <p>Follows the interface-first design pattern used throughout this project:
 * define the contract here, implement business logic in {@link UserServiceImpl}.
 * This allows easy mocking in unit tests.</p>
 */
public interface UserService {

    /**
     * Returns the profile of the authenticated user.
     *
     * <p>For the hardcoded admin (deterministic UUID based on the configured
     * admin email), the profile is synthesised from application properties.
     * For regular users, the profile is fetched from the database.</p>
     *
     * @param userId the UUID extracted from the JWT subject
     * @return a response DTO containing name, email, role (no password hash)
     * @throws in.dicepay.reimbursement.common.ResourceNotFoundException if the user does not exist
     * @author Nidhishaa
     */
    UserResponseDTO getCurrentUserProfile(UUID userId);
}
