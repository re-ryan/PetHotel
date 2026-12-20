package br.edu.infnet.pethotel.api.anuncio;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

import br.edu.infnet.pethotel.modelo.Anuncio;
import br.edu.infnet.pethotel.modelo.Especie;
import br.edu.infnet.pethotel.modelo.TipoServico;

public record AnuncioResponse(
		Long id,
		String nome,
		String descricao,
		TipoServico tipoServico,
		String cidade,
		String estado,
		int capacidadeMaxima,
		BigDecimal valorDiaria,
		boolean disponivel,
		boolean ativo,
		List<EspecieAceitaResponse> especiesAceitas,
		List<FotoAnuncioResponse> fotos,
		LocalDateTime criadoEm,
		LocalDateTime atualizadoEm) {

	public static AnuncioResponse de(Anuncio anuncio) {
		return de(anuncio, List.of());
	}

	public static AnuncioResponse de(Anuncio anuncio, List<FotoAnuncioResponse> fotos) {
		List<EspecieAceitaResponse> especies = anuncio.getEspeciesAceitas()
				.stream()
				.sorted(Comparator.comparing(Especie::getNome, String.CASE_INSENSITIVE_ORDER))
				.map(EspecieAceitaResponse::de)
				.toList();
		return new AnuncioResponse(
				anuncio.getId(),
				anuncio.getNome(),
				anuncio.getDescricao(),
				anuncio.getTipoServico(),
				anuncio.getCidade(),
				anuncio.getEstado(),
				anuncio.getCapacidadeMaxima(),
				anuncio.getValorDiaria(),
				anuncio.isDisponivel(),
				anuncio.isAtivo(),
				especies,
				fotos,
				anuncio.getCriadoEm(),
				anuncio.getAtualizadoEm());
	}
}
