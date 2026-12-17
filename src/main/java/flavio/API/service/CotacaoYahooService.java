package flavio.API.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import flavio.API.dto.YahooChartResponse;
import flavio.API.model.Cotacao;
import flavio.API.repository.CotacaoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.concurrent.atomic.AtomicReference;

@Service
@Slf4j
public class CotacaoYahooService {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RestClient yahooClient;
    private final CotacaoRepository cotacaoRepository;

    public CotacaoYahooService(CotacaoRepository cotacaoRepository) {
        this.cotacaoRepository = cotacaoRepository;
        String host = "query1.finance." + "yahoo.com";
        this.yahooClient = RestClient.builder()
                .baseUrl("https://" + host)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
                .build();
    }

    public Cotacao buscarESalvarYahoo(String ticker) {
        String tickerLimpo = ticker.trim().toUpperCase();
        String tickerYahoo = tickerLimpo.endsWith(".SA") ? tickerLimpo : tickerLimpo + ".SA";
        AtomicReference<String> urlConsultada = new AtomicReference<>("URL não montada");

        try {
            String body = yahooClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v8/finance/chart/{symbol}")
                            .queryParam("interval", "1d")
                            .queryParam("range", "1d")
                            .build(tickerYahoo))
                    .httpRequest(request -> urlConsultada.set(request.getURI().toString()))
                    .retrieve()
                    .body(String.class);

            YahooChartResponse response = MAPPER.readValue(body, YahooChartResponse.class);

            if (response != null
                    && response.chart() != null
                    && response.chart().result() != null
                    && !response.chart().result().isEmpty()
                    && response.chart().result().get(0).meta() != null) {

                var meta = response.chart().result().get(0).meta();
                BigDecimal precoAtual = meta.regularMarketPrice();

                if (precoAtual != null) {
                    BigDecimal variacaoDia = meta.regularMarketChangePercent();

                    if (variacaoDia == null) {
                        BigDecimal fechamentoAnterior = meta.chartPreviousClose() != null
                                ? meta.chartPreviousClose()
                                : meta.previousClose();

                        if (fechamentoAnterior != null && fechamentoAnterior.compareTo(BigDecimal.ZERO) > 0) {
                            variacaoDia = precoAtual.subtract(fechamentoAnterior)
                                    .divide(fechamentoAnterior, 6, RoundingMode.HALF_UP)
                                    .multiply(BigDecimal.valueOf(100));
                        } else {
                            variacaoDia = BigDecimal.ZERO;
                        }
                    }

                    Cotacao cotacao = Cotacao.builder()
                            .ticker(tickerLimpo)
                            .precoAtual(precoAtual.setScale(2, RoundingMode.HALF_UP))
                            .variacaoDia(variacaoDia.setScale(2, RoundingMode.HALF_UP))
                            .atualizadoEm(OffsetDateTime.now())
                            .build();

                    cotacaoRepository.save(cotacao);
                    log.info("Cotação B3 (Yahoo) salva para {}: R$ {} ({}%)",
                            tickerLimpo, cotacao.getPrecoAtual(), cotacao.getVariacaoDia());
                    return cotacao;
                }
            }
        } catch (Exception e) {
            log.warn("Erro ao consultar {} no Yahoo Finance na URL [{}]: {}",
                    tickerYahoo, urlConsultada.get(), e.getMessage());
        }
        return null;
    }
}
