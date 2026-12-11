package flavio.API.repository;

import flavio.API.model.CotacaoHistorico;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CotacaoHistoricoRepository
        extends JpaRepository<CotacaoHistorico, CotacaoHistorico.CotacaoHistoricoId> {

    Optional<CotacaoHistorico> findByTickerAndData(String ticker, LocalDate data);

    @Query("""
        SELECT c.data FROM CotacaoHistorico c
        WHERE c.ticker = :ticker AND c.data BETWEEN :inicio AND :fim
        """)
    List<LocalDate> findDatasExistentes(@Param("ticker") String ticker,
                                        @Param("inicio") LocalDate inicio,
                                        @Param("fim") LocalDate fim);

    @Query(value = """
        SELECT preco_fechamento FROM watchlist.cotacoes_historico
        WHERE ticker = :ticker AND data < :data
        ORDER BY data DESC
        LIMIT 1
        """, nativeQuery = true)
    BigDecimal findUltimoPrecoAntes(@Param("ticker") String ticker,
                                    @Param("data") LocalDate data);

    @Transactional
    @Modifying
    @Query(value = """
        INSERT INTO watchlist.cotacoes_historico (ticker, data, preco_fechamento, moeda, fonte)
        VALUES (:ticker, :data, :preco, :moeda, :fonte)
        ON CONFLICT (ticker, data) DO NOTHING
        """, nativeQuery = true)
    void inserirSeAusente(@Param("ticker") String ticker,
                          @Param("data") LocalDate data,
                          @Param("preco") BigDecimal preco,
                          @Param("moeda") String moeda,
                          @Param("fonte") String fonte);
}
