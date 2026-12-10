package flavio.API.dto;

import java.math.BigDecimal;

public record SnapshotItemDTO(
        String ticker,
        BigDecimal quantidade,
        BigDecimal valor
) {}
