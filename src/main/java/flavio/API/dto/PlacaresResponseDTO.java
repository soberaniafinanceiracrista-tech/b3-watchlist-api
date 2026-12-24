package flavio.API.dto;

import java.util.List;

public record PlacaresResponseDTO(
        List<RankingItemDTO> topDia,
        List<RankingItemDTO> topGeral
) {}
