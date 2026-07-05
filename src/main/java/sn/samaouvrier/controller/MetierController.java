package sn.samaouvrier.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import sn.samaouvrier.dto.request.MetierRequest;
import sn.samaouvrier.dto.response.MetierResponse;
import sn.samaouvrier.service.MetierService;

import java.util.List;

@RestController
@RequestMapping("/api/metiers")
@RequiredArgsConstructor
@Tag(name = "Métiers", description = "Gestion des métiers (CRUD admin + lecture publique)")
public class MetierController {

    private final MetierService metierService;

    @GetMapping
    @Operation(summary = "Public — lister tous les métiers disponibles")
    public ResponseEntity<List<MetierResponse>> getAll() {
        return ResponseEntity.ok(metierService.getAll());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — ajouter un métier")
    public ResponseEntity<MetierResponse> create(@Valid @RequestBody MetierRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(metierService.create(req));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — modifier un métier")
    public ResponseEntity<MetierResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody MetierRequest req
    ) {
        return ResponseEntity.ok(metierService.update(id, req));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — supprimer un métier")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        metierService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
