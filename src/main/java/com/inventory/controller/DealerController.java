package com.inventory.controller;

import com.inventory.dto.CreateDealerRequest;
import com.inventory.dto.DealerResponse;
import com.inventory.dto.UpdateDealerRequest;
import com.inventory.service.DealerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/dealers")
@RequiredArgsConstructor
public class DealerController {

    private final DealerService dealerService;

    @PostMapping
    public ResponseEntity<DealerResponse> create(@Valid @RequestBody CreateDealerRequest request) {
        DealerResponse response = dealerService.create(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<DealerResponse> getById(@PathVariable UUID id) {
        return ResponseEntity.ok(dealerService.getById(id));
    }

    @GetMapping
    public ResponseEntity<Page<DealerResponse>> getAll(Pageable pageable) {
        return ResponseEntity.ok(dealerService.getAll(pageable));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<DealerResponse> update(@PathVariable UUID id,
                                                  @Valid @RequestBody UpdateDealerRequest request) {
        return ResponseEntity.ok(dealerService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        dealerService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
