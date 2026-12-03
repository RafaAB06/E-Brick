package br.edu.unoesc.ebrick.entities.estoque;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.TreeSet;

/**
 * Regras de estoque pra venda e compra, com trava de transação pra não atropelar saldo.
 */
public final class Estoque {
	private Estoque() {}

	private static final int TRAVA_PRODUTO = 1;

	/**
	 * Trava os ids de produto em ordem crescente até o fim da transação.
	 *
	 * @param conn conexão aberta
	 * @param idsProdutos ids dos produtos pra travar
	 * @throws SQLException se der ruim no banco
	 */
	public static void travar(Connection conn, Collection<Long> idsProdutos) throws SQLException {
		try (PreparedStatement st = conn.prepareStatement("SELECT pg_advisory_xact_lock(?, ?)")) {
			for (long id : new TreeSet<>(idsProdutos)) {
				st.setInt(1, TRAVA_PRODUTO);
				st.setInt(2, Math.toIntExact(id));
				st.execute();
			}
		}
	}

	/**
	 * Busca a quantidade atual do produto no estoque.
	 *
	 * @param conn conexão aberta
	 * @param idProduto id do produto
	 * @return saldo atual, ou {@code null} se não achar
	 * @throws SQLException se der ruim no banco
	 */
	public static BigDecimal quantidade(Connection conn, long idProduto) throws SQLException {
		try (PreparedStatement st = conn.prepareStatement("SELECT qtd_estoque FROM vw_estoque WHERE id_produto = ?")) {
			st.setLong(1, idProduto);
			try (ResultSet rs = st.executeQuery()) {
				return rs.next() ? rs.getBigDecimal(1) : null;
			}
		}
	}
}