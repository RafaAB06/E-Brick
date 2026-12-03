package br.edu.unoesc.ebrick.sql;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * Roda um bloco numa transação só: se der erro, desfaz tudo.
 */
public final class Transacao {
	private Transacao() {}

	/**
	 * Bloco que recebe uma conexão aberta e devolve algum resultado.
	 *
	 * @param <T> tipo do retorno
	 */
	@FunctionalInterface
	public interface Bloco<T> {
		/**
		 * Executa a operação usando a conexão da transação.
		 *
		 * @param connection conexão aberta
		 * @return resultado do bloco
		 * @throws SQLException se der ruim no banco
		 */
		T executar(Connection connection) throws SQLException;
	}

	/**
	 * Abre conexão, executa o bloco e faz commit ou rollback.
	 *
	 * @param bloco código da transação
	 * @return retorno do bloco
	 * @param <T> tipo do retorno
	 * @throws SQLException se der ruim no banco
	 */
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