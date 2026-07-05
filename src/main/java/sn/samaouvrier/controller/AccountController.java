package sn.samaouvrier.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import sn.samaouvrier.dto.request.UpdateAccountDto;
import sn.samaouvrier.dto.response.UserResponse;
import sn.samaouvrier.service.AccountService;

@RestController
@RequestMapping("/api/account")
@RequiredArgsConstructor
@Tag(name = "Account", description = "Gestion du compte connecté")
public class AccountController {

    private final AccountService accountService;

    @GetMapping("/me")
    @Operation(summary = "Récupérer son propre profil")
    public ResponseEntity<UserResponse> getMe() {
        return ResponseEntity.ok(accountService.getMe());
    }

    @PutMapping("/me")
    @Operation(summary = "Mettre à jour son profil (nom, email, ville...)")
    public ResponseEntity<UserResponse> updateMe(@Valid @RequestBody UpdateAccountDto dto) {
        return ResponseEntity.ok(accountService.updateMe(dto));
    }

    @PatchMapping(value = "/me/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Mettre à jour sa photo de profil")
    public ResponseEntity<UserResponse> updatePhoto(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(accountService.updatePhoto(file));
    }
}
