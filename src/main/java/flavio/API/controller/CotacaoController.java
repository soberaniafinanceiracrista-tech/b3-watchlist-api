package flavio.API.controller;

import flavio.API.model.Cotacao;
import flavio.API.service.CotacaoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import flavio.API.service.CotacaoBolsaiService;

@RestController
@RequestMapping("/api/cotacoes")
@RequiredArgsConstructor
@Tag(name = "Cotações", description = "Gerenciamento e atualização de cotações da B3 e Criptoativos")
public class CotacaoController {

    private final CotacaoService cotacaoService;
    private final CotacaoBolsaiService cotacaoBolsaiService;
    

    @PostMapping("/atualizar/{ticker}")
    @Operation(summary = "Atualiza manualmente a cotação de um ticker (ex: PETR4 ou BTC)")
    public ResponseEntity<Cotacao> atualizarTicker(@PathVariable String ticker) {
        Cotacao cotacao = cotacaoService.buscarESalvarTicker(ticker);
        if (cotacao == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(cotacao);
    }

    @PostMapping("/atualizar-todas")
    @Operation(summary = "Força a atualização de todos os tickers cadastrados na carteira")
    public ResponseEntity<String> atualizarTodas() {
        cotacaoService.atualizarTodasCotacoes();
        return ResponseEntity.ok("Atualização em lote concluída.");
    }

    @PostMapping("/atualizar-bolsai/{ticker}")
    @Operation(summary = "Atualiza cotação de um ticker via Bolsai (ex: PETR4)")
    public ResponseEntity<Cotacao> atualizarTickerBolsai(@PathVariable String ticker) {
    Cotacao cotacao = cotacaoBolsaiService.buscarESalvarBolsai(ticker);
    if (cotacao == null) {
        return ResponseEntity.notFound().build();
    }
    return ResponseEntity.ok(cotacao);
 }
    

    


}
