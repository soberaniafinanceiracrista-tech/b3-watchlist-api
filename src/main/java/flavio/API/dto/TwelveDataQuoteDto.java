package flavio.API.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record TwelveDataQuoteDto(
    String symbol,
    BigDecimal close,
    @JsonProperty("percent_change") BigDecimal percentChange,
    Integer code,
    String message
) {}
