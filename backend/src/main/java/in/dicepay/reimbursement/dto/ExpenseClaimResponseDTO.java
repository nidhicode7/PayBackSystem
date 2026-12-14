package in.dicepay.reimbursement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import in.dicepay.reimbursement.enums.ClaimStatus;
import in.dicepay.reimbursement.enums.ExpenseCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * DTO for returning expense claim information in API responses.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseClaimResponseDTO {

    private UUID id;

    private UUID userId;

    private String userName;

    private String title;

    private ExpenseCategory expenseType;

    private BigDecimal amount;

    private String description;

    private LocalDate expenseDate;

    private String receiptUrl;

    private ClaimStatus status;

    private OffsetDateTime createdAt;

    private OffsetDateTime updatedAt;

    private String adminComment;

    private UUID reviewedBy;

    private String reviewedByName;

    private OffsetDateTime reviewedAt;

    private boolean blocked;
}
