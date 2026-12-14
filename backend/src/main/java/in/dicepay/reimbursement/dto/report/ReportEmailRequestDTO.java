package in.dicepay.reimbursement.dto.report;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Request DTO for emailing a CSV expense report.
 *
 * <p>Contains the recipient email address and optional filters
 * (status, date range) to scope the exported data.</p>
 */
@Getter
@Setter
public class ReportEmailRequestDTO {

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    private String email;

    private String status;
    private LocalDate from;
    private LocalDate to;
}
