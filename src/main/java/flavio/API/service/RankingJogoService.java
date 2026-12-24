package flavio.API.service;

import flavio.API.dto.PlacaresResponseDTO;
import flavio.API.dto.RankingItemDTO;
import flavio.API.dto.RegistrarPontuacaoRequest;
import flavio.API.model.RankingJogo;
import flavio.API.model.Jogador;
import flavio.API.repository.JogadorRepository;
import flavio.API.repository.RankingJogoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RankingJogoService {

    private static final ZoneId ZONA_BRASILIA = ZoneId.of("America/Sao_Paulo");
    private final RankingJogoRepository rankingJogoRepository;
    private final JogadorRepository jogadorRepository;

   @Transactional
    public RankingItemDTO registrarPartida(RegistrarPontuacaoRequest req) {
        Jogador jogadorVinculado = null;
        if (req.jogadorId() != null) {
            jogadorVinculado = jogadorRepository.findById(req.jogadorId()).orElse(null);
            if (jogadorVinculado != null && req.avatar() != null && !req.avatar().isBlank()) {
                jogadorVinculado.setAvatar(req.avatar().trim());
                jogadorRepository.save(jogadorVinculado);
            }
        }

        RankingJogo entidade = RankingJogo.builder()
                .jogador(jogadorVinculado)
                .nome(jogadorVinculado != null ? jogadorVinculado.getNome() : req.nome().trim())
                .avatar(req.avatar().trim())
                .modoJogo(req.modoJogo().trim().toLowerCase())
                .pontuacao(req.pontuacao())
                .completou(Boolean.TRUE.equals(req.completou()))
                .tempoSegundos(Boolean.TRUE.equals(req.completou()) ? req.tempoSegundos() : null)
                .criadoEm(OffsetDateTime.now(ZONA_BRASILIA))
                .build();

        RankingJogo salvo = rankingJogoRepository.save(entidade);
        return toDTO(salvo);
    }
    
    @Transactional(readOnly = true)
    public PlacaresResponseDTO obterPlacaresTop5() {
        OffsetDateTime inicioHojeBrasilia = LocalDate.now(ZONA_BRASILIA)
                .atStartOfDay(ZONA_BRASILIA)
                .toOffsetDateTime();

        var top5 = PageRequest.of(0, 5);

        List<RankingItemDTO> topDia = rankingJogoRepository
                .buscarTopDesde(inicioHojeBrasilia, top5)
                .stream()
                .map(this::toDTO)
                .toList();

        List<RankingItemDTO> topGeral = rankingJogoRepository
                .buscarTopGeral(top5)
                .stream()
                .map(this::toDTO)
                .toList();

        return new PlacaresResponseDTO(topDia, topGeral);
    }

    private RankingItemDTO toDTO(RankingJogo r) {
        return new RankingItemDTO(
                r.getNome(),
                r.getAvatar(),
                r.getModoJogo(),
                r.getPontuacao(),
                r.getCompletou(),
                r.getTempoSegundos(),
                r.getCriadoEm()
        );
    }
}
