package in.dicepay.reimbursement.dto.report;

import lombok.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Top claimant by total claimed amount.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TopClaimantDTO {

    private UUID userId;
    private String name;
    private String email;
    private long claimCount;
    private BigDecimal totalAmount;
}
