package flavio.API.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CotacaoFechamento(
        String ticker,
        LocalDate data,
        BigDecimal precoFechamento,
        String moeda,
        String fonte
) {}
