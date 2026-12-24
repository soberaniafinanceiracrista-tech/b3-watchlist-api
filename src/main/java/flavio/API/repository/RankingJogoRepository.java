package flavio.API.repository;

import flavio.API.model.RankingJogo;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public interface RankingJogoRepository extends JpaRepository<RankingJogo, UUID> {

    @Query("""
        SELECT r FROM RankingJogo r
        ORDER BY r.pontuacao DESC,
                 r.completou DESC,
                 CASE WHEN r.tempoSegundos IS NULL THEN 1 ELSE 0 END ASC,
                 r.tempoSegundos ASC,
                 r.criadoEm ASC
    """)
    List<RankingJogo> buscarTopGeral(Pageable pageable);

    @Query("""
        SELECT r FROM RankingJogo r
        WHERE r.criadoEm >= :inicioDia
        ORDER BY r.pontuacao DESC,
                 r.completou DESC,
                 CASE WHEN r.tempoSegundos IS NULL THEN 1 ELSE 0 END ASC,
                 r.tempoSegundos ASC,
                 r.criadoEm ASC
    """)
    List<RankingJogo> buscarTopDesde(@Param("inicioDia") OffsetDateTime inicioDia, Pageable pageable);
}
