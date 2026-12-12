package br.edu.infnet.pethotel.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.ReservaAnimal;
import br.edu.infnet.pethotel.modelo.ReservaAnimalChave;

public interface ReservaAnimalRepository extends JpaRepository<ReservaAnimal, ReservaAnimalChave> {
}
