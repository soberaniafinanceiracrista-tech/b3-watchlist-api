package flavio.API.controller;

import flavio.API.dto.JogadorPerfilDTO;
import flavio.API.dto.JogadorPinRequest;
import flavio.API.service.JogadorService;
import flavio.API.dto.AtualizarPerfilRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/games/jogadores")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
@Tag(name = "Perfis de Jogadores", description = "Cadastro e login rápido com PIN de 4 dígitos")
public class JogadorController {

    private final JogadorService jogadorService;

    @PostMapping("/cadastrar")
    @Operation(summary = "Cria um novo perfil protegido por PIN de 4 números")
    public ResponseEntity<?> cadastrar(@RequestBody @Valid JogadorPinRequest request) {
        try {
            JogadorPerfilDTO perfil = jogadorService.cadastrarOuEntrar(request, true);
            return ResponseEntity.status(HttpStatus.CREATED).body(perfil);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("erro", e.getMessage()));
        }
    }

    @PostMapping("/login")
    @Operation(summary = "Recupera um perfil existente usando Nome + PIN de 4 números")
    public ResponseEntity<?> login(@RequestBody @Valid JogadorPinRequest request) {
        try {
            JogadorPerfilDTO perfil = jogadorService.cadastrarOuEntrar(request, false);
            return ResponseEntity.ok(perfil);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("erro", e.getMessage()));
        }
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza nome e avatar do perfil mediante confirmação do PIN")
    public ResponseEntity<?> atualizar(@PathVariable UUID id,
                                       @RequestBody @Valid AtualizarPerfilRequest request) {
        try {
            return ResponseEntity.ok(jogadorService.atualizarPerfil(id, request));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("erro", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Exclui a conta do jogador mediante confirmação do PIN")
    public ResponseEntity<?> excluir(@PathVariable UUID id,
                                     @RequestParam String pin) {
        try {
            jogadorService.excluirConta(id, pin);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("erro", e.getMessage()));
        }
    }


}
