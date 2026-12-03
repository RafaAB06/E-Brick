package br.edu.unoesc.ebrick.entities.vendas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.estoque.Estoque;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.sql.Sql;
import br.edu.unoesc.ebrick.sql.SqlConnection;
import br.edu.unoesc.ebrick.sql.Transacao;

/**
 * Repositório de vendas para consulta, abertura, pagamento, finalização e cancelamento.
 */
public final class VendasRepository {
	private static final VendasRepository instancia = new VendasRepository();

	private VendasRepository() {}

	/**
	 * Retorna a instância singleton do repositório de vendas.
	 *
	 * @return instância de {@link VendasRepository}
	 */
	public static VendasRepository getInstancia() {
		return instancia;
	}

	/**
	 * Consulta base de vendas com totais calculados e subtotal arredondado em duas casas.
	 */
	private static final String SELECT = """
			SELECT v.id_venda, v.id_cliente, c.nome AS cliente, c.tipo_pessoa, c.documento,
			       u.login AS usuario, v.data_venda, v.status, v.desconto,
			       ROUND(COALESCE(t.subtotal, 0), 2)              AS subtotal,
			       ROUND(COALESCE(t.subtotal, 0), 2) - v.desconto AS total,
			       COALESCE(pg.pago, 0)                 AS total_pago,
			       COALESCE(t.qtd_itens, 0)             AS qtd_itens
			FROM venda v
			JOIN usuario u ON u.id = v.id_usuario
			LEFT JOIN vw_clientes_completo c ON c.id = v.id_cliente
			LEFT JOIN LATERAL (
			    SELECT SUM((iv.quantidade * iv.valor_unitario) - iv.desconto) AS subtotal,
			           COUNT(*) AS qtd_itens
			    FROM item_venda iv
			    WHERE iv.id_venda = v.id_venda
			) t ON TRUE
			LEFT JOIN LATERAL (
			    SELECT SUM(p.valor) AS pago
			    FROM pagamento p
			    WHERE p.id_venda = v.id_venda
			) pg ON TRUE
			""";

	private static final String BUSCA = """
			 AND (v.id_venda = ?
			      OR c.nome ILIKE ? ESCAPE '\\'
			      OR (? <> '' AND c.documento LIKE ?))""";

	private static final Map<String, String> ORDENS = Map.of(
			"data", "v.data_venda DESC, v.id_venda DESC",
			"antigas", "v.data_venda, v.id_venda",
			"status", "CASE v.status WHEN 'ABERTA' THEN 0 WHEN 'FINALIZADA' THEN 1 ELSE 2 END, v.data_venda DESC",
			"cliente", "c.nome NULLS LAST, v.data_venda DESC",
			"valor", "total DESC, v.data_venda DESC");

	private static final Set<String> SITUACOES = Set.of(Venda.ABERTA, Venda.FINALIZADA, Venda.CANCELADA);

	/**
	 * Lista vendas filtradas por status e termo de busca, ordenadas e paginadas.
	 *
	 * @param pesquisa filtro por número da venda, nome ou documento do cliente
	 * @param status situação da venda a filtrar, ou vazio/inválido para todas
	 * @param ordem chave de ordenação
	 * @param inicio índice inicial da paginação
	 * @param qtd quantidade máxima de registros
	 * @return lista de vendas encontradas
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	public List<Venda> listar(String pesquisa, String status, String ordem, int inicio, int qtd) throws SQLException {
		StringBuilder sql = new StringBuilder(SELECT).append(" WHERE TRUE");
		boolean filtrarStatus = SITUACOES.contains(status);
		if (filtrarStatus) sql.append(" AND v.status = ?");
		if (!pesquisa.isBlank()) sql.append(" ").append(BUSCA);
		sql.append(" ORDER BY ").append(Sql.ordem(ordem, ORDENS, ORDENS.get("data")));
		sql.append(" LIMIT ? OFFSET ?");

		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql.toString())) {
			int i = 1;
			if (filtrarStatus) st.setString(i++, status);
			if (!pesquisa.isBlank()) {
				String digitos = Sql.contemDigitos(pesquisa);
				st.setLong(i++, Sql.numero(pesquisa));
				st.setString(i++, Sql.contem(pesquisa));
				st.setString(i++, digitos);
				st.setString(i++, digitos);
			}
			st.setInt(i++, Sql.limitar(qtd));
			st.setInt(i, Sql.inicio(inicio));

			List<Venda> vendas = new ArrayList<>();
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) vendas.add(VendasFactory.fromResultSet(rs));
			}
			return vendas;
		}
	}

	/**
	 * Busca uma venda pelo identificador com seus itens e pagamentos.
	 *
	 * @param id identificador da venda
	 * @return venda detalhada
	 * @throws SQLException se ocorrer erro de banco de dados
	 * @throws ErroRequisicao se a venda não existir
	 */
	public Venda obter(long id) throws SQLException {
		try (Connection conn = SqlConnection.getConnection()) {
			return obter(conn, id);
		}
	}

