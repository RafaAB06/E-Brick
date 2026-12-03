package br.edu.unoesc.ebrick.entities.compras;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import br.edu.unoesc.ebrick.entities.estoque.Estoque;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.sql.Sql;
import br.edu.unoesc.ebrick.sql.SqlConnection;
import br.edu.unoesc.ebrick.sql.Transacao;

/**
 * Acesso a compras no banco e controle do fluxo aberta, recebida e cancelada.
 */
public final class ComprasRepository {
	private static final ComprasRepository instancia = new ComprasRepository();

	/**
	 * Pega a instância.
	 *
	 * @return instância do repositório
	 */
	public static ComprasRepository getInstancia() {
		return instancia;
	}

	private ComprasRepository() {}

	private static final int MAXIMO_OBSERVACAO = 1000;

	private static final String SELECT = """
			SELECT c.id_compra, c.id_fornecedor, f.razao_social AS fornecedor, f.nome_fantasia, f.cnpj,
			       u.login AS usuario, c.data_compra, c.status, c.observacao,
			       ROUND(COALESCE(t.total, 0), 2) AS total, COALESCE(t.qtd_itens, 0) AS qtd_itens
			FROM compra c
			JOIN fornecedor f ON f.id_fornecedor = c.id_fornecedor
			JOIN usuario u    ON u.id = c.id_usuario
			LEFT JOIN LATERAL (
			    SELECT SUM((ic.quantidade * ic.valor_unitario) - ic.desconto) AS total,
			           COUNT(*) AS qtd_itens
			    FROM item_compra ic
			    WHERE ic.id_compra = c.id_compra
			) t ON TRUE
			""";

	private static final String BUSCA = """
			 AND (c.id_compra = ?
			      OR f.razao_social ILIKE ? ESCAPE '\\'
			      OR f.nome_fantasia ILIKE ? ESCAPE '\\'
			      OR c.observacao ILIKE ? ESCAPE '\\'
			      OR (? <> '' AND regexp_replace(COALESCE(f.cnpj, ''), '\\D', '', 'g') LIKE ?))""";

	private static final Map<String, String> ORDENS = Map.of(
			"data", "c.data_compra DESC, c.id_compra DESC",
			"antigas", "c.data_compra, c.id_compra",
			"status", "CASE c.status WHEN 'ABERTA' THEN 0 WHEN 'RECEBIDA' THEN 1 ELSE 2 END, c.data_compra DESC",
			"fornecedor", "f.razao_social, c.data_compra DESC",
			"valor", "total DESC, c.data_compra DESC");

	private static final Set<String> SITUACOES = Set.of(Compra.ABERTA, Compra.RECEBIDA, Compra.CANCELADA);

