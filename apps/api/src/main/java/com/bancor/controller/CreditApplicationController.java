package com.bancor.controller;

import com.bancor.dto.CreditApplicationRequest;
import com.bancor.dto.ApprovalResponse;
import com.bancor.service.CreditApplicationService;
import com.bancor.entity.CreditApplication;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/credit")
@CrossOrigin(origins = "*")
public class CreditApplicationController {

    @Autowired
    private CreditApplicationService service;

    @PostMapping("/apply")
    public ResponseEntity<ApprovalResponse> applyForCredit(@RequestBody CreditApplicationRequest request) {
        ApprovalResponse response = service.submitApplication(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CreditApplication> getApplication(@PathVariable UUID id) {
        CreditApplication app = service.getApplication(id);
        return ResponseEntity.ok(app);
    }
}
