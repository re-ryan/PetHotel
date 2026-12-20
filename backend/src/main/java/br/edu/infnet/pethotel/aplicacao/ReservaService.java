package br.edu.infnet.pethotel.aplicacao;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.aplicacao.excecao.DisponibilidadeReservaException;
import br.edu.infnet.pethotel.aplicacao.excecao.RecursoNaoEncontradoException;
import br.edu.infnet.pethotel.aplicacao.excecao.SolicitacaoReservaInvalidaException;
import br.edu.infnet.pethotel.modelo.Animal;
import br.edu.infnet.pethotel.modelo.Anuncio;
import br.edu.infnet.pethotel.modelo.PerfilUsuario;
import br.edu.infnet.pethotel.modelo.Reserva;
import br.edu.infnet.pethotel.modelo.ReservaAnimal;
import br.edu.infnet.pethotel.modelo.StatusReserva;
import br.edu.infnet.pethotel.modelo.Usuario;
import br.edu.infnet.pethotel.repositorio.AnimalRepository;
import br.edu.infnet.pethotel.repositorio.AnuncioRepository;
import br.edu.infnet.pethotel.repositorio.ReservaAnimalRepository;
import br.edu.infnet.pethotel.repositorio.ReservaRepository;
import br.edu.infnet.pethotel.repositorio.UsuarioRepository;

@Service
public class ReservaService {

	private static final Set<StatusReserva> STATUS_QUE_OCUPAM_CAPACIDADE = EnumSet.of(
			StatusReserva.PENDENTE,
			StatusReserva.CONFIRMADA,
			StatusReserva.EM_ANDAMENTO);
	private static final BigDecimal VALOR_TOTAL_MAXIMO = new BigDecimal("9999999999.99");

	private final ReservaRepository reservaRepository;
	private final ReservaAnimalRepository reservaAnimalRepository;
	private final AnuncioRepository anuncioRepository;
	private final AnimalRepository animalRepository;
	private final UsuarioRepository usuarioRepository;

	public ReservaService(
			ReservaRepository reservaRepository,
			ReservaAnimalRepository reservaAnimalRepository,
			AnuncioRepository anuncioRepository,
			AnimalRepository animalRepository,
			UsuarioRepository usuarioRepository) {
		this.reservaRepository = reservaRepository;
		this.reservaAnimalRepository = reservaAnimalRepository;
		this.anuncioRepository = anuncioRepository;
		this.animalRepository = animalRepository;
		this.usuarioRepository = usuarioRepository;
	}

	@Transactional(readOnly = true)
	public List<Reserva> listarDoTutor(Long idTutor) {
		return reservaRepository.listarDoTutor(idTutor);
	}

	@Transactional(readOnly = true)
	public Reserva buscarDoTutor(Long id, Long idTutor) {
		return reservaRepository.buscarDoTutor(id, idTutor)
				.orElseThrow(() -> new RecursoNaoEncontradoException("a reserva", id));
	}

	@Transactional
	public Reserva solicitar(
			Long idTutor,
			Long idAnuncio,
			LocalDate dataEntrada,
			LocalDate dataSaida,
			Set<Long> idsAnimais) {
		long quantidadeDiarias = validarPeriodo(dataEntrada, dataSaida);
		Usuario tutor = buscarTutorAtivo(idTutor);
		Anuncio anuncio = buscarAnuncioAtivoParaReserva(idAnuncio);
		validarDisponibilidadeManual(anuncio);

		List<Animal> animais = buscarAnimaisAtivosDoTutor(idsAnimais, idTutor);
		validarEspeciesAceitas(anuncio, animais);
		validarSobreposicaoDosAnimais(idsAnimais, dataEntrada, dataSaida);
		validarCapacidade(anuncio, animais.size(), dataEntrada, dataSaida);

		BigDecimal valorTotal = calcularValorTotal(
				anuncio.getValorDiaria(),
				quantidadeDiarias,
				animais.size());
		Reserva reserva = reservaRepository.saveAndFlush(new Reserva(
				anuncio,
				tutor,
				dataEntrada,
				dataSaida,
				valorTotal));
		List<ReservaAnimal> animaisDaReserva = animais.stream()
				.sorted(Comparator.comparing(Animal::getNome, String.CASE_INSENSITIVE_ORDER)
						.thenComparing(Animal::getId))
				.map(animal -> reserva.adicionarAnimal(animal, anuncio.getValorDiaria()))
				.toList();
		reservaAnimalRepository.saveAllAndFlush(animaisDaReserva);
		return reserva;
	}

