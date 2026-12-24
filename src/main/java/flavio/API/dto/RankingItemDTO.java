package flavio.API.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record RankingItemDTO(
        String nome,
        String avatar,
        String modoJogo,
        Integer pontuacao,
        Boolean completou,
        BigDecimal tempoSegundos,
        OffsetDateTime criadoEm
) {}
