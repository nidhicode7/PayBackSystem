package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.common.ConflictException;
import in.dicepay.reimbursement.common.ResourceNotFoundException;
import in.dicepay.reimbursement.config.AppProperties;
import in.dicepay.reimbursement.dto.*;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.mapper.ExpenseClaimMapper;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.ExpenseClaimSummary;
import in.dicepay.reimbursement.model.User;
import in.dicepay.reimbursement.repository.ExpenseClaimRepository;
import in.dicepay.reimbursement.repository.UserRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

/**
 * Unit tests for employee-related operations in
 * {@link ExpenseClaimServiceImpl}.
 * Tests CRUD operations for employee claims only (not admin operations).
 */
@SuppressWarnings({ "null", "unchecked" })
@ExtendWith(MockitoExtension.class)
@DisplayName("ExpenseClaimServiceImpl Employee Operations Tests")
class ExpenseClaimServiceImplEmployeeTest {

        @Mock
        private ExpenseClaimRepository claimRepository;

        @Mock
        private UserRepository userRepository;

        @Mock
        private ExpenseClaimMapper claimMapper;

        @Mock
        private Validator validator;

        @Mock
        private ClaimNotificationService notificationService;

        private ExpenseClaimServiceImpl expenseClaimService;

        private UUID testUserId;
        private UUID testClaimId;
        private User testEmployee;
        private ExpenseClaim testClaim;
        private ExpenseClaimRequestDTO requestDTO;
        private ExpenseClaimResponseDTO responseDTO;
        private AppProperties appProperties;

        @BeforeEach
        void setUp() {
                testUserId = UUID.randomUUID();
                testClaimId = UUID.randomUUID();

                // Setup app properties
                appProperties = new AppProperties();
                appProperties.getReceipt().setStorageDir("receipts");

                // Initialize service with AppProperties
                expenseClaimService = new ExpenseClaimServiceImpl(
                                claimRepository,
                                userRepository,
                                claimMapper,
                                validator,
                                appProperties,
                                notificationService);

                // Setup test user
                testEmployee = new User();
                testEmployee.setId(testUserId);
                testEmployee.setName("John Doe");
                testEmployee.setEmail("john.doe@test.com");
                testEmployee.setRole(UserRole.EMPLOYEE);

                // Setup test claim
                testClaim = new ExpenseClaim();
                testClaim.setId(testClaimId);
                testClaim.setTitle("Business Lunch");
                testClaim.setDescription("Client meeting");
                testClaim.setExpenseType(ExpenseCategory.MEALS);
                testClaim.setAmount(new BigDecimal("150.00"));
                testClaim.setExpenseDate(LocalDate.now().minusDays(1));
                testClaim.setStatus(ClaimStatus.PENDING);
                testClaim.setUser(testEmployee);
                testClaim.setCreatedAt(OffsetDateTime.now());

                // Setup request DTO
                requestDTO = ExpenseClaimRequestDTO.builder()
                                .title("Business Lunch")
                                .description("Client meeting")
                                .expenseType(ExpenseCategory.MEALS)
                                .amount(new BigDecimal("150.00"))
                                .expenseDate(LocalDate.now().minusDays(1))
                                .build();

                // Setup response DTO
                responseDTO = ExpenseClaimResponseDTO.builder()
                                .id(testClaimId)
                                .title("Business Lunch")
                                .description("Client meeting")
                                .expenseType(ExpenseCategory.MEALS)
                                .amount(new BigDecimal("150.00"))
                                .expenseDate(LocalDate.now().minusDays(1))
                                .status(ClaimStatus.PENDING)
                                .createdAt(OffsetDateTime.now())
                                .build();
        }

        // ==================================================================
        // Create Claim Tests
        // ==================================================================

