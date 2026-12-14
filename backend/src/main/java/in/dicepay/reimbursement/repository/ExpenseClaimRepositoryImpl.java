package in.dicepay.reimbursement.repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import in.dicepay.reimbursement.model.ExpenseClaim;
import in.dicepay.reimbursement.model.ExpenseClaimSummary;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

@Repository
public class ExpenseClaimRepositoryImpl implements ExpenseClaimRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Page<ExpenseClaimSummary> findMyClaimsSummary(Specification<ExpenseClaim> spec, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        CriteriaQuery<ExpenseClaimSummary> cq = cb.createQuery(ExpenseClaimSummary.class);
        Root<ExpenseClaim> root = cq.from(ExpenseClaim.class);

        Predicate predicate = buildPredicate(spec, root, cq, cb);
        cq.where(predicate);

        cq.select(cb.construct(
                ExpenseClaimSummary.class,
                root.get("id"),
                root.get("title"),
                root.get("expenseType"),
                root.get("amount"),
                root.get("expenseDate"),
                root.get("status"),
                root.get("createdAt"),
                cb.substring(root.get("description"), 1, 120)
        ));

        applySorting(cq, root, cb, pageable);

        TypedQuery<ExpenseClaimSummary> query = entityManager.createQuery(cq);
        query.setFirstResult((int) pageable.getOffset());
        query.setMaxResults(pageable.getPageSize());

        List<ExpenseClaimSummary> content = Objects.requireNonNull(
                query.getResultList(), "Query result list must not be null");

        long total = countTotal(spec, cb);

        return new PageImpl<>(content, pageable, total);
    }

    private long countTotal(Specification<ExpenseClaim> spec, CriteriaBuilder cb) {
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<ExpenseClaim> countRoot = countQuery.from(ExpenseClaim.class);
        Predicate predicate = buildPredicate(spec, countRoot, countQuery, cb);

        countQuery.select(cb.count(countRoot)).where(predicate);
        return entityManager.createQuery(countQuery).getSingleResult();
    }

    private Predicate buildPredicate(Specification<ExpenseClaim> spec,
                                     Root<ExpenseClaim> root,
                                     CriteriaQuery<?> query,
                                     CriteriaBuilder cb) {
        if (spec == null) {
            return cb.conjunction();
        }
        Predicate predicate = spec.toPredicate(
                Objects.requireNonNull(root, "Root must not be null"),
                query,
                Objects.requireNonNull(cb, "CriteriaBuilder must not be null"));
        return predicate != null ? predicate : cb.conjunction();
    }

    private void applySorting(CriteriaQuery<ExpenseClaimSummary> cq,
                              Root<ExpenseClaim> root,
                              CriteriaBuilder cb,
                              Pageable pageable) {
        if (pageable.getSort().isUnsorted()) {
            return;
        }

        List<Order> orders = new ArrayList<>();
        pageable.getSort().forEach(order -> {
            if (order.isAscending()) {
                orders.add(cb.asc(root.get(order.getProperty())));
            } else {
                orders.add(cb.desc(root.get(order.getProperty())));
            }
        });
        cq.orderBy(orders);
    }
}
