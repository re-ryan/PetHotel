package br.edu.infnet.pethotel.repositorio;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.infnet.pethotel.modelo.Reserva;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

	@EntityGraph(attributePaths = {
			"anuncio",
			"anuncio.anfitriao",
			"animais",
			"animais.animal",
			"animais.animal.especie"
	})
	@Query("""
			select distinct r from Reserva r
			where r.tutor.id = :idTutor
			order by r.criadoEm desc, r.id desc
			""")
	List<Reserva> listarDoTutor(@Param("idTutor") Long idTutor);

	@EntityGraph(attributePaths = {
			"anuncio",
			"anuncio.anfitriao",
			"animais",
			"animais.animal",
			"animais.animal.especie"
	})
	@Query("""
			select distinct r from Reserva r
			where r.id = :id and r.tutor.id = :idTutor
			""")
	Optional<Reserva> buscarDoTutor(
			@Param("id") Long id,
			@Param("idTutor") Long idTutor);

	@EntityGraph(attributePaths = {
			"anuncio",
			"anuncio.anfitriao",
			"tutor",
			"animais",
			"animais.animal",
			"animais.animal.especie"
	})
	@Query("""
			select distinct r from Reserva r
			where r.anuncio.anfitriao.usuario.id = :idUsuarioAnfitriao
			order by r.criadoEm desc, r.id desc
			""")
	List<Reserva> listarDoAnfitriao(@Param("idUsuarioAnfitriao") Long idUsuarioAnfitriao);

	@EntityGraph(attributePaths = {
			"anuncio",
			"anuncio.anfitriao",
			"tutor",
			"animais",
			"animais.animal",
			"animais.animal.especie"
	})
	@Query("""
			select distinct r from Reserva r
			where r.id = :id
			  and r.anuncio.anfitriao.usuario.id = :idUsuarioAnfitriao
			""")
	Optional<Reserva> buscarDoAnfitriao(
			@Param("id") Long id,
			@Param("idUsuarioAnfitriao") Long idUsuarioAnfitriao);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select r from Reserva r
			where r.id = :id and r.tutor.id = :idTutor
			""")
	Optional<Reserva> buscarDoTutorParaAtualizar(
			@Param("id") Long id,
			@Param("idTutor") Long idTutor);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
			select r from Reserva r
			where r.id = :id
			  and r.anuncio.anfitriao.usuario.id = :idUsuarioAnfitriao
			""")
	Optional<Reserva> buscarDoAnfitriaoParaAtualizar(
			@Param("id") Long id,
			@Param("idUsuarioAnfitriao") Long idUsuarioAnfitriao);
}
