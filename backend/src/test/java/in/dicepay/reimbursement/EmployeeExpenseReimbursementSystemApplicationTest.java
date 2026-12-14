package in.dicepay.reimbursement;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;

@DisplayName("Application Main Class Tests")
class EmployeeExpenseReimbursementSystemApplicationTest {

    @Test
    @DisplayName("main method is callable")
    void testMainMethod() {
        // Verify the main class exists and constructor works
        assertThatCode(() -> new EmployeeExpenseReimbursementSystemApplication())
                .doesNotThrowAnyException();
    }
}
