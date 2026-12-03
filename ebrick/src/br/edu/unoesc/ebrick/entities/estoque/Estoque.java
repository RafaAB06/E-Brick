package br.edu.unoesc.ebrick.entities.estoque;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.TreeSet;

/**
 * Regras de estoque compartilhadas por vendas e compras.
 *
 * O estoque é calculado pela view vw_estoque (compras recebidas menos vendas
 * abertas/finalizadas). Operações que DIMINUEM o estoque (nova venda,
 * cancelar compra já recebida) travam os produtos envolvidos até o fim da
 * transação, para duas pessoas não venderem a última unidade ao mesmo tempo.
 */
public final class Estoque {
	private Estoque() {}

	/** Classe da trava consultiva do PostgreSQL usada para produtos. */
	private static final int TRAVA_PRODUTO = 1;

	/**
	 * Trava os produtos até o commit/rollback. Sempre em ordem crescente de id,
	 * assim duas transações nunca esperam uma pela outra em ordem trocada.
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

	/** Quantidade em estoque agora (null se o produto não existe). */
	public static BigDecimal quantidade(Connection conn, long idProduto) throws SQLException {
		try (PreparedStatement st = conn.prepareStatement("SELECT qtd_estoque FROM vw_estoque WHERE id_produto = ?")) {
			st.setLong(1, idProduto);
			try (ResultSet rs = st.executeQuery()) {
				return rs.next() ? rs.getBigDecimal(1) : null;
			}
		}
	}
}
