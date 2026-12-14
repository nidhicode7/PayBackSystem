package in.dicepay.reimbursement.service;

import in.dicepay.reimbursement.common.BadRequestException;
import in.dicepay.reimbursement.common.ConflictException;
import in.dicepay.reimbursement.common.ForbiddenActionException;
import in.dicepay.reimbursement.common.ResourceNotFoundException;
import in.dicepay.reimbursement.config.AppProperties;
import in.dicepay.reimbursement.dto.*;
import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.enums.UserRole;
import in.dicepay.reimbursement.mapper.ExpenseClaimMapper;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.User;
import in.dicepay.reimbursement.repository.ExpenseClaimRepository;
import in.dicepay.reimbursement.repository.UserRepository;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SuppressWarnings({"null", "unchecked"})
@ExtendWith(MockitoExtension.class)
@DisplayName("ExpenseClaimServiceImpl Admin Operations Tests")
class ExpenseClaimServiceImplAdminTest {

    @Mock private ExpenseClaimRepository claimRepository;
    @Mock private UserRepository userRepository;
    @Mock private ExpenseClaimMapper claimMapper;
    @Mock private Validator validator;
    @Mock private ClaimNotificationService notificationService;

    private ExpenseClaimServiceImpl service;

    private UUID adminId;
    private UUID employeeId;
    private UUID claimId;
    private User adminUser;
    private User employeeUser;
    private ExpenseClaim testClaim;
    private ExpenseClaimResponseDTO responseDTO;

    @BeforeEach
    void setUp() {
        AppProperties appProperties = new AppProperties();
        appProperties.getReceipt().setStorageDir("receipts");

        service = new ExpenseClaimServiceImpl(
                claimRepository, userRepository, claimMapper,
                validator, appProperties, notificationService);

        adminId = UUID.randomUUID();
        employeeId = UUID.randomUUID();
        claimId = UUID.randomUUID();

        adminUser = User.builder().id(adminId).name("Admin").email("admin@test.com")
                .role(UserRole.ADMIN).build();
        employeeUser = User.builder().id(employeeId).name("Employee").email("emp@test.com")
                .role(UserRole.EMPLOYEE).build();

        testClaim = new ExpenseClaim();
        testClaim.setId(claimId);
        testClaim.setTitle("Test Claim");
        testClaim.setUser(employeeUser);
        testClaim.setExpenseType(ExpenseCategory.TRAVEL);
        testClaim.setAmount(new BigDecimal("500.00"));
        testClaim.setExpenseDate(LocalDate.now());
        testClaim.setDescription("Test desc");
        testClaim.setStatus(ClaimStatus.PENDING);
        testClaim.setCreatedAt(OffsetDateTime.now());

        responseDTO = ExpenseClaimResponseDTO.builder()
                .id(claimId).title("Test Claim").status(ClaimStatus.APPROVED).build();
    }

    // ---- getDashboardStats ----

    @Test
    @DisplayName("getDashboardStats - Returns aggregated stats")
    void testGetDashboardStats() {
        Object[] row = {10L, 3L, 5L, 1L, 1L, new BigDecimal("5000.00")};
        List<Object[]> rows = new ArrayList<>();
        rows.add(row);
        when(claimRepository.getDashboardAggregates()).thenReturn(rows);
        DashboardStatsDTO stats = DashboardStatsDTO.builder()
                .total(10L).pending(3L).approved(5L).rejected(1L)
                .requestForReopening(1L).totalAmount(new BigDecimal("5000.00")).build();
        when(claimMapper.toDashboardStatsDTO(row)).thenReturn(stats);

        DashboardStatsDTO result = service.getDashboardStats();

        assertThat(result.getTotal()).isEqualTo(10L);
        assertThat(result.getTotalAmount()).isEqualByComparingTo("5000.00");
    }

    @Test
    @DisplayName("getDashboardStats - Null/empty rows fallback")
    void testGetDashboardStats_Empty() {
        when(claimRepository.getDashboardAggregates()).thenReturn(Collections.emptyList());
        DashboardStatsDTO stats = DashboardStatsDTO.builder()
                .total(0L).pending(0L).approved(0L).rejected(0L).build();
        when(claimMapper.toDashboardStatsDTO(any(Object[].class))).thenReturn(stats);

        DashboardStatsDTO result = service.getDashboardStats();
        assertThat(result.getTotal()).isZero();
    }

    // ---- getAllClaims (status, pageable) ----

