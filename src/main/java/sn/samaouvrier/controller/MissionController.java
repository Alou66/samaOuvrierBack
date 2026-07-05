package sn.samaouvrier.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import sn.samaouvrier.dto.response.MissionResponse;
import sn.samaouvrier.dto.response.PageResponse;
import sn.samaouvrier.service.MissionService;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

@RestController
@RequestMapping("/api/missions")
@RequiredArgsConstructor
@Tag(name = "Missions", description = "Cycle de vie des missions")
public class MissionController {

    private final MissionService missionService;

    @GetMapping("/client")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Client — mes missions")
    public ResponseEntity<List<MissionResponse>> clientMissions() {
        return ResponseEntity.ok(missionService.getMissionsAsClient());
    }

    @GetMapping("/worker")
    @PreAuthorize("hasRole('WORKER')")
    @Operation(summary = "Ouvrier — mes missions")
    public ResponseEntity<List<MissionResponse>> workerMissions() {
        return ResponseEntity.ok(missionService.getMissionsAsWorker());
    }

    @GetMapping("/worker/completed")
    @PreAuthorize("hasRole('WORKER')")
    @Operation(summary = "Ouvrier — mes missions terminées (paginées, filtrables, avec avis)")
    public ResponseEntity<PageResponse<MissionResponse>> workerCompletedMissions(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) Integer minRating,
            @RequestParam(defaultValue = "false") boolean unratedOnly
    ) {
        Instant fromInstant = from != null ? from.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant toInstant = to != null ? to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        PageRequest pageable = PageRequest.of(page, size);
        return ResponseEntity.ok(
                missionService.getCompletedMissionsForWorker(pageable, fromInstant, toInstant, minRating, unratedOnly)
        );
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — toutes les missions")
    public ResponseEntity<PageResponse<MissionResponse>> allMissions(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("acceptedAt").descending());
        return ResponseEntity.ok(missionService.getAllForAdmin(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('WORKER', 'CLIENT', 'ADMIN')")
    @Operation(summary = "Détail d'une mission (client, ouvrier ou admin)")
    public ResponseEntity<MissionResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(missionService.getMissionById(id));
    }

    @PostMapping("/{id}/start")
    @PreAuthorize("hasRole('WORKER')")
    @Operation(summary = "Ouvrier — démarrer une mission")
    public ResponseEntity<MissionResponse> start(@PathVariable Long id) {
        return ResponseEntity.ok(missionService.startMission(id));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasRole('WORKER')")
    @Operation(summary = "Ouvrier — marquer une mission comme terminée")
    public ResponseEntity<MissionResponse> complete(@PathVariable Long id) {
        return ResponseEntity.ok(missionService.completeMission(id));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('WORKER', 'CLIENT')")
    @Operation(summary = "Ouvrier ou Client — annuler une mission")
    public ResponseEntity<MissionResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(missionService.cancelMission(id));
    }
}
