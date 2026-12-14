package in.dicepay.reimbursement.repository.spec;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.User;
import jakarta.persistence.criteria.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ExpenseClaimSpecifications}.
 * Tests all specification builder methods.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ExpenseClaimSpecifications Tests")
@SuppressWarnings({ "null", "rawtypes", "unchecked" })
class ExpenseClaimSpecificationsTest {

    @Mock
    private Root<ExpenseClaim> root;

    @Mock
    private CriteriaQuery<?> query;

    @Mock
    private CriteriaBuilder criteriaBuilder;

    @Mock
    private Path<Object> objectPath;

    @Mock
    private Path<User> userPath;

    @Mock
    private Path<UUID> idPath;

    @Mock
    private Path<String> stringPath;

    @Mock
    private Predicate predicate;

    @Mock
    private jakarta.persistence.criteria.Fetch<Object, Object> fetch;

    private UUID testUserId;

    @BeforeEach
    void setUp() {
        testUserId = UUID.randomUUID();
        lenient().when(root.get(anyString())).thenReturn((Path) objectPath);
        lenient().when(objectPath.get(anyString())).thenReturn(objectPath);
    }

    // ==================================================================
    // fetchRelations() Tests
    // ==================================================================

    @Test
    @DisplayName("fetchRelations - Should apply fetch joins for non-count query")
    void testFetchRelations_NonCountQuery() {
        when(query.getResultType()).thenReturn((Class) ExpenseClaim.class);
        when(root.fetch(anyString(), any())).thenReturn(fetch);
        when(criteriaBuilder.conjunction()).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.fetchRelations();
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).fetch("user", jakarta.persistence.criteria.JoinType.LEFT);
        verify(root).fetch("reviewedBy", jakarta.persistence.criteria.JoinType.LEFT);
        verify(criteriaBuilder).conjunction();
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("fetchRelations - Should not apply fetch joins for count query (Long class)")
    void testFetchRelations_CountQueryLongClass() {
        when(query.getResultType()).thenReturn((Class) Long.class);
        when(criteriaBuilder.conjunction()).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.fetchRelations();
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root, never()).fetch(anyString(), any());
        verify(criteriaBuilder).conjunction();
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("fetchRelations - Should not apply fetch joins for count query (long primitive)")
    void testFetchRelations_CountQueryLongPrimitive() {
        when(query.getResultType()).thenReturn((Class) long.class);
        when(criteriaBuilder.conjunction()).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.fetchRelations();
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root, never()).fetch(anyString(), any());
        verify(criteriaBuilder).conjunction();
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("fetchRelations - Should not apply fetch joins when query is null")
    void testFetchRelations_NullQuery() {
        when(criteriaBuilder.conjunction()).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.fetchRelations();
        Predicate result = spec.toPredicate(root, null, criteriaBuilder);

        verify(root, never()).fetch(anyString(), any());
        verify(criteriaBuilder).conjunction();
        assertThat(result).isEqualTo(predicate);
    }

    // ==================================================================
    // belongsToUser() Tests
    // ==================================================================

