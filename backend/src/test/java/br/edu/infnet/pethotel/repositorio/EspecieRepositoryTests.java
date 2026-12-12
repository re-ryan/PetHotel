package br.edu.infnet.pethotel.repositorio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Sort;

@SpringBootTest
class EspecieRepositoryTests {

	@Autowired
	private EspecieRepository especieRepository;

	@Test
	void deveConsultarAsEspeciesInseridasPeloFlyway() {
		List<String> especies = especieRepository.findAll(Sort.by("id"))
				.stream()
				.map(especie -> especie.getNome())
				.toList();

		assertEquals(List.of("Cão", "Gato"), especies);
	}
}
