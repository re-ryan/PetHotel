package br.edu.infnet.pethotel.repositorio;

import java.time.Instant;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.TokenRevogado;

public interface TokenRevogadoRepository extends JpaRepository<TokenRevogado, Long> {

	boolean existsByIdentificadorToken(String identificadorToken);

	long deleteByExpiraEmLessThanEqual(Instant instante);
}
