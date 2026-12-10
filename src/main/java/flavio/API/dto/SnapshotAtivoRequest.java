package flavio.API.dto;

import java.math.BigDecimal;

public record SnapshotAtivoRequest(String ticker, BigDecimal valor) {}
