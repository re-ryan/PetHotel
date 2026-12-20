package br.edu.infnet.pethotel.api.catalogo;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import br.edu.infnet.pethotel.api.anuncio.EspecieAceitaResponse;
import br.edu.infnet.pethotel.api.anuncio.FotoAnuncioResponse;
import br.edu.infnet.pethotel.modelo.Anuncio;
import br.edu.infnet.pethotel.modelo.Especie;
import br.edu.infnet.pethotel.modelo.TipoServico;

public record CatalogoAnuncioResponse(
		Long id,
		String nome,
		String descricao,
		TipoServico tipoServico,
		String cidade,
		String estado,
		int capacidadeMaxima,
		BigDecimal valorDiaria,
		boolean disponivel,
		String nomeAnfitriao,
		List<EspecieAceitaResponse> especiesAceitas,
		List<FotoAnuncioResponse> fotos) {

	public static CatalogoAnuncioResponse de(
			Anuncio anuncio,
			List<FotoAnuncioResponse> fotos) {
		List<EspecieAceitaResponse> especies = anuncio.getEspeciesAceitas()
				.stream()
				.sorted(Comparator.comparing(Especie::getNome, String.CASE_INSENSITIVE_ORDER))
				.map(EspecieAceitaResponse::de)
				.toList();
		return new CatalogoAnuncioResponse(
				anuncio.getId(),
				anuncio.getNome(),
				anuncio.getDescricao(),
				anuncio.getTipoServico(),
				anuncio.getCidade(),
				anuncio.getEstado(),
				anuncio.getCapacidadeMaxima(),
				anuncio.getValorDiaria(),
				anuncio.isDisponivel(),
				anuncio.getAnfitriao().getNomePublico(),
				especies,
				fotos);
	}
}
