package br.edu.infnet.pethotel.repositorio;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import br.edu.infnet.pethotel.modelo.ReservaAnimal;
import br.edu.infnet.pethotel.modelo.ReservaAnimalChave;
import br.edu.infnet.pethotel.modelo.StatusReserva;

public interface ReservaAnimalRepository extends JpaRepository<ReservaAnimal, ReservaAnimalChave> {

	@Query("""
			select count(ra) from ReservaAnimal ra
			where ra.reserva.anuncio.id = :idAnuncio
			  and ra.reserva.status in :status
			  and ra.reserva.dataEntrada < :dataSaida
			  and ra.reserva.dataSaida > :dataEntrada
			""")
	long contarAnimaisEmReservasSobrepostas(
			@Param("idAnuncio") Long idAnuncio,
			@Param("dataEntrada") LocalDate dataEntrada,
			@Param("dataSaida") LocalDate dataSaida,
			@Param("status") Collection<StatusReserva> status);

	@Query("""
			select count(ra) from ReservaAnimal ra
			where ra.animal.id in :idsAnimais
			  and ra.reserva.status in :status
			  and ra.reserva.dataEntrada < :dataSaida
			  and ra.reserva.dataSaida > :dataEntrada
			""")
	long contarAnimaisComReservaSobreposta(
			@Param("idsAnimais") Set<Long> idsAnimais,
			@Param("dataEntrada") LocalDate dataEntrada,
			@Param("dataSaida") LocalDate dataSaida,
			@Param("status") Collection<StatusReserva> status);
}
