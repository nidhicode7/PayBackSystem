package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.common.ResourceNotFoundException;
import in.dicepay.reimbursement.config.AdminProperties;
import in.dicepay.reimbursement.dto.UserResponseDTO;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.mapper.UserMapper;
import in.dicepay.reimbursement.model.User;
import in.dicepay.reimbursement.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * @author Nidhishaa
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserServiceImpl Tests")
@SuppressWarnings("null")
class UserServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserMapper userMapper;
    @Mock private AdminProperties adminProperties;

    @InjectMocks private UserServiceImpl userService;

    private User testUser;
    private UUID testUserId;
    private UserResponseDTO testUserResponse;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        testUser = User.builder()
                .id(testUserId).name("Test User").email("test@example.com")
                .role(UserRole.EMPLOYEE).passwordHash("hashed")
                .createdAt(OffsetDateTime.now()).build();
        testUserResponse = UserResponseDTO.builder()
                .id(testUserId).name("Test User").email("test@example.com")
                .role(UserRole.EMPLOYEE).build();
    }

    @Test @DisplayName("Get profile - Regular user success")
    void testGetProfile_RegularUser() {
        when(adminProperties.getEmail()).thenReturn("admin@system.com");
        when(userRepository.findById(testUserId)).thenReturn(Optional.of(testUser));
        when(userMapper.toResponseDTO(testUser)).thenReturn(testUserResponse);

        UserResponseDTO result = userService.getCurrentUserProfile(testUserId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(testUserId);
        assertThat(result.getEmail()).isEqualTo("test@example.com");
        assertThat(result.getRole()).isEqualTo(UserRole.EMPLOYEE);
        verify(userRepository).findById(testUserId);
    }

    @Test @DisplayName("Get profile - User not found")
    void testGetProfile_NotFound() {
        UUID missingId = UUID.randomUUID();
        when(adminProperties.getEmail()).thenReturn("admin@system.com");
        when(userRepository.findById(missingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getCurrentUserProfile(missingId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test @DisplayName("Get profile - Admin user synthesized from properties")
    void testGetProfile_AdminSynthesis() {
        String adminEmail = "admin@system.com";
        UUID adminId = UUID.nameUUIDFromBytes(adminEmail.getBytes());
        when(adminProperties.getEmail()).thenReturn(adminEmail);
        when(adminProperties.getName()).thenReturn("System Admin");

        UserResponseDTO result = userService.getCurrentUserProfile(adminId);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(adminId);
        assertThat(result.getEmail()).isEqualTo(adminEmail);
        assertThat(result.getName()).isEqualTo("System Admin");
        assertThat(result.getRole()).isEqualTo(UserRole.ADMIN);
        verify(userRepository, never()).findById(any());
    }

    @Test @DisplayName("Get profile - Database error propagates")
    void testGetProfile_DatabaseError() {
        when(adminProperties.getEmail()).thenReturn("admin@system.com");
        when(userRepository.findById(testUserId))
                .thenThrow(new RuntimeException("Database connection error"));

        assertThatThrownBy(() -> userService.getCurrentUserProfile(testUserId))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Database connection error");
    }
}
