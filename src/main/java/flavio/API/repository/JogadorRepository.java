package flavio.API.repository;

import flavio.API.model.Jogador;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface JogadorRepository extends JpaRepository<Jogador, UUID> {

    @Query("SELECT j FROM Jogador j WHERE LOWER(TRIM(j.nome)) = LOWER(TRIM(:nome))")
    Optional<Jogador> findByNomeNormalizado(@Param("nome") String nome);
}
