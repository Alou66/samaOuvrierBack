package sn.samaouvrier.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import sn.samaouvrier.dto.request.RejectWorkerRequest;
import sn.samaouvrier.dto.request.SuspendRequest;
import sn.samaouvrier.dto.request.UpdateAvailabilityDto;
import sn.samaouvrier.dto.response.PageResponse;
import sn.samaouvrier.dto.response.UserResponse;
import sn.samaouvrier.enums.VerificationStatus;
import sn.samaouvrier.service.WorkerService;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Tag(name = "Workers", description = "Recherche et gestion des ouvriers")
public class WorkerController {

    private final WorkerService workerService;

    // ─── Public ───────────────────────────────────────────────────────────────

    @GetMapping("/workers")
    @Operation(summary = "Lister les ouvriers approuvés (public, paginé)")
    public ResponseEntity<PageResponse<UserResponse>> getWorkers(
            @RequestParam(required = false) String metier,
            @RequestParam(required = false) String ville,
            @RequestParam(required = false) Boolean isAvailable,
            @RequestParam(required = false) BigDecimal noteMin,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "12") int size
    ) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("note").descending());
        return ResponseEntity.ok(workerService.getApprovedWorkers(metier, ville, isAvailable, noteMin, pageable));
    }

    @GetMapping("/workers/{id}")
    @Operation(summary = "Profil public d'un ouvrier")
    public ResponseEntity<UserResponse> getWorker(@PathVariable Long id) {
        return ResponseEntity.ok(workerService.getWorkerById(id));
    }

    // ─── Self (Ouvrier) ───────────────────────────────────────────────────────

    @PatchMapping("/workers/me/availability")
    @PreAuthorize("hasRole('WORKER')")
    @Operation(summary = "Ouvrier — modifier sa propre disponibilité")
    public ResponseEntity<UserResponse> updateAvailability(@Valid @RequestBody UpdateAvailabilityDto dto) {
        return ResponseEntity.ok(workerService.updateAvailability(dto.getAvailable()));
    }

    // ─── Admin ────────────────────────────────────────────────────────────────

    @GetMapping("/admin/workers")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — lister tous les ouvriers avec filtres")
    public ResponseEntity<PageResponse<UserResponse>> getAllWorkers(
            @RequestParam(required = false) String metier,
            @RequestParam(required = false) String ville,
            @RequestParam(required = false) VerificationStatus verificationStatus,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("user.createdAt").descending());
        return ResponseEntity.ok(workerService.getAllWorkersForAdmin(metier, ville, verificationStatus, pageable));
    }

    @PostMapping("/admin/workers/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — approuver un ouvrier")
    public ResponseEntity<UserResponse> approve(@PathVariable Long id) {
        return ResponseEntity.ok(workerService.approveWorker(id));
    }

    @PostMapping("/admin/workers/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — rejeter un ouvrier")
    public ResponseEntity<UserResponse> reject(
            @PathVariable Long id,
            @Valid @RequestBody RejectWorkerRequest req
    ) {
        return ResponseEntity.ok(workerService.rejectWorker(id, req));
    }

    @PostMapping("/admin/workers/{id}/suspend")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — suspendre un ouvrier")
    public ResponseEntity<UserResponse> suspend(
            @PathVariable Long id,
            @Valid @RequestBody SuspendRequest req
    ) {
        return ResponseEntity.ok(workerService.suspendWorker(id, req));
    }

    @PostMapping("/admin/workers/{id}/unsuspend")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — réactiver un ouvrier")
    public ResponseEntity<UserResponse> unsuspend(@PathVariable Long id) {
        return ResponseEntity.ok(workerService.unsuspendWorker(id));
    }
}
