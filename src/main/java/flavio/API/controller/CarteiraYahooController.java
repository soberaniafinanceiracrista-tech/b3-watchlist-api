package flavio.API.controller;

import flavio.API.dto.AdicionarTickerRequest;
import flavio.API.dto.AtualizarQuantidadeRequest;
import flavio.API.dto.CabecalhoCotacoesDTO;
import flavio.API.dto.CriarSnapshotRequest;
import flavio.API.dto.ResumoCarteiraDTO;
import flavio.API.dto.SnapshotHistoricoDTO;
import flavio.API.dto.SnapshotResultadoDTO;
import flavio.API.service.CarteiraSnapshotService;
import flavio.API.service.CarteiraYahooService;
import flavio.API.service.CotacaoService;
import flavio.API.service.CotacaoYahooService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/carteira-yahoo")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
@Tag(name = "Carteira B3 (Yahoo Finance)",
     description = "Gerenciamento de tickers e cotações B3 via Yahoo Finance")
public class CarteiraYahooController {

    private final CarteiraYahooService carteiraYahooService;
    private final CotacaoService cotacaoService;
    private final CotacaoYahooService cotacaoYahooService;
    private final CarteiraSnapshotService carteiraSnapshotService;

    @PostMapping("/ativos")
    @Operation(summary = "Consulta ou adiciona tickers (B3 via Yahoo Finance)")
    public ResponseEntity<ResumoCarteiraDTO> consultarOuAdicionar(
            @RequestBody @Valid AdicionarTickerRequest request) {
        return ResponseEntity.ok(
                carteiraYahooService.consultarOuAdicionarTickers(
                        request.email(), request.tickers(), request.quantidade())
        );
    }

    @GetMapping
    @Operation(summary = "Lista ativos e valor total da carteira do e-mail informado")
    public ResponseEntity<ResumoCarteiraDTO> listarCarteira(
            @RequestParam(required = false) String email) {
        return ResponseEntity.ok(carteiraYahooService.listarCarteira(email));
    }

    @GetMapping("/mercado")
    @Operation(summary = "Retorna USD/BRL e BTC/BRL para o cabeçalho")
    public ResponseEntity<CabecalhoCotacoesDTO> obterCotacoesMercado() {
        return ResponseEntity.ok(cotacaoService.obterCotacoesCabecalho());
    }

    @DeleteMapping("/ativos/{ticker}")
    @Operation(summary = "Remove um ticker da carteira")
    public ResponseEntity<Void> removerAtivo(@RequestParam String email,
                                             @PathVariable String ticker) {
        carteiraYahooService.removerTicker(email, ticker);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/atualizar/{ticker}")
    @Operation(summary = "Força atualização de um único ticker via Yahoo Finance (B3)")
    public ResponseEntity<?> atualizarTickerYahoo(@PathVariable String ticker) {
        var cotacao = cotacaoYahooService.buscarESalvarYahoo(ticker);
        if (cotacao == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(cotacao);
    }

    @PatchMapping("/ativos/{ticker}")
    @Operation(summary = "Atualiza apenas a quantidade de um ativo já salvo")
    public ResponseEntity<ResumoCarteiraDTO> atualizarQuantidade(
            @PathVariable String ticker,
            @RequestBody @Valid AtualizarQuantidadeRequest request) {
        return ResponseEntity.ok(
                carteiraYahooService.atualizarQuantidade(
                        request.email(), ticker, request.quantidade())
        );
    }

    @PostMapping("/snapshots")
    @Operation(summary = "Registra ou cancela o snapshot diário")
    public ResponseEntity<SnapshotResultadoDTO> alternarSnapshot(
            @RequestBody CriarSnapshotRequest request) {
        return ResponseEntity.ok(carteiraSnapshotService.alternarSnapshot(request));
    }

    @GetMapping("/snapshots")
    @Operation(summary = "Lista o histórico de snapshots da carteira")
    public ResponseEntity<List<SnapshotHistoricoDTO>> listarSnapshots(
            @RequestParam String email) {
        return ResponseEntity.ok(carteiraSnapshotService.listarPorEmail(email));
    }
}
