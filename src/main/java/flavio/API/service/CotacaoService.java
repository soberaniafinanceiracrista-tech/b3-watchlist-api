package flavio.API.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import flavio.API.dto.BinanceTickerDto;
import flavio.API.dto.BrapiResponse;
import flavio.API.dto.CabecalhoCotacoesDTO;
import flavio.API.dto.TwelveDataQuoteDto;
import flavio.API.model.Cotacao;
import flavio.API.repository.CarteiraItemRepository;
import flavio.API.repository.CotacaoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.core.type.TypeReference;
import flavio.API.dto.CoinGeckoPriceDto;
import java.util.Map;


import java.net.URI;
import java.util.concurrent.atomic.AtomicReference;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Service
@Slf4j
public class CotacaoService {

    

    // Substitua o antigo Set<String> CRIPTOS_CONHECIDAS por este Map:
    private static final Map<String, String> COINGECKO_IDS = Map.ofEntries(
            Map.entry("BTC", "bitcoin"),
            Map.entry("ETH", "ethereum"),
            Map.entry("SOL", "solana"),
            Map.entry("BNB", "binancecoin"),
            Map.entry("XRP", "ripple"),
            Map.entry("ADA", "cardano"),
            Map.entry("DOGE", "dogecoin"),
            Map.entry("AVAX", "avalanche-2"),
            Map.entry("DOT", "polkadot"),
            Map.entry("LINK", "chainlink"),
            Map.entry("MATIC", "matic-network"),
            Map.entry("POL", "polygon-ecosystem-token"),
            Map.entry("LTC", "litecoin"),
            Map.entry("UNI", "uniswap"),
            Map.entry("ATOM", "cosmos"),
            Map.entry("NEAR", "near"),
            Map.entry("APT", "aptos"),
            Map.entry("ARB", "arbitrum"),
            Map.entry("OP", "optimism"),
            Map.entry("SUI", "sui"),
            Map.entry("RENDER", "render-token"),
            Map.entry("FET", "fetch-ai"),
            Map.entry("INJ", "injective-protocol"),
            Map.entry("USDT", "tether"),
            Map.entry("USDC", "usd-coin")
    );


    private static final String TICKER_USD_BRL = "USD/BRL";
    private static final ObjectMapper MAPPER = new ObjectMapper();

     // Padrão B3: 4 letras + 1-2 dígitos (PETR4, MXRF11) e BDR: L + 2d + 2L + 2d (S2GM34, AAPL34)
    private static final Pattern PADRAO_TICKER_B3  = Pattern.compile("^[A-Z]{4}\\d{1,2}[A-Z]?$");
    private static final Pattern PADRAO_TICKER_BDR = Pattern.compile("^[A-Z]\\d[A-Z]{2}\\d{2}$");

    private final RestClient brapiClient;
    private final RestClient coinGeckoClient;
    private final RestClient twelveDataClient;
    private final String twelveDataApiKey;
    private final CotacaoRepository cotacaoRepository;
    private final CarteiraItemRepository carteiraItemRepository;

    public CotacaoService(CotacaoRepository cotacaoRepository,
                          CarteiraItemRepository carteiraItemRepository,
                          @Value("${brapi.token}") String brapiToken,
                          @Value("${coingecko.api-key:}") String coinGeckoApiKey,
                          @Value("${twelvedata.api-key:}") String twelveDataApiKey) {
        this.cotacaoRepository = cotacaoRepository;
        this.carteiraItemRepository = carteiraItemRepository;
        this.twelveDataApiKey = twelveDataApiKey;

        this.brapiClient = RestClient.builder()
                .baseUrl("https://brapi.dev")
                .defaultHeader("Authorization", "Bearer " + brapiToken)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("User-Agent", "b3-watchlist-api/1.0")
                .build();


       RestClient.Builder cgBuilder = RestClient.builder()
                .baseUrl("https://api.coingecko.com")
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE);
        if (coinGeckoApiKey != null && !coinGeckoApiKey.isBlank()) {
            cgBuilder.defaultHeader("x-cg-demo-api-key", coinGeckoApiKey);
        }
        this.coinGeckoClient = cgBuilder.build();


        this.twelveDataClient = RestClient.builder()
                .baseUrl("https://api.twelvedata.com")
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    @Scheduled(cron = "0 */20 10-18 * * MON-FRI", zone = "America/Sao_Paulo")
    public void atualizarTodasCotacoes() {
        atualizarUsdBrl();
        List<String> tickers = carteiraItemRepository.findAllDistinctTickers();
        if (tickers.isEmpty()) {
            return;
        }

        log.info("Iniciando atualização de {} tickers...", tickers.size());
        for (String ticker : tickers) {
            buscarESalvarTicker(ticker);
            pausarEntreRequisicoes();
        }
    }

