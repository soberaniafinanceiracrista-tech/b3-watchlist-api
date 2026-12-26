package flavio.API.service;

import flavio.API.dto.JogadorPerfilDTO;
import flavio.API.dto.JogadorPinRequest;
import flavio.API.dto.AtualizarPerfilRequest;
import flavio.API.model.Jogador;
import flavio.API.repository.JogadorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JogadorService {

    private static final ZoneId ZONA_BRASILIA = ZoneId.of("America/Sao_Paulo");
    private final JogadorRepository jogadorRepository;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Transactional
    public JogadorPerfilDTO cadastrarOuEntrar(JogadorPinRequest req, boolean modoCadastro) {
        String nomeLimpo = req.nome().trim();
        var existenteOpt = jogadorRepository.findByNomeNormalizado(nomeLimpo);

        if (modoCadastro) {
            if (existenteOpt.isPresent()) {
                throw new IllegalArgumentException("Este nome já está em uso. Escolha outro ou faça login com seu PIN.");
            }
            String avatarEscolhido = (req.avatar() != null && !req.avatar().isBlank()) ? req.avatar().trim() : "dog1";
            Jogador novo = Jogador.builder()
                    .nome(nomeLimpo)
                    .avatar(avatarEscolhido)
                    .pinHash(passwordEncoder.encode(req.pin()))
                    .criadoEm(OffsetDateTime.now(ZONA_BRASILIA))
                    .build();
            Jogador salvo = jogadorRepository.save(novo);
            return new JogadorPerfilDTO(salvo.getId(), salvo.getNome(), salvo.getAvatar());
        } else {
            Jogador jogador = existenteOpt.orElseThrow(
                    () -> new IllegalArgumentException("Jogador não encontrado. Crie um perfil primeiro.")
            );
            if (!passwordEncoder.matches(req.pin(), jogador.getPinHash())) {
                throw new IllegalArgumentException("PIN incorreto para este jogador.");
            }
            // Se o usuário escolheu um novo avatar ao entrar, atualiza o perfil
            if (req.avatar() != null && !req.avatar().isBlank()) {
                jogador.setAvatar(req.avatar().trim());
                jogadorRepository.save(jogador);
            }
            return new JogadorPerfilDTO(jogador.getId(), jogador.getNome(), jogador.getAvatar());
        }
    }

    @Transactional
    public JogadorPerfilDTO atualizarPerfil(UUID id, AtualizarPerfilRequest req) {
        Jogador jogador = jogadorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Perfil não encontrado."));

        if (!passwordEncoder.matches(req.pinAtual(), jogador.getPinHash())) {
            throw new IllegalArgumentException("PIN incorreto.");
        }

        String nomeLimpo = req.novoNome().trim();
        var outroComMesmoNome = jogadorRepository.findByNomeNormalizado(nomeLimpo);
        if (outroComMesmoNome.isPresent() && !outroComMesmoNome.get().getId().equals(id)) {
            throw new IllegalArgumentException("Este nome já está sendo usado por outro jogador.");
        }

        jogador.setNome(nomeLimpo);
        jogador.setAvatar(req.novoAvatar().trim());
        Jogador atualizado = jogadorRepository.save(jogador);

        return new JogadorPerfilDTO(atualizado.getId(), atualizado.getNome(), atualizado.getAvatar());
    }

    @Transactional
    public void excluirConta(UUID id, String pinAtual) {
        Jogador jogador = jogadorRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Perfil não encontrado."));

        if (pinAtual == null || !passwordEncoder.matches(pinAtual, jogador.getPinHash())) {
            throw new IllegalArgumentException("PIN incorreto.");
        }

        // O banco já está configurado com ON DELETE SET NULL em games.ranking_jogos
        jogadorRepository.delete(jogador);
    }

}