        /**
         * Test creating a new expense claim successfully without a receipt attachment.
         */
        @Test
        @DisplayName("createClaim - Should create claim successfully without receipt")
        void testCreateClaim_Success_WithoutReceipt() {
                when(userRepository.findById(testUserId)).thenReturn(Optional.of(testEmployee));
                when(claimRepository.sumApprovedAmountByUserAndMonth(eq(testUserId), any(), any()))
                                .thenReturn(BigDecimal.ZERO);
                when(claimRepository.existsDuplicateClaim(eq(testUserId), any(), any(), any()))
                                .thenReturn(false);
                when(claimMapper.toEntity(any(ExpenseClaimRequestDTO.class), eq(testEmployee), isNull()))
                                .thenReturn(testClaim);
                when(validator.validate(any(ExpenseClaim.class))).thenReturn(Collections.emptySet());
                when(claimRepository.saveAndFlush(any(ExpenseClaim.class))).thenReturn(testClaim);
                when(claimMapper.toResponseDTO(any(ExpenseClaim.class))).thenReturn(responseDTO);

                ExpenseClaimResponseDTO result = expenseClaimService.createClaim(requestDTO, null, testUserId);

                assertThat(result).isNotNull();
                assertThat(result.getId()).isEqualTo(testClaimId);
                assertThat(result.getTitle()).isEqualTo("Business Lunch");

                verify(userRepository, times(1)).findById(testUserId);
                verify(claimRepository, times(1)).saveAndFlush(any(ExpenseClaim.class));
                verify(claimMapper, times(1)).toResponseDTO(testClaim);
        }
        /**
         * Test creating a new expense claim successfully with a valid receipt attachment.
         */
        @Test
        @DisplayName("createClaim - Should throw exception when user not found")
        void testCreateClaim_UserNotFound() {
                when(userRepository.findById(testUserId)).thenReturn(Optional.empty());

                assertThatThrownBy(() -> expenseClaimService.createClaim(requestDTO, null, testUserId))
                                .isInstanceOf(ResourceNotFoundException.class)
                                .hasMessageContaining("User");

                verify(userRepository, times(1)).findById(testUserId);
                verify(claimRepository, never()).saveAndFlush(any(ExpenseClaim.class));
        }

        /**
         * Test creating a new expense claim with an invalid receipt attachment (e.g. wrong file type).
         */
        @Test
        @DisplayName("createClaim - Should throw exception for invalid receipt type")
        void testCreateClaim_InvalidReceiptType() {
                MockMultipartFile invalidReceipt = new MockMultipartFile(
                                "receipt",
                                "test.txt",
                                "text/plain",
                                "invalid content".getBytes());

                when(userRepository.findById(testUserId)).thenReturn(Optional.of(testEmployee));
                when(claimRepository.sumApprovedAmountByUserAndMonth(eq(testUserId), any(), any()))
                                .thenReturn(BigDecimal.ZERO);
                when(claimRepository.existsDuplicateClaim(eq(testUserId), any(), any(), any()))
                                .thenReturn(false);

                assertThatThrownBy(() -> expenseClaimService.createClaim(requestDTO, invalidReceipt, testUserId))
                                .isInstanceOf(ExpenseClaimServiceImpl.FileValidationException.class)
                                .hasMessageContaining("Invalid file type");

                verify(claimRepository, never()).saveAndFlush(any(ExpenseClaim.class));
        }

        /**
         * Test creating a new expense claim that fails validation (e.g. negative amount), expecting an IllegalArgumentException.
         */
        @Test
        @DisplayName("createClaim - Should throw exception when validation fails")
        void testCreateClaim_ValidationFailure() {
                ConstraintViolation<ExpenseClaim> violation = mock(ConstraintViolation.class);
                when(violation.getMessage()).thenReturn("Amount must be positive");
                Set<ConstraintViolation<ExpenseClaim>> violations = Set.of(violation);

                when(userRepository.findById(testUserId)).thenReturn(Optional.of(testEmployee));
                when(claimRepository.sumApprovedAmountByUserAndMonth(eq(testUserId), any(), any()))
                                .thenReturn(BigDecimal.ZERO);
                when(claimRepository.existsDuplicateClaim(eq(testUserId), any(), any(), any()))
                                .thenReturn(false);
                when(claimMapper.toEntity(any(ExpenseClaimRequestDTO.class), eq(testEmployee), isNull()))
                                .thenReturn(testClaim);
                when(validator.validate(any(ExpenseClaim.class))).thenReturn(violations);

                assertThatThrownBy(() -> expenseClaimService.createClaim(requestDTO, null, testUserId))
                                .isInstanceOf(IllegalArgumentException.class)
                                .hasMessageContaining("validation failed");

                verify(claimRepository, never()).saveAndFlush(any(ExpenseClaim.class));
        }

