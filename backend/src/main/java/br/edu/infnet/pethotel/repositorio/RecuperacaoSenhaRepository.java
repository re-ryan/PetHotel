package br.edu.infnet.pethotel.repositorio;

import java.time.Instant;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.infnet.pethotel.modelo.RecuperacaoSenha;
import jakarta.persistence.LockModeType;

public interface RecuperacaoSenhaRepository extends JpaRepository<RecuperacaoSenha, Long> {

	boolean existsByUsuarioIdAndCriadoEmAfter(Long idUsuario, Instant limite);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select r from RecuperacaoSenha r
			join fetch r.usuario
			where r.tokenHash = :tokenHash
			""")
	Optional<RecuperacaoSenha> buscarPorTokenHashParaAtualizar(
			@Param("tokenHash") String tokenHash);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("""
			update RecuperacaoSenha r
			set r.usadoEm = :momento
			where r.usuario.id = :idUsuario and r.usadoEm is null
			""")
	int marcarPendentesComoUsadas(
			@Param("idUsuario") Long idUsuario,
			@Param("momento") Instant momento);

	long deleteByExpiraEmBefore(Instant limite);
}
