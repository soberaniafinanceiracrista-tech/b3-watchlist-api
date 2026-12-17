package flavio.API.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import flavio.API.model.Cotacao;
import flavio.API.repository.CotacaoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Service
@Slf4j
public class CotacaoBolsaiService {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final RestClient bolsaiClient;
    private final CotacaoRepository cotacaoRepository;

    public CotacaoBolsaiService(CotacaoRepository cotacaoRepository,
                                @Value("${bolsai.api-key:}") String bolsaiApiKey) {
        this.cotacaoRepository = cotacaoRepository;

        this.bolsaiClient = RestClient.builder()
                .baseUrl("https://api.usebolsai.com")
                .defaultHeader("X-API-Key", bolsaiApiKey)
                .defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader("User-Agent", "b3-watchlist-api/1.0")
                .build();
    }

    /**
     * Consulta cotação mais recente (inclui preço de fechamento close) via Bolsai.
     * Endpoint: GET /api/v1/stocks/{ticker}/quote
     */
    public Cotacao buscarESalvarBolsai(String ticker) {
        String tickerLimpo = ticker.trim().toUpperCase();
        try {
            String body = bolsaiClient.get()
                    .uri("/api/v1/stocks/{ticker}/quote", tickerLimpo)
                    .retrieve()
                    .body(String.class);

            log.debug("Bolsai raw [{}]: {}", tickerLimpo, body);

            JsonNode root = MAPPER.readTree(body);
            JsonNode closeNode = root.get("close");

            if (closeNode == null || closeNode.isNull()) {
                log.warn("Bolsai não retornou campo close para {}", tickerLimpo);
                return null;
            }

            BigDecimal preco = closeNode.decimalValue();

            Cotacao cotacao = Cotacao.builder()
                    .ticker(tickerLimpo)
                    .precoAtual(preco)
                    .variacaoDia(null) // endpoint quote da Bolsai não traz variação percentual
                    .atualizadoEm(OffsetDateTime.now())
                    .build();
            cotacaoRepository.save(cotacao);
            log.info("Cotação Bolsai salva para {}: R$ {}", tickerLimpo, preco);
            return cotacao;

        } catch (RestClientException e) {
            log.warn("Erro ao consultar {} na Bolsai: {}", tickerLimpo, e.getMessage());
        } catch (Exception e) {
            log.warn("Erro ao processar resposta Bolsai para {}: {}", tickerLimpo, e.getMessage());
        }
        return null;
    }
}
