package flavio.API.controller;

import flavio.API.repository.CarteiraItemRepository;
import flavio.API.service.CotacaoHistoricoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/admin/cotacoes")
@Tag(name = "Admin – Cotações históricas", description = "Backfill de cotações históricas")
public class CotacaoAdminController {

    private final CotacaoHistoricoService service;
    private final CarteiraItemRepository carteiraRepo;

    public CotacaoAdminController(CotacaoHistoricoService service,
                                  CarteiraItemRepository carteiraRepo) {
        this.service = service;
        this.carteiraRepo = carteiraRepo;
    }

    @Operation(summary = "Popula cotacoes_historico para os tickers no intervalo",
               description = "Se 'tickers' for omitido, usa todos os tickers distintos de carteira_itens.")
    @PostMapping("/backfill")
    public ResponseEntity<CotacaoHistoricoService.ResumoBackfill> backfill(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
            @RequestParam(required = false) List<String> tickers) {

        if (inicio.isAfter(fim)) {
            return ResponseEntity.badRequest().build();
        }
        List<String> alvo = (tickers == null || tickers.isEmpty())
                ? carteiraRepo.findAllDistinctTickers()
                : tickers;

        return ResponseEntity.ok(service.popularIntervalo(alvo, inicio, fim));
    }
}
