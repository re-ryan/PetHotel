package br.edu.infnet.pethotel.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.infnet.pethotel.modelo.Usuario;
import jakarta.persistence.LockModeType;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

	List<Usuario> findByAtivoTrueOrderByNomeAscIdAsc();

	Optional<Usuario> findByIdAndAtivoTrue(Long id);

	Optional<Usuario> findByEmailIgnoreCaseAndAtivoTrue(String email);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select u from Usuario u
			where lower(u.email) = lower(:email) and u.ativo = true
			""")
	Optional<Usuario> buscarAtivoPorEmailParaAtualizar(@Param("email") String email);

	Optional<Usuario> findByEmailIgnoreCase(String email);
}