    @Scheduled(cron = "0 0 0-9,19-23 * * *", zone = "America/Sao_Paulo")
    @Scheduled(cron = "0 0 * * * SAT,SUN", zone = "America/Sao_Paulo")
    public void atualizarCriptosForaDoPregao() {
        List<String> tickers = carteiraItemRepository.findAllDistinctTickers();
        for (String ticker : tickers) {
            String tickerLimpo = ticker.trim().toUpperCase();
            if (isCriptoativo(tickerLimpo)) {
                buscarESalvarCripto(tickerLimpo);
                pausarEntreRequisicoes();
            }
        }
    }

    public CabecalhoCotacoesDTO obterCotacoesCabecalho() {
        Cotacao usd = cotacaoRepository.findById(TICKER_USD_BRL)
                .filter(c -> c.getAtualizadoEm() != null
                        && c.getAtualizadoEm().isAfter(OffsetDateTime.now().minusMinutes(15)))
                .orElseGet(this::atualizarUsdBrl);

        Cotacao btc = cotacaoRepository.findById("BTC")
                .filter(c -> c.getAtualizadoEm() != null
                        && c.getAtualizadoEm().isAfter(OffsetDateTime.now().minusMinutes(5)))
                .orElseGet(() -> buscarESalvarCripto("BTC"));

        return new CabecalhoCotacoesDTO(
                usd != null ? usd.getPrecoAtual() : null,
                usd != null ? usd.getVariacaoDia() : null,
                btc != null ? btc.getPrecoAtual() : null,
                btc != null ? btc.getVariacaoDia() : null
        );
    }

    public Cotacao buscarESalvarTicker(String ticker) {
        String tickerLimpo = ticker.trim().toUpperCase();

        if (isB3(tickerLimpo)) {
            return buscarESalvarAcaoB3(tickerLimpo);
        } else if (isCriptoativo(tickerLimpo)) {
            return buscarESalvarCripto(tickerLimpo);
        } else {
            return buscarESalvarAcaoEUA(tickerLimpo);
        }
    }

    private boolean isB3(String ticker) {
    return PADRAO_TICKER_B3.matcher(ticker).matches()
        || PADRAO_TICKER_BDR.matcher(ticker).matches();
}

private boolean isCriptoativo(String ticker) {
    return COINGECKO_IDS.containsKey(ticker);
}

   public boolean isB3Public(String ticker) {
    return isB3(ticker);
}

public boolean isCriptoativoPublic(String ticker) {
    return isCriptoativo(ticker);
}
    

    private BigDecimal obterTaxaUsdBrl() {
        return cotacaoRepository.findById(TICKER_USD_BRL)
                .filter(c -> c.getAtualizadoEm() != null
                        && c.getAtualizadoEm().isAfter(OffsetDateTime.now().minusMinutes(15)))
                .map(Cotacao::getPrecoAtual)
                .orElseGet(() -> {
                    Cotacao nova = atualizarUsdBrl();
                    return nova != null ? nova.getPrecoAtual() : BigDecimal.ONE;
                });
    }

    public Cotacao atualizarUsdBrl() {
        if (twelveDataApiKey == null || twelveDataApiKey.isBlank()) {
            log.warn("TWELVEDATA_API_KEY não configurada — pulando atualização de USD/BRL");
            return cotacaoRepository.findById(TICKER_USD_BRL).orElse(null);
        }
        try {
            TwelveDataQuoteDto response = twelveDataClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/quote")
                            .queryParam("symbol", TICKER_USD_BRL)
                            .queryParam("apikey", twelveDataApiKey)
                            .build())
                    .retrieve()
                    .body(TwelveDataQuoteDto.class);

            if (response != null && response.close() != null) {
                Cotacao cotacao = Cotacao.builder()
                        .ticker(TICKER_USD_BRL)
                        .precoAtual(response.close().setScale(4, RoundingMode.HALF_UP))
                        .variacaoDia(response.percentChange())
                        .atualizadoEm(OffsetDateTime.now())
                        .build();
                cotacaoRepository.save(cotacao);
                log.info("Cotação USD/BRL salva: R$ {}", cotacao.getPrecoAtual());
                return cotacao;
            }
        } catch (RestClientException e) {
            log.warn("Erro ao consultar USD/BRL na Twelve Data: {}", e.getMessage());
        }
        return cotacaoRepository.findById(TICKER_USD_BRL).orElse(null);
    }

    private Cotacao buscarESalvarAcaoEUA(String symbol) {
        if (twelveDataApiKey == null || twelveDataApiKey.isBlank()) {
            log.warn("TWELVEDATA_API_KEY não configurada — pulando consulta de {}", symbol);
            return null;
        }
        try {
            TwelveDataQuoteDto response = twelveDataClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/quote")
                            .queryParam("symbol", symbol)
                            .queryParam("apikey", twelveDataApiKey)
                            .build())
                    .retrieve()
                    .body(TwelveDataQuoteDto.class);

            if (response != null && response.close() != null) {
                BigDecimal taxaUsdBrl = obterTaxaUsdBrl();
                BigDecimal precoEmBrl = response.close()
                        .multiply(taxaUsdBrl)
                        .setScale(2, RoundingMode.HALF_UP);

                Cotacao cotacao = Cotacao.builder()
                        .ticker(symbol)
                        .precoAtual(precoEmBrl)
                        .variacaoDia(response.percentChange())
                        .atualizadoEm(OffsetDateTime.now())
                        .build();
                cotacaoRepository.save(cotacao);
                log.info("Cotação EUA salva para {}: US$ {} -> R$ {} ({}%)",
                        symbol, response.close(), precoEmBrl, cotacao.getVariacaoDia());
                return cotacao;
            } else if (response != null && response.message() != null) {
                log.warn("Twelve Data retornou aviso para {}: {}", symbol, response.message());
            }
        } catch (RestClientException e) {
            log.warn("Erro ao consultar ativo EUA {} na Twelve Data: {}", symbol, e.getMessage());
        }
        return null;
    }
