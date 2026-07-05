package sn.samaouvrier.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import sn.samaouvrier.dto.request.CreateRequestDto;
import sn.samaouvrier.dto.request.UpdateRequestDto;
import sn.samaouvrier.dto.response.PageResponse;
import sn.samaouvrier.dto.response.RequestResponse;
import sn.samaouvrier.service.RequestService;

import java.util.List;

@RestController
@RequestMapping("/api/requests")
@RequiredArgsConstructor
@Tag(name = "Requests", description = "Demandes de travaux")
public class RequestController {

    private final RequestService requestService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Client — créer une nouvelle demande (avec photo optionnelle)")
    public ResponseEntity<RequestResponse> create(@Valid @ModelAttribute CreateRequestDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.createRequest(dto));
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('CLIENT', 'WORKER')")
    @Operation(summary = "Client — lister mes demandes")
    public ResponseEntity<List<RequestResponse>> myRequests() {
        return ResponseEntity.ok(requestService.getMyRequests());
    }

    @GetMapping("/available")
    @PreAuthorize("hasRole('WORKER')")
    @Operation(summary = "Ouvrier — demandes disponibles filtrées par métier et ville")
    public ResponseEntity<List<RequestResponse>> availableRequests(
            @RequestParam String metier,
            @RequestParam String ville
    ) {
        return ResponseEntity.ok(requestService.getAvailableForWorker(metier, ville));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — toutes les demandes")
    public ResponseEntity<PageResponse<RequestResponse>> allRequests(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(requestService.getAllForAdmin(pageable));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Client — modifier une demande (seulement si OPEN)")
    public ResponseEntity<RequestResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateRequestDto dto
    ) {
        return ResponseEntity.ok(requestService.updateRequest(id, dto));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Client — annuler une demande")
    public ResponseEntity<RequestResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(requestService.cancelRequest(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Client — supprimer une demande (OPEN ou CANCELLED uniquement)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        requestService.deleteRequest(id);
        return ResponseEntity.noContent().build();
    }
}