        // ==================================================================
        // Get My Claims Page Tests
        // ==================================================================

        @Test
        @DisplayName("getMyClaimsPage - Should return paginated claims for user")
        void testGetMyClaimsPage_Success() {
                ExpenseClaimSearchCriteria criteria = ExpenseClaimSearchCriteria.builder()
                                .status(ClaimStatus.PENDING)
                                .build();

                ExpenseClaimSummary summary = new ExpenseClaimSummary(
                                testClaimId,
                                "Business Lunch",
                                ExpenseCategory.MEALS,
                                new BigDecimal("150.00"),
                                LocalDate.now().minusDays(1),
                                ClaimStatus.PENDING,
                                OffsetDateTime.now(),
                                "Client meeting...");

                Page<ExpenseClaimSummary> summaryPage = new PageImpl<>(
                                List.of(summary),
                                PageRequest.of(0, 20),
                                1);

                ExpenseClaimSummaryDTO summaryDTO = ExpenseClaimSummaryDTO.builder()
                                .id(testClaimId)
                                .title("Business Lunch")
                                .expenseType(ExpenseCategory.MEALS)
                                .amount(new BigDecimal("150.00"))
                                .status(ClaimStatus.PENDING)
                                .build();

                when(claimRepository.findMyClaimsSummary(any(Specification.class), any(Pageable.class)))
                                .thenReturn(summaryPage);
                when(claimMapper.toSummaryDTO(any(ExpenseClaimSummary.class))).thenReturn(summaryDTO);

                Page<ExpenseClaimSummaryDTO> result = expenseClaimService.getMyClaimsPage(
                                testUserId,
                                criteria,
                                PageRequest.of(0, 20));

                assertThat(result).isNotNull();
                assertThat(result.getTotalElements()).isEqualTo(1);
                assertThat(result.getContent()).hasSize(1);
                assertThat(result.getContent().get(0).getId()).isEqualTo(testClaimId);

                verify(claimRepository, times(1)).findMyClaimsSummary(any(Specification.class), any(Pageable.class));
        }

        @Test
        @DisplayName("getMyClaimsPage - Should handle null criteria")
        void testGetMyClaimsPage_NullCriteria() {
                Page<ExpenseClaimSummary> emptyPage = new PageImpl<>(
                                Collections.emptyList(),
                                PageRequest.of(0, 20),
                                0);

                when(claimRepository.findMyClaimsSummary(any(Specification.class), any(Pageable.class)))
                                .thenReturn(emptyPage);

                Page<ExpenseClaimSummaryDTO> result = expenseClaimService.getMyClaimsPage(
                                testUserId,
                                null,
                                PageRequest.of(0, 20));

                assertThat(result).isNotNull();
                assertThat(result.getTotalElements()).isZero();

                verify(claimRepository, times(1)).findMyClaimsSummary(any(Specification.class), any(Pageable.class));
        }

        // ==================================================================
        // Get My Claim By ID Tests
        // ==================================================================
        @Test
        @DisplayName("getMyClaimById - Should return claim for valid user")
        void testGetMyClaimById_Success() {
                when(claimRepository.findByIdAndUserIdWithRelations(testClaimId, testUserId))
                                .thenReturn(Optional.of(testClaim));
                when(claimMapper.toEmployeeResponseDTO(testClaim)).thenReturn(responseDTO);

                ExpenseClaimResponseDTO result = expenseClaimService.getMyClaimById(testClaimId, testUserId);

                assertThat(result).isNotNull();
                assertThat(result.getId()).isEqualTo(testClaimId);
                assertThat(result.getTitle()).isEqualTo("Business Lunch");

                verify(claimRepository, times(1)).findByIdAndUserIdWithRelations(testClaimId, testUserId);
                verify(claimMapper, times(1)).toEmployeeResponseDTO(testClaim);
        }

