package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.common.ResourceNotFoundException;
import in.dicepay.reimbursement.dto.ExpenseClaimSearchCriteria;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.User;
import in.dicepay.reimbursement.repository.ExpenseClaimRepository;
import in.dicepay.reimbursement.repository.UserRepository;
import in.dicepay.reimbursement.util.EmailService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ReportServiceImpl} focusing on employee CSV export
 * functions:
 * - emailEmployeeClaimsCsvReport
 * - streamEmployeeClaimsCsv
 */
@SuppressWarnings({ "null", "unchecked" })
@ExtendWith(MockitoExtension.class)
@DisplayName("ReportServiceImpl Employee Export Tests")
class ReportServiceImplEmployeeExportTest {

        @Mock
        private ExpenseClaimRepository claimRepository;

        @Mock
        private UserRepository userRepository;

        @Mock
        private EmailService emailService;

        @Mock
        private EntityManager entityManager;

        @InjectMocks
        private ReportServiceImpl reportService;

        private UUID testUserId;
        private UUID testClaimId1;
        private UUID testClaimId2;
        private User testEmployee;
        private ExpenseClaim testClaim1;
        private ExpenseClaim testClaim2;
        private User testReviewer;

        @BeforeEach
        void setUp() {
                testUserId = UUID.randomUUID();
                testClaimId1 = UUID.randomUUID();
                testClaimId2 = UUID.randomUUID();

                // Setup test employee
                testEmployee = new User();
                testEmployee.setId(testUserId);
                testEmployee.setName("John Doe");
                testEmployee.setEmail("john.doe@test.com");
                testEmployee.setRole(UserRole.EMPLOYEE);

                // Setup test reviewer
                testReviewer = new User();
                testReviewer.setId(UUID.randomUUID());
                testReviewer.setName("Admin User");
                testReviewer.setEmail("admin@test.com");
                testReviewer.setRole(UserRole.ADMIN);

                // Setup test claims
                testClaim1 = new ExpenseClaim();
                testClaim1.setId(testClaimId1);
                testClaim1.setTitle("Business Lunch");
                testClaim1.setDescription("Client meeting lunch");
                testClaim1.setExpenseType(ExpenseCategory.MEALS);
                testClaim1.setAmount(new BigDecimal("150.00"));
                testClaim1.setExpenseDate(LocalDate.of(2026, 2, 10));
                testClaim1.setStatus(ClaimStatus.APPROVED);
                testClaim1.setUser(testEmployee);
                testClaim1.setCreatedAt(OffsetDateTime.parse("2026-02-11T10:00:00Z"));
                testClaim1.setReviewedBy(testReviewer);
                testClaim1.setReviewedAt(OffsetDateTime.parse("2026-02-12T14:30:00Z"));
                testClaim1.setAdminComment("Approved");

                testClaim2 = new ExpenseClaim();
                testClaim2.setId(testClaimId2);
                testClaim2.setTitle("Taxi Fare");
                testClaim2.setDescription("Airport to office");
                testClaim2.setExpenseType(ExpenseCategory.TRAVEL);
                testClaim2.setAmount(new BigDecimal("75.50"));
                testClaim2.setExpenseDate(LocalDate.of(2026, 2, 12));
                testClaim2.setStatus(ClaimStatus.PENDING);
                testClaim2.setUser(testEmployee);
                testClaim2.setCreatedAt(OffsetDateTime.parse("2026-02-13T09:15:00Z"));
        }

        // ==================================================================
        // emailEmployeeClaimsCsvReport Tests
        // ==================================================================

        @Test
        @DisplayName("emailEmployeeClaimsCsvReport - Should send email with CSV attachment")
        void testEmailEmployeeClaimsCsvReport_Success() {
                ExpenseClaimSearchCriteria criteria = ExpenseClaimSearchCriteria.builder()
                                .status(ClaimStatus.APPROVED)
                                .build();

                when(userRepository.findById(testUserId)).thenReturn(Optional.of(testEmployee));
                when(claimRepository.findAll(any(Specification.class), any(Sort.class)))
                                .thenReturn(Arrays.asList(testClaim1));

                doNothing().when(emailService).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());

                assertThatCode(() -> reportService.emailEmployeeClaimsCsvReport(testUserId, null, criteria))
                                .doesNotThrowAnyException();

                // Verify user was fetched
                verify(userRepository, times(1)).findById(testUserId);

                // Verify email was sent
                ArgumentCaptor<String> emailCaptor = ArgumentCaptor.forClass(String.class);
                ArgumentCaptor<String> subjectCaptor = ArgumentCaptor.forClass(String.class);
                ArgumentCaptor<String> bodyCaptor = ArgumentCaptor.forClass(String.class);
                ArgumentCaptor<String> filenameCaptor = ArgumentCaptor.forClass(String.class);
                ArgumentCaptor<byte[]> contentCaptor = ArgumentCaptor.forClass(byte[].class);

