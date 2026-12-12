package br.edu.infnet.pethotel.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.Prestador;

public interface PrestadorRepository extends JpaRepository<Prestador, Long> {
}
