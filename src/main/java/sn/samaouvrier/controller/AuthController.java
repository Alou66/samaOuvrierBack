package sn.samaouvrier.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Encoding;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import sn.samaouvrier.dto.request.LoginRequest;
import sn.samaouvrier.dto.request.RegisterClientRequest;
import sn.samaouvrier.dto.request.RegisterWorkerRequest;
import sn.samaouvrier.dto.response.AuthResponse;
import sn.samaouvrier.service.AuthService;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Authentification et inscription")
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Connexion — retourne un JWT et les informations utilisateur")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    @PostMapping("/register/client")
    @Operation(summary = "Inscription client — connexion automatique")
    public ResponseEntity<AuthResponse> registerClient(@Valid @RequestBody RegisterClientRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.registerClient(req));
    }

    @PostMapping(value = "/register/worker", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Inscription ouvrier — dossier soumis, en attente de validation admin")
    @io.swagger.v3.oas.annotations.parameters.RequestBody(content = @Content(encoding = {
            @Encoding(name = "photoProfil",        contentType = "image/*"),
            @Encoding(name = "pieceIdentiteRecto", contentType = "image/*"),
            @Encoding(name = "pieceIdentiteVerso", contentType = "image/*"),
            @Encoding(name = "certificat",         contentType = "application/pdf,image/*")
    }))
    public ResponseEntity<Map<String, String>> registerWorker(
            @Valid @ModelAttribute RegisterWorkerRequest req
    ) {
        authService.registerWorker(req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Dossier soumis avec succès. Notre équipe va examiner votre dossier."));
    }
}
