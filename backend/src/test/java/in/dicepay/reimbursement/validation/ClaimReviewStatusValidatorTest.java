package in.dicepay.reimbursement.validation;

import in.dicepay.reimbursement.enums.ClaimStatus;
import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
@DisplayName("ClaimReviewStatusValidator Tests")
class ClaimReviewStatusValidatorTest {

    private ClaimReviewStatusValidator validator;

    @Mock
    private ConstraintValidatorContext context;

    @BeforeEach
    void setUp() {
        validator = new ClaimReviewStatusValidator();
        validator.initialize(null);
    }

    @Test
    @DisplayName("Null status is valid (handled by @NotNull separately)")
    void testNullStatus_IsValid() {
        assertThat(validator.isValid(null, context)).isTrue();
    }

    @Test
    @DisplayName("APPROVED is valid")
    void testApproved_IsValid() {
        assertThat(validator.isValid(ClaimStatus.APPROVED, context)).isTrue();
    }

    @Test
    @DisplayName("REJECTED is valid")
    void testRejected_IsValid() {
        assertThat(validator.isValid(ClaimStatus.REJECTED, context)).isTrue();
    }

    @Test
    @DisplayName("PENDING is invalid")
    void testPending_IsInvalid() {
        assertThat(validator.isValid(ClaimStatus.PENDING, context)).isFalse();
    }

    @Test
    @DisplayName("REQUEST_FOR_REOPENING is invalid")
    void testRequestForReopening_IsInvalid() {
        assertThat(validator.isValid(ClaimStatus.REQUEST_FOR_REOPENING, context)).isFalse();
    }
}
