package flavio.API.dto;

import java.util.List;

public record SnapshotResultadoDTO(boolean criado, String mensagem, List<SnapshotHistoricoDTO> historico) {}
