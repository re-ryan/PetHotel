package db.migration;

import java.sql.Statement;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

public class V4__renomear_sequencia_anfitriao extends BaseJavaMigration {

	@Override
	public void migrate(Context context) throws Exception {
		String banco = context.getConnection().getMetaData().getDatabaseProductName();

		if (!"PostgreSQL".equals(banco)) {
			return;
		}

		try (Statement statement = context.getConnection().createStatement()) {
			statement.execute("ALTER SEQUENCE IF EXISTS tb_prestadores_id_prestador_seq "
					+ "RENAME TO tb_anfitrioes_id_anfitriao_seq");
		}
	}
}
