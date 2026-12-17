package flavio.API.controller;

import flavio.API.dto.AdicionarTickerRequest;
import flavio.API.dto.AtualizarQuantidadeRequest;
import flavio.API.dto.CabecalhoCotacoesDTO;
import flavio.API.dto.CriarSnapshotRequest;
import flavio.API.dto.ResumoCarteiraDTO;
import flavio.API.dto.SnapshotHistoricoDTO;
import flavio.API.dto.SnapshotResultadoDTO;
import flavio.API.service.CarteiraBolsaiService;
import flavio.API.service.CarteiraSnapshotService;
import flavio.API.service.CotacaoBolsaiService;
import flavio.API.service.CotacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/carteira-bolsai")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
@Tag(name = "Carteira B3 (Bolsai)",
     description = "Gerenciamento de tickers e cotações B3 via Bolsai")
public class CarteiraBolsaiController {

    private final CarteiraBolsaiService carteiraBolsaiService;
    private final CotacaoService cotacaoService;                 // cabeçalho (USD/BRL, BTC)
    private final CotacaoBolsaiService cotacaoBolsaiService;     // endpoint avulso opcional
    private final CarteiraSnapshotService carteiraSnapshotService;

    /* ---------- Consulta / adiciona ativos ---------- */
    @PostMapping("/ativos")
    @Operation(summary = "Consulta ou adiciona tickers (B3 via Bolsai)")
    public ResponseEntity<ResumoCarteiraDTO> consultarOuAdicionar(
            @RequestBody @Valid AdicionarTickerRequest request) {
        return ResponseEntity.ok(
                carteiraBolsaiService.consultarOuAdicionarTickers(
                        request.email(), request.tickers(), request.quantidade())
        );
    }

    /* ---------- Lista carteira ---------- */
    @GetMapping
    @Operation(summary = "Lista ativos e valor total da carteira do e-mail informado")
    public ResponseEntity<ResumoCarteiraDTO> listarCarteira(
            @RequestParam(required = false) String email) {
        return ResponseEntity.ok(carteiraBolsaiService.listarCarteira(email));
    }

    /* ---------- Cabeçalho de mercado ---------- */
    @GetMapping("/mercado")
    @Operation(summary = "Retorna USD/BRL e BTC/BRL para o cabeçalho")
    public ResponseEntity<CabecalhoCotacoesDTO> obterCotacoesMercado() {
        return ResponseEntity.ok(cotacaoService.obterCotacoesCabecalho());
    }

    /* ---------- Remover ativo ---------- */
    @DeleteMapping("/ativos/{ticker}")
    @Operation(summary = "Remove um ticker da carteira")
    public ResponseEntity<Void> removerAtivo(@RequestParam String email,
                                             @PathVariable String ticker) {
        carteiraBolsaiService.removerTicker(email, ticker);
        return ResponseEntity.noContent().build();
    }

    /* ---------- Atualização manual de um ticker via Bolsai ---------- */
    @PostMapping("/atualizar/{ticker}")
    @Operation(summary = "Força atualização de um único ticker via Bolsai (B3)")
    public ResponseEntity<?> atualizarTickerBolsai(@PathVariable String ticker) {
        var cotacao = cotacaoBolsaiService.buscarESalvarBolsai(ticker);
        if (cotacao == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(cotacao);
    }

    /* ---------- Atualiza quantidade ---------- */
    @PatchMapping("/ativos/{ticker}")
    @Operation(summary = "Atualiza apenas a quantidade de um ativo já salvo")
    public ResponseEntity<ResumoCarteiraDTO> atualizarQuantidade(
            @PathVariable String ticker,
            @RequestBody @Valid AtualizarQuantidadeRequest request) {
        return ResponseEntity.ok(
                carteiraBolsaiService.atualizarQuantidade(
                        request.email(), ticker, request.quantidade())
        );
    }

    /* ---------- Snapshots (mesmo service do controller original) ---------- */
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
