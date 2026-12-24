package flavio.API.controller;

import flavio.API.dto.PlacaresResponseDTO;
import flavio.API.dto.RankingItemDTO;
import flavio.API.dto.RegistrarPontuacaoRequest;
import flavio.API.service.RankingJogoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/games/ranking")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
@Tag(name = "Ranking de Jogos", description = "Registro de pontuações e consulta dos Top 5 (diário e geral)")
public class RankingJogoController {

    private final RankingJogoService rankingJogoService;

    @PostMapping
    @Operation(summary = "Registra a pontuação de uma partida finalizada")
    public ResponseEntity<RankingItemDTO> registrar(@RequestBody @Valid RegistrarPontuacaoRequest request) {
        RankingItemDTO salvo = rankingJogoService.registrarPartida(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(salvo);
    }

    @GetMapping
    @Operation(summary = "Retorna os Top 5 do dia e Top 5 de todos os tempos")
    public ResponseEntity<PlacaresResponseDTO> listarTop5() {
        return ResponseEntity.ok(rankingJogoService.obterPlacaresTop5());
    }
}
