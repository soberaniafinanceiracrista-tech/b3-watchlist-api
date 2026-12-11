package flavio.API.service;

import flavio.API.dto.CotacaoFechamento;
import flavio.API.model.Cotacao;
import flavio.API.model.CotacaoHistorico;
import flavio.API.repository.CarteiraItemRepository;
import flavio.API.repository.CotacaoHistoricoRepository;
import flavio.API.repository.CotacaoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

@Service
@Slf4j
public class CotacaoHistoricoService {

    private static final Pattern PADRAO_TICKER_B3 = Pattern.compile("^[A-Z]{4}\\d{1,2}[A-Z]?$");
    private static final String TICKER_USD_BRL = "USD/BRL";

    private final CotacaoHistoricoRepository historicoRepo;
    private final CotacaoHistoricoFetcher fetcher;
    private final CotacaoRepository cotacaoRepo;
    private final CarteiraItemRepository carteiraRepo;
    private final Set<String> criptos;

    public CotacaoHistoricoService(CotacaoHistoricoRepository historicoRepo,
                                   CotacaoHistoricoFetcher fetcher,
                                   CotacaoRepository cotacaoRepo,
                                   CarteiraItemRepository carteiraRepo,
                                   Map<String, String> coingeckoIds) {
        this.historicoRepo = historicoRepo;
        this.fetcher = fetcher;
        this.cotacaoRepo = cotacaoRepo;
        this.carteiraRepo = carteiraRepo;
        this.criptos = coingeckoIds.keySet();
    }

    /** Preço unitário de fechamento em BRL. Cache → API → carry-forward. */
    @Transactional
    public BigDecimal obterFechamento(String ticker, LocalDate data) {
        String t = ticker.trim().toUpperCase();

        Optional<CotacaoHistorico> cache = historicoRepo.findByTickerAndData(t, data);
        if (cache.isPresent()) return cache.get().getPrecoFechamento();

        List<CotacaoFechamento> lote = buscarNaFonte(t, data, data);
        if (!lote.isEmpty()) {
            CotacaoFechamento c = lote.get(0);
            historicoRepo.inserirSeAusente(c.ticker(), c.data(), c.precoFechamento(), c.moeda(), c.fonte());
            return c.precoFechamento();
        }

        // carry-forward: último fechamento conhecido antes da data
        BigDecimal anterior = historicoRepo.findUltimoPrecoAntes(t, data);
        if (anterior != null) return anterior;

        // fallback final para US (sem histórico): cotação atual em BRL
        if (!ehB3(t) && !ehCripto(t)) {
            return cotacaoRepo.findById(t)
                    .map(Cotacao::getPrecoAtual)
                    .orElseThrow(() -> new IllegalStateException(
                            "Sem cotação para " + t + " em " + data));
        }

        throw new IllegalStateException("Sem cotação para " + t + " em " + data);
    }

    /** Backfill em lote (chamado pelo endpoint admin). */
    @Transactional
    public ResumoBackfill popularIntervalo(List<String> tickers, LocalDate inicio, LocalDate fim) {
        int tickersOk = 0, datasNovas = 0, tickersSemFonte = 0;
        List<String> erros = new ArrayList<>();

        for (String raw : tickers) {
            String ticker = raw.trim().toUpperCase();
            try {
                Set<LocalDate> existentes = new HashSet<>(
                        historicoRepo.findDatasExistentes(ticker, inicio, fim));

                List<CotacaoFechamento> lote = buscarNaFonte(ticker, inicio, fim);
                if (lote.isEmpty()) {
                    tickersSemFonte++;
                    if (!ehB3(ticker) && !ehCripto(ticker)) {
                        erros.add(ticker + ": sem fonte histórica (Twelve Data free)");
                    }
                    continue;
                }

                int gravadas = 0;
                for (CotacaoFechamento c : lote) {
                    if (existentes.contains(c.data())) continue;
                    historicoRepo.inserirSeAusente(
                            c.ticker(), c.data(), c.precoFechamento(), c.moeda(), c.fonte());
                    gravadas++;
                }
                datasNovas += gravadas;
                tickersOk++;
            } catch (Exception ex) {
                erros.add(ticker + ": " + ex.getMessage());
            }
        }
        return new ResumoBackfill(tickersOk, datasNovas, tickersSemFonte, erros);
    }

    private List<CotacaoFechamento> buscarNaFonte(String ticker, LocalDate inicio, LocalDate fim) {
        if (ehB3(ticker))  return fetcher.buscarB3(ticker, inicio, fim);
        if (ehCripto(ticker)) return fetcher.buscarCripto(ticker, inicio, fim);
        return fetcher.buscarEUA(ticker, inicio, fim);
    }

    private boolean ehB3(String t)      { return PADRAO_TICKER_B3.matcher(t).matches(); }
    private boolean ehCripto(String t)  { return criptos.contains(t); }

    public record ResumoBackfill(int tickersProcessados, int datasNovas,
                                 int tickersSemFonte, List<String> erros) {}
}