        @Test
        @DisplayName("getMyClaimById - Should throw exception when claim not found")
        void testGetMyClaimById_NotFound() {
                when(claimRepository.findByIdAndUserIdWithRelations(testClaimId, testUserId))
                                .thenReturn(Optional.empty());

                assertThatThrownBy(() -> expenseClaimService.getMyClaimById(testClaimId, testUserId))
                                .isInstanceOf(ResourceNotFoundException.class)
                                .hasMessageContaining("ExpenseClaim");

                verify(claimRepository, times(1)).findByIdAndUserIdWithRelations(testClaimId, testUserId);
                verify(claimMapper, never()).toEmployeeResponseDTO(any());
        }

        // ==================================================================
        // Get My Dashboard Summary Tests
        // ==================================================================

        @Test
        @DisplayName("getMyDashboardSummary - Should return correct summary")
        void testGetMyDashboardSummary_Success() {
                // Mock StatusAggregate
                ExpenseClaimRepository.StatusAggregate pendingAggregate = mock(
                                ExpenseClaimRepository.StatusAggregate.class);
                when(pendingAggregate.getStatus()).thenReturn(ClaimStatus.PENDING);
                when(pendingAggregate.getCount()).thenReturn(3L);
                when(pendingAggregate.getTotalAmount()).thenReturn(new BigDecimal("300.00"));

                ExpenseClaimRepository.StatusAggregate approvedAggregate = mock(
                                ExpenseClaimRepository.StatusAggregate.class);
                when(approvedAggregate.getStatus()).thenReturn(ClaimStatus.APPROVED);
                when(approvedAggregate.getCount()).thenReturn(5L);
                when(approvedAggregate.getTotalAmount()).thenReturn(new BigDecimal("500.00"));

                ExpenseClaimRepository.StatusAggregate rejectedAggregate = mock(
                                ExpenseClaimRepository.StatusAggregate.class);
                when(rejectedAggregate.getStatus()).thenReturn(ClaimStatus.REJECTED);
                when(rejectedAggregate.getCount()).thenReturn(2L);
                when(rejectedAggregate.getTotalAmount()).thenReturn(new BigDecimal("200.00"));

                List<ExpenseClaimRepository.StatusAggregate> statusAggregates = Arrays.asList(
                                pendingAggregate, approvedAggregate, rejectedAggregate);

                // Mock MonthlyAggregate
                ExpenseClaimRepository.MonthlyAggregate jan2026 = mock(ExpenseClaimRepository.MonthlyAggregate.class);
                when(jan2026.getYear()).thenReturn(2026);
                when(jan2026.getMonth()).thenReturn(1);
                when(jan2026.getTotalAmount()).thenReturn(new BigDecimal("300.00"));

                ExpenseClaimRepository.MonthlyAggregate feb2026 = mock(ExpenseClaimRepository.MonthlyAggregate.class);
                when(feb2026.getYear()).thenReturn(2026);
                when(feb2026.getMonth()).thenReturn(2);
                when(feb2026.getTotalAmount()).thenReturn(new BigDecimal("400.00"));

                List<ExpenseClaimRepository.MonthlyAggregate> monthlyAggregates = Arrays.asList(
                                jan2026, feb2026);

                when(claimRepository.aggregateTotalsByStatus(testUserId)).thenReturn(statusAggregates);
                when(claimRepository.aggregateMonthlyTotals(testUserId)).thenReturn(monthlyAggregates);

                ExpenseDashboardSummaryDTO result = expenseClaimService.getMyDashboardSummary(testUserId);

                assertThat(result).isNotNull();
                assertThat(result.getTotalCount()).isEqualTo(10L);
                assertThat(result.getPendingCount()).isEqualTo(3L);
                assertThat(result.getApprovedCount()).isEqualTo(5L);
                assertThat(result.getRejectedCount()).isEqualTo(2L);
                assertThat(result.getTotalAmount()).isEqualByComparingTo(new BigDecimal("1000.00"));
                assertThat(result.getPendingAmount()).isEqualByComparingTo(new BigDecimal("300.00"));
                assertThat(result.getMonthlyTotals()).isNotEmpty();

                verify(claimRepository, times(1)).aggregateTotalsByStatus(testUserId);
                verify(claimRepository, times(1)).aggregateMonthlyTotals(testUserId);
        }