	private long validarPeriodo(LocalDate dataEntrada, LocalDate dataSaida) {
		if (dataEntrada == null || dataSaida == null) {
			throw new SolicitacaoReservaInvalidaException(
					"Informe as datas de entrada e saída.");
		}
		if (dataEntrada.isBefore(LocalDate.now())) {
			throw new SolicitacaoReservaInvalidaException(
					"A data de entrada não pode estar no passado.");
		}
		if (!dataSaida.isAfter(dataEntrada)) {
			throw new SolicitacaoReservaInvalidaException(
					"A data de saída deve ser posterior à data de entrada.");
		}
		return ChronoUnit.DAYS.between(dataEntrada, dataSaida);
	}

	private Usuario buscarTutorAtivo(Long idTutor) {
		return usuarioRepository.findByIdAndAtivoTrue(idTutor)
				.filter(usuario -> usuario.getPerfil() == PerfilUsuario.TUTOR)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o tutor", idTutor));
	}

	private Anuncio buscarAnuncioAtivoParaReserva(Long idAnuncio) {
		Anuncio anuncio = anuncioRepository.buscarParaReserva(idAnuncio)
				.orElseThrow(() -> new RecursoNaoEncontradoException("o anúncio", idAnuncio));
		if (!anuncio.isAtivo()
				|| !anuncio.getAnfitriao().isAtivo()
				|| !anuncio.getAnfitriao().getUsuario().isAtivo()) {
			throw new RecursoNaoEncontradoException("o anúncio", idAnuncio);
		}
		return anuncio;
	}

	private void validarDisponibilidadeManual(Anuncio anuncio) {
		if (!anuncio.isDisponivel()) {
			throw new DisponibilidadeReservaException(
					"O anúncio está temporariamente pausado para novas solicitações.");
		}
	}

	private List<Animal> buscarAnimaisAtivosDoTutor(Set<Long> idsAnimais, Long idTutor) {
		List<Animal> animais = animalRepository.buscarAtivosDoTutorParaReserva(idsAnimais, idTutor);
		if (animais.size() != idsAnimais.size()) {
			throw new SolicitacaoReservaInvalidaException(
					"Um ou mais animais não estão ativos ou não pertencem ao tutor autenticado.");
		}
		return animais;
	}

	private void validarEspeciesAceitas(Anuncio anuncio, List<Animal> animais) {
		Set<Long> idsEspeciesAceitas = anuncio.getEspeciesAceitas().stream()
				.filter(especie -> especie.isAtivo())
				.map(especie -> especie.getId())
				.collect(java.util.stream.Collectors.toSet());
		boolean possuiEspecieIncompativel = animais.stream()
				.anyMatch(animal -> !animal.getEspecie().isAtivo()
						|| !idsEspeciesAceitas.contains(animal.getEspecie().getId()));
		if (possuiEspecieIncompativel) {
			throw new SolicitacaoReservaInvalidaException(
					"Todos os animais devem pertencer a espécies aceitas pelo anúncio.");
		}
	}

	private void validarSobreposicaoDosAnimais(
			Set<Long> idsAnimais,
			LocalDate dataEntrada,
			LocalDate dataSaida) {
		if (reservaAnimalRepository.contarAnimaisComReservaSobreposta(
				idsAnimais,
				dataEntrada,
				dataSaida,
				STATUS_QUE_OCUPAM_CAPACIDADE) > 0) {
			throw new DisponibilidadeReservaException(
					"Um ou mais animais já possuem reserva no período informado.");
		}
	}

	private void validarCapacidade(
			Anuncio anuncio,
			int quantidadeSolicitada,
			LocalDate dataEntrada,
			LocalDate dataSaida) {
		long quantidadeOcupada = reservaAnimalRepository.contarAnimaisEmReservasSobrepostas(
				anuncio.getId(),
				dataEntrada,
				dataSaida,
				STATUS_QUE_OCUPAM_CAPACIDADE);
		if (quantidadeOcupada + quantidadeSolicitada > anuncio.getCapacidadeMaxima()) {
			throw new DisponibilidadeReservaException(
					"O anúncio não possui capacidade para todos os animais no período informado.");
		}
	}

	private BigDecimal calcularValorTotal(
			BigDecimal valorDiaria,
			long quantidadeDiarias,
			int quantidadeAnimais) {
		BigDecimal total = valorDiaria
				.multiply(BigDecimal.valueOf(quantidadeDiarias))
				.multiply(BigDecimal.valueOf(quantidadeAnimais));
		if (total.compareTo(VALOR_TOTAL_MAXIMO) > 0) {
			throw new SolicitacaoReservaInvalidaException(
					"O valor total da reserva ultrapassa o limite suportado.");
		}
		return total;
	}
}
