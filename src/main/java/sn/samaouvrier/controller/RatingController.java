package sn.samaouvrier.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import sn.samaouvrier.dto.request.CreateRatingDto;
import sn.samaouvrier.dto.response.PageResponse;
import sn.samaouvrier.dto.response.RatingResponse;
import sn.samaouvrier.service.RatingService;

import java.util.List;

@RestController
@RequestMapping("/api/ratings")
@RequiredArgsConstructor
@Tag(name = "Ratings", description = "Avis sur les ouvriers")
public class RatingController {

    private final RatingService ratingService;

    @PostMapping
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Client — noter une mission terminée")
    public ResponseEntity<RatingResponse> create(@Valid @RequestBody CreateRatingDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ratingService.saveRating(dto));
    }

    @GetMapping("/worker/{workerId}")
    @Operation(summary = "Public — lister les avis d'un ouvrier")
    public ResponseEntity<List<RatingResponse>> byWorker(@PathVariable Long workerId) {
        return ResponseEntity.ok(ratingService.getRatingsForWorker(workerId));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Client — avis déjà déposés par le client connecté")
    public ResponseEntity<List<RatingResponse>> myRatings() {
        return ResponseEntity.ok(ratingService.getMyRatingsAsClient());
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — tous les avis (paginés)")
    public ResponseEntity<PageResponse<RatingResponse>> all(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        return ResponseEntity.ok(ratingService.getAllForAdmin(pageable));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Admin — supprimer un avis (recalcule la note de l'ouvrier)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        ratingService.deleteRating(id);
        return ResponseEntity.noContent().build();
    }
}