        @Test
        @DisplayName("getMyDashboardSummary - Should handle empty aggregates")
        void testGetMyDashboardSummary_EmptyAggregates() {
                when(claimRepository.aggregateTotalsByStatus(testUserId)).thenReturn(Collections.emptyList());
                when(claimRepository.aggregateMonthlyTotals(testUserId)).thenReturn(Collections.emptyList());

                ExpenseDashboardSummaryDTO result = expenseClaimService.getMyDashboardSummary(testUserId);

                assertThat(result).isNotNull();
                assertThat(result.getTotalCount()).isZero();
                assertThat(result.getTotalAmount()).isEqualByComparingTo(BigDecimal.ZERO);
                assertThat(result.getMonthlyTotals()).isNotEmpty(); // Should still have 7 months

                verify(claimRepository, times(1)).aggregateTotalsByStatus(testUserId);
                verify(claimRepository, times(1)).aggregateMonthlyTotals(testUserId);
        }

        // ==================================================================
        // Update Claim Tests
        // ==================================================================

        /**
         * Test updating an existing expense claim successfully with valid data.
         */
        @Test
        @DisplayName("updateClaimResponseDTO - Should update PENDING claim successfully")
        void testUpdateClaim_Success() {
                ExpenseClaimRequestDTO updateRequest = ExpenseClaimRequestDTO.builder()
                                .title("Updated Lunch")
                                .description("Updated description")
                                .expenseType(ExpenseCategory.MEALS)
                                .amount(new BigDecimal("200.00"))
                                .expenseDate(LocalDate.now().minusDays(1))
                                .build();

                when(claimRepository.findByIdAndUserIdWithRelations(testClaimId, testUserId))
                                .thenReturn(Optional.of(testClaim));
                when(validator.validate(any(ExpenseClaim.class))).thenReturn(Collections.emptySet());
                when(claimRepository.save(any(ExpenseClaim.class))).thenReturn(testClaim);
                when(claimMapper.toResponseDTO(any(ExpenseClaim.class))).thenReturn(responseDTO);

                ExpenseClaimResponseDTO result = expenseClaimService.updateClaimResponseDTO(
                                testClaimId,
                                updateRequest,
                                null,
                                testUserId);

                assertThat(result).isNotNull();

                verify(claimRepository, times(1)).findByIdAndUserIdWithRelations(testClaimId, testUserId);
                verify(claimRepository, times(1)).save(any(ExpenseClaim.class));
                verify(validator, times(1)).validate(any(ExpenseClaim.class));
        }

        /**
         * Test updating an existing expense claim that does not exist, expecting a ResourceNotFoundException.
         */
        @Test
        @DisplayName("updateClaimResponseDTO - Should throw exception when claim not found")
        void testUpdateClaim_NotFound() {
                ExpenseClaimRequestDTO updateRequest = ExpenseClaimRequestDTO.builder()
                                .title("Updated Lunch")
                                .expenseType(ExpenseCategory.MEALS)
                                .amount(new BigDecimal("200.00"))
                                .expenseDate(LocalDate.now())
                                .build();

                when(claimRepository.findByIdAndUserIdWithRelations(testClaimId, testUserId))
                                .thenReturn(Optional.empty());

                assertThatThrownBy(() -> expenseClaimService.updateClaimResponseDTO(
                                testClaimId, updateRequest, null, testUserId))
                                .isInstanceOf(ResourceNotFoundException.class)
                                .hasMessageContaining("not found");

                verify(claimRepository, times(1)).findByIdAndUserIdWithRelations(testClaimId, testUserId);
                verify(claimRepository, never()).save(any());
        }

