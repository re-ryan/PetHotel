package br.edu.infnet.pethotel.repositorio;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.infnet.pethotel.modelo.AnuncioFoto;

public interface AnuncioFotoRepository extends JpaRepository<AnuncioFoto, Long> {

	@Query("""
			select new br.edu.infnet.pethotel.repositorio.FotoAnuncioResumo(
				f.id, f.anuncio.id, f.descricaoAlternativa, f.ordem)
			from AnuncioFoto f
			where f.anuncio.id in :idsAnuncios
			order by f.anuncio.id, f.ordem, f.id
			""")
	List<FotoAnuncioResumo> listarResumos(@Param("idsAnuncios") Collection<Long> idsAnuncios);

	long countByAnuncioId(Long idAnuncio);

	@Query("select f.ordem from AnuncioFoto f where f.anuncio.id = :idAnuncio order by f.ordem")
	List<Integer> listarOrdens(@Param("idAnuncio") Long idAnuncio);

	@Query("""
			select new br.edu.infnet.pethotel.repositorio.FotoAnuncioConteudo(
				f.dados, f.tipoConteudo, f.nomeOriginal)
			from AnuncioFoto f
			where f.id = :idFoto
			  and f.anuncio.id = :idAnuncio
			  and f.anuncio.anfitriao.usuario.id = :idUsuario
			""")
	Optional<FotoAnuncioConteudo> buscarConteudoDoAnfitriao(
			@Param("idAnuncio") Long idAnuncio,
			@Param("idFoto") Long idFoto,
			@Param("idUsuario") Long idUsuario);

	@Query("""
			select new br.edu.infnet.pethotel.repositorio.FotoAnuncioConteudo(
				f.dados, f.tipoConteudo, f.nomeOriginal)
			from AnuncioFoto f
			where f.id = :idFoto
			  and f.anuncio.ativo = true
			  and f.anuncio.anfitriao.ativo = true
			  and f.anuncio.anfitriao.usuario.ativo = true
			""")
	Optional<FotoAnuncioConteudo> buscarConteudoDoCatalogo(@Param("idFoto") Long idFoto);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("""
			delete from AnuncioFoto f
			where f.id = :idFoto
			  and f.anuncio.id = :idAnuncio
			  and f.anuncio.anfitriao.usuario.id = :idUsuario
			""")
	int excluirDoAnfitriao(
			@Param("idAnuncio") Long idAnuncio,
			@Param("idFoto") Long idFoto,
			@Param("idUsuario") Long idUsuario);
}
