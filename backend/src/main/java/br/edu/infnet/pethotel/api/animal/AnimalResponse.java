package br.edu.infnet.pethotel.api.animal;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import br.edu.infnet.pethotel.modelo.Animal;

public record AnimalResponse(
		Long id,
		Long idEspecie,
		String especie,
		String nome,
		String raca,
		LocalDate dataNascimento,
		BigDecimal pesoKg,
		String restricoesAlimentares,
		String necessidadesEspeciais,
		String medicamentos,
		String instrucoesCuidado,
		String observacoes,
		boolean ativo,
		LocalDateTime criadoEm,
		LocalDateTime atualizadoEm) {

	public static AnimalResponse de(Animal animal) {
		return new AnimalResponse(
				animal.getId(),
				animal.getEspecie().getId(),
				animal.getEspecie().getNome(),
				animal.getNome(),
				animal.getRaca(),
				animal.getDataNascimento(),
				animal.getPesoKg(),
				animal.getRestricoesAlimentares(),
				animal.getNecessidadesEspeciais(),
				animal.getMedicamentos(),
				animal.getInstrucoesCuidado(),
				animal.getObservacoes(),
				animal.isAtivo(),
				animal.getCriadoEm(),
				animal.getAtualizadoEm());
	}
}
