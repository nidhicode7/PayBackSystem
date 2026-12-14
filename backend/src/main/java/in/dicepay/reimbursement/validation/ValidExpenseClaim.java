package in.dicepay.reimbursement.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Class-level constraint that validates an {@code ExpenseClaim} entity
 * against business rules that mirror DB CHECK constraints:
 *
 * <ul>
 *   <li>{@code amount > 0}</li>
 *   <li>PENDING  → {@code reviewedBy} IS NULL AND {@code reviewedAt} IS NULL</li>
 *   <li>APPROVED / REJECTED → {@code reviewedBy} IS NOT NULL AND {@code reviewedAt} IS NOT NULL</li>
 * </ul>
 *
 * <p>This annotation is <b>not</b> placed on the entity class. Instead, the
 * service layer injects {@link jakarta.validation.Validator} and triggers
 * validation explicitly before persist, giving full control over error
 * handling and keeping the entity as a clean persistence model.</p>
 */
@Documented
@Constraint(validatedBy = ExpenseClaimEntityValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidExpenseClaim {

    String message() default "Expense claim validation failed";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