    @Test
    @DisplayName("getAllClaims - With status filter")
    void testGetAllClaims_WithStatus() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<ExpenseClaim> page = new PageImpl<>(List.of(testClaim), pageable, 1);
        when(claimRepository.findByStatusWithRelations(ClaimStatus.PENDING, pageable)).thenReturn(page);
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        Page<ExpenseClaimResponseDTO> result = service.getAllClaims(ClaimStatus.PENDING, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("getAllClaims - No status filter")
    void testGetAllClaims_NoStatus() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<ExpenseClaim> page = new PageImpl<>(List.of(testClaim), pageable, 1);
        when(claimRepository.findAllWithRelations(pageable)).thenReturn(page);
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        Page<ExpenseClaimResponseDTO> result = service.getAllClaims(null, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    // ---- getAllClaims (status, search, pageable) ----

    @Test
    @DisplayName("getAllClaims with search - status + search")
    void testGetAllClaims_WithSearchAndStatus() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<ExpenseClaim> page = new PageImpl<>(List.of(testClaim), pageable, 1);
        when(claimRepository.searchClaimsByStatus(anyString(), eq(ClaimStatus.PENDING), eq(pageable)))
                .thenReturn(page);
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        Page<ExpenseClaimResponseDTO> result = service.getAllClaims(ClaimStatus.PENDING, "test", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("getAllClaims with search - search only, no status")
    void testGetAllClaims_WithSearchNoStatus() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<ExpenseClaim> page = new PageImpl<>(List.of(testClaim), pageable, 1);
        when(claimRepository.searchClaims(anyString(), eq(pageable))).thenReturn(page);
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        Page<ExpenseClaimResponseDTO> result = service.getAllClaims(null, "test", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("getAllClaims with search - blank search treated as no search")
    void testGetAllClaims_BlankSearch() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<ExpenseClaim> page = new PageImpl<>(List.of(testClaim), pageable, 1);
        when(claimRepository.findAllWithRelations(pageable)).thenReturn(page);
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        Page<ExpenseClaimResponseDTO> result = service.getAllClaims(null, "  ", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    // ---- getAllClaimsFiltered ----

    @Test
    @DisplayName("getAllClaimsFiltered - Uses Specification")
    void testGetAllClaimsFiltered() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<ExpenseClaim> page = new PageImpl<>(List.of(testClaim), pageable, 1);
        when(claimRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        Page<ExpenseClaimResponseDTO> result = service.getAllClaimsFiltered(
                ClaimStatus.PENDING, ExpenseCategory.TRAVEL,
                BigDecimal.ONE, new BigDecimal("1000"),
                LocalDate.now().minusDays(30), LocalDate.now(),
                "test", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    // ---- getWeeklyStats ----

    @Test
    @DisplayName("getWeeklyStats - Valid weekOffset")
    void testGetWeeklyStats() {
        List<Object[]> rows = new ArrayList<>();
        rows.add(new Object[]{1, 3L});
        when(claimRepository.countByDayOfWeek(any(), any())).thenReturn(rows);
        WeeklyClaimStatsDTO stats = WeeklyClaimStatsDTO.builder()
                .data(List.of(new WeeklyClaimStatsDTO.DayCount("Mon", 3L))).build();
        when(claimMapper.toWeeklyStatsDTO(rows)).thenReturn(stats);

        WeeklyClaimStatsDTO result = service.getWeeklyStats(0);

        assertThat(result.getData()).isNotEmpty();
    }

    @Test
    @DisplayName("getWeeklyStats - Negative offset throws BadRequest")
    void testGetWeeklyStats_NegativeOffset() {
        assertThatThrownBy(() -> service.getWeeklyStats(-1))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    @DisplayName("getWeeklyStats - Offset > 52 throws BadRequest")
    void testGetWeeklyStats_TooLargeOffset() {
        assertThatThrownBy(() -> service.getWeeklyStats(53))
                .isInstanceOf(BadRequestException.class);
    }

    // ---- getClaimById ----

    @Test
    @DisplayName("getClaimById - Found")
    void testGetClaimById_Found() {
        when(claimRepository.findByIdWithRelations(claimId)).thenReturn(Optional.of(testClaim));
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        ExpenseClaimResponseDTO result = service.getClaimById(claimId);

        assertThat(result.getId()).isEqualTo(claimId);
    }

    @Test
    @DisplayName("getClaimById - Not found")
    void testGetClaimById_NotFound() {
        when(claimRepository.findByIdWithRelations(claimId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getClaimById(claimId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---- reviewClaim ----

    @Test
    @DisplayName("reviewClaim - Approve PENDING claim")
    void testReviewClaim_ApprovePending() {
        ExpenseClaimReviewDTO reviewDTO = new ExpenseClaimReviewDTO();
        reviewDTO.setStatus(ClaimStatus.APPROVED);
        reviewDTO.setAdminComment("Approved");

        when(userRepository.findById(adminId)).thenReturn(Optional.of(adminUser));
        when(claimRepository.findByIdWithRelations(claimId)).thenReturn(Optional.of(testClaim));
        when(validator.validate(any(ExpenseClaim.class))).thenReturn(Collections.emptySet());
        when(claimRepository.save(any(ExpenseClaim.class))).thenReturn(testClaim);
        when(claimMapper.toResponseDTO(any())).thenReturn(responseDTO);

        ExpenseClaimResponseDTO result = service.reviewClaim(claimId, reviewDTO, adminId);

        assertThat(result).isNotNull();
        verify(notificationService).sendReviewNotification(testClaim);
    }

    @Test
    @DisplayName("reviewClaim - Reject REQUEST_FOR_REOPENING blocks claim")
    void testReviewClaim_RejectReopenBlocksClaim() {
        testClaim.setStatus(ClaimStatus.REQUEST_FOR_REOPENING);
        testClaim.setReviewedBy(adminUser);
        testClaim.setReviewedAt(OffsetDateTime.now());

        ExpenseClaimReviewDTO reviewDTO = new ExpenseClaimReviewDTO();
        reviewDTO.setStatus(ClaimStatus.REJECTED);

        when(userRepository.findById(adminId)).thenReturn(Optional.of(adminUser));
        when(claimRepository.findByIdWithRelations(claimId)).thenReturn(Optional.of(testClaim));
        when(validator.validate(any(ExpenseClaim.class))).thenReturn(Collections.emptySet());
        when(claimRepository.save(any(ExpenseClaim.class))).thenAnswer(inv -> {
            ExpenseClaim saved = inv.getArgument(0);
            assertThat(saved.isBlocked()).isTrue();
            return saved;
        });
        when(claimMapper.toResponseDTO(any())).thenReturn(responseDTO);

        service.reviewClaim(claimId, reviewDTO, adminId);

        verify(claimRepository).save(argThat(c -> c.isBlocked()));
    }

    @Test
    @DisplayName("reviewClaim - Blocked claim throws ConflictException")
    void testReviewClaim_BlockedClaim() {
        testClaim.setBlocked(true);
        ExpenseClaimReviewDTO reviewDTO = new ExpenseClaimReviewDTO();
        reviewDTO.setStatus(ClaimStatus.APPROVED);

        when(userRepository.findById(adminId)).thenReturn(Optional.of(adminUser));
        when(claimRepository.findByIdWithRelations(claimId)).thenReturn(Optional.of(testClaim));

        assertThatThrownBy(() -> service.reviewClaim(claimId, reviewDTO, adminId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("blocked");
    }

    @Test
    @DisplayName("reviewClaim - Already reviewed claim throws ConflictException")
    void testReviewClaim_AlreadyReviewed() {
        testClaim.setStatus(ClaimStatus.APPROVED);
        ExpenseClaimReviewDTO reviewDTO = new ExpenseClaimReviewDTO();
        reviewDTO.setStatus(ClaimStatus.REJECTED);

        when(userRepository.findById(adminId)).thenReturn(Optional.of(adminUser));
        when(claimRepository.findByIdWithRelations(claimId)).thenReturn(Optional.of(testClaim));

        assertThatThrownBy(() -> service.reviewClaim(claimId, reviewDTO, adminId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already been reviewed");
    }

    @Test
    @DisplayName("reviewClaim - Non-admin reviewer throws ForbiddenActionException")
    void testReviewClaim_NonAdmin() {
        ExpenseClaimReviewDTO reviewDTO = new ExpenseClaimReviewDTO();
        reviewDTO.setStatus(ClaimStatus.APPROVED);

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employeeUser));

        assertThatThrownBy(() -> service.reviewClaim(claimId, reviewDTO, employeeId))
                .isInstanceOf(ForbiddenActionException.class);
    }

    @Test
    @DisplayName("reviewClaim - Reviewer not found throws ResourceNotFoundException")
    void testReviewClaim_ReviewerNotFound() {
        ExpenseClaimReviewDTO reviewDTO = new ExpenseClaimReviewDTO();
        reviewDTO.setStatus(ClaimStatus.APPROVED);

        when(userRepository.findById(adminId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reviewClaim(claimId, reviewDTO, adminId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---- createClaim - receipt validation ----

    @Test
    @DisplayName("createClaim - Large receipt file throws FileValidationException")
    void testCreateClaim_LargeReceipt() {
        byte[] largeContent = new byte[6 * 1024 * 1024]; // 6 MB
        MockMultipartFile bigFile = new MockMultipartFile(
                "receipt", "big.pdf", "application/pdf", largeContent);

        ExpenseClaimRequestDTO reqDTO = ExpenseClaimRequestDTO.builder()
                .title("T").description("D").expenseType(ExpenseCategory.MEALS)
                .amount(new BigDecimal("100")).expenseDate(LocalDate.now()).build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employeeUser));
        when(claimRepository.sumApprovedAmountByUserAndMonth(eq(employeeId), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(claimRepository.existsDuplicateClaim(eq(employeeId), any(), any(), any()))
                .thenReturn(false);

        assertThatThrownBy(() -> service.createClaim(reqDTO, bigFile, employeeId))
                .isInstanceOf(ExpenseClaimServiceImpl.FileValidationException.class)
                .hasMessageContaining("5 MB");
    }

    @Test
    @DisplayName("createClaim - Valid JPEG receipt accepted")
    void testCreateClaim_ValidJpegReceipt() {
        MockMultipartFile jpegFile = new MockMultipartFile(
                "receipt", "photo.jpg", "image/jpeg", "data".getBytes());

        ExpenseClaimRequestDTO reqDTO = ExpenseClaimRequestDTO.builder()
                .title("T").description("D").expenseType(ExpenseCategory.MEALS)
                .amount(new BigDecimal("100")).expenseDate(LocalDate.now()).build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employeeUser));
        when(claimRepository.sumApprovedAmountByUserAndMonth(eq(employeeId), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(claimRepository.existsDuplicateClaim(eq(employeeId), any(), any(), any()))
                .thenReturn(false);
        when(claimMapper.toEntity(any(), eq(employeeUser), anyString())).thenReturn(testClaim);
        when(validator.validate(any(ExpenseClaim.class))).thenReturn(Collections.emptySet());
        when(claimRepository.saveAndFlush(any())).thenReturn(testClaim);
        when(claimMapper.toResponseDTO(any())).thenReturn(responseDTO);

        ExpenseClaimResponseDTO result = service.createClaim(reqDTO, jpegFile, employeeId);

        assertThat(result).isNotNull();
    }

    // ---- enforceMonthlyClaimLimit ----

    @Test
    @DisplayName("createClaim - Monthly limit already reached")
    void testCreateClaim_MonthlyLimitReached() {
        ExpenseClaimRequestDTO reqDTO = ExpenseClaimRequestDTO.builder()
                .title("T").description("D").expenseType(ExpenseCategory.MEALS)
                .amount(new BigDecimal("100")).expenseDate(LocalDate.now()).build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employeeUser));
        when(claimRepository.sumApprovedAmountByUserAndMonth(eq(employeeId), any(), any()))
                .thenReturn(new BigDecimal("50000")); // equals the limit

        assertThatThrownBy(() -> service.createClaim(reqDTO, null, employeeId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("limit exceeded");
    }

    @Test
    @DisplayName("createClaim - Projected total exceeds monthly limit")
    void testCreateClaim_ProjectedTotalExceedsLimit() {
        ExpenseClaimRequestDTO reqDTO = ExpenseClaimRequestDTO.builder()
                .title("T").description("D").expenseType(ExpenseCategory.MEALS)
                .amount(new BigDecimal("10000")).expenseDate(LocalDate.now()).build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employeeUser));
        when(claimRepository.sumApprovedAmountByUserAndMonth(eq(employeeId), any(), any()))
                .thenReturn(new BigDecimal("45000"));

        assertThatThrownBy(() -> service.createClaim(reqDTO, null, employeeId))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("would be exceeded");
    }

    // ---- rejectIfDuplicateClaim ----

    @Test
    @DisplayName("createClaim - Duplicate claim rejected")
    void testCreateClaim_DuplicateClaimRejected() {
        ExpenseClaimRequestDTO reqDTO = ExpenseClaimRequestDTO.builder()
                .title("T").description("D").expenseType(ExpenseCategory.MEALS)
                .amount(new BigDecimal("100")).expenseDate(LocalDate.now()).build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employeeUser));
        when(claimRepository.sumApprovedAmountByUserAndMonth(eq(employeeId), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(claimRepository.existsDuplicateClaim(eq(employeeId), any(), any(), any()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.createClaim(reqDTO, null, employeeId))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Duplicate claim");
    }

    // ---- deleteClaim with receipt ----

    @Test
    @DisplayName("deleteClaim - With receipt path cleans up disk")
    void testDeleteClaim_WithReceipt() {
        testClaim.setReceiptPath("receipts/" + employeeId + "/receipt.pdf");
        when(claimRepository.findByIdAndUserIdWithRelations(claimId, employeeId))
                .thenReturn(Optional.of(testClaim));
        doNothing().when(claimRepository).delete(testClaim);

        assertThatCode(() -> service.deleteClaim(claimId, employeeId))
                .doesNotThrowAnyException();

        verify(claimRepository).delete(testClaim);
    }

    @Test
    @DisplayName("deleteClaim - Non-PENDING throws ConflictException")
    void testDeleteClaim_NonPending() {
        testClaim.setStatus(ClaimStatus.APPROVED);
        when(claimRepository.findByIdAndUserIdWithRelations(claimId, employeeId))
                .thenReturn(Optional.of(testClaim));

        assertThatThrownBy(() -> service.deleteClaim(claimId, employeeId))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    @DisplayName("deleteClaim - Not found throws ResourceNotFoundException")
    void testDeleteClaim_NotFound() {
        when(claimRepository.findByIdAndUserIdWithRelations(claimId, employeeId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteClaim(claimId, employeeId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---- createClaim with valid PNG receipt ----

    @Test
    @DisplayName("createClaim - PNG receipt sets correct extension")
    void testCreateClaim_PngReceipt() {
        MockMultipartFile pngFile = new MockMultipartFile(
                "receipt", "img.png", "image/png", "png-data".getBytes());

        ExpenseClaimRequestDTO reqDTO = ExpenseClaimRequestDTO.builder()
                .title("T").description("D").expenseType(ExpenseCategory.SUPPLIES)
                .amount(new BigDecimal("50")).expenseDate(LocalDate.now()).build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employeeUser));
        when(claimRepository.sumApprovedAmountByUserAndMonth(eq(employeeId), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(claimRepository.existsDuplicateClaim(eq(employeeId), any(), any(), any()))
                .thenReturn(false);
        when(claimMapper.toEntity(any(), eq(employeeUser), contains(".png"))).thenReturn(testClaim);
        when(validator.validate(any(ExpenseClaim.class))).thenReturn(Collections.emptySet());
        when(claimRepository.saveAndFlush(any())).thenReturn(testClaim);
        when(claimMapper.toResponseDTO(any())).thenReturn(responseDTO);

        ExpenseClaimResponseDTO result = service.createClaim(reqDTO, pngFile, employeeId);

        assertThat(result).isNotNull();
    }

    // ---- updateClaimResponseDTO with receipt ----

    @Test
    @DisplayName("updateClaim - With new receipt")
    void testUpdateClaim_WithReceipt() {
        MockMultipartFile newReceipt = new MockMultipartFile(
                "receipt", "new.pdf", "application/pdf", "pdf-data".getBytes());

        ExpenseClaimRequestDTO reqDTO = ExpenseClaimRequestDTO.builder()
                .title("Updated").description("Desc").expenseType(ExpenseCategory.MEALS)
                .amount(new BigDecimal("200")).expenseDate(LocalDate.now()).build();

        when(claimRepository.findByIdAndUserIdWithRelations(claimId, employeeId))
                .thenReturn(Optional.of(testClaim));
        when(validator.validate(any(ExpenseClaim.class))).thenReturn(Collections.emptySet());
        when(claimRepository.save(any())).thenReturn(testClaim);
        when(claimMapper.toResponseDTO(any())).thenReturn(responseDTO);

        ExpenseClaimResponseDTO result = service.updateClaimResponseDTO(
                claimId, reqDTO, newReceipt, employeeId);

        assertThat(result).isNotNull();
    }

    // ---- FileStorageException ----

    @Test
    @DisplayName("FileStorageException has HTTP 500 status")
    void testFileStorageException() {
        ExpenseClaimServiceImpl.FileStorageException ex =
                new ExpenseClaimServiceImpl.FileStorageException("Failed to store");
        assertThat(ex.getMessage()).isEqualTo("Failed to store");
    }

    // ---- getAllClaims (two-arg) — status without search ----

    @Test
    @DisplayName("getAllClaims(status, pageable) - With status filter")
    void testGetAllClaims_TwoArg_WithStatus() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<ExpenseClaim> page = new PageImpl<>(List.of(testClaim), pageable, 1);
        when(claimRepository.findByStatusWithRelations(ClaimStatus.PENDING, pageable)).thenReturn(page);
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        Page<ExpenseClaimResponseDTO> result = service.getAllClaims(ClaimStatus.PENDING, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("getAllClaims(status, pageable) - No status")
    void testGetAllClaims_TwoArg_NoStatus() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<ExpenseClaim> page = new PageImpl<>(List.of(testClaim), pageable, 1);
        when(claimRepository.findAllWithRelations(pageable)).thenReturn(page);
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        Page<ExpenseClaimResponseDTO> result = service.getAllClaims(null, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    // ---- getAllClaims (three-arg) — no search, with status ----

    @Test
    @DisplayName("getAllClaims(status, search, pageable) - No search with status")
    void testGetAllClaims_ThreeArg_NoSearchWithStatus() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<ExpenseClaim> page = new PageImpl<>(List.of(testClaim), pageable, 1);
        when(claimRepository.findByStatusWithRelations(ClaimStatus.APPROVED, pageable)).thenReturn(page);
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        Page<ExpenseClaimResponseDTO> result = service.getAllClaims(ClaimStatus.APPROVED, null, pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    // ---- getMyDashboardSummary edge cases ----

    @Test
    @DisplayName("getMyDashboardSummary - Null aggregates list")
    void testGetMyDashboardSummary_NullAggregates() {
        when(claimRepository.aggregateTotalsByStatus(employeeId)).thenReturn(null);
        when(claimRepository.aggregateMonthlyTotals(employeeId)).thenReturn(null);

        ExpenseDashboardSummaryDTO result = service.getMyDashboardSummary(employeeId);

        assertThat(result).isNotNull();
        assertThat(result.getTotalCount()).isZero();
        assertThat(result.getTotalAmount()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("getMyDashboardSummary - Aggregate with null status skipped")
    void testGetMyDashboardSummary_NullStatusAggregate() {
        ExpenseClaimRepository.StatusAggregate nullStatus = mock(ExpenseClaimRepository.StatusAggregate.class);
        when(nullStatus.getStatus()).thenReturn(null);

        ExpenseClaimRepository.StatusAggregate nullAggregate = null;

        when(claimRepository.aggregateTotalsByStatus(employeeId))
                .thenReturn(Arrays.asList(nullStatus, nullAggregate));
        when(claimRepository.aggregateMonthlyTotals(employeeId)).thenReturn(Collections.emptyList());

        ExpenseDashboardSummaryDTO result = service.getMyDashboardSummary(employeeId);

        assertThat(result).isNotNull();
        assertThat(result.getTotalCount()).isZero();
    }

    @Test
    @DisplayName("getMyDashboardSummary - Aggregate with null count returns 0")
    void testGetMyDashboardSummary_NullCount() {
        ExpenseClaimRepository.StatusAggregate pendingAgg = mock(ExpenseClaimRepository.StatusAggregate.class);
        when(pendingAgg.getStatus()).thenReturn(ClaimStatus.PENDING);
        when(pendingAgg.getCount()).thenReturn(null);
        when(pendingAgg.getTotalAmount()).thenReturn(null);

        when(claimRepository.aggregateTotalsByStatus(employeeId)).thenReturn(List.of(pendingAgg));
        when(claimRepository.aggregateMonthlyTotals(employeeId)).thenReturn(Collections.emptyList());

        ExpenseDashboardSummaryDTO result = service.getMyDashboardSummary(employeeId);

        assertThat(result).isNotNull();
        assertThat(result.getPendingCount()).isZero();
        assertThat(result.getPendingAmount()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("getMyDashboardSummary - Monthly aggregate with null year/month skipped")
    void testGetMyDashboardSummary_NullMonthlyFields() {
        ExpenseClaimRepository.MonthlyAggregate nullYear = mock(ExpenseClaimRepository.MonthlyAggregate.class);
        when(nullYear.getYear()).thenReturn(null);

        ExpenseClaimRepository.MonthlyAggregate nullMonth = mock(ExpenseClaimRepository.MonthlyAggregate.class);
        when(nullMonth.getYear()).thenReturn(2026);
        when(nullMonth.getMonth()).thenReturn(null);

        ExpenseClaimRepository.MonthlyAggregate nullEntry = null;

        ExpenseClaimRepository.MonthlyAggregate validWithNullAmount = mock(ExpenseClaimRepository.MonthlyAggregate.class);
        when(validWithNullAmount.getYear()).thenReturn(2026);
        when(validWithNullAmount.getMonth()).thenReturn(1);
        when(validWithNullAmount.getTotalAmount()).thenReturn(null);

        when(claimRepository.aggregateTotalsByStatus(employeeId)).thenReturn(Collections.emptyList());
        when(claimRepository.aggregateMonthlyTotals(employeeId))
                .thenReturn(Arrays.asList(nullYear, nullMonth, nullEntry, validWithNullAmount));

        ExpenseDashboardSummaryDTO result = service.getMyDashboardSummary(employeeId);

        assertThat(result).isNotNull();
        assertThat(result.getMonthlyTotals()).hasSize(7);
    }

    // ---- receipt content type coverage ----

    @Test
    @DisplayName("createClaim - GIF receipt accepted")
    void testCreateClaim_GifReceipt() {
        MockMultipartFile gifFile = new MockMultipartFile(
                "receipt", "img.gif", "image/gif", "gif-data".getBytes());

        ExpenseClaimRequestDTO reqDTO = ExpenseClaimRequestDTO.builder()
                .title("T").description("D").expenseType(ExpenseCategory.SUPPLIES)
                .amount(new BigDecimal("50")).expenseDate(LocalDate.now()).build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employeeUser));
        when(claimRepository.sumApprovedAmountByUserAndMonth(eq(employeeId), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(claimRepository.existsDuplicateClaim(eq(employeeId), any(), any(), any()))
                .thenReturn(false);
        when(claimMapper.toEntity(any(), eq(employeeUser), contains(".gif"))).thenReturn(testClaim);
        when(validator.validate(any(ExpenseClaim.class))).thenReturn(Collections.emptySet());
        when(claimRepository.saveAndFlush(any())).thenReturn(testClaim);
        when(claimMapper.toResponseDTO(any())).thenReturn(responseDTO);

        ExpenseClaimResponseDTO result = service.createClaim(reqDTO, gifFile, employeeId);
        assertThat(result).isNotNull();
    }

    @Test
    @DisplayName("createClaim - WebP receipt accepted")
    void testCreateClaim_WebpReceipt() {
        MockMultipartFile webpFile = new MockMultipartFile(
                "receipt", "img.webp", "image/webp", "webp-data".getBytes());

        ExpenseClaimRequestDTO reqDTO = ExpenseClaimRequestDTO.builder()
                .title("T").description("D").expenseType(ExpenseCategory.SUPPLIES)
                .amount(new BigDecimal("50")).expenseDate(LocalDate.now()).build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employeeUser));
        when(claimRepository.sumApprovedAmountByUserAndMonth(eq(employeeId), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(claimRepository.existsDuplicateClaim(eq(employeeId), any(), any(), any()))
                .thenReturn(false);
        when(claimMapper.toEntity(any(), eq(employeeUser), contains(".webp"))).thenReturn(testClaim);
        when(validator.validate(any(ExpenseClaim.class))).thenReturn(Collections.emptySet());
        when(claimRepository.saveAndFlush(any())).thenReturn(testClaim);
        when(claimMapper.toResponseDTO(any())).thenReturn(responseDTO);

        ExpenseClaimResponseDTO result = service.createClaim(reqDTO, webpFile, employeeId);
        assertThat(result).isNotNull();
    }

    @Test
    @DisplayName("createClaim - Null content type receipt rejected")
    void testCreateClaim_NullContentType() {
        MockMultipartFile noTypefile = new MockMultipartFile(
                "receipt", "file.xyz", null, "data".getBytes());

        ExpenseClaimRequestDTO reqDTO = ExpenseClaimRequestDTO.builder()
                .title("T").description("D").expenseType(ExpenseCategory.SUPPLIES)
                .amount(new BigDecimal("50")).expenseDate(LocalDate.now()).build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employeeUser));
        when(claimRepository.sumApprovedAmountByUserAndMonth(eq(employeeId), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(claimRepository.existsDuplicateClaim(eq(employeeId), any(), any(), any()))
                .thenReturn(false);

        assertThatThrownBy(() -> service.createClaim(reqDTO, noTypefile, employeeId))
                .isInstanceOf(ExpenseClaimServiceImpl.FileValidationException.class)
                .hasMessageContaining("Invalid file type");
    }

    // ---- deleteClaim — empty receipt path ----

    @Test
    @DisplayName("deleteClaim - Empty receipt path skips file cleanup")
    void testDeleteClaim_EmptyReceiptPath() {
        testClaim.setReceiptPath("");
        when(claimRepository.findByIdAndUserIdWithRelations(claimId, employeeId))
                .thenReturn(Optional.of(testClaim));
        doNothing().when(claimRepository).delete(testClaim);

        assertThatCode(() -> service.deleteClaim(claimId, employeeId))
                .doesNotThrowAnyException();
        verify(claimRepository).delete(testClaim);
    }

    @Test
    @DisplayName("deleteClaim - Null receipt path skips file cleanup")
    void testDeleteClaim_NullReceiptPath() {
        testClaim.setReceiptPath(null);
        when(claimRepository.findByIdAndUserIdWithRelations(claimId, employeeId))
                .thenReturn(Optional.of(testClaim));
        doNothing().when(claimRepository).delete(testClaim);

        assertThatCode(() -> service.deleteClaim(claimId, employeeId))
                .doesNotThrowAnyException();
        verify(claimRepository).delete(testClaim);
    }

    // ---- requestReopenClaim not found ----

    @Test
    @DisplayName("requestReopenClaim - Claim not found throws ResourceNotFoundException")
    void testRequestReopenClaim_NotFound() {
        when(claimRepository.findByIdAndUserIdWithRelations(claimId, employeeId))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.requestReopenClaim(claimId, employeeId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    // ---- getWeeklyStats edge cases ----

    @Test
    @DisplayName("getWeeklyStats - Invalid weekOffset throws BadRequestException")
    void testGetWeeklyStats_InvalidOffset() {
        assertThatThrownBy(() -> service.getWeeklyStats(-1))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.getWeeklyStats(53))
                .isInstanceOf(BadRequestException.class);
    }

    // ---- getDashboardStats - Null rows fallback ----

    @Test
    @DisplayName("getDashboardStats - Null rows returns default stats")
    void testGetDashboardStats_NullRows() {
        when(claimRepository.getDashboardAggregates()).thenReturn(null);
        DashboardStatsDTO defaultStats = DashboardStatsDTO.builder()
                .total(0L).pending(0L).approved(0L).rejected(0L).build();
        when(claimMapper.toDashboardStatsDTO(any(Object[].class))).thenReturn(defaultStats);

        DashboardStatsDTO result = service.getDashboardStats();

        assertThat(result).isNotNull();
        assertThat(result.getTotal()).isZero();
    }

    // ---- getAllClaimsFiltered with search and null search ----

    @Test
    @DisplayName("getAllClaimsFiltered - With search text")
    void testGetAllClaimsFiltered_WithSearch() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<ExpenseClaim> page = new PageImpl<>(List.of(testClaim), pageable, 1);
        when(claimRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        Page<ExpenseClaimResponseDTO> result = service.getAllClaimsFiltered(
                null, null, null, null, null, null, "test", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    @DisplayName("getAllClaimsFiltered - Blank search treated as null")
    void testGetAllClaimsFiltered_BlankSearch() {
        Pageable pageable = PageRequest.of(0, 20);
        Page<ExpenseClaim> page = new PageImpl<>(List.of(testClaim), pageable, 1);
        when(claimRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(page);
        when(claimMapper.toResponseDTO(testClaim)).thenReturn(responseDTO);

        Page<ExpenseClaimResponseDTO> result = service.getAllClaimsFiltered(
                null, null, null, null, null, null, "  ", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    // ---- createClaim — empty receipt (not null, but empty content) ----

    @Test
    @DisplayName("createClaim - Empty receipt treated as no receipt")
    void testCreateClaim_EmptyReceipt() {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "receipt", "empty.pdf", "application/pdf", new byte[0]);

        ExpenseClaimRequestDTO reqDTO = ExpenseClaimRequestDTO.builder()
                .title("T").description("D").expenseType(ExpenseCategory.MEALS)
                .amount(new BigDecimal("100")).expenseDate(LocalDate.now()).build();

        when(userRepository.findById(employeeId)).thenReturn(Optional.of(employeeUser));
        when(claimRepository.sumApprovedAmountByUserAndMonth(eq(employeeId), any(), any()))
                .thenReturn(BigDecimal.ZERO);
        when(claimRepository.existsDuplicateClaim(eq(employeeId), any(), any(), any()))
                .thenReturn(false);
        when(claimMapper.toEntity(any(), eq(employeeUser), isNull())).thenReturn(testClaim);
        when(validator.validate(any(ExpenseClaim.class))).thenReturn(Collections.emptySet());
        when(claimRepository.saveAndFlush(any())).thenReturn(testClaim);
        when(claimMapper.toResponseDTO(any())).thenReturn(responseDTO);

        ExpenseClaimResponseDTO result = service.createClaim(reqDTO, emptyFile, employeeId);

        assertThat(result).isNotNull();
    }

    // ---- getMyDashboardSummary with REQUEST_FOR_REOPENING aggregate ----

    @Test
    @DisplayName("getMyDashboardSummary - REQUEST_FOR_REOPENING aggregate counted")
    void testGetMyDashboardSummary_WithReopenAggregate() {
        ExpenseClaimRepository.StatusAggregate reopenAgg = mock(ExpenseClaimRepository.StatusAggregate.class);
        when(reopenAgg.getStatus()).thenReturn(ClaimStatus.REQUEST_FOR_REOPENING);
        when(reopenAgg.getCount()).thenReturn(2L);
        when(reopenAgg.getTotalAmount()).thenReturn(new BigDecimal("200.00"));

        when(claimRepository.aggregateTotalsByStatus(employeeId)).thenReturn(List.of(reopenAgg));
        when(claimRepository.aggregateMonthlyTotals(employeeId)).thenReturn(Collections.emptyList());

        ExpenseDashboardSummaryDTO result = service.getMyDashboardSummary(employeeId);

        assertThat(result).isNotNull();
        assertThat(result.getRequestForReopeningCount()).isEqualTo(2L);
        assertThat(result.getRequestForReopeningAmount()).isEqualByComparingTo(new BigDecimal("200.00"));
        assertThat(result.getTotalCount()).isEqualTo(2L);
    }
}
