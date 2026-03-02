package com.bukubesarkami.features.adminproject.controller;

import com.bukubesarkami.common.util.ApiResponse;
import com.bukubesarkami.features.adminproject.dto.AdminProjectDto;
import com.bukubesarkami.features.adminproject.service.BudgetService;
import com.bukubesarkami.features.adminproject.service.JournalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/project")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN_PROJECT', 'ADMIN_PUSAT')")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Admin Project - Journal", description = "Transaksi harian proyek (buku besar)")
public class JournalController {

    private final JournalService journalService;
    private final BudgetService budgetService;

    @PostMapping("/journals")
    @Operation(summary = "Buat entri jurnal baru (double-entry)")
    public ResponseEntity<ApiResponse<AdminProjectDto.JournalEntryResponse>> createEntry(
            @Valid @RequestBody AdminProjectDto.CreateJournalRequest request,
            HttpServletRequest httpRequest) {

        var result = journalService.createEntry(request, getClientIp(httpRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Jurnal berhasil dibuat", result));
    }

    @GetMapping("/journals/project/{projectId}")
    @Operation(summary = "Riwayat transaksi per proyek")
    public ResponseEntity<ApiResponse<Page<AdminProjectDto.JournalEntryResponse>>> getByProject(
            @PathVariable UUID projectId, @ParameterObject Pageable pageable) {

        return ResponseEntity.ok(ApiResponse.ok(journalService.getEntriesByProject(projectId, pageable)));
    }

    @GetMapping("/journals/{entryId}")
    @Operation(summary = "Detail jurnal")
    public ResponseEntity<ApiResponse<AdminProjectDto.JournalEntryResponse>> getById(
            @PathVariable UUID entryId) {

        return ResponseEntity.ok(ApiResponse.ok(journalService.getEntryById(entryId)));
    }

    @PutMapping("/journals/{entryId}")
    @Operation(summary = "Update jurnal (hanya status DRAFT)")
    public ResponseEntity<ApiResponse<AdminProjectDto.JournalEntryResponse>> updateEntry(
            @PathVariable UUID entryId,
            @Valid @RequestBody AdminProjectDto.UpdateJournalRequest request,
            HttpServletRequest httpRequest) {

        var result = journalService.updateEntry(entryId, request, getClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Jurnal diperbarui", result));
    }

    @PostMapping("/journals/{entryId}/post")
    @Operation(summary = "Post jurnal (DRAFT -> POSTED)")
    public ResponseEntity<ApiResponse<AdminProjectDto.JournalEntryResponse>> postEntry(
            @PathVariable UUID entryId, HttpServletRequest httpRequest) {

        var result = journalService.postEntry(entryId, getClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Jurnal berhasil diposting", result));
    }

    @PostMapping("/journals/{entryId}/void")
    @Operation(summary = "Batalkan jurnal dengan alasan")
    public ResponseEntity<ApiResponse<AdminProjectDto.JournalEntryResponse>> voidEntry(
            @PathVariable UUID entryId,
            @Valid @RequestBody AdminProjectDto.VoidJournalRequest request,
            HttpServletRequest httpRequest) {

        var result = journalService.voidEntry(entryId, request, getClientIp(httpRequest));
        return ResponseEntity.ok(ApiResponse.ok("Jurnal dibatalkan", result));
    }

    @GetMapping("/budget/{projectId}")
    @Operation(summary = "Cek saldo anggaran proyek")
    public ResponseEntity<ApiResponse<AdminProjectDto.BudgetSummaryResponse>> getBudget(
            @PathVariable UUID projectId) {

        return ResponseEntity.ok(ApiResponse.ok(budgetService.getBudgetSummary(projectId)));
    }

    // HELPER
    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}