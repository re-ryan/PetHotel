package br.edu.infnet.pethotel.repositorio;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.infnet.pethotel.modelo.Anuncio;

public interface AnuncioRepository extends JpaRepository<Anuncio, Long> {

	@EntityGraph(attributePaths = "especiesAceitas")
	List<Anuncio> findAllByAnfitriaoUsuarioIdOrderByAtivoDescNomeAscIdAsc(Long idUsuario);

	@EntityGraph(attributePaths = "especiesAceitas")
	Optional<Anuncio> findByIdAndAnfitriaoUsuarioId(Long id, Long idUsuario);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select a from Anuncio a
			where a.id = :id and a.anfitriao.usuario.id = :idUsuario
			""")
	Optional<Anuncio> buscarDoAnfitriaoParaAtualizar(
			@Param("id") Long id,
			@Param("idUsuario") Long idUsuario);

	@EntityGraph(attributePaths = { "especiesAceitas", "anfitriao" })
	@Query("""
			select distinct a from Anuncio a
			where a.ativo = true
			  and a.anfitriao.ativo = true
			  and a.anfitriao.usuario.ativo = true
			order by a.disponivel desc, a.nome, a.id
			""")
	List<Anuncio> listarCatalogoAtivo();

	@EntityGraph(attributePaths = { "especiesAceitas", "anfitriao" })
	@Query("""
			select distinct a from Anuncio a
			where a.id = :id
			  and a.ativo = true
			  and a.anfitriao.ativo = true
			  and a.anfitriao.usuario.ativo = true
			""")
	Optional<Anuncio> buscarNoCatalogo(@Param("id") Long id);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from Anuncio a where a.id = :id")
	Optional<Anuncio> buscarParaReserva(@Param("id") Long id);
}
