package flavio.API.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record YahooChartResponse(
        Chart chart
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Chart(
            List<Result> result,
            Object error
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Result(
            Meta meta
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Meta(
            String symbol,
            BigDecimal regularMarketPrice,
            BigDecimal regularMarketChangePercent,
            BigDecimal chartPreviousClose,
            BigDecimal previousClose
    ) {}
}
