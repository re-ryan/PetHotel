package br.edu.infnet.pethotel.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.Reserva;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {
}
