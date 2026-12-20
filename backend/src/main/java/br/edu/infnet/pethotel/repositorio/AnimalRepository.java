package br.edu.infnet.pethotel.repositorio;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.infnet.pethotel.modelo.Animal;

public interface AnimalRepository extends JpaRepository<Animal, Long> {

	@EntityGraph(attributePaths = "especie")
	List<Animal> findAllByTutorIdOrderByAtivoDescNomeAscIdAsc(Long idTutor);

	@EntityGraph(attributePaths = "especie")
	Optional<Animal> findByIdAndTutorId(Long id, Long idTutor);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@EntityGraph(attributePaths = "especie")
	@Query("""
			select a from Animal a
			where a.id in :ids
			  and a.tutor.id = :idTutor
			  and a.ativo = true
			order by a.id
			""")
	List<Animal> buscarAtivosDoTutorParaReserva(
			@Param("ids") Set<Long> ids,
			@Param("idTutor") Long idTutor);
}
