package br.edu.infnet.pethotel.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.Especie;

public interface EspecieRepository extends JpaRepository<Especie, Long> {

	List<Especie> findByAtivoTrueOrderByNomeAsc();

	Optional<Especie> findByIdAndAtivoTrue(Long id);
}
