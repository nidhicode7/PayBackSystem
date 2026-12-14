package in.dicepay.reimbursement.mapper;

import in.dicepay.reimbursement.dto.UserRequestDTO;
import in.dicepay.reimbursement.dto.UserResponseDTO;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * @author Nidhishaa
 */
@DisplayName("UserMapper Tests")
class UserMapperTest {

    private final UserMapper userMapper = new UserMapper();

    @Test @DisplayName("toEntity - Maps all fields")
    void testToEntity_AllFields() {
        UserRequestDTO dto = UserRequestDTO.builder()
                .name("John")
                .email("john@test.com")
                .role(UserRole.ADMIN)
                .build();

        User user = userMapper.toEntity(dto);

        assertThat(user.getName()).isEqualTo("John");
        assertThat(user.getEmail()).isEqualTo("john@test.com");
        assertThat(user.getRole()).isEqualTo(UserRole.ADMIN);
    }

    @Test @DisplayName("toEntity - Null role defaults to EMPLOYEE")
    void testToEntity_NullRoleDefaultsToEmployee() {
        UserRequestDTO dto = UserRequestDTO.builder()
                .name("Jane")
                .email("jane@test.com")
                .role(null)
                .build();

        User user = userMapper.toEntity(dto);

        assertThat(user.getRole()).isEqualTo(UserRole.EMPLOYEE);
    }

    @Test @DisplayName("toResponseDTO - Maps all fields")
    void testToResponseDTO_AllFields() {
        UUID id = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.now();
        User user = User.builder()
                .id(id)
                .name("John")
                .email("john@test.com")
                .role(UserRole.EMPLOYEE)
                .createdAt(now)
                .build();

        UserResponseDTO dto = userMapper.toResponseDTO(user);

        assertThat(dto.getId()).isEqualTo(id);
        assertThat(dto.getName()).isEqualTo("John");
        assertThat(dto.getEmail()).isEqualTo("john@test.com");
        assertThat(dto.getRole()).isEqualTo(UserRole.EMPLOYEE);
        assertThat(dto.getCreatedAt()).isEqualTo(now);
    }

    @Test @DisplayName("toResponseDTO - Admin role")
    void testToResponseDTO_AdminRole() {
        User user = User.builder()
                .id(UUID.randomUUID())
                .name("Admin")
                .email("admin@test.com")
                .role(UserRole.ADMIN)
                .createdAt(OffsetDateTime.now())
                .build();

        UserResponseDTO dto = userMapper.toResponseDTO(user);

        assertThat(dto.getRole()).isEqualTo(UserRole.ADMIN);
    }
}
