package in.dicepay.reimbursement.repository;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.ExpenseClaimSummary;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link ExpenseClaimRepositoryImpl}.
 * Tests custom repository implementation for summary queries.
 */
@SuppressWarnings({ "null", "rawtypes", "unchecked" })
@ExtendWith(MockitoExtension.class)
@DisplayName("ExpenseClaimRepositoryImpl Tests")
class ExpenseClaimRepositoryImplTest {

    @Mock
    private EntityManager entityManager;

    @InjectMocks
    private ExpenseClaimRepositoryImpl repository;

    @Mock
    private CriteriaBuilder criteriaBuilder;

    @Mock
    private CriteriaQuery<ExpenseClaimSummary> criteriaQuery;

    @Mock
    private CriteriaQuery<Long> countQuery;

    @Mock
    private Root<ExpenseClaim> root;

    @Mock
    private TypedQuery<ExpenseClaimSummary> typedQuery;

    @Mock
    private TypedQuery<Long> countTypedQuery;

    @Mock
    private Predicate predicate;

    @Mock
    private Path<Object> objectPath;

    @Mock
    private Expression<String> substringExpression;

    @Mock
    private CompoundSelection<ExpenseClaimSummary> compoundSelection;

    private Pageable pageable;

    @BeforeEach
    void setUp() {
        pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));

        lenient().when(entityManager.getCriteriaBuilder()).thenReturn(criteriaBuilder);
        lenient().when(criteriaBuilder.createQuery(ExpenseClaimSummary.class)).thenReturn(criteriaQuery);
        lenient().when(criteriaBuilder.createQuery(Long.class)).thenReturn(countQuery);
        lenient().when(criteriaQuery.from(ExpenseClaim.class)).thenReturn(root);
        lenient().when(countQuery.from(ExpenseClaim.class)).thenReturn(root);
        lenient().when(root.get(anyString())).thenReturn((Path) objectPath);
    }

    // ==================================================================
    // findMyClaimsSummary() Tests
    // ==================================================================

    @Test
    @DisplayName("findMyClaimsSummary - Should return page of summaries successfully")
    void testFindMyClaimsSummary_Success() {
        // Setup
        List<ExpenseClaimSummary> summaries = createMockSummaries(5);
        setupBasicQueryMocks(summaries, 5L);

        // Execute
        Page<ExpenseClaimSummary> result = repository.findMyClaimsSummary(null, pageable);

        // Verify
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(5);
        assertThat(result.getTotalElements()).isEqualTo(5);
        assertThat(result.getPageable()).isEqualTo(pageable);

        verify(criteriaBuilder).createQuery(ExpenseClaimSummary.class);
        verify(criteriaBuilder).createQuery(Long.class);
        verify(typedQuery).setFirstResult(0);
        verify(typedQuery).setMaxResults(10);
    }

    @Test
    @DisplayName("findMyClaimsSummary - Should handle empty results")
    void testFindMyClaimsSummary_EmptyResults() {
        // Setup
        List<ExpenseClaimSummary> summaries = Collections.emptyList();
        setupBasicQueryMocks(summaries, 0L);

        // Execute
        Page<ExpenseClaimSummary> result = repository.findMyClaimsSummary(null, pageable);

        // Verify
        assertThat(result).isNotNull();
        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
    }

    @Test
    @DisplayName("findMyClaimsSummary - Should apply specification when provided")
    void testFindMyClaimsSummary_WithSpecification() {
        // Setup
        Specification<ExpenseClaim> spec = mock(Specification.class);
        when(spec.toPredicate(any(), any(), any())).thenReturn(predicate);
        
        List<ExpenseClaimSummary> summaries = createMockSummaries(3);
        setupBasicQueryMocks(summaries, 3L);

        // Execute
        Page<ExpenseClaimSummary> result = repository.findMyClaimsSummary(spec, pageable);

        // Verify
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(3);
        verify(spec, times(2)).toPredicate(any(), any(), any());
        verify(criteriaQuery).where(predicate);
        verify(countQuery).where(predicate);
    }

    @Test
    @DisplayName("findMyClaimsSummary - Should apply pagination correctly")
    void testFindMyClaimsSummary_Pagination() {
        // Setup for page 2
        Pageable page2 = PageRequest.of(2, 5);
        List<ExpenseClaimSummary> summaries = createMockSummaries(5);
        setupBasicQueryMocks(summaries, 25L);

        // Execute
        Page<ExpenseClaimSummary> result = repository.findMyClaimsSummary(null, page2);

        // Verify pagination
        assertThat(result.getNumber()).isEqualTo(2);
        assertThat(result.getSize()).isEqualTo(5);
        assertThat(result.getTotalElements()).isEqualTo(25);
        assertThat(result.getTotalPages()).isEqualTo(5);

        verify(typedQuery).setFirstResult(10); // page 2 * size 5
        verify(typedQuery).setMaxResults(5);
    }

    @Test
    @DisplayName("findMyClaimsSummary - Should apply sorting when unsorted pageable")
    void testFindMyClaimsSummary_UnsortedPageable() {
        // Setup with unsorted pageable
        Pageable unsortedPageable = PageRequest.of(0, 10);
        List<ExpenseClaimSummary> summaries = createMockSummaries(3);
        setupBasicQueryMocks(summaries, 3L);

        // Execute
        Page<ExpenseClaimSummary> result = repository.findMyClaimsSummary(null, unsortedPageable);

        // Verify no order by is called
        assertThat(result).isNotNull();
        verify(criteriaQuery, never()).orderBy(any(Order.class));
        verify(criteriaQuery, never()).orderBy(anyList());
    }

    @Test
    @DisplayName("findMyClaimsSummary - Should apply ascending sort")
    void testFindMyClaimsSummary_AscendingSort() {
        // Setup
        Pageable sortedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "amount"));
        List<ExpenseClaimSummary> summaries = createMockSummaries(3);
        Order ascOrder = mock(Order.class);
        
        when(criteriaBuilder.asc(any())).thenReturn(ascOrder);
        setupBasicQueryMocks(summaries, 3L);

        // Execute
        Page<ExpenseClaimSummary> result = repository.findMyClaimsSummary(null, sortedPageable);

        // Verify
        assertThat(result).isNotNull();
        verify(criteriaBuilder).asc(any());
        verify(criteriaQuery).orderBy(anyList());
    }

    @Test
    @DisplayName("findMyClaimsSummary - Should apply descending sort")
    void testFindMyClaimsSummary_DescendingSort() {
        // Setup
        Pageable sortedPageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
        List<ExpenseClaimSummary> summaries = createMockSummaries(3);
        Order descOrder = mock(Order.class);
        
        when(criteriaBuilder.desc(any())).thenReturn(descOrder);
        setupBasicQueryMocks(summaries, 3L);

        // Execute
        Page<ExpenseClaimSummary> result = repository.findMyClaimsSummary(null, sortedPageable);

        // Verify
        assertThat(result).isNotNull();
        verify(criteriaBuilder).desc(any());
        verify(criteriaQuery).orderBy(anyList());
    }

    @Test
    @DisplayName("findMyClaimsSummary - Should apply multiple sort fields")
    void testFindMyClaimsSummary_MultipleSortFields() {
        // Setup
        Pageable sortedPageable = PageRequest.of(0, 10, 
            Sort.by(Sort.Direction.DESC, "status")
                .and(Sort.by(Sort.Direction.ASC, "amount")));
        List<ExpenseClaimSummary> summaries = createMockSummaries(3);
        Order descOrder = mock(Order.class);
        Order ascOrder = mock(Order.class);
        
        when(criteriaBuilder.desc(any())).thenReturn(descOrder);
        when(criteriaBuilder.asc(any())).thenReturn(ascOrder);
        setupBasicQueryMocks(summaries, 3L);

        // Execute
        Page<ExpenseClaimSummary> result = repository.findMyClaimsSummary(null, sortedPageable);

        // Verify
        assertThat(result).isNotNull();
        verify(criteriaBuilder).desc(any());
        verify(criteriaBuilder).asc(any());
        verify(criteriaQuery).orderBy(anyList());
    }

    @Test
    @DisplayName("findMyClaimsSummary - Should construct summary correctly")
    void testFindMyClaimsSummary_SummaryConstruction() {
        // Setup
        List<ExpenseClaimSummary> summaries = createMockSummaries(1);
        
        when(criteriaBuilder.substring(any(), anyInt(), anyInt())).thenReturn(substringExpression);
        when(criteriaBuilder.construct(any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn((CompoundSelection) compoundSelection);
        
        setupBasicQueryMocks(summaries, 1L);

        // Execute
        repository.findMyClaimsSummary(null, pageable);

        // Verify construction
        verify(criteriaBuilder).construct(
                eq(ExpenseClaimSummary.class),
                any(), any(), any(), any(), any(), any(), any(), any()
        );
        verify(criteriaBuilder).substring(any(), eq(1), eq(120));
        verify(criteriaQuery).select(compoundSelection);
    }

    @Test
    @DisplayName("findMyClaimsSummary - Should handle null specification gracefully")
    void testFindMyClaimsSummary_NullSpecification() {
        // Setup
        List<ExpenseClaimSummary> summaries = createMockSummaries(2);
        when(criteriaBuilder.conjunction()).thenReturn(predicate);
        setupBasicQueryMocks(summaries, 2L);

        // Execute
        Page<ExpenseClaimSummary> result = repository.findMyClaimsSummary(null, pageable);

        // Verify
        assertThat(result).isNotNull();
        verify(criteriaBuilder, times(2)).conjunction();
    }

    @Test
    @DisplayName("findMyClaimsSummary - Should handle specification returning null predicate")
    void testFindMyClaimsSummary_NullPredicateFromSpec() {
        // Setup
        Specification<ExpenseClaim> spec = mock(Specification.class);
        when(spec.toPredicate(any(), any(), any())).thenReturn(null);
        when(criteriaBuilder.conjunction()).thenReturn(predicate);
        
        List<ExpenseClaimSummary> summaries = createMockSummaries(2);
        setupBasicQueryMocks(summaries, 2L);

        // Execute
        Page<ExpenseClaimSummary> result = repository.findMyClaimsSummary(spec, pageable);

        // Verify
        assertThat(result).isNotNull();
        verify(criteriaBuilder, times(2)).conjunction();
    }

    @Test
    @DisplayName("findMyClaimsSummary - Should count total correctly for large dataset")
    void testFindMyClaimsSummary_LargeDataset() {
        // Setup
        Pageable firstPage = PageRequest.of(0, 20);
        List<ExpenseClaimSummary> summaries = createMockSummaries(20);
        setupBasicQueryMocks(summaries, 150L);

        // Execute
        Page<ExpenseClaimSummary> result = repository.findMyClaimsSummary(null, firstPage);

        // Verify
        assertThat(result.getTotalElements()).isEqualTo(150);
        assertThat(result.getTotalPages()).isEqualTo(8); // 150 / 20 = 7.5 -> 8
        assertThat(result.getContent()).hasSize(20);
    }

    // ==================================================================
    // Helper Methods
    // ==================================================================

    private List<ExpenseClaimSummary> createMockSummaries(int count) {
        List<ExpenseClaimSummary> summaries = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            ExpenseClaimSummary summary = new ExpenseClaimSummary(
                    UUID.randomUUID(),
                    "Test Claim " + i,
                    ExpenseCategory.MEALS,
                    new BigDecimal("100.00"),
                    LocalDate.now().minusDays(i),
                    ClaimStatus.PENDING,
                    OffsetDateTime.now().minusDays(i),
                    "Summary " + i
            );
            summaries.add(summary);
        }
        return summaries;
    }

    private void setupBasicQueryMocks(List<ExpenseClaimSummary> summaries, Long totalCount) {
        lenient().when(criteriaBuilder.conjunction()).thenReturn(predicate);
        lenient().when(criteriaBuilder.substring(any(), anyInt(), anyInt())).thenReturn(substringExpression);
        lenient().when(criteriaBuilder.construct(any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn((CompoundSelection) compoundSelection);
        lenient().when(criteriaBuilder.count(any())).thenReturn(mock(Expression.class));
        
        lenient().when(criteriaQuery.where(any(Predicate.class))).thenReturn(criteriaQuery);
        lenient().when(criteriaQuery.select(any())).thenReturn(criteriaQuery);
        lenient().when(criteriaQuery.orderBy(anyList())).thenReturn(criteriaQuery);
        
        lenient().when(countQuery.where(any(Predicate.class))).thenReturn(countQuery);
        lenient().when(countQuery.select(any())).thenReturn(countQuery);
        
        lenient().when(entityManager.createQuery(criteriaQuery)).thenReturn(typedQuery);
        lenient().when(entityManager.createQuery(countQuery)).thenReturn(countTypedQuery);
        
        lenient().when(typedQuery.setFirstResult(anyInt())).thenReturn(typedQuery);
        lenient().when(typedQuery.setMaxResults(anyInt())).thenReturn(typedQuery);
        when(typedQuery.getResultList()).thenReturn(summaries);
        
        when(countTypedQuery.getSingleResult()).thenReturn(totalCount);
    }
}
