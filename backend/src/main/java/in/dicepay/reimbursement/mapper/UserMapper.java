package in.dicepay.reimbursement.mapper;

import in.dicepay.reimbursement.dto.UserRequestDTO;
import in.dicepay.reimbursement.dto.UserResponseDTO;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Maps between {@link User} entity and User DTOs.
 * @author Nidhishaa
 */
@Component
public class UserMapper {

    private static final Logger log = LoggerFactory.getLogger(UserMapper.class);

    /**
     * Converts a {@link UserRequestDTO} to a {@link User} entity.
     * <p>The password is <strong>not</strong> set here — hashing must happen
     * in the service layer before persisting.</p>
     *
     * @param dto the incoming request DTO
     * @return a new User entity (without id, password hash, or timestamps)
     */
    public User toEntity(UserRequestDTO dto) {
        log.debug("Mapping UserRequestDTO to entity — email: {}", dto.getEmail());
        return User.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .role(dto.getRole() != null ? dto.getRole() : UserRole.EMPLOYEE)
                .build();
    }

    /**
     * Converts a {@link User} entity to a {@link UserResponseDTO}.
     * Sensitive fields (e.g. password hash) are excluded.
     *
     * @param user the user entity
     * @return the response DTO
     */
    public UserResponseDTO toResponseDTO(User user) {
        log.debug("Mapping User entity to ResponseDTO — userId: {}", user.getId());
        return UserResponseDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRole())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
