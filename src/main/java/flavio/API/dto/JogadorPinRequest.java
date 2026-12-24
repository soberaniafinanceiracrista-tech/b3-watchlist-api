package flavio.API.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record JogadorPinRequest(
        @NotBlank(message = "Informe o nome do jogador")
        @Size(max = 30, message = "Máximo de 30 caracteres")
        String nome,

        @NotBlank(message = "Informe o PIN de 4 dígitos")
        @Pattern(regexp = "\\d{4}", message = "O PIN deve conter exatamente 4 números")
        String pin,

        // Opcional no login, obrigatório ao cadastrar novo perfil
        @Size(max = 100)
        String avatar
) {}
