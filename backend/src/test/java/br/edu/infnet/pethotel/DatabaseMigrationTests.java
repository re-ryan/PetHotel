package br.edu.infnet.pethotel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
class DatabaseMigrationTests {

	private static final Set<String> TABELAS_MVP = Set.of(
			"tb_usuarios",
			"tb_anfitrioes",
			"tb_especies",
			"tb_animais",
			"tb_anuncios",
			"tb_anuncio_especies",
			"tb_anuncio_fotos",
			"tb_reservas",
			"tb_reserva_animais",
			"tb_tokens_revogados",
			"tb_recuperacoes_senha");
	private static final Set<String> INDICES_MVP = Set.of(
			"ix_animais_tutor",
			"ix_animais_especie",
			"ix_anuncios_anfitriao",
			"ix_anuncios_localizacao",
			"ix_anuncio_especies_especie",
			"ix_anuncio_fotos_anuncio",
			"ix_reservas_tutor",
			"ix_reservas_anuncio_periodo",
			"ix_reservas_anuncio_status",
			"ix_reserva_animais_animal",
			"ix_tokens_revogados_expiracao",
			"ix_tokens_revogados_usuario",
			"ix_recuperacoes_senha_usuario",
			"ix_recuperacoes_senha_expiracao");
	private static final Set<String> IDENTIFICADORES_MVP = Set.of(
			"id_usuario",
			"id_anfitriao",
			"id_especie",
			"id_animal",
			"id_anuncio",
			"id_foto",
			"id_reserva",
			"id_tutor",
			"id_token_revogado",
			"id_recuperacao_senha");

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void deveAplicarAsOitoMigracoesDoFlyway() {
		Integer quantidade = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM tb_flyway_schema_history WHERE version IS NOT NULL AND success = TRUE",
				Integer.class);

		assertEquals(8, quantidade);
	}

	@Test
	void deveCriarAsTabelasDoMvp() {
		List<String> tabelasCriadas = jdbcTemplate.queryForList(
				"SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'",
				String.class);

		assertTrue(tabelasCriadas.containsAll(TABELAS_MVP));
		assertTrue(tabelasCriadas.stream().allMatch(nome -> nome.startsWith("tb_")));
		assertFalse(tabelasCriadas.contains("tb_prestadores"));
	}

	@Test
	void deveNomearIndicesEConstraintsConformeAConvencao() {
		List<String> indicesCriados = jdbcTemplate.queryForList(
				"SELECT index_name FROM information_schema.indexes "
						+ "WHERE index_schema = 'public' AND index_name LIKE 'ix_%'",
				String.class);
		List<String> constraintsCriadas = jdbcTemplate.queryForList(
				"SELECT constraint_name FROM information_schema.table_constraints "
						+ "WHERE constraint_schema = 'public' AND table_name <> 'tb_flyway_schema_history'",
				String.class);

		assertTrue(indicesCriados.containsAll(INDICES_MVP));
		assertTrue(indicesCriados.stream().noneMatch(nome -> nome.contains("prestador")));
		assertTrue(constraintsCriadas.stream().allMatch(nome ->
				nome.startsWith("pk_")
						|| nome.startsWith("fk_")
						|| nome.startsWith("uk_")
						|| nome.startsWith("ck_")));
	}

	@Test
	void deveNomearColunasIdentificadorasComPrefixoId() {
		List<String> colunas = jdbcTemplate.queryForList(
				"SELECT column_name FROM information_schema.columns WHERE table_schema = 'public'",
				String.class);

		assertTrue(colunas.containsAll(IDENTIFICADORES_MVP));
		assertTrue(colunas.stream().noneMatch(nome -> nome.equals("id") || nome.endsWith("_id")));
		assertFalse(colunas.contains("id_prestador"));
	}

	@Test
	void deveInserirAsEspeciesIniciais() {
		Integer quantidade = jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM tb_especies WHERE nome IN ('Cão', 'Gato')",
				Integer.class);

		assertEquals(2, quantidade);
	}
}
