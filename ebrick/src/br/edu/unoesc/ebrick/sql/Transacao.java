package br.edu.unoesc.ebrick.sql;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Executa um bloco em uma única transação: tudo é gravado ou nada é (RNF07).
 *
 * <pre>
 * long id = Transacao.executar(conn -&gt; { ...; return id; });
 * </pre>
 */
public final class Transacao {
	private Transacao() {}

	@FunctionalInterface
	public interface Bloco<T> {
		T executar(Connection connection) throws SQLException;
	}

	public static <T> T executar(Bloco<T> bloco) throws SQLException {
		try (Connection connection = SqlConnection.getConnection()) {
			connection.setAutoCommit(false);
			try {
				T resultado = bloco.executar(connection);
				connection.commit();
				return resultado;
			} catch (SQLException | RuntimeException e) {
				connection.rollback();
				throw e;
			}
		}
	}
}
