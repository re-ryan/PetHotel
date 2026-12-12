package br.edu.infnet.pethotel.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	boolean existsByEmailIgnoreCase(String email);

	boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

	List<Usuario> findByAtivoTrueOrderByNomeAscIdAsc();

	Optional<Usuario> findByIdAndAtivoTrue(Long id);

	Optional<Usuario> findByEmailIgnoreCaseAndAtivoTrue(String email);

	Optional<Usuario> findByEmailIgnoreCase(String email);
}
