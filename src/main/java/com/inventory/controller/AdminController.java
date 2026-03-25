package com.inventory.controller;

import com.inventory.service.DealerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Admin-only endpoints.
 * The count returned by /admin/dealers/countBySubscription is an <b>overall (cross-tenant)</b>
 * count of all dealers grouped by subscription type. It is NOT per-tenant.
 * Access is restricted to callers with the GLOBAL_ADMIN role (X-Role header).
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final DealerService dealerService;

    @GetMapping("/dealers/countBySubscription")
    public ResponseEntity<Map<String, Long>> countBySubscription() {
        return ResponseEntity.ok(dealerService.countBySubscription());
    }
}
