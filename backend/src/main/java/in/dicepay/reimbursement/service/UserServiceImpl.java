package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.common.ResourceNotFoundException;
import in.dicepay.reimbursement.config.AdminProperties;
import in.dicepay.reimbursement.dto.UserResponseDTO;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.mapper.UserMapper;
import in.dicepay.reimbursement.model.User;
import in.dicepay.reimbursement.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Implementation of {@link UserService} containing business logic for
 * user-profile operations.
 *
 * <h3>Design notes</h3>
 * <ul>
 *   <li><b>Constructor injection</b> — all dependencies are final and injected
 *       via constructor for immutability and testability.</li>
 *   <li><b>Mapper delegation</b> — entity → DTO conversion is handled by
 *       {@link UserMapper} rather than inline builder calls, keeping
 *       mapping logic in one place.</li>
 *   <li><b>Admin edge case</b> — the hardcoded admin has no database row;
 *       a synthetic {@link UserResponseDTO} is built from application
 *       properties when the deterministic admin UUID is detected.</li>
 * </ul>
 */
@Service
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final AdminProperties adminProperties;

    public UserServiceImpl(UserRepository userRepository, UserMapper userMapper,
                           AdminProperties adminProperties) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.adminProperties = adminProperties;
    }

    /**
     * {@inheritDoc}
     * @author Nidhishaa
     */
    @Override
    public UserResponseDTO getCurrentUserProfile(UUID userId) {
        log.info("Fetching profile for userId: {}", userId);

        UUID adminId = UUID.nameUUIDFromBytes(adminProperties.getEmail().getBytes());

        if (userId.equals(adminId)) {
            log.debug("Returning hardcoded admin profile for userId: {}", userId);
            return buildAdminProfile(adminId);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> {
                    log.warn("Profile fetch failed — user not found: {}", userId);
                    return new ResourceNotFoundException("User", userId);
                });

        log.info("Profile fetched successfully for user: {}", user.getEmail());
        return userMapper.toResponseDTO(user);
    }

    // ------------------------------------------------------------------
    // Private helpers
    // ------------------------------------------------------------------

    /**
     * Builds a synthetic profile for the hardcoded admin who has no DB row.
     */
    private UserResponseDTO buildAdminProfile(UUID adminId) {
        return UserResponseDTO.builder()
                .id(adminId)
                .name(adminProperties.getName())
                .email(adminProperties.getEmail())
                .role(UserRole.ADMIN)
                .build();
    }
}
