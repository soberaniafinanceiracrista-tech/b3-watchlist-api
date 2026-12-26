package flavio.API.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AtualizarPerfilRequest(
        @NotBlank(message = "Informe o PIN atual para confirmar")
        @Pattern(regexp = "\\d{4}", message = "O PIN deve conter 4 números")
        String pinAtual,

        @NotBlank(message = "O nome não pode ficar vazio")
        @Size(max = 30, message = "Máximo de 30 caracteres")
        String novoNome,

        @NotBlank(message = "Selecione um avatar")
        @Size(max = 100)
        String novoAvatar
) {}
