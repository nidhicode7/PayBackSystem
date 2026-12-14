package in.dicepay.reimbursement.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.web.servlet.MockMvc;

import in.dicepay.reimbursement.security.JwtAuthFilter;
import in.dicepay.reimbursement.util.JwtUtil;

import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * @author Nidhishaa
 */
@WebMvcTest(ProtectedController.class)
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("ProtectedController Tests")
class ProtectedControllerTest {

    @Autowired private MockMvc mockMvc;
    @MockBean private JwtAuthFilter jwtAuthFilter;
    @MockBean private JwtUtil jwtUtil;

    @Test
    @DisplayName("GET /api/protected - Authenticated user gets principal and authorities")
    void testProtectedEndpoint_Authenticated() throws Exception {
        UUID userId = UUID.randomUUID();
        var auth = new UsernamePasswordAuthenticationToken(
                userId.toString(), null,
                List.of(new SimpleGrantedAuthority("ROLE_EMPLOYEE")));
        SecurityContextHolder.getContext().setAuthentication(auth);

        mockMvc.perform(get("/api/protected").principal(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.principal").value(userId.toString()))
                .andExpect(jsonPath("$.authorities").isArray());

        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("GET /api/protected - No authentication returns 401")
    void testProtectedEndpoint_NoAuthentication() throws Exception {
        SecurityContextHolder.clearContext();

        mockMvc.perform(get("/api/protected"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Unauthorized"));
    }
}
