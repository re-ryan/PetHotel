package br.edu.infnet.pethotel.aplicacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.aplicacao.excecao.RecursoNaoEncontradoException;
import br.edu.infnet.pethotel.modelo.Animal;
import br.edu.infnet.pethotel.modelo.Especie;
import br.edu.infnet.pethotel.modelo.PerfilUsuario;
import br.edu.infnet.pethotel.modelo.Usuario;
import br.edu.infnet.pethotel.repositorio.AnimalRepository;
import br.edu.infnet.pethotel.repositorio.EspecieRepository;
import br.edu.infnet.pethotel.repositorio.UsuarioRepository;

@Service
public class AnimalService {

	private final AnimalRepository animalRepository;
	private final EspecieRepository especieRepository;
	private final UsuarioRepository usuarioRepository;

	public AnimalService(
			AnimalRepository animalRepository,
			EspecieRepository especieRepository,
			UsuarioRepository usuarioRepository) {
		this.animalRepository = animalRepository;
		this.especieRepository = especieRepository;
		this.usuarioRepository = usuarioRepository;
	}

	@Transactional(readOnly = true)
	public List<Animal> listarDoTutor(Long idTutor) {
		return animalRepository.findAllByTutorIdOrderByAtivoDescNomeAscIdAsc(idTutor);
	}

	@Transactional(readOnly = true)
	public Animal buscarDoTutor(Long id, Long idTutor) {
		return animalRepository.findByIdAndTutorId(id, idTutor)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o animal", id));
	}

	@Transactional
	public Animal cadastrar(
			Long idTutor,
			Long idEspecie,
			String nome,
			String raca,
			LocalDate dataNascimento,
			BigDecimal pesoKg,
			String restricoesAlimentares,
			String necessidadesEspeciais,
			String medicamentos,
			String instrucoesCuidado,
			String observacoes) {
		Usuario tutor = buscarTutorAtivo(idTutor);
		Especie especie = buscarEspecieAtiva(idEspecie);
		Animal animal = new Animal(
				tutor,
				especie,
				nome.trim(),
				normalizarTextoOpcional(raca),
				dataNascimento,
				pesoKg,
				normalizarTextoOpcional(restricoesAlimentares),
				normalizarTextoOpcional(necessidadesEspeciais),
				normalizarTextoOpcional(medicamentos),
				normalizarTextoOpcional(instrucoesCuidado),
				normalizarTextoOpcional(observacoes));
		return animalRepository.save(animal);
	}

	@Transactional
	public Animal atualizar(
			Long id,
			Long idTutor,
			Long idEspecie,
			String nome,
			String raca,
			LocalDate dataNascimento,
			BigDecimal pesoKg,
			String restricoesAlimentares,
			String necessidadesEspeciais,
			String medicamentos,
			String instrucoesCuidado,
			String observacoes) {
		Animal animal = buscarDoTutor(id, idTutor);
		Especie especie = buscarEspecieAtiva(idEspecie);
		animal.atualizarDados(
				especie,
				nome.trim(),
				normalizarTextoOpcional(raca),
				dataNascimento,
				pesoKg,
				normalizarTextoOpcional(restricoesAlimentares),
				normalizarTextoOpcional(necessidadesEspeciais),
				normalizarTextoOpcional(medicamentos),
				normalizarTextoOpcional(instrucoesCuidado),
				normalizarTextoOpcional(observacoes));
		return animal;
	}

	@Transactional
	public Animal alterarAtivacao(Long id, Long idTutor, boolean ativo) {
		Animal animal = buscarDoTutor(id, idTutor);
		animal.alterarAtivacao(ativo);
		return animal;
	}

	private Usuario buscarTutorAtivo(Long idTutor) {
		return usuarioRepository.findByIdAndAtivoTrue(idTutor)
				.filter(usuario -> usuario.getPerfil() == PerfilUsuario.TUTOR)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o tutor", idTutor));
	}

	private Especie buscarEspecieAtiva(Long idEspecie) {
		return especieRepository.findByIdAndAtivoTrue(idEspecie)
				.orElseThrow(() -> new RecursoNaoEncontradoException("a espécie", idEspecie));
	}

	private String normalizarTextoOpcional(String texto) {
		return texto == null || texto.isBlank() ? null : texto.trim();
	}
}
