package br.edu.infnet.pethotel.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import br.edu.infnet.pethotel.modelo.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

	boolean existsByEmailIgnoreCase(String email);
}
