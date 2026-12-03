package br.edu.unoesc.ebrick.entities.painel;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.auth.entities.Usuario;
import br.edu.unoesc.ebrick.entities.compras.Compra;
import br.edu.unoesc.ebrick.entities.compras.ComprasRepository;
import br.edu.unoesc.ebrick.entities.vendas.Venda;
import br.edu.unoesc.ebrick.entities.vendas.VendasRepository;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.sql.SqlConnection;

/**
 * Monta os dados da tela inicial conforme as abas que o usuário pode ver.
 */
public final class PainelRepository {
	private static final PainelRepository instancia = new PainelRepository();

	/**
	 * Devolve a instância.
	 *
	 * @return instância do repositório
	 */
	public static PainelRepository getInstancia() {
		return instancia;
	}

	private PainelRepository() {}

	private static final int ITENS_POR_BLOCO = 8;

	/**
	 * Monta o json de resumo do painel.
	 *
	 * @param usuario usuário logado
	 * @return json com os blocos liberados
	 * @throws SQLException se falhar no banco
	 */
	public JSONObject resumo(Usuario usuario) throws SQLException {
		Json json = Json.objeto();
		try (Connection conn = SqlConnection.getConnection()) {
			json.com("reposicao", usuario.podeAcessar(Aba.ESTOQUE) ? reposicao(conn) : null);
			json.com("vendas", usuario.podeAcessar(Aba.VENDAS) ? vendas(conn) : null);
			json.com("compras", usuario.podeAcessar(Aba.COMPRAS) ? compras(conn) : null);
		}
		return json.fim();
	}

	private static JSONObject reposicao(Connection conn) throws SQLException {
		String sql = """
				SELECT e.id_produto, e.codigo, e.produto, e.unidade, e.qtd_estoque, e.estoque_minimo,
				       COUNT(*) OVER () AS total
				FROM vw_estoque e
				WHERE e.ativo AND e.abaixo_minimo
				ORDER BY CASE WHEN e.estoque_minimo > 0 THEN e.qtd_estoque / e.estoque_minimo ELSE 0 END,
				         e.produto
				LIMIT ?
				""";
		List<JSONObject> itens = new ArrayList<>();
		long total = 0;
		try (PreparedStatement st = conn.prepareStatement(sql)) {
			st.setInt(1, ITENS_POR_BLOCO);
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) {
					total = rs.getLong("total");
					itens.add(Json.objeto()
							.com("id", rs.getLong("id_produto"))
							.com("codigo", rs.getString("codigo"))
							.com("nome", rs.getString("produto"))
							.com("unidade", Json.objeto().com("sigla", rs.getString("unidade")).fim())
							.com("qtd_estoque", rs.getBigDecimal("qtd_estoque"))
							.com("estoque_minimo", rs.getBigDecimal("estoque_minimo"))
							.fim());
				}
			}
		}
		return Json.objeto().com("total", total).com("itens", itens).fim();
	}

	private static JSONObject vendas(Connection conn) throws SQLException {
		String sql = """
				SELECT
				    (SELECT COUNT(*) FROM venda WHERE status = 'ABERTA') AS abertas,
				    (SELECT COALESCE(SUM(saldo_aberto), 0) FROM vw_pagamentos_por_venda WHERE status = 'ABERTA') AS a_receber,
				    (SELECT COALESCE(SUM(pg.valor), 0)
				     FROM pagamento pg
				     JOIN venda v ON v.id_venda = pg.id_venda
				     WHERE v.status <> 'CANCELADA'
				       AND pg.data_pagamento >= date_trunc('month', CURRENT_DATE)) AS recebido_mes
				""";
		Json json = Json.objeto();
		try (PreparedStatement st = conn.prepareStatement(sql); ResultSet rs = st.executeQuery()) {
			rs.next();
			json.com("abertas", rs.getLong("abertas"))
					.com("a_receber", rs.getBigDecimal("a_receber"))
					.com("recebido_mes", rs.getBigDecimal("recebido_mes"));
		}
		List<Venda> lista = VendasRepository.getInstancia().listar("", Venda.ABERTA, "antigas", 0, ITENS_POR_BLOCO);
		return json.com("lista", lista).fim();
	}

	private static JSONObject compras(Connection conn) throws SQLException {
		String sql = "SELECT COUNT(*) AS abertas, COALESCE(SUM(total_compra), 0) AS valor FROM vw_compras WHERE status = 'ABERTA'";
		Json json = Json.objeto();
		try (PreparedStatement st = conn.prepareStatement(sql); ResultSet rs = st.executeQuery()) {
			rs.next();
			json.com("abertas", rs.getLong("abertas")).com("valor", rs.getBigDecimal("valor"));
		}
		List<Compra> lista = ComprasRepository.getInstancia().listar("", Compra.ABERTA, "antigas", 0, ITENS_POR_BLOCO);
		return json.com("lista", lista).fim();
	}
}