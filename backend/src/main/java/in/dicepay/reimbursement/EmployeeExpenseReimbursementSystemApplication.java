package in.dicepay.reimbursement;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import in.dicepay.reimbursement.config.AdminProperties;
import in.dicepay.reimbursement.config.AppProperties;
import in.dicepay.reimbursement.config.JwtProperties;

@SpringBootApplication
@EnableAsync
@EnableScheduling
@EnableConfigurationProperties({ AdminProperties.class, AppProperties.class, JwtProperties.class })
public class EmployeeExpenseReimbursementSystemApplication {

	private static final Logger log = LoggerFactory.getLogger(EmployeeExpenseReimbursementSystemApplication.class);

	public static void main(String[] args) {
		SpringApplication.run(EmployeeExpenseReimbursementSystemApplication.class, args);
		log.info("Employee Expense Reimbursement System started successfully.");
	}
}
