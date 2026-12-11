package flavio.API.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import flavio.API.dto.CotacaoFechamento;
import flavio.API.model.Cotacao;
import flavio.API.repository.CotacaoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@Slf4j
public class CotacaoHistoricoFetcher {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String TICKER_USD_BRL = "USD/BRL";

    private final RestClient brapiClient;
    private final RestClient coinGeckoClient;
    private final CotacaoRepository cotacaoRepository;
    private final Map<String, String> coingeckoIds;

    public CotacaoHistoricoFetcher(
            @Value("${brapi.token}") String brapiToken,
            @Value("${coingecko.api-key:}") String coinGeckoApiKey,
            CotacaoRepository cotacaoRepository,
            Map<String, String> coingeckoIds) {
        this.cotacaoRepository = cotacaoRepository;
        this.coingeckoIds = coingeckoIds;

        this.brapiClient = RestClient.builder()
                .baseUrl("https://brapi.dev")
                .defaultHeader("Authorization", "Bearer " + brapiToken)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("User-Agent", "b3-watchlist-api/1.0")
                .build();

        RestClient.Builder cg = RestClient.builder()
                .baseUrl("https://api.coingecko.com")
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE);
        if (coinGeckoApiKey != null && !coinGeckoApiKey.isBlank()) {
            cg.defaultHeader("x-cg-demo-api-key", coinGeckoApiKey);
        }
        this.coinGeckoClient = cg.build();
    }

    /** B3: brapi v1 com historical=true. Retorna em BRL. */
    public List<CotacaoFechamento> buscarB3(String ticker, LocalDate inicio, LocalDate fim) {
        String range = escolherRange(inicio, fim);
        try {
            String body = brapiClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/quote/{ticker}")
                            .queryParam("range", range)
                            .queryParam("interval", "1d")
                            .queryParam("historical", "true")
                            .build(ticker))
                    .retrieve()
                    .body(String.class);

            JsonNode root = MAPPER.readTree(body);
            JsonNode results = root.path("results");
            if (!results.isArray() || results.isEmpty()) return List.of();

            JsonNode hist = results.get(0).path("historicalDataPrice");
            if (!hist.isArray()) return List.of();

            List<CotacaoFechamento> out = new ArrayList<>();
            for (JsonNode dia : hist) {
                if (!dia.hasNonNull("close")) continue;
                LocalDate data = Instant.ofEpochSecond(dia.get("date").asLong())
                        .atZone(ZoneOffset.UTC).toLocalDate();
                if (data.isBefore(inicio) || data.isAfter(fim)) continue;
                out.add(new CotacaoFechamento(
                        ticker, data,
                        BigDecimal.valueOf(dia.get("close").asDouble()),
                        "BRL", "BRAPI"));
            }
            out.sort(Comparator.comparing(CotacaoFechamento::data));
            return out;
        } catch (Exception e) {
            log.warn("Erro brapi histórico {} [{}..{}]: {}", ticker, inicio, fim, e.getMessage());
            return List.of();
        }
    }

    /** Cripto: CoinGecko market_chart/range em BRL. */
    public List<CotacaoFechamento> buscarCripto(String ticker, LocalDate inicio, LocalDate fim) {
        String coinId = coingeckoIds.get(ticker);
        if (coinId == null) {
            log.warn("Cripto {} não mapeada em COINGECKO_IDS", ticker);
            return List.of();
        }

        long from = inicio.atStartOfDay(ZoneOffset.UTC).toEpochSecond();
        long to   = fim.plusDays(1).atStartOfDay(ZoneOffset.UTC).toEpochSecond();

        try {
            String body = coinGeckoClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v3/coins/{id}/market_chart/range")
                            .queryParam("vs_currency", "brl")
                            .queryParam("from", from)
                            .queryParam("to", to)
                            .build(coinId))
                    .retrieve()
                    .body(String.class);

            JsonNode root = MAPPER.readTree(body);
            JsonNode prices = root.path("prices");
            if (!prices.isArray()) return List.of();

            // último preço de cada dia UTC = fechamento
            Map<LocalDate, BigDecimal> porDia = new TreeMap<>();
            for (JsonNode p : prices) {
                long ts = p.get(0).asLong();
                BigDecimal preco = BigDecimal.valueOf(p.get(1).asDouble());
                LocalDate dia = Instant.ofEpochMilli(ts).atZone(ZoneOffset.UTC).toLocalDate();
                if (dia.isBefore(inicio) || dia.isAfter(fim)) continue;
                porDia.put(dia, preco);
            }
            List<CotacaoFechamento> out = new ArrayList<>();
            porDia.forEach((d, v) -> out.add(new CotacaoFechamento(
                    ticker, d, v, "BRL", "COINGECKO")));
            return out;
        } catch (Exception e) {
            log.warn("Erro CoinGecko histórico {} [{}..{}]: {}", ticker, inicio, fim, e.getMessage());
            return List.of();
        }
    }

    /**
     * US: free tier da Twelve Data não tem /time_series para ações.
     * Sem backfill retroativo — devolve lista vazia (o cache só acumula a partir de hoje).
     * Para preço unitário de US no snapshot, use a cotação atual do CotacaoService (BRL).
     */
    public List<CotacaoFechamento> buscarEUA(String ticker, LocalDate inicio, LocalDate fim) {
        log.info("Sem histórico retroativo para {} (plano Twelve Data free). " +
                 "O cache será populado a partir de hoje.", ticker);
        return List.of();
    }

    /** Traduz o intervalo pedido para o menor 'range' suportado pela brapi. */
    private String escolherRange(LocalDate inicio, LocalDate fim) {
        long dias = java.time.temporal.ChronoUnit.DAYS.between(inicio, fim);
        if (dias <= 1)  return "1d";
        if (dias <= 2)  return "2d";
        if (dias <= 5)  return "5d";
        if (dias <= 7)  return "7d";
        if (dias <= 31) return "1mo";
        if (dias <= 93) return "3mo";
        if (dias <= 186) return "6mo";
        if (dias <= 366) return "1y";
        if (dias <= 732) return "2y";
        if (dias <= 1830) return "5y";
        if (dias <= 3660) return "10y";
        return "max";
    }
}
