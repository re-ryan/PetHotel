package br.edu.infnet.pethotel.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.Anuncio;

public interface AnuncioRepository extends JpaRepository<Anuncio, Long> {

	@EntityGraph(attributePaths = "especiesAceitas")
	List<Anuncio> findAllByAnfitriaoUsuarioIdOrderByAtivoDescNomeAscIdAsc(Long idUsuario);

	@EntityGraph(attributePaths = "especiesAceitas")
	Optional<Anuncio> findByIdAndAnfitriaoUsuarioId(Long id, Long idUsuario);
}
