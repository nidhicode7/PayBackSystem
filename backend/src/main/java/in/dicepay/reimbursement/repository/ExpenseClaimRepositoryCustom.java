package in.dicepay.reimbursement.repository;

import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.ExpenseClaimSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

/**
 * Custom repository for summary-only claim listings.
 * Returns model projections.
 */
public interface ExpenseClaimRepositoryCustom {

    Page<ExpenseClaimSummary> findMyClaimsSummary(Specification<ExpenseClaim> spec, Pageable pageable);
}
