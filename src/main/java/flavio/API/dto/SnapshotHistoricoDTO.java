package flavio.API.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record SnapshotHistoricoDTO(
        UUID id,
        LocalDate dataSnapshot,
        OffsetDateTime criadoEm,
        BigDecimal valorTotal,
        List<SnapshotItemDTO> ativos
) {}
