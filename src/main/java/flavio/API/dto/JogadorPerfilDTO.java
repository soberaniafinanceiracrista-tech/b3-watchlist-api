package flavio.API.dto;

import java.util.UUID;

public record JogadorPerfilDTO(
        UUID id,
        String nome,
        String avatar
) {}
