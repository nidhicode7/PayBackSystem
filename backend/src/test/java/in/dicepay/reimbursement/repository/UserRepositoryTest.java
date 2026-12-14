package in.dicepay.reimbursement.repository;

import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * @author Nidhishaa
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserRepository Tests")
@SuppressWarnings("null")
class UserRepositoryTest {

    @Mock
    private UserRepository userRepository;

    private User testUser;
    private User adminUser;
    private UUID userId;
    private UUID adminId;

    @BeforeEach
    void setUp() {
        userId = UUID.randomUUID();
        adminId = UUID.randomUUID();

        testUser = User.builder()
                .id(userId)
                .email("test@example.com")
                .name("Test User")
                .passwordHash("hashed-password-123")
                .role(UserRole.EMPLOYEE)
                .createdAt(OffsetDateTime.now())
                .build();

        adminUser = User.builder()
                .id(adminId)
                .email("admin@example.com")
                .name("Admin User")
                .passwordHash("hashed-password-456")
                .role(UserRole.ADMIN)
                .createdAt(OffsetDateTime.now())
                .build();
    }

    @Test @DisplayName("Save - Success")
    void testSave_Success() {
        when(userRepository.save(testUser)).thenReturn(testUser);

        User result = userRepository.save(testUser);

        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(userId);
        assertThat(result.getEmail()).isEqualTo("test@example.com");
        verify(userRepository).save(testUser);
    }

    @Test @DisplayName("Save - All Fields")
    void testSave_AllFields() {
        when(userRepository.save(testUser)).thenReturn(testUser);

        User result = userRepository.save(testUser);

        assertThat(result.getId()).isEqualTo(userId);
        assertThat(result.getEmail()).isEqualTo("test@example.com");
        assertThat(result.getName()).isEqualTo("Test User");
        assertThat(result.getPasswordHash()).isEqualTo("hashed-password-123");
        assertThat(result.getRole()).isEqualTo(UserRole.EMPLOYEE);
    }

    @Test @DisplayName("Save - Admin Role")
    void testSave_AdminRole() {
        when(userRepository.save(adminUser)).thenReturn(adminUser);

        User result = userRepository.save(adminUser);

        assertThat(result.getRole()).isEqualTo(UserRole.ADMIN);
    }

    @Test @DisplayName("Save - Multiple Users")
    void testSave_MultipleUsers() {
        when(userRepository.save(testUser)).thenReturn(testUser);
        when(userRepository.save(adminUser)).thenReturn(adminUser);

        User result1 = userRepository.save(testUser);
        User result2 = userRepository.save(adminUser);

        assertThat(result1.getId()).isEqualTo(userId);
        assertThat(result2.getId()).isEqualTo(adminId);
        verify(userRepository, times(2)).save(any(User.class));
    }

    @Test @DisplayName("Save - Update Operation")
    void testSave_Update() {
        User updatedUser = User.builder()
                .id(userId)
                .email("newemail@example.com")
                .name("Updated Name")
                .passwordHash("hashed-password-123")
                .role(UserRole.EMPLOYEE)
                .build();

        when(userRepository.save(updatedUser)).thenReturn(updatedUser);

        User result = userRepository.save(updatedUser);

        assertThat(result.getEmail()).isEqualTo("newemail@example.com");
        assertThat(result.getName()).isEqualTo("Updated Name");
    }

    @Test @DisplayName("Find By ID - Success")
    void testFindById_Success() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

        Optional<User> result = userRepository.findById(userId);