	/**
	 * Lista compras filtradas por busca e status.
	 *
	 * @param pesquisa termo de busca
	 * @param status status filtrado ou vazio
	 * @param ordem ordenação escolhida
	 * @param inicio offset inicial
	 * @param qtd limite de registros
	 * @return lista de compras
	 * @throws SQLException se der ruim no banco
	 */
	public List<Compra> listar(String pesquisa, String status, String ordem, int inicio, int qtd) throws SQLException {
		StringBuilder sql = new StringBuilder(SELECT).append(" WHERE TRUE");
		boolean filtrarStatus = SITUACOES.contains(status);
		if (filtrarStatus) sql.append(" AND c.status = ?");
		if (!pesquisa.isBlank()) sql.append(" ").append(BUSCA);
		sql.append(" ORDER BY ").append(Sql.ordem(ordem, ORDENS, ORDENS.get("data")));
		sql.append(" LIMIT ? OFFSET ?");

		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql.toString())) {
			int i = 1;
			if (filtrarStatus) st.setString(i++, status);
			if (!pesquisa.isBlank()) {
				String padrao = Sql.contem(pesquisa);
				String digitos = Sql.contemDigitos(pesquisa);
				st.setLong(i++, Sql.numero(pesquisa));
				st.setString(i++, padrao);
				st.setString(i++, padrao);
				st.setString(i++, padrao);
				st.setString(i++, digitos);
				st.setString(i++, digitos);
			}
			st.setInt(i++, Sql.limitar(qtd));
			st.setInt(i, Sql.inicio(inicio));

			List<Compra> compras = new ArrayList<>();
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) compras.add(ComprasFactory.fromResultSet(rs));
			}
			return compras;
		}
	}

	/**
	 * Busca a compra completa com os itens.
	 *
	 * @param id id da compra
	 * @return compra com itens
	 * @throws SQLException se der ruim no banco
	 */
	public Compra obter(long id) throws SQLException {
		try (Connection conn = SqlConnection.getConnection()) {
			Compra compra;
			try (PreparedStatement st = conn.prepareStatement(SELECT + " WHERE c.id_compra = ?")) {
				st.setLong(1, id);
				try (ResultSet rs = st.executeQuery()) {
					if (!rs.next()) throw ErroRequisicao.naoEncontrado("Compra nº " + id + " não encontrada.");
					compra = ComprasFactory.fromResultSet(rs);
				}
			}
			return compra.comItens(itens(conn, id));
		}
	}

	private static List<ItemCompra> itens(Connection conn, long idCompra) throws SQLException {
		String sql = """
				SELECT ic.id_item_compra, ic.id_produto, p.codigo, p.nome AS produto, um.sigla AS unidade,
				       ic.quantidade, ic.valor_unitario, ic.desconto
				FROM item_compra ic
				JOIN produto p         ON p.id_produto = ic.id_produto
				JOIN unidade_medida um ON um.id_unidade = p.id_unidade
				WHERE ic.id_compra = ?
				ORDER BY p.nome
				""";
		List<ItemCompra> itens = new ArrayList<>();
		try (PreparedStatement st = conn.prepareStatement(sql)) {
			st.setLong(1, idCompra);
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) itens.add(ComprasFactory.itemFromResultSet(rs));
			}
		}
		return itens;
	}

	/**
	 * Cria uma compra aberta com os itens e devolve o id.
	 *
	 * @param idFornecedor id do fornecedor
	 * @param idUsuario id do usuário
	 * @param observacao observação opcional
	 * @param itens itens da compra
	 * @return id da compra criada
	 * @throws SQLException se der ruim no banco
	 */
	public long criar(long idFornecedor, long idUsuario, String observacao, List<ItemCompra> itens) throws SQLException {
		validarObservacao(observacao);
		return Transacao.executar(conn -> {
			validarFornecedor(conn, idFornecedor);
			validarProdutos(conn, itens);

			long idCompra;
			try (PreparedStatement st = conn.prepareStatement(
					"INSERT INTO compra (id_fornecedor, id_usuario, observacao) VALUES (?, ?, ?) RETURNING id_compra")) {
				st.setLong(1, idFornecedor);
				st.setLong(2, idUsuario);
				Sql.setTexto(st, 3, observacao);
				try (ResultSet rs = st.executeQuery()) {
					rs.next();
					idCompra = rs.getLong(1);
				}
			}
			inserirItens(conn, idCompra, itens);
			return idCompra;
		});
	}

	/**
	 * Atualiza fornecedor, observação e itens de compra ainda aberta.
	 *
	 * @param idCompra id da compra
	 * @param idFornecedor novo fornecedor
	 * @param observacao nova observação
	 * @param itens novos itens
	 * @throws SQLException se der ruim no banco
	 */
	public void atualizar(long idCompra, long idFornecedor, String observacao, List<ItemCompra> itens) throws SQLException {
		validarObservacao(observacao);
		Transacao.executar(conn -> {
			String status = travarCompra(conn, idCompra);
			if (!Compra.ABERTA.equals(status)) {
				throw ErroRequisicao.conflito("Só compras em aberto podem ser editadas. Esta compra está "
						+ nomeSituacao(status) + ".");
			}
			validarFornecedor(conn, idFornecedor);
			validarProdutos(conn, itens);

			try (PreparedStatement st = conn.prepareStatement(
					"UPDATE compra SET id_fornecedor = ?, observacao = ? WHERE id_compra = ?")) {
				st.setLong(1, idFornecedor);
				Sql.setTexto(st, 2, observacao);
				st.setLong(3, idCompra);
				st.executeUpdate();
			}
			try (PreparedStatement st = conn.prepareStatement("DELETE FROM item_compra WHERE id_compra = ?")) {
				st.setLong(1, idCompra);
				st.executeUpdate();
			}
			inserirItens(conn, idCompra, itens);
			return null;
		});
	}

	/**
	 * Marca a compra como recebida e joga os itens no estoque.
	 *
	 * @param idCompra id da compra
	 * @throws SQLException se der ruim no banco
	 */
	public void receber(long idCompra) throws SQLException {
		Transacao.executar(conn -> {
			String status = travarCompra(conn, idCompra);
			if (Compra.RECEBIDA.equals(status)) throw ErroRequisicao.conflito("Esta compra já foi recebida.");
			if (Compra.CANCELADA.equals(status)) throw ErroRequisicao.conflito("Esta compra está cancelada e não pode ser recebida.");

			try (PreparedStatement st = conn.prepareStatement("CALL sp_receber_compra(?)")) {
				st.setLong(1, idCompra);
				st.execute();
			}
			return null;
		});
	}

	/**
	 * Cancela a compra e estorna do estoque se já tinha sido recebida.
	 *
	 * @param idCompra id da compra
	 * @throws SQLException se der ruim no banco
	 */
	public void cancelar(long idCompra) throws SQLException {
		Transacao.executar(conn -> {
			String status = travarCompra(conn, idCompra);
			if (Compra.CANCELADA.equals(status)) throw ErroRequisicao.conflito("Esta compra já está cancelada.");

			if (Compra.RECEBIDA.equals(status)) {
				List<ItemCompra> itens = itens(conn, idCompra);
				List<Long> ids = new ArrayList<>();
				for (ItemCompra item : itens) ids.add(item.getIdProduto());
				Estoque.travar(conn, ids);

				for (ItemCompra item : itens) {
					BigDecimal emEstoque = Estoque.quantidade(conn, item.getIdProduto());
					if (emEstoque.compareTo(item.getQuantidade()) < 0) {
						throw ErroRequisicao.conflito(String.format(
								"Não dá para cancelar: parte de %s já foi vendida. A compra trouxe %s %s e há só %s %s em estoque.",
								item.getProduto(), formatar(item.getQuantidade()), item.getUnidade(),
								formatar(emEstoque), item.getUnidade()));
					}
				}
			}

			try (PreparedStatement st = conn.prepareStatement("UPDATE compra SET status = 'CANCELADA' WHERE id_compra = ?")) {
				st.setLong(1, idCompra);
				st.executeUpdate();
			}
			return null;
		});
	}

	private static String travarCompra(Connection conn, long idCompra) throws SQLException {
		try (PreparedStatement st = conn.prepareStatement("SELECT status FROM compra WHERE id_compra = ? FOR UPDATE")) {
			st.setLong(1, idCompra);
			try (ResultSet rs = st.executeQuery()) {
				if (!rs.next()) throw ErroRequisicao.naoEncontrado("Compra nº " + idCompra + " não encontrada.");
				return rs.getString(1);
			}
		}
	}

	private static void validarFornecedor(Connection conn, long idFornecedor) throws SQLException {
		try (PreparedStatement st = conn.prepareStatement("SELECT ativo FROM fornecedor WHERE id_fornecedor = ?")) {
			st.setLong(1, idFornecedor);
			try (ResultSet rs = st.executeQuery()) {
				if (!rs.next()) throw ErroRequisicao.invalido("Fornecedor não encontrado. Escolha outro.");
				if (!rs.getBoolean(1)) throw ErroRequisicao.invalido("Este fornecedor está inativo. Reative-o ou escolha outro.");
			}
		}
	}

	private static void validarProdutos(Connection conn, List<ItemCompra> itens) throws SQLException {
		Long[] ids = itens.stream().map(ItemCompra::getIdProduto).toArray(Long[]::new);
		Map<Long, Boolean> ativos = new HashMap<>();
		Map<Long, String> nomes = new HashMap<>();

		Array array = conn.createArrayOf("bigint", ids);
		try (PreparedStatement st = conn.prepareStatement("SELECT id_produto, nome, ativo FROM produto WHERE id_produto = ANY(?)")) {
			st.setArray(1, array);
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) {
					ativos.put(rs.getLong(1), rs.getBoolean(3));
					nomes.put(rs.getLong(1), rs.getString(2));
				}
			}
		} finally {
			array.free();
		}

		for (Long id : ids) {
			if (!ativos.containsKey(id)) throw ErroRequisicao.invalido("Um dos produtos não existe mais. Atualize a página.");
			if (!ativos.get(id)) throw ErroRequisicao.invalido(nomes.get(id) + " está inativo e não pode ser comprado.");
		}
	}

	private static void inserirItens(Connection conn, long idCompra, List<ItemCompra> itens) throws SQLException {
		String sql = "INSERT INTO item_compra (id_compra, id_produto, quantidade, valor_unitario, desconto) VALUES (?, ?, ?, ?, ?)";
		try (PreparedStatement st = conn.prepareStatement(sql)) {
			for (ItemCompra item : itens) {
				st.setLong(1, idCompra);
				st.setLong(2, item.getIdProduto());
				st.setBigDecimal(3, item.getQuantidade());
				st.setBigDecimal(4, item.getValorUnitario());
				st.setBigDecimal(5, item.getDesconto());
				st.addBatch();
			}
			st.executeBatch();
		}
	}

	private static void validarObservacao(String observacao) {
		if (observacao != null && observacao.length() > MAXIMO_OBSERVACAO) {
			throw ErroRequisicao.invalido("A observação pode ter no máximo " + MAXIMO_OBSERVACAO + " caracteres.");
		}
	}

	private static String nomeSituacao(String status) {
		return switch (status) {
			case Compra.RECEBIDA -> "recebida";
			case Compra.CANCELADA -> "cancelada";
			default -> "em aberto";
		};
	}

	private static String formatar(BigDecimal quantidade) {
		return quantidade.stripTrailingZeros().toPlainString().replace('.', ',');
	}
}