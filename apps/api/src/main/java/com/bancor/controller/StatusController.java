package com.bancor.controller;

import com.bancor.dto.StatusDto;
import com.bancor.service.CreditApplicationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/api/status")
@CrossOrigin(origins = "*")
public class StatusController {

    @Autowired
    private CreditApplicationService service;

    @GetMapping("/{id}")
    public ResponseEntity<StatusDto> getStatus(@PathVariable UUID id) {
        StatusDto status = service.getApplicationStatus(id);
        return ResponseEntity.ok(status);
    }
}
