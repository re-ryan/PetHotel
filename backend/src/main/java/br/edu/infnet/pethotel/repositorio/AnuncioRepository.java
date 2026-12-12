package br.edu.infnet.pethotel.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.Anuncio;

public interface AnuncioRepository extends JpaRepository<Anuncio, Long> {
}
