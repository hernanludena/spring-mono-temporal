package com.bancor.controller;

import com.bancor.starter.CreditWorkflowStarter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/operator")
@CrossOrigin(origins = "*")
public class OperatorController {

    @Autowired
    private CreditWorkflowStarter workflowStarter;

    @PostMapping("/approve/{applicationId}")
    public ResponseEntity<String> approveApplication(@PathVariable String applicationId) {
        workflowStarter.sendApprovalSignal(applicationId);
        return ResponseEntity.ok("✅ Application approved!");
    }

    @PostMapping("/reject/{applicationId}")
    public ResponseEntity<String> rejectApplication(
            @PathVariable String applicationId,
            @RequestParam(required = false, defaultValue = "Application does not meet criteria") String reason) {
        workflowStarter.sendRejectionSignal(applicationId, reason);
        return ResponseEntity.ok("❌ Application rejected: " + reason);
    }

    @PostMapping("/request-docs/{applicationId}")
    public ResponseEntity<String> requestMoreDocs(@PathVariable String applicationId) {
        workflowStarter.sendRequestMoreDocsSignal(applicationId);
        return ResponseEntity.ok("📋 Request for more documents sent");
    }
}
