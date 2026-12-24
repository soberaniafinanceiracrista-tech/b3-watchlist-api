package flavio.API.model;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "ranking_jogos", schema = "games")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RankingJogo {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 30)
    private String nome;

    @Column(nullable = false, length = 100)
    private String avatar;

    @Column(name = "modo_jogo", nullable = false, length = 20)
    private String modoJogo;

    @Column(nullable = false)
    private Integer pontuacao;

    @Column(nullable = false)
    @Builder.Default
    private Boolean completou = false;

    @Column(name = "tempo_segundos", precision = 6, scale = 1)
    private BigDecimal tempoSegundos;

    @Column(name = "criado_em", nullable = false)
    private OffsetDateTime criadoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "jogador_id")
    private Jogador jogador;

    
}
