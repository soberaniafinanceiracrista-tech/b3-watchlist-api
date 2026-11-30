package flavio.API.dto;

import java.math.BigDecimal;

public record CabecalhoCotacoesDTO(
    BigDecimal usdBrl,
    BigDecimal variacaoUsdBrl,
    BigDecimal btcBrl,
    BigDecimal variacaoBtcBrl
) {}
