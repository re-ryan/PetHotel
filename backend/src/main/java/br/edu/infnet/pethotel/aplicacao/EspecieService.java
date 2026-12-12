package br.edu.infnet.pethotel.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.infnet.pethotel.aplicacao.excecao.RecursoNaoEncontradoException;
import br.edu.infnet.pethotel.modelo.Especie;
import br.edu.infnet.pethotel.repositorio.EspecieRepository;

@Service
public class EspecieService {

	private final EspecieRepository especieRepository;

	public EspecieService(EspecieRepository especieRepository) {
		this.especieRepository = especieRepository;
	}

	@Transactional(readOnly = true)
	public List<Especie> listarAtivas() {
		return especieRepository.findByAtivoTrueOrderByNomeAsc();
	}

	@Transactional(readOnly = true)
	public Especie buscarAtivaPorId(Long id) {
		return especieRepository.findByIdAndAtivoTrue(id)
				.orElseThrow(() -> new RecursoNaoEncontradoException("a espécie", id));
	}
}
