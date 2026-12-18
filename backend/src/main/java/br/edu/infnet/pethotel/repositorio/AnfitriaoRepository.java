package br.edu.infnet.pethotel.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.Anfitriao;

public interface AnfitriaoRepository extends JpaRepository<Anfitriao, Long> {

	@EntityGraph(attributePaths = "usuario")
	List<Anfitriao> findAllByOrderByNomePublicoAscIdAsc();

	@Override
	@EntityGraph(attributePaths = "usuario")
	Optional<Anfitriao> findById(Long id);

	@EntityGraph(attributePaths = "usuario")
	Optional<Anfitriao> findByUsuarioIdAndAtivoTrue(Long idUsuario);
}
