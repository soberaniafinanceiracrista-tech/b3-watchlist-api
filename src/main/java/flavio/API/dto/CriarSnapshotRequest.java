package flavio.API.dto;

import java.util.List;

public record CriarSnapshotRequest(String email, List<SnapshotAtivoRequest> ativos) {}
