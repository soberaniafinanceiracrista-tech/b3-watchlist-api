package flavio.API.service;

import flavio.API.dto.CriarSnapshotRequest;
import flavio.API.dto.SnapshotAtivoRequest;
import flavio.API.dto.SnapshotHistoricoDTO;
import flavio.API.dto.SnapshotItemDTO;
import flavio.API.dto.SnapshotResultadoDTO;
import flavio.API.model.CarteiraSnapshot;
import flavio.API.model.CarteiraSnapshotItem;
import flavio.API.model.CarteiraItem;
import flavio.API.model.Usuario;
import flavio.API.repository.CarteiraItemRepository;
import flavio.API.repository.CarteiraSnapshotItemRepository;
import flavio.API.repository.CarteiraSnapshotRepository;
import flavio.API.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CarteiraSnapshotService {

    private static final ZoneId FUSO_BRASILIA = ZoneId.of("America/Sao_Paulo");

    private final UsuarioRepository usuarioRepository;
    private final CarteiraItemRepository carteiraItemRepository;
    private final CarteiraSnapshotRepository snapshotRepository;
    private final CarteiraSnapshotItemRepository snapshotItemRepository;

    @Transactional
    public SnapshotResultadoDTO alternarSnapshot(CriarSnapshotRequest request) {
        if (request == null || request.email() == null || request.email().isBlank()) {
            throw new IllegalArgumentException("Informe o e-mail da carteira.");
        }
        if (request.ativos() == null || request.ativos().isEmpty()) {
            throw new IllegalArgumentException("A carteira não possui ativos para registrar.");
        }

        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new IllegalArgumentException("Carteira não encontrada para o e-mail informado."));
        // Serializa comandos simultâneos do mesmo usuário para respeitar a regra de um snapshot diário.
        usuarioRepository.findByIdForUpdate(usuario.getId());

        LocalDate hoje = LocalDate.now(FUSO_BRASILIA);
        var snapshotExistente = snapshotRepository.findByUsuarioIdAndDataSnapshot(usuario.getId(), hoje);
        if (snapshotExistente.isPresent()) {
            CarteiraSnapshot existente = snapshotExistente.get();
            snapshotItemRepository.deleteBySnapshotId(existente.getId());
            snapshotRepository.delete(existente);
            return new SnapshotResultadoDTO(false, "Snapshot de hoje cancelado.", listarHistorico(usuario.getId()));
        }

        Set<String> tickersRecebidos = new HashSet<>();
        for (SnapshotAtivoRequest ativo : request.ativos()) {
            if (ativo == null || ativo.ticker() == null || ativo.ticker().isBlank()
                    || ativo.quantidade() == null || ativo.quantidade().compareTo(BigDecimal.ZERO) <= 0
                    || ativo.valor() == null || ativo.valor().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                        "Cada ativo deve ter ticker, quantidade positiva e valor válido carregado na tela.");
            }
            String ticker = ativo.ticker().trim().toUpperCase(Locale.ROOT);
            if (!tickersRecebidos.add(ticker)) {
                throw new IllegalArgumentException("Ticker duplicado no snapshot: " + ticker);
            }

            CarteiraItem itemCarteira = carteiraItemRepository
                    .findByUsuarioIdAndTickerIgnoreCase(usuario.getId(), ticker)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "O ativo " + ticker + " não pertence à carteira informada."));

            // Garante que quantidade e valor registrados correspondam ao estado atual salvo da carteira.
            if (itemCarteira.getQuantidade().compareTo(ativo.quantidade()) != 0) {
                throw new IllegalArgumentException(
                        "A quantidade do ativo " + ticker + " mudou. Recarregue a carteira e tente novamente.");
            }
        }

        CarteiraSnapshot snapshot = snapshotRepository.save(CarteiraSnapshot.builder()
                .usuario(usuario)
                .dataSnapshot(hoje)
                .build());

        List<CarteiraSnapshotItem> itens = request.ativos().stream()
                .map(ativo -> CarteiraSnapshotItem.builder()
                        .snapshot(snapshot)
                        .ticker(ativo.ticker().trim().toUpperCase(Locale.ROOT))
                        .quantidade(ativo.quantidade())
                        .valor(ativo.valor())
                        .build())
                .toList();

        snapshotItemRepository.saveAll(itens);
        return new SnapshotResultadoDTO(true, "Snapshot da carteira registrado.", listarHistorico(usuario.getId()));
    }

    @Transactional(readOnly = true)
    public List<SnapshotHistoricoDTO> listarPorEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Informe o e-mail da carteira.");
        }
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> new IllegalArgumentException("Carteira não encontrada para o e-mail informado."));
        return listarHistorico(usuario.getId());
    }

    private List<SnapshotHistoricoDTO> listarHistorico(java.util.UUID usuarioId) {
        return snapshotRepository.findByUsuarioIdOrderByDataSnapshotDesc(usuarioId).stream()
                .map(snapshot -> {
                    List<SnapshotItemDTO> ativos = snapshotItemRepository
                            .findBySnapshotIdOrderByTickerAsc(snapshot.getId())
                            .stream()
                            .map(item -> new SnapshotItemDTO(
                                    item.getTicker(), item.getQuantidade(), item.getValor()))
                            .toList();
                    BigDecimal total = ativos.stream()
                            .map(SnapshotItemDTO::valor)
                            .reduce(BigDecimal.ZERO, BigDecimal::add);
                    return new SnapshotHistoricoDTO(snapshot.getId(), snapshot.getDataSnapshot(),
                            snapshot.getCriadoEm(), total, ativos);
                })
                .toList();
    }
}
