package in.dicepay.reimbursement;

import org.junit.platform.suite.api.SelectPackages;
import org.junit.platform.suite.api.Suite;

/**
 * Root test suite that discovers and runs ALL tests in the
 * {@code in.dicepay.reimbursement} package tree.
 *
 * <p>Usage (Maven):</p>
 * <pre>
 *   ./mvnw test -Dtest=in.dicepay.reimbursement.AllTestsSuite
 * </pre>
 *
 * <p>Or from any JUnit 5 compatible runner / IDE right-click.</p>
 */
@Suite
@SelectPackages("in.dicepay.reimbursement")
public class AllTestsSuite {
    // JUnit Platform Suite engine discovers all tests under the selected package.
}
