package sn.samaouvrier.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import sn.samaouvrier.dto.request.CreateProposalDto;
import sn.samaouvrier.dto.response.ProposalResponse;
import sn.samaouvrier.service.ProposalService;

import java.util.List;

@RestController
@RequestMapping("/api/proposals")
@RequiredArgsConstructor
@Tag(name = "Proposals", description = "Propositions des ouvriers")
public class ProposalController {

    private final ProposalService proposalService;

    @PostMapping
    @PreAuthorize("hasRole('WORKER')")
    @Operation(summary = "Ouvrier — soumettre une proposition")
    public ResponseEntity<ProposalResponse> create(@Valid @RequestBody CreateProposalDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(proposalService.createProposal(dto));
    }

    @GetMapping("/request/{requestId}")
    @PreAuthorize("hasAnyRole('CLIENT', 'ADMIN')")
    @Operation(summary = "Client/Admin — propositions d'une demande")
    public ResponseEntity<List<ProposalResponse>> byRequest(@PathVariable Long requestId) {
        return ResponseEntity.ok(proposalService.getProposalsForRequest(requestId));
    }

    @GetMapping("/my")
    @PreAuthorize("hasRole('WORKER')")
    @Operation(summary = "Ouvrier — mes propositions soumises")
    public ResponseEntity<List<ProposalResponse>> myProposals() {
        return ResponseEntity.ok(proposalService.getMyProposals());
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Client — accepter une proposition (crée la mission atomiquement)")
    public ResponseEntity<ProposalResponse> accept(@PathVariable Long id) {
        return ResponseEntity.ok(proposalService.acceptProposal(id));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('CLIENT')")
    @Operation(summary = "Client — rejeter une proposition")
    public ResponseEntity<ProposalResponse> reject(@PathVariable Long id) {
        return ResponseEntity.ok(proposalService.rejectProposal(id));
    }

    @PostMapping("/{id}/withdraw")
    @PreAuthorize("hasRole('WORKER')")
    @Operation(summary = "Ouvrier — retirer une proposition")
    public ResponseEntity<ProposalResponse> withdraw(@PathVariable Long id) {
        return ResponseEntity.ok(proposalService.withdrawProposal(id));
    }
}
