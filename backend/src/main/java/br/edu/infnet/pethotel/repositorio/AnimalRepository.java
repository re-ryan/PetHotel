package br.edu.infnet.pethotel.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.Animal;

public interface AnimalRepository extends JpaRepository<Animal, Long> {

	@EntityGraph(attributePaths = "especie")
	List<Animal> findAllByTutorIdOrderByAtivoDescNomeAscIdAsc(Long idTutor);

	@EntityGraph(attributePaths = "especie")
	Optional<Animal> findByIdAndTutorId(Long id, Long idTutor);
}