                verify(emailService, times(1)).sendHtmlEmailWithAttachment(
                                emailCaptor.capture(),
                                subjectCaptor.capture(),
                                bodyCaptor.capture(),
                                filenameCaptor.capture(),
                                contentCaptor.capture(),
                                eq("text/csv"));

                // Verify email details
                assertThat(emailCaptor.getValue()).isEqualTo("john.doe@test.com");
                assertThat(subjectCaptor.getValue()).contains("Your Expense Claims Report");
                assertThat(bodyCaptor.getValue()).contains("John Doe");
                assertThat(filenameCaptor.getValue()).matches("my-expense-claims-\\d{8}\\.csv");
                assertThat(contentCaptor.getValue()).isNotEmpty();

                // Verify CSV content
                String csvContent = new String(contentCaptor.getValue());
                assertThat(csvContent).contains("S.No,Title,Description,Category,Amount");
                assertThat(csvContent).contains("Business Lunch");
        }

        @Test
        @DisplayName("emailEmployeeClaimsCsvReport - Should throw exception when user not found")
        void testEmailEmployeeClaimsCsvReport_UserNotFound() {
                ExpenseClaimSearchCriteria criteria = ExpenseClaimSearchCriteria.builder().build();

                when(userRepository.findById(testUserId)).thenReturn(Optional.empty());

                assertThatThrownBy(() -> reportService.emailEmployeeClaimsCsvReport(testUserId, null, criteria))
                                .isInstanceOf(ResourceNotFoundException.class)
                                .hasMessageContaining("User");

                verify(userRepository, times(1)).findById(testUserId);
                verify(emailService, never()).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());
        }

        @Test
        @DisplayName("emailEmployeeClaimsCsvReport - Should handle null criteria")
        void testEmailEmployeeClaimsCsvReport_NullCriteria() {
                when(userRepository.findById(testUserId)).thenReturn(Optional.of(testEmployee));
                when(claimRepository.findAll(any(Specification.class), any(Sort.class)))
                                .thenReturn(Collections.emptyList());

                doNothing().when(emailService).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());

                assertThatCode(() -> reportService.emailEmployeeClaimsCsvReport(testUserId, null, null))
                                .doesNotThrowAnyException();

                verify(claimRepository, times(1)).findAll(any(Specification.class), any(Sort.class));
        }

        @Test
        @DisplayName("emailEmployeeClaimsCsvReport - Should apply multiple filters")
        void testEmailEmployeeClaimsCsvReport_WithMultipleFilters() {
                ExpenseClaimSearchCriteria criteria = ExpenseClaimSearchCriteria.builder()
                                .status(ClaimStatus.APPROVED)
                                .expenseType(ExpenseCategory.MEALS)
                                .minAmount(new BigDecimal("100.00"))
                                .maxAmount(new BigDecimal("500.00"))
                                .startDate(LocalDate.of(2026, 2, 1))
                                .endDate(LocalDate.of(2026, 2, 28))
                                .search("lunch")
                                .build();

                when(userRepository.findById(testUserId)).thenReturn(Optional.of(testEmployee));
                when(claimRepository.findAll(any(Specification.class), any(Sort.class)))
                                .thenReturn(Arrays.asList(testClaim1));

                doNothing().when(emailService).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());

                reportService.emailEmployeeClaimsCsvReport(testUserId, null, criteria);

                verify(claimRepository, times(1)).findAll(any(Specification.class), any(Sort.class));
        }

        // ==================================================================
        // CSV Content Validation Tests
        // ==================================================================

        @Test
        @DisplayName("CSV Export - Should generate correct CSV headers")
        void testCsvExport_CorrectHeaders() {
                ExpenseClaimSearchCriteria criteria = ExpenseClaimSearchCriteria.builder().build();

                when(userRepository.findById(testUserId)).thenReturn(Optional.of(testEmployee));
                when(claimRepository.findAll(any(Specification.class), any(Sort.class)))
                                .thenReturn(Collections.emptyList());

                doAnswer(invocation -> {
                        byte[] csvBytes = invocation.getArgument(4);
                        String csvContent = new String(csvBytes);

                        // Verify headers are present
                        assertThat(csvContent).contains("S.No,Title,Description,Category,Amount");
                        assertThat(csvContent).contains("Expense Date,Status,Submitted At,Reviewed By");
                        assertThat(csvContent).contains("Reviewed At,Admin Comment");

                        return null;
                }).when(emailService).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());

                reportService.emailEmployeeClaimsCsvReport(testUserId, null, criteria);

                verify(emailService, times(1)).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());
        }

        @Test
        @DisplayName("CSV Export - Should include all claim data")
        void testCsvExport_IncludesClaimData() {
                ExpenseClaimSearchCriteria criteria = ExpenseClaimSearchCriteria.builder().build();

                when(userRepository.findById(testUserId)).thenReturn(Optional.of(testEmployee));
                when(claimRepository.findAll(any(Specification.class), any(Sort.class)))
                                .thenReturn(Arrays.asList(testClaim1, testClaim2));

                doAnswer(invocation -> {
                        byte[] csvBytes = invocation.getArgument(4);
                        String csvContent = new String(csvBytes);

                        // Verify claim 1 data
                        assertThat(csvContent).contains("Business Lunch");
                        assertThat(csvContent).contains("Client meeting lunch");
                        assertThat(csvContent).contains("MEALS");
                        assertThat(csvContent).contains("150.00");
                        assertThat(csvContent).contains("APPROVED");
                        assertThat(csvContent).contains("Admin User");

                        // Verify claim 2 data
                        assertThat(csvContent).contains("Taxi Fare");
                        assertThat(csvContent).contains("Airport to office");
                        assertThat(csvContent).contains("TRAVEL");
                        assertThat(csvContent).contains("75.50");
                        assertThat(csvContent).contains("PENDING");

                        // Verify serial numbers
                        assertThat(csvContent).contains("1,");
                        assertThat(csvContent).contains("2,");

                        return null;
                }).when(emailService).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());

                reportService.emailEmployeeClaimsCsvReport(testUserId, null, criteria);

                verify(emailService, times(1)).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());
        }

        @Test
        @DisplayName("CSV Export - Should escape special characters")
        void testCsvExport_EscapesSpecialCharacters() {
                testClaim1.setTitle("Lunch, with \"client\"");
                testClaim1.setDescription("Meeting\nwith notes");

                ExpenseClaimSearchCriteria criteria = ExpenseClaimSearchCriteria.builder().build();

                when(userRepository.findById(testUserId)).thenReturn(Optional.of(testEmployee));
                when(claimRepository.findAll(any(Specification.class), any(Sort.class)))
                                .thenReturn(Arrays.asList(testClaim1));

                doAnswer(invocation -> {
                        byte[] csvBytes = invocation.getArgument(4);
                        String csvContent = new String(csvBytes);

                        // Verify escaping - commas and quotes should be escaped
                        assertThat(csvContent).contains("\"Lunch, with \"\"client\"\"\"");

                        return null;
                }).when(emailService).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());

                reportService.emailEmployeeClaimsCsvReport(testUserId, null, criteria);

                verify(emailService, times(1)).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());
        }

        @Test
        @DisplayName("CSV Export - Should handle null values gracefully")
        void testCsvExport_HandlesNullValues() {
                testClaim2.setDescription(null);
                testClaim2.setReviewedBy(null);
                testClaim2.setReviewedAt(null);
                testClaim2.setAdminComment(null);

                ExpenseClaimSearchCriteria criteria = ExpenseClaimSearchCriteria.builder().build();

                when(userRepository.findById(testUserId)).thenReturn(Optional.of(testEmployee));
                when(claimRepository.findAll(any(Specification.class), any(Sort.class)))
                                .thenReturn(Arrays.asList(testClaim2));

                doAnswer(invocation -> {
                        byte[] csvBytes = invocation.getArgument(4);
                        String csvContent = new String(csvBytes);

                        assertThat(csvContent).contains("Taxi Fare");
                        assertThat(csvContent).doesNotContain("null");

                        return null;
                }).when(emailService).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());

                reportService.emailEmployeeClaimsCsvReport(testUserId, null, criteria);

                verify(emailService, times(1)).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());
        }

        @Test
        @DisplayName("CSV Export - Should sort by createdAt descending")
        void testCsvExport_SortsByCreatedAt() {
                ExpenseClaimSearchCriteria criteria = ExpenseClaimSearchCriteria.builder().build();

                when(userRepository.findById(testUserId)).thenReturn(Optional.of(testEmployee));

                ArgumentCaptor<Sort> sortCaptor = ArgumentCaptor.forClass(Sort.class);
                when(claimRepository.findAll(any(Specification.class), sortCaptor.capture()))
                                .thenReturn(Collections.emptyList());

                doNothing().when(emailService).sendHtmlEmailWithAttachment(
                                anyString(), anyString(), anyString(), anyString(), any(byte[].class), anyString());

                reportService.emailEmployeeClaimsCsvReport(testUserId, null, criteria);

                Sort capturedSort = sortCaptor.getValue();
                assertThat(capturedSort).isNotNull();
                assertThat(capturedSort.getOrderFor("createdAt")).isNotNull();
                assertThat(capturedSort.getOrderFor("createdAt").getDirection()).isEqualTo(Sort.Direction.DESC);
        }

}