	/**
	 * Carrega uma venda, seus itens e seus pagamentos usando uma conexão existente.
	 *
	 * @param conn conexão JDBC ativa
	 * @param id identificador da venda
	 * @return venda detalhada
	 * @throws SQLException se ocorrer erro de banco de dados
	 * @throws ErroRequisicao se a venda não existir
	 */
	private static Venda obter(Connection conn, long id) throws SQLException {
		Venda venda;
		try (PreparedStatement st = conn.prepareStatement(SELECT + " WHERE v.id_venda = ?")) {
			st.setLong(1, id);
			try (ResultSet rs = st.executeQuery()) {
				if (!rs.next()) throw ErroRequisicao.naoEncontrado("Venda nº " + id + " não encontrada.");
				venda = VendasFactory.fromResultSet(rs);
			}
		}

		List<ItemVenda> itens = new ArrayList<>();
		String sqlItens = """
				SELECT iv.id_produto, p.codigo, p.nome AS produto, um.sigla AS unidade,
				       iv.quantidade, iv.valor_unitario, iv.desconto,
				       (iv.quantidade * iv.valor_unitario) - iv.desconto AS subtotal
				FROM item_venda iv
				JOIN produto p         ON p.id_produto = iv.id_produto
				JOIN unidade_medida um ON um.id_unidade = p.id_unidade
				WHERE iv.id_venda = ?
				ORDER BY p.nome
				""";
		try (PreparedStatement st = conn.prepareStatement(sqlItens)) {
			st.setLong(1, id);
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) itens.add(VendasFactory.itemFromResultSet(rs));
			}
		}

		List<Pagamento> pagamentos = new ArrayList<>();
		try (PreparedStatement st = conn.prepareStatement(
				"SELECT id_pagamento, forma_pagamento, valor, data_pagamento FROM pagamento WHERE id_venda = ? ORDER BY data_pagamento, id_pagamento")) {
			st.setLong(1, id);
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) pagamentos.add(VendasFactory.pagamentoFromResultSet(rs));
			}
		}
		return venda.comDetalhes(itens, pagamentos);
	}

	/**
	 * Cria uma venda em aberto validando cliente, estoque e preços atuais dos produtos.
	 *
	 * @param idCliente identificador do cliente, ou {@code null} para venda sem cliente
	 * @param idUsuario identificador do usuário que registra a venda
	 * @param desconto valor de desconto aplicado à venda
	 * @param itens itens da venda
	 * @return identificador da venda criada
	 * @throws SQLException se ocorrer erro de banco de dados
	 * @throws ErroRequisicao se cliente, produto, estoque ou desconto forem inválidos
	 */
	public long criar(Long idCliente, long idUsuario, BigDecimal desconto, List<ItemVenda> itens) throws SQLException {
		return Transacao.executar(conn -> {
			if (idCliente != null) validarCliente(conn, idCliente);

			List<Long> ids = new ArrayList<>();
			for (ItemVenda item : itens) ids.add(item.getIdProduto());
			Estoque.travar(conn, ids);

			List<BigDecimal> precos = new ArrayList<>();
			BigDecimal subtotal = BigDecimal.ZERO;
			String sql = """
					SELECT p.nome, p.preco_venda, p.ativo, e.qtd_estoque, e.unidade
					FROM produto p
					JOIN vw_estoque e ON e.id_produto = p.id_produto
					WHERE p.id_produto = ?
					""";
			try (PreparedStatement st = conn.prepareStatement(sql)) {
				for (ItemVenda item : itens) {
					st.setLong(1, item.getIdProduto());
					try (ResultSet rs = st.executeQuery()) {
						if (!rs.next()) throw ErroRequisicao.invalido("Um dos produtos não existe mais. Atualize a página.");
						String nome = rs.getString("nome");
						if (!rs.getBoolean("ativo")) throw ErroRequisicao.invalido(nome + " está inativo e não pode ser vendido.");

						BigDecimal emEstoque = rs.getBigDecimal("qtd_estoque");
						if (emEstoque.compareTo(item.getQuantidade()) < 0) {
							throw ErroRequisicao.conflito(String.format("Estoque insuficiente de %s: há %s %s.",
									nome, formatar(emEstoque.max(BigDecimal.ZERO)), rs.getString("unidade")));
						}
						BigDecimal preco = rs.getBigDecimal("preco_venda");
						precos.add(preco);
						subtotal = subtotal.add(item.getQuantidade().multiply(preco));
					}
				}
			}

			subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
			if (desconto.compareTo(subtotal) > 0) {
				throw ErroRequisicao.invalido("O desconto não pode ser maior que o total dos produtos.");
			}

			long idVenda;
			try (PreparedStatement st = conn.prepareStatement(
					"INSERT INTO venda (id_cliente, id_usuario, desconto) VALUES (?, ?, ?) RETURNING id_venda")) {
				Sql.setLong(st, 1, idCliente);
				st.setLong(2, idUsuario);
				st.setBigDecimal(3, desconto);
				try (ResultSet rs = st.executeQuery()) {
					rs.next();
					idVenda = rs.getLong(1);
				}
			}

			try (PreparedStatement st = conn.prepareStatement(
					"INSERT INTO item_venda (id_venda, id_produto, quantidade, valor_unitario) VALUES (?, ?, ?, ?)")) {
				for (int i = 0; i < itens.size(); i++) {
					st.setLong(1, idVenda);
					st.setLong(2, itens.get(i).getIdProduto());
					st.setBigDecimal(3, itens.get(i).getQuantidade());
					st.setBigDecimal(4, precos.get(i));
					st.addBatch();
				}
				st.executeBatch();
			}
			return idVenda;
		});
	}

	/**
	 * Registra um pagamento na venda e a finaliza via {@code sp_finalizar_venda} quando quitada.
	 *
	 * @param idVenda identificador da venda
	 * @param forma forma de pagamento
	 * @param valor valor pago
	 * @return JSON com {@code status} e {@code saldo} atualizados da venda
	 * @throws SQLException se ocorrer erro de banco de dados
	 * @throws ErroRequisicao se a venda não existir, já estiver encerrada ou o valor for inválido
	 */
	public JSONObject pagar(long idVenda, String forma, BigDecimal valor) throws SQLException {
		return Transacao.executar(conn -> {
			String status;
			try (PreparedStatement st = conn.prepareStatement("SELECT status FROM venda WHERE id_venda = ? FOR UPDATE")) {
				st.setLong(1, idVenda);
				try (ResultSet rs = st.executeQuery()) {
					if (!rs.next()) throw ErroRequisicao.naoEncontrado("Venda nº " + idVenda + " não encontrada.");
					status = rs.getString(1);
				}
			}
			if (Venda.FINALIZADA.equals(status)) throw ErroRequisicao.conflito("Esta venda já está paga.");
			if (Venda.CANCELADA.equals(status)) throw ErroRequisicao.conflito("Esta venda foi cancelada e não recebe pagamentos.");

			Venda venda = obter(conn, idVenda);
			BigDecimal saldo = venda.getSaldo();

			if (saldo.signum() > 0) {
				if (valor == null || valor.signum() <= 0) throw ErroRequisicao.invalido("Informe um valor maior que zero.");
				if (valor.compareTo(saldo) > 0) {
					throw ErroRequisicao.invalido("O valor passa do que falta pagar (" + dinheiro(saldo) + ").");
				}
				try (PreparedStatement st = conn.prepareStatement(
						"INSERT INTO pagamento (id_venda, forma_pagamento, valor) VALUES (?, ?, ?)")) {
					st.setLong(1, idVenda);
					st.setString(2, forma);
					st.setBigDecimal(3, valor);
					st.executeUpdate();
				}
				saldo = saldo.subtract(valor);
			}

			if (saldo.signum() <= 0) {
				try (PreparedStatement st = conn.prepareStatement("CALL sp_finalizar_venda(?)")) {
					st.setLong(1, idVenda);
					st.execute();
				}
				status = Venda.FINALIZADA;
			}
			return Json.objeto().com("status", status).com("saldo", saldo.max(BigDecimal.ZERO)).fim();
		});
	}

	/**
	 * Cancela a venda pela procedure {@code sp_cancelar_venda}.
	 *
	 * @param idVenda identificador da venda
	 * @throws SQLException se ocorrer erro de banco de dados
	 * @throws ErroRequisicao se a venda não existir ou já estiver cancelada
	 */
	public void cancelar(long idVenda) throws SQLException {
		Transacao.executar(conn -> {
			try (PreparedStatement st = conn.prepareStatement("SELECT status FROM venda WHERE id_venda = ? FOR UPDATE")) {
				st.setLong(1, idVenda);
				try (ResultSet rs = st.executeQuery()) {
					if (!rs.next()) throw ErroRequisicao.naoEncontrado("Venda nº " + idVenda + " não encontrada.");
					if (Venda.CANCELADA.equals(rs.getString(1))) throw ErroRequisicao.conflito("Esta venda já está cancelada.");
				}
			}
			try (PreparedStatement st = conn.prepareStatement("CALL sp_cancelar_venda(?)")) {
				st.setLong(1, idVenda);
				st.execute();
			}
			return null;
		});
	}

	/**
	 * Verifica se o cliente existe e está ativo.
	 *
	 * @param conn conexão JDBC ativa
	 * @param idCliente identificador do cliente
	 * @throws SQLException se ocorrer erro de banco de dados
	 * @throws ErroRequisicao se o cliente não existir ou estiver inativo
	 */
	private static void validarCliente(Connection conn, long idCliente) throws SQLException {
		try (PreparedStatement st = conn.prepareStatement("SELECT ativo FROM cliente WHERE id = ?")) {
			st.setLong(1, idCliente);
			try (ResultSet rs = st.executeQuery()) {
				if (!rs.next()) throw ErroRequisicao.invalido("Cliente não encontrado. Escolha outro.");
				if (!rs.getBoolean(1)) throw ErroRequisicao.invalido("Este cliente está inativo. Reative-o ou escolha outro.");
			}
		}
	}

	/**
	 * Formata uma quantidade removendo zeros à direita e usando vírgula decimal.
	 *
	 * @param quantidade quantidade a formatar
	 * @return texto formatado
	 */
	private static String formatar(BigDecimal quantidade) {
		return quantidade.stripTrailingZeros().toPlainString().replace('.', ',');
	}

	/**
	 * Formata um valor monetário em reais com duas casas decimais e vírgula.
	 *
	 * @param valor valor monetário
	 * @return texto no formato {@code R$ 0,00}
	 */
	private static String dinheiro(BigDecimal valor) {
		return "R$ " + valor.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
	}
}