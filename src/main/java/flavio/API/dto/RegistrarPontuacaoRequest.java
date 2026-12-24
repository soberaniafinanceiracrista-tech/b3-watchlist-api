package flavio.API.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

public record RegistrarPontuacaoRequest(
        
        UUID jogadorId,
        
        @NotBlank(message = "Informe o nome do jogador")
        @Size(max = 30, message = "O nome deve ter no máximo 30 caracteres")
        String nome,

        @NotBlank(message = "Selecione um avatar")
        @Size(max = 100)
        String avatar,

        @Pattern(regexp = "^(\\d{4})?$", message = "O PIN deve ter 4 dígitos")
        String pin, // Opcional: se informado no fim do jogo, cria ou valida o perfil

        @NotBlank(message = "Informe o modo de jogo")
        @Pattern(regexp = "pares|alvo", message = "Modo de jogo inválido")
        String modoJogo,

        @NotNull(message = "Pontuação obrigatória")
        @Min(value = 0, message = "Pontuação não pode ser negativa")
        @Max(value = 300, message = "Pontuação acima do limite permitido")
        Integer pontuacao,

        @NotNull
        Boolean completou,

        @DecimalMin(value = "0.0", message = "Tempo inválido")
        BigDecimal tempoSegundos
) {}