        /**
         * Test updating an existing expense claim that is not in PENDING status, expecting a ConflictException.
         */
        @Test
        @DisplayName("updateClaimResponseDTO - Should throw exception for non-PENDING claim")
        void testUpdateClaim_NonPendingClaim() {
                testClaim.setStatus(ClaimStatus.APPROVED);

                ExpenseClaimRequestDTO updateRequest = ExpenseClaimRequestDTO.builder()
                                .title("Updated Lunch")
                                .expenseType(ExpenseCategory.MEALS)
                                .amount(new BigDecimal("200.00"))
                                .expenseDate(LocalDate.now())
                                .build();

                when(claimRepository.findByIdAndUserIdWithRelations(testClaimId, testUserId))
                                .thenReturn(Optional.of(testClaim));

                assertThatThrownBy(() -> expenseClaimService.updateClaimResponseDTO(
                                testClaimId, updateRequest, null, testUserId))
                                .isInstanceOf(ConflictException.class)
                                .hasMessageContaining("Only PENDING claims can be updated");

                verify(claimRepository, never()).save(any());
        }

        // ==================================================================
        // Delete Claim Tests
        // ==================================================================

        /**
         * Test deleting an existing expense claim successfully when it is in PENDING status.
         */
        @Test
        @DisplayName("deleteClaim - Should delete PENDING claim successfully")
        void testDeleteClaim_Success() {
                when(claimRepository.findByIdAndUserIdWithRelations(testClaimId, testUserId))
                                .thenReturn(Optional.of(testClaim));
                doNothing().when(claimRepository).delete(any(ExpenseClaim.class));

                assertThatCode(() -> expenseClaimService.deleteClaim(testClaimId, testUserId))
                                .doesNotThrowAnyException();

                verify(claimRepository, times(1)).findByIdAndUserIdWithRelations(testClaimId, testUserId);
                verify(claimRepository, times(1)).delete(testClaim);
        }

        // ==================================================================
        // Request Reopen Claim Tests
        // ==================================================================

        @Test
        @DisplayName("requestReopenClaim - Should reopen REJECTED claim successfully")
        void testRequestReopenClaim_Success() {
                testClaim.setStatus(ClaimStatus.REJECTED);

                when(claimRepository.findByIdAndUserIdWithRelations(testClaimId, testUserId))
                                .thenReturn(Optional.of(testClaim));
                when(validator.validate(any(ExpenseClaim.class))).thenReturn(Collections.emptySet());
                when(claimRepository.save(any(ExpenseClaim.class))).thenAnswer(invocation -> {
                        ExpenseClaim saved = invocation.getArgument(0);
                        assertThat(saved.getStatus()).isEqualTo(ClaimStatus.REQUEST_FOR_REOPENING);
                        return saved;
                });
                when(claimMapper.toResponseDTO(any(ExpenseClaim.class))).thenReturn(responseDTO);

                ExpenseClaimResponseDTO result = expenseClaimService.requestReopenClaim(testClaimId, testUserId);

                assertThat(result).isNotNull();

                verify(claimRepository, times(1)).findByIdAndUserIdWithRelations(testClaimId, testUserId);
                verify(claimRepository, times(1)).save(any(ExpenseClaim.class));
        }

        @Test
        @DisplayName("requestReopenClaim - Should throw exception for non-REJECTED claim")
        void testRequestReopenClaim_NonRejectedClaim() {
                testClaim.setStatus(ClaimStatus.PENDING);

                when(claimRepository.findByIdAndUserIdWithRelations(testClaimId, testUserId))
                                .thenReturn(Optional.of(testClaim));

                assertThatThrownBy(() -> expenseClaimService.requestReopenClaim(testClaimId, testUserId))
                                .isInstanceOf(ConflictException.class)
                                .hasMessageContaining("Only REJECTED claims can be requested for reopening");

                verify(claimRepository, never()).save(any());
        }

        @Test
        @DisplayName("requestReopenClaim - Should throw exception for blocked claim")
        void testRequestReopenClaim_BlockedClaim() {
                testClaim.setStatus(ClaimStatus.REJECTED);
                testClaim.setBlocked(true);

                when(claimRepository.findByIdAndUserIdWithRelations(testClaimId, testUserId))
                                .thenReturn(Optional.of(testClaim));

                assertThatThrownBy(() -> expenseClaimService.requestReopenClaim(testClaimId, testUserId))
                                .isInstanceOf(ConflictException.class)
                                .hasMessageContaining("blocked and cannot be reopened");

                verify(claimRepository, never()).save(any());
        }
}
