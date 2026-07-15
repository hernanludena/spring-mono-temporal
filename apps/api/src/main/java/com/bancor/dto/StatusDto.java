package com.bancor.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StatusDto {
    private String id;
    private String status;
    private Integer creditScore;
    private String rejectionReason;
    private LocalDateTime statusUpdatedAt;
}
