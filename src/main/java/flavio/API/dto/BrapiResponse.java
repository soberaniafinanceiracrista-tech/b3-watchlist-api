package flavio.API.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record BrapiResponse(
        List<BrapiQuoteItem> results
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record BrapiQuoteItem(
            String symbol,
            BigDecimal regularMarketPrice,
            BigDecimal regularMarketChangePercent
    ) {}
}