//////
//////

        private Cotacao buscarESalvarCripto(String symbol) {
        String coinId = COINGECKO_IDS.get(symbol);
        if (coinId == null) {
            log.warn("Criptoativo {} não mapeado no COINGECKO_IDS", symbol);
            return null;
        }

        AtomicReference<String> urlConsultada = new AtomicReference<>("URL não montada");

        try {
            String body = coinGeckoClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/v3/simple/price")
                            .queryParam("ids", coinId)
                            .queryParam("vs_currencies", "brl")
                            .queryParam("include_24hr_change", "true")
                            .build())
                    .httpRequest(request -> urlConsultada.set(request.getURI().toString()))
                    .retrieve()
                    .body(String.class);

            log.debug("CoinGecko raw [{} -> {}]: {}", symbol, coinId, body);

            Map<String, CoinGeckoPriceDto> response = MAPPER.readValue(
                    body, new TypeReference<Map<String, CoinGeckoPriceDto>>() {}
            );

            CoinGeckoPriceDto priceDto = response != null ? response.get(coinId) : null;

            if (priceDto != null && priceDto.brl() != null) {
                BigDecimal variacaoFormatada = priceDto.brl24hChange() != null
                        ? priceDto.brl24hChange().setScale(2, RoundingMode.HALF_UP)
                        : null;

                Cotacao cotacao = Cotacao.builder()
                        .ticker(symbol)
                        .precoAtual(priceDto.brl())
                        .variacaoDia(variacaoFormatada)
                        .atualizadoEm(OffsetDateTime.now())
                        .build();
                cotacaoRepository.save(cotacao);
                log.info("Cotação CRIPTO salva para {}: R$ {} ({}%)",
                        symbol, cotacao.getPrecoAtual(), cotacao.getVariacaoDia());
                return cotacao;
            }
        } catch (Exception e) {
            log.warn("Erro ao consultar criptoativo {} na URL [{}]: {}",
                    symbol, urlConsultada.get(), e.getMessage());
        }
        return null;
    }

    /////
    ////

       private Cotacao buscarESalvarAcaoB3(String tickerLimpo) {
        AtomicReference<String> urlConsultada = new AtomicReference<>("URL não montada");

        try {
            String body = brapiClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/quote/{ticker}")
                            .build(tickerLimpo))
                    .httpRequest(request -> urlConsultada.set(request.getURI().toString()))
                    .retrieve()
                    .body(String.class);

            log.debug("Brapi raw [{}]: {}", tickerLimpo, body);

            BrapiResponse response = MAPPER.readValue(body, BrapiResponse.class);

            if (response != null && response.results() != null && !response.results().isEmpty()) {
                var item = response.results().get(0);
                if (item.regularMarketPrice() != null) {
                    Cotacao cotacao = Cotacao.builder()
                            .ticker(tickerLimpo)
                            .precoAtual(item.regularMarketPrice())
                            .variacaoDia(item.regularMarketChangePercent())
                            .atualizadoEm(OffsetDateTime.now())
                            .build();
                    cotacaoRepository.save(cotacao);
                    log.info("Cotação B3 salva para {}: R$ {} ({}%)",
                            tickerLimpo, cotacao.getPrecoAtual(), cotacao.getVariacaoDia());
                    return cotacao;
                }
            }
        } catch (Exception e) {
            log.warn("Ativo B3 não encontrado ou erro ao consultar {} na URL [{}]: {}",
                    tickerLimpo, urlConsultada.get(), e.getMessage());
        }
        return null;
    }


    ///////

    private void pausarEntreRequisicoes() {
        try {
            // 8 segundos garante respeito ao limite gratuito de 8 req/min da Twelve Data
            Thread.sleep(8000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
