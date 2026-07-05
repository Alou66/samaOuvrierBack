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
import sn.samaouvrier.dto.request.SuspendRequest;
import sn.samaouvrier.dto.response.PageResponse;
import sn.samaouvrier.dto.response.UserResponse;
import sn.samaouvrier.service.ClientService;

@RestController
@RequestMapping("/api/admin/clients")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin - Clients", description = "Gestion des clients (admin uniquement)")
public class ClientController {

    private final ClientService clientService;

    @GetMapping
    @Operation(summary = "Admin — lister tous les clients")
    public ResponseEntity<PageResponse<UserResponse>> getClients(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(clientService.getAllClients(pageable));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Admin — suspendre un client")
    public ResponseEntity<UserResponse> suspend(
            @PathVariable Long id,
            @Valid @RequestBody SuspendRequest req
    ) {
        return ResponseEntity.ok(clientService.suspendClient(id, req));
    }

    @PostMapping("/{id}/unsuspend")
    @Operation(summary = "Admin — réactiver un client")
    public ResponseEntity<UserResponse> unsuspend(@PathVariable Long id) {
        return ResponseEntity.ok(clientService.unsuspendClient(id));
    }
}