    @Test
    @DisplayName("belongsToUser - Should create predicate for user ID")
    void testBelongsToUser_Success() {
        Path<User> userPathLocal = mock(Path.class);
        Path<UUID> idPathLocal = mock(Path.class);
        when(root.get("user")).thenReturn((Path) userPathLocal);
        when(userPathLocal.get("id")).thenReturn((Path) idPathLocal);
        when(criteriaBuilder.equal(idPathLocal, testUserId)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.belongsToUser(testUserId);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("user");
        verify(userPathLocal).get("id");
        verify(criteriaBuilder).equal(idPathLocal, testUserId);
        assertThat(result).isEqualTo(predicate);
    }

    // ==================================================================
    // status() Tests
    // ==================================================================

    @Test
    @DisplayName("status - Should create predicate for status")
    void testStatus_Success() {
        Path<ClaimStatus> statusPath = mock(Path.class);
        when(root.get("status")).thenReturn((Path) statusPath);
        when(criteriaBuilder.equal(statusPath, ClaimStatus.PENDING)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.status(ClaimStatus.PENDING);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("status");
        verify(criteriaBuilder).equal(statusPath, ClaimStatus.PENDING);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("status - Should return null when status is null")
    void testStatus_NullStatus() {
        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.status(null);

        assertThat(spec).isNull();
        verifyNoInteractions(root, query, criteriaBuilder);
    }

    // ==================================================================
    // expenseType() Tests
    // ==================================================================

    @Test
    @DisplayName("expenseType - Should create predicate for expense type")
    void testExpenseType_Success() {
        Path<ExpenseCategory> typePath = mock(Path.class);
        when(root.get("expenseType")).thenReturn((Path) typePath);
        when(criteriaBuilder.equal(typePath, ExpenseCategory.MEALS)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.expenseType(ExpenseCategory.MEALS);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("expenseType");
        verify(criteriaBuilder).equal(typePath, ExpenseCategory.MEALS);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("expenseType - Should return null when expense type is null")
    void testExpenseType_NullExpenseType() {
        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.expenseType(null);

        assertThat(spec).isNull();
        verifyNoInteractions(root, query, criteriaBuilder);
    }

    // ==================================================================
    // amountRange() Tests
    // ==================================================================

    @Test
    @DisplayName("amountRange - Should create between predicate for both min and max")
    void testAmountRange_BothMinAndMax() {
        BigDecimal min = new BigDecimal("100.00");
        BigDecimal max = new BigDecimal("500.00");
        Path<BigDecimal> amountPath = mock(Path.class);
        when(root.get("amount")).thenReturn((Path) amountPath);
        when(criteriaBuilder.between(amountPath, min, max)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.amountRange(min, max);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("amount");
        verify(criteriaBuilder).between(amountPath, min, max);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("amountRange - Should create greaterThanOrEqualTo predicate for min only")
    void testAmountRange_MinOnly() {
        BigDecimal min = new BigDecimal("100.00");
        Path<BigDecimal> amountPath = mock(Path.class);
        when(root.get("amount")).thenReturn((Path) amountPath);
        when(criteriaBuilder.greaterThanOrEqualTo(amountPath, min)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.amountRange(min, null);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("amount");
        verify(criteriaBuilder).greaterThanOrEqualTo(amountPath, min);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("amountRange - Should create lessThanOrEqualTo predicate for max only")
    void testAmountRange_MaxOnly() {
        BigDecimal max = new BigDecimal("500.00");
        Path<BigDecimal> amountPath = mock(Path.class);
        when(root.get("amount")).thenReturn((Path) amountPath);
        when(criteriaBuilder.lessThanOrEqualTo(amountPath, max)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.amountRange(null, max);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("amount");
        verify(criteriaBuilder).lessThanOrEqualTo(amountPath, max);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("amountRange - Should return null when both are null")
    void testAmountRange_BothNull() {
        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.amountRange(null, null);

        assertThat(spec).isNull();
        verifyNoInteractions(root, query, criteriaBuilder);
    }

    // ==================================================================
    // expenseDateRange() Tests
    // ==================================================================

    @Test
    @DisplayName("expenseDateRange - Should create between predicate for both dates")
    void testExpenseDateRange_BothDates() {
        LocalDate start = LocalDate.now().minusMonths(1);
        LocalDate end = LocalDate.now();
        Path<LocalDate> datePath = mock(Path.class);
        when(root.get("expenseDate")).thenReturn((Path) datePath);
        when(criteriaBuilder.between(datePath, start, end)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.expenseDateRange(start, end);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("expenseDate");
        verify(criteriaBuilder).between(datePath, start, end);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("expenseDateRange - Should create greaterThanOrEqualTo predicate for start only")
    void testExpenseDateRange_StartOnly() {
        LocalDate start = LocalDate.now().minusMonths(1);
        Path<LocalDate> datePath = mock(Path.class);
        when(root.get("expenseDate")).thenReturn((Path) datePath);
        when(criteriaBuilder.greaterThanOrEqualTo(datePath, start)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.expenseDateRange(start, null);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("expenseDate");
        verify(criteriaBuilder).greaterThanOrEqualTo(datePath, start);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("expenseDateRange - Should create lessThanOrEqualTo predicate for end only")
    void testExpenseDateRange_EndOnly() {
        LocalDate end = LocalDate.now();
        Path<LocalDate> datePath = mock(Path.class);
        when(root.get("expenseDate")).thenReturn((Path) datePath);
        when(criteriaBuilder.lessThanOrEqualTo(datePath, end)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.expenseDateRange(null, end);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("expenseDate");
        verify(criteriaBuilder).lessThanOrEqualTo(datePath, end);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("expenseDateRange - Should return null when both are null")
    void testExpenseDateRange_BothNull() {
        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.expenseDateRange(null, null);

        assertThat(spec).isNull();
        verifyNoInteractions(root, query, criteriaBuilder);
    }

    // ==================================================================
    // createdAtRange() Tests
    // ==================================================================

    @Test
    @DisplayName("createdAtRange - Should create between predicate for both dates")
    void testCreatedAtRange_BothDates() {
        OffsetDateTime from = OffsetDateTime.now().minusMonths(1);
        OffsetDateTime to = OffsetDateTime.now();
        Path<OffsetDateTime> createdPath = mock(Path.class);
        when(root.get("createdAt")).thenReturn((Path) createdPath);
        when(criteriaBuilder.between(createdPath, from, to)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.createdAtRange(from, to);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("createdAt");
        verify(criteriaBuilder).between(createdPath, from, to);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("createdAtRange - Should create greaterThanOrEqualTo predicate for from only")
    void testCreatedAtRange_FromOnly() {
        OffsetDateTime from = OffsetDateTime.now().minusMonths(1);
        Path<OffsetDateTime> createdPath = mock(Path.class);
        when(root.get("createdAt")).thenReturn((Path) createdPath);
        when(criteriaBuilder.greaterThanOrEqualTo(createdPath, from)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.createdAtRange(from, null);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("createdAt");
        verify(criteriaBuilder).greaterThanOrEqualTo(createdPath, from);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("createdAtRange - Should create lessThanOrEqualTo predicate for to only")
    void testCreatedAtRange_ToOnly() {
        OffsetDateTime to = OffsetDateTime.now();
        Path<OffsetDateTime> createdPath = mock(Path.class);
        when(root.get("createdAt")).thenReturn((Path) createdPath);
        when(criteriaBuilder.lessThanOrEqualTo(createdPath, to)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.createdAtRange(null, to);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("createdAt");
        verify(criteriaBuilder).lessThanOrEqualTo(createdPath, to);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("createdAtRange - Should return null when both are null")
    void testCreatedAtRange_BothNull() {
        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.createdAtRange(null, null);

        assertThat(spec).isNull();
        verifyNoInteractions(root, query, criteriaBuilder);
    }

    // ==================================================================
    // search() Tests
    // ==================================================================

    @Test
    @DisplayName("search - Should return null when search term is null")
    void testSearch_NullSearchTerm() {
        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.search(null);

        assertThat(spec).isNull();
        verifyNoInteractions(root, query, criteriaBuilder);
    }

    @Test
    @DisplayName("search - Should return null when search term is empty")
    void testSearch_EmptySearchTerm() {
        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.search("   ");

        assertThat(spec).isNull();
        verifyNoInteractions(root, query, criteriaBuilder);
    }

    @Test
    @DisplayName("search - Should search by UUID when valid UUID provided")
    void testSearch_ValidUUID() {
        UUID searchId = UUID.randomUUID();
        Path<UUID> idPathLocal = mock(Path.class);
        when(root.get("id")).thenReturn((Path) idPathLocal);
        when(criteriaBuilder.equal(idPathLocal, searchId)).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.search(searchId.toString());
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(root).get("id");
        verify(criteriaBuilder).equal(idPathLocal, searchId);
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("search - Should perform text search when non-UUID provided")
    void testSearch_TextSearch() {
        String searchTerm = "lunch";
        Expression<String> lowerExpression = mock(Expression.class);
        
        when(criteriaBuilder.lower(any())).thenReturn(lowerExpression);
        when(criteriaBuilder.like(any(), anyString())).thenReturn(predicate);
        when(criteriaBuilder.or(any(), any(), any())).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.search(searchTerm);
        Predicate result = spec.toPredicate(root, query, criteriaBuilder);

        verify(criteriaBuilder, times(3)).lower(any());
        verify(criteriaBuilder, times(3)).like(any(), eq("%lunch%"));
        verify(criteriaBuilder).or(any(), any(), any());
        assertThat(result).isEqualTo(predicate);
    }

    @Test
    @DisplayName("search - Should trim whitespace from search term")
    void testSearch_TrimWhitespace() {
        String searchTerm = "  lunch  ";
        Expression<String> lowerExpression = mock(Expression.class);
        
        when(criteriaBuilder.lower(any())).thenReturn(lowerExpression);
        when(criteriaBuilder.like(any(), anyString())).thenReturn(predicate);
        when(criteriaBuilder.or(any(), any(), any())).thenReturn(predicate);

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.search(searchTerm);
        spec.toPredicate(root, query, criteriaBuilder);

        verify(criteriaBuilder, times(3)).like(any(), eq("%lunch%"));
    }

    // ==================================================================
    // fromAdminCriteria() Tests
    // ==================================================================

    @Test
    @DisplayName("fromAdminCriteria - Should combine all filters when provided")
    void testFromAdminCriteria_AllFilters() {
        ClaimStatus status = ClaimStatus.PENDING;
        ExpenseCategory expenseType = ExpenseCategory.MEALS;
        BigDecimal minAmount = new BigDecimal("100.00");
        BigDecimal maxAmount = new BigDecimal("500.00");
        LocalDate startDate = LocalDate.now().minusMonths(1);
        LocalDate endDate = LocalDate.now();
        String searchTerm = "lunch";

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.fromAdminCriteria(
                status, expenseType, minAmount, maxAmount, startDate, endDate, searchTerm
        );

        assertThat(spec).isNotNull();
    }

    @Test
    @DisplayName("fromAdminCriteria - Should work with minimal filters")
    void testFromAdminCriteria_MinimalFilters() {
        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.fromAdminCriteria(
                null, null, null, null, null, null, null
        );

        assertThat(spec).isNotNull();
    }

    @Test
    @DisplayName("fromAdminCriteria - Should combine status and expense type")
    void testFromAdminCriteria_StatusAndExpenseType() {
        ClaimStatus status = ClaimStatus.APPROVED;
        ExpenseCategory expenseType = ExpenseCategory.TRAVEL;

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.fromAdminCriteria(
                status, expenseType, null, null, null, null, null
        );

        assertThat(spec).isNotNull();
    }

    @Test
    @DisplayName("fromAdminCriteria - Should combine amount range and date range")
    void testFromAdminCriteria_RangeFilters() {
        BigDecimal minAmount = new BigDecimal("100.00");
        BigDecimal maxAmount = new BigDecimal("500.00");
        LocalDate startDate = LocalDate.now().minusMonths(1);
        LocalDate endDate = LocalDate.now();

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.fromAdminCriteria(
                null, null, minAmount, maxAmount, startDate, endDate, null
        );

        assertThat(spec).isNotNull();
    }

    @Test
    @DisplayName("fromAdminCriteria - Should include search term")
    void testFromAdminCriteria_WithSearchTerm() {
        String searchTerm = "meeting";

        Specification<ExpenseClaim> spec = ExpenseClaimSpecifications.fromAdminCriteria(
                null, null, null, null, null, null, searchTerm
        );

        assertThat(spec).isNotNull();
    }
}
