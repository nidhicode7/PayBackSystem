package in.dicepay.reimbursement.repository.spec;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.criteria.JoinType;

import org.springframework.data.jpa.domain.Specification;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import in.dicepay.reimbursement.model.ExpenseClaim;

/**
 * Specification builder for dynamic claim queries.
 */
public final class ExpenseClaimSpecifications {

    private ExpenseClaimSpecifications() {
    }

    /**
     * Eagerly fetches the {@code user} and {@code reviewedBy} associations
     * to avoid N+1 selects. Should only be applied to the data query,
     * not the count query — Spring handles this automatically when
     * using {@code JpaSpecificationExecutor.findAll(Specification, Pageable)}.
     */
    public static Specification<ExpenseClaim> fetchRelations() {
        return (root, query, cb) -> {
            // Only apply fetch joins on the data query, not the count query
            if (query != null && query.getResultType() != Long.class && query.getResultType() != long.class) {
                root.fetch("user", JoinType.LEFT);
                root.fetch("reviewedBy", JoinType.LEFT);
            }
            return cb.conjunction();
        };
    }

    public static Specification<ExpenseClaim> belongsToUser(UUID userId) {
        return (root, query, cb) -> cb.equal(root.get("user").get("id"), userId);
    }

    public static Specification<ExpenseClaim> status(ClaimStatus status) {
        if (status == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<ExpenseClaim> expenseType(ExpenseCategory expenseType) {
        if (expenseType == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("expenseType"), expenseType);
    }

    public static Specification<ExpenseClaim> amountRange(BigDecimal minAmount, BigDecimal maxAmount) {
        if (minAmount == null && maxAmount == null) {
            return null;
        }

        return (root, query, cb) -> {
            if (minAmount != null && maxAmount != null) {
                return cb.between(root.get("amount"), minAmount, maxAmount);
            }
            if (minAmount != null) {
                return cb.greaterThanOrEqualTo(root.get("amount"), minAmount);
            }
            return cb.lessThanOrEqualTo(root.get("amount"), maxAmount);
        };
    }

    public static Specification<ExpenseClaim> expenseDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null && endDate == null) {
            return null;
        }

        return (root, query, cb) -> {
            if (startDate != null && endDate != null) {
                return cb.between(root.get("expenseDate"), startDate, endDate);
            }
            if (startDate != null) {
                return cb.greaterThanOrEqualTo(root.get("expenseDate"), startDate);
            }
            return cb.lessThanOrEqualTo(root.get("expenseDate"), endDate);
        };
    }

    /**
     * Filters claims by the submission (createdAt) date range.
     */
    public static Specification<ExpenseClaim> createdAtRange(OffsetDateTime from, OffsetDateTime to) {
        if (from == null && to == null) {
            return null;
        }

        return (root, query, cb) -> {
            if (from != null && to != null) {
                return cb.between(root.get("createdAt"), from, to);
            }
            if (from != null) {
                return cb.greaterThanOrEqualTo(root.get("createdAt"), from);
            }
            return cb.lessThanOrEqualTo(root.get("createdAt"), to);
        };
    }

    /**
     * Searches across employee name, title, description, and claim ID.
     * The search pattern should already be sanitized for LIKE.
     */
    public static Specification<ExpenseClaim> search(String searchTerm) {
        if (searchTerm == null || searchTerm.trim().isEmpty()) {
            return null;
        }

        String trimmed = searchTerm.trim();

        return (root, query, cb) -> {
            String pattern = "%" + trimmed.toLowerCase() + "%";

            try {
                UUID id = UUID.fromString(trimmed);
                return cb.equal(root.get("id"), id);
            } catch (IllegalArgumentException ignored) {
                return cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern),
                        cb.like(cb.lower(root.get("user").get("name")), pattern)
                );
            }
        };
    }

    /**
     * Combines all filter criteria from an {@link AdminClaimFilterCriteria}
     * into a single Specification, including fetch joins for relations.
     */
    public static Specification<ExpenseClaim> fromAdminCriteria(
            ClaimStatus status,
            ExpenseCategory expenseType,
            BigDecimal minAmount,
            BigDecimal maxAmount,
            LocalDate startDate,
            LocalDate endDate,
            String searchTerm) {

        Specification<ExpenseClaim> spec = Specification.where(fetchRelations());
        spec = addIfNotNull(spec, status(status));
        spec = addIfNotNull(spec, expenseType(expenseType));
        spec = addIfNotNull(spec, amountRange(minAmount, maxAmount));
        spec = addIfNotNull(spec, expenseDateRange(startDate, endDate));
        spec = addIfNotNull(spec, search(searchTerm));
        return spec;
    }

    private static Specification<ExpenseClaim> addIfNotNull(
            Specification<ExpenseClaim> base,
            Specification<ExpenseClaim> other) {
        return other == null ? base : base.and(other);
    }
}
