package br.edu.infnet.pethotel.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.Animal;

public interface AnimalRepository extends JpaRepository<Animal, Long> {
}
