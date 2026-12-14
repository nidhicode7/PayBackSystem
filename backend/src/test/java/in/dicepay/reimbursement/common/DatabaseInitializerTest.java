package in.dicepay.reimbursement.common;

import in.dicepay.reimbursement.config.AdminProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("DatabaseInitializer Tests")
@SuppressWarnings("null")
class DatabaseInitializerTest {

    @Mock private JdbcTemplate jdbcTemplate;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AdminProperties adminProperties;

    private DatabaseInitializer databaseInitializer;

    @BeforeEach
    void setUp() {
        lenient().when(adminProperties.getEmail()).thenReturn("admin@system.com");
        lenient().when(adminProperties.getPassword()).thenReturn("adminpass");
        lenient().when(adminProperties.getName()).thenReturn("System Admin");
        lenient().when(passwordEncoder.encode("adminpass")).thenReturn("encoded-pass");

        databaseInitializer = new DatabaseInitializer(jdbcTemplate, passwordEncoder, adminProperties);
    }
/**
 * @author Nidhishaa
 */
    @Test
    @DisplayName("run() - Executes all DDL statements and seeds admin when count=0")
    void testRun_SeedsAdmin() {
        when(jdbcTemplate.queryForObject(
                eq("SELECT COUNT(*) FROM public.users WHERE email = ?"),
                eq(Integer.class),
                eq("admin@system.com")))
                .thenReturn(0);

        assertThatCode(() -> databaseInitializer.run())
                .doesNotThrowAnyException();

        // Extensions
        verify(jdbcTemplate).execute(contains("uuid-ossp"));

        // Enum types (3 enums)
        verify(jdbcTemplate, atLeast(3)).execute(contains("CREATE TYPE"));

        // Tables
        verify(jdbcTemplate).execute(contains("CREATE TABLE IF NOT EXISTS public.users"));
        verify(jdbcTemplate).execute(contains("CREATE TABLE IF NOT EXISTS public.expense_claims"));
        verify(jdbcTemplate).execute(contains("CREATE TABLE IF NOT EXISTS public.conversations"));
        verify(jdbcTemplate).execute(contains("CREATE TABLE IF NOT EXISTS public.messages"));

        // Indexes
        verify(jdbcTemplate, atLeast(10)).execute(contains("CREATE INDEX IF NOT EXISTS"));

        // Foreign keys (7 FK constraints)
        verify(jdbcTemplate, atLeast(7)).execute(contains("ADD CONSTRAINT"));

        // Admin seeding (INSERT)
        verify(jdbcTemplate).update(
                contains("INSERT INTO public.users"),
                any(), eq("System Admin"), eq("admin@system.com"), eq("encoded-pass"));
    }

    @Test
    @DisplayName("run() - Updates existing admin when count > 0")
    void testRun_UpdatesExistingAdmin() {
        when(jdbcTemplate.queryForObject(
                eq("SELECT COUNT(*) FROM public.users WHERE email = ?"),
                eq(Integer.class),
                eq("admin@system.com")))
                .thenReturn(1);

        assertThatCode(() -> databaseInitializer.run())
                .doesNotThrowAnyException();

        // UPDATE (not INSERT)
        verify(jdbcTemplate).update(
                contains("UPDATE public.users SET id = ?"),
                any(), eq("System Admin"), eq("admin@system.com"));
        verify(jdbcTemplate, never()).update(contains("INSERT"), any(), any(), any(), any());
    }

    @Test
    @DisplayName("run() - Admin null count falls to update branch")
    void testRun_NullCountSeedsAdmin() {
        when(jdbcTemplate.queryForObject(
                eq("SELECT COUNT(*) FROM public.users WHERE email = ?"),
                eq(Integer.class),
                eq("admin@system.com")))
                .thenReturn(null);

        assertThatCode(() -> databaseInitializer.run())
                .doesNotThrowAnyException();

        // null count falls into else branch → UPDATE (not INSERT)
        verify(jdbcTemplate).update(
                contains("UPDATE public.users SET id = ?"),
                any(), eq("System Admin"), eq("admin@system.com"));
        verify(jdbcTemplate, never()).update(contains("INSERT"), any(), any(), any(), any());
    }
}
