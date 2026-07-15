package com.bancor.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreditApplicationRequest {
    private String applicationId;
    private String name;
    private String documentId;
    private String email;
    private BigDecimal loanAmount;
    private Integer loanDuration;
    private BigDecimal monthlyIncome;
}
