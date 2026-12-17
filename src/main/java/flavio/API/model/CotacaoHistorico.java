package flavio.API.model;

import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Objects;

@Entity
@Table(name = "cotacoes_historico", schema = "watchlist")
@IdClass(CotacaoHistorico.CotacaoHistoricoId.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CotacaoHistorico {

    @Id
    @Column(name = "ticker", nullable = false)
    private String ticker;

    @Id
    @Column(name = "data", nullable = false)
    private LocalDate data;

    @Column(name = "preco_fechamento", nullable = false)
    private BigDecimal precoFechamento;

    @Column(name = "moeda", nullable = false)
    private String moeda;

    @Column(name = "fonte", nullable = false)
    private String fonte;

    @Column(name = "atualizado_em", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime atualizadoEm;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CotacaoHistoricoId implements Serializable {
        private String ticker;
        private LocalDate data;

        @Override public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof CotacaoHistoricoId that)) return false;
            return Objects.equals(ticker, that.ticker) && Objects.equals(data, that.data);
        }
        @Override public int hashCode() { return Objects.hash(ticker, data); }
    }
}