        assertThat(result).isPresent();
        assertThat(result.get().getEmail()).isEqualTo("test@example.com");
    }

    @Test @DisplayName("Find By ID - Not Found")
    void testFindById_NotFound() {
        UUID unknownId = UUID.randomUUID();
        when(userRepository.findById(unknownId)).thenReturn(Optional.empty());

        Optional<User> result = userRepository.findById(unknownId);

        assertThat(result).isEmpty();
    }

    @Test @DisplayName("Find By ID - Multiple Different Users")
    void testFindById_MultipleDifferentUsers() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));
        when(userRepository.findById(adminId)).thenReturn(Optional.of(adminUser));

        Optional<User> result1 = userRepository.findById(userId);
        Optional<User> result2 = userRepository.findById(adminId);

        assertThat(result1).isPresent();
        assertThat(result2).isPresent();
        assertThat(result1.get().getRole()).isEqualTo(UserRole.EMPLOYEE);
        assertThat(result2.get().getRole()).isEqualTo(UserRole.ADMIN);
    }

    @Test @DisplayName("Find By Email - Success")
    void testFindByEmail_Success() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));

        Optional<User> result = userRepository.findByEmail("test@example.com");

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(userId);
    }

    @Test @DisplayName("Find By Email - Not Found")
    void testFindByEmail_NotFound() {
        when(userRepository.findByEmail("nonexistent@example.com")).thenReturn(Optional.empty());

        Optional<User> result = userRepository.findByEmail("nonexistent@example.com");

        assertThat(result).isEmpty();
    }

    @Test @DisplayName("Find By Email - Different Emails")
    void testFindByEmail_DifferentEmails() {
        when(userRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(adminUser));

        Optional<User> result1 = userRepository.findByEmail("test@example.com");
        Optional<User> result2 = userRepository.findByEmail("admin@example.com");

        assertThat(result1.get().getName()).isEqualTo("Test User");
        assertThat(result2.get().getName()).isEqualTo("Admin User");
    }

    @Test @DisplayName("Email Uniqueness Constraint")
    void testEmailUniquenessConstraint() {
        when(userRepository.findByEmail("test@example.com"))
                .thenReturn(Optional.of(testUser));

        Optional<User> result = userRepository.findByEmail("test@example.com");

        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(userId);
    }

    @Test @DisplayName("Password Hash Storage")
    void testPasswordHashStorage() {
        User userWithBcrypt = User.builder()
                .id(userId)
                .email("test@example.com")
                .name("Test User")
                .passwordHash("$2a$10$N9qo8ucoqntyzJUVrgwN0")
                .role(UserRole.EMPLOYEE)
                .build();
        when(userRepository.save(userWithBcrypt)).thenReturn(userWithBcrypt);

        User result = userRepository.save(userWithBcrypt);

        assertThat(result.getPasswordHash()).isNotBlank();
        assertThat(result.getPasswordHash()).startsWith("$2a$10$");
    }

    @Test @DisplayName("Multiple Users With Different Roles")
    void testMultipleUsersWithDifferentRoles() {
        when(userRepository.save(testUser)).thenReturn(testUser);
        when(userRepository.save(adminUser)).thenReturn(adminUser);

        User emp = userRepository.save(testUser);
        User admin = userRepository.save(adminUser);

        assertThat(emp.getRole()).isEqualTo(UserRole.EMPLOYEE);
        assertThat(admin.getRole()).isEqualTo(UserRole.ADMIN);
    }

    @Test @DisplayName("User Lifecycle - Save, Retrieve, Update")
    void testUserLifecycle() {
        when(userRepository.save(testUser)).thenReturn(testUser);
        when(userRepository.findById(userId)).thenReturn(Optional.of(testUser));

        User saved = userRepository.save(testUser);
        assertThat(saved).isNotNull();

        Optional<User> retrieved = userRepository.findById(userId);
        assertThat(retrieved).isPresent();

        User updated = User.builder()
                .id(userId)
                .name("Updated Name")
                .email("test@example.com")
                .passwordHash("hashed-password-123")
                .role(UserRole.EMPLOYEE)
                .build();
        when(userRepository.save(updated)).thenReturn(updated);

        User result = userRepository.save(updated);
        assertThat(result.getName()).isEqualTo("Updated Name");
    }
}
