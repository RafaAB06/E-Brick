package br.edu.unoesc.ebrick.entities.produtos;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.sql.Sql;
import br.edu.unoesc.ebrick.sql.SqlConnection;
import br.edu.unoesc.ebrick.sql.SqlErrors;

/** Acesso a produtos e categorias no banco. */
public final class ProdutoRepository {
	private static final ProdutoRepository instancia = new ProdutoRepository();

	/** Devolve a instância. */
	public static ProdutoRepository getInstancia() {
		return instancia;
	}

	private ProdutoRepository() {}

	private static final String SELECT = """
			SELECT p.id_produto, p.codigo, p.nome, p.descricao,
			       p.id_categoria, c.nome AS categoria_nome, c.descricao AS categoria_descricao,
			       p.id_unidade, um.sigla AS unidade_sigla, um.descricao AS unidade_descricao,
			       p.preco_venda, p.estoque_minimo, p.ativo,
			       e.qtd_estoque
			FROM produto p
			JOIN categoria c       ON c.id_categoria = p.id_categoria
			JOIN unidade_medida um ON um.id_unidade = p.id_unidade
			JOIN vw_estoque e      ON e.id_produto = p.id_produto
			""";

	private static final String BUSCA = """
			 AND (p.codigo ILIKE ? ESCAPE '\\' OR p.nome ILIKE ? ESCAPE '\\' OR c.nome ILIKE ? ESCAPE '\\')""";

	private static final Map<String, String> ORDENS = Map.of(
			"nome", "p.nome, p.id_produto",
			"codigo", "p.codigo",
			"categoria", "c.nome, p.nome",
			"qtd", "e.qtd_estoque DESC, p.nome",
			"preco", "p.preco_venda DESC, p.nome",
			"repor", "(p.ativo AND e.abaixo_minimo) DESC, p.nome",
			"ativo", "p.ativo DESC, p.nome");

	private static final Map<String, String> SITUACOES = Map.of(
			"ativos", " AND p.ativo",
			"inativos", " AND NOT p.ativo",
			"repor", " AND p.ativo AND e.abaixo_minimo");

	/** Lista produtos filtrados pra tela de estoque. */
	public List<Produto> listar(String pesquisa, String situacao, String ordem, int inicio, int qtd) throws SQLException {
		StringBuilder sql = new StringBuilder(SELECT).append(" WHERE TRUE");
		if (!pesquisa.isBlank()) sql.append(" ").append(BUSCA);
		sql.append(SITUACOES.getOrDefault(situacao, ""));
		sql.append(" ORDER BY ").append(Sql.ordem(ordem, ORDENS, ORDENS.get("nome")));
		sql.append(" LIMIT ? OFFSET ?");

		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql.toString())) {
			int i = 1;
			if (!pesquisa.isBlank()) {
				String padrao = Sql.contem(pesquisa);
				st.setString(i++, padrao);
				st.setString(i++, padrao);
				st.setString(i++, padrao);
			}
			st.setInt(i++, Sql.limitar(qtd));
			st.setInt(i, Sql.inicio(inicio));

			List<Produto> produtos = new ArrayList<>();
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) produtos.add(ProdutoFactory.fromResultSet(rs));
			}
			return produtos;
		}
	}

	/** Busca produtos ativos pra venda/compra, puxando código exato primeiro e último custo. */
	public List<JSONObject> selecionar(String pesquisa, int qtd) throws SQLException {
		String sql = SELECT.replace("e.qtd_estoque\n", """
				e.qtd_estoque,
				       (SELECT ic.valor_unitario
				        FROM item_compra ic
				        JOIN compra co ON co.id_compra = ic.id_compra
				        WHERE ic.id_produto = p.id_produto AND co.status <> 'CANCELADA'
				        ORDER BY co.data_compra DESC, ic.id_item_compra DESC
				        LIMIT 1) AS ultimo_custo
				""")
				+ " WHERE p.ativo " + (pesquisa.isBlank() ? "" : BUSCA)
				+ " ORDER BY (LOWER(p.codigo) = LOWER(?)) DESC, p.nome LIMIT ?";

		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql)) {
			int i = 1;
			if (!pesquisa.isBlank()) {
				String padrao = Sql.contem(pesquisa);
				st.setString(i++, padrao);
				st.setString(i++, padrao);
				st.setString(i++, padrao);
			}
			st.setString(i++, pesquisa.trim());
			st.setInt(i, Math.min(Math.max(qtd, 1), 50));

			List<JSONObject> produtos = new ArrayList<>();
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) {
					JSONObject json = ProdutoFactory.fromResultSet(rs).toJsonObject();
					json.put("ultimo_custo", rs.getBigDecimal("ultimo_custo") == null ? JSONObject.NULL : rs.getBigDecimal("ultimo_custo"));
					produtos.add(json);
				}
			}
			return produtos;
		}
	}

	/** Insere um produto e devolve o id. */
	public long inserir(Produto produto) throws SQLException {
		String sql = """
				INSERT INTO produto (codigo, nome, descricao, id_categoria, id_unidade, preco_venda, estoque_minimo, ativo)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?)
				RETURNING id_produto
				""";
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql)) {
			preencher(st, produto);
			try (ResultSet rs = st.executeQuery()) {
				rs.next();
				return rs.getLong(1);
			}
		} catch (SQLException e) {
			throw categoriaOuUnidadeInvalida(e);
		}
	}

	/** Atualiza um produto existente. */
	public void atualizar(Produto produto) throws SQLException {
		String sql = """
				UPDATE produto
				SET codigo = ?, nome = ?, descricao = ?, id_categoria = ?, id_unidade = ?,
				    preco_venda = ?, estoque_minimo = ?, ativo = ?
				WHERE id_produto = ?
				""";
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql)) {
			preencher(st, produto);
			st.setLong(9, produto.getId());
			if (st.executeUpdate() == 0) throw ErroRequisicao.naoEncontrado("Produto não encontrado. Atualize a página.");
		} catch (SQLException e) {
			throw categoriaOuUnidadeInvalida(e);
		}
	}

	/** Exclui o produto se não tiver em compra ou venda. */
	public void excluir(long id) throws SQLException {
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement("DELETE FROM produto WHERE id_produto = ?")) {
			st.setLong(1, id);
			if (st.executeUpdate() == 0) throw ErroRequisicao.naoEncontrado("Produto não encontrado. Atualize a página.");
		} catch (SQLException e) {
			if (SqlErrors.emUso(e)) {
				throw ErroRequisicao.conflito("Este produto já aparece em compras ou vendas e não pode ser excluído. "
						+ "Desative-o para tirá-lo de uso.");
			}
			throw e;
		}
	}

	/** Lista as categorias em ordem de nome. */
	public List<Categoria> getCategorias() throws SQLException {
		List<Categoria> categorias = new ArrayList<>();
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement("SELECT id_categoria, nome, descricao FROM categoria ORDER BY nome");
				ResultSet rs = st.executeQuery()) {
			while (rs.next()) {
				categorias.add(new Categoria(rs.getLong(1), rs.getString(2), rs.getString(3)));
			}
		}
		return categorias;
	}

	/** Lista as unidades de medida em ordem de descrição. */
	public List<UnidadeMedida> getUnidadesMedida() throws SQLException {
		List<UnidadeMedida> unidades = new ArrayList<>();
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement("SELECT id_unidade, sigla, descricao FROM unidade_medida ORDER BY descricao");
				ResultSet rs = st.executeQuery()) {
			while (rs.next()) {
				unidades.add(new UnidadeMedida(rs.getLong(1), rs.getString(2), rs.getString(3)));
			}
		}
		return unidades;
	}

	/** Lista categorias junto com quantos produtos cada uma tem. */
	public List<JSONObject> listarCategorias() throws SQLException {
		String sql = """
				SELECT c.id_categoria, c.nome, c.descricao, COUNT(p.id_produto) AS qtd_produtos
				FROM categoria c
				LEFT JOIN produto p ON p.id_categoria = c.id_categoria
				GROUP BY c.id_categoria, c.nome, c.descricao
				ORDER BY c.nome
				""";
		List<JSONObject> categorias = new ArrayList<>();
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql);
				ResultSet rs = st.executeQuery()) {
			while (rs.next()) {
				JSONObject json = new Categoria(rs.getLong(1), rs.getString(2), rs.getString(3)).toJsonObject();
				json.put("qtd_produtos", rs.getLong(4));
				categorias.add(json);
			}
		}
		return categorias;
	}

	/** Insere uma categoria e devolve o id. */
	public long inserirCategoria(Categoria categoria) throws SQLException {
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(
						"INSERT INTO categoria (nome, descricao) VALUES (?, ?) RETURNING id_categoria")) {
			st.setString(1, categoria.getNome());
			Sql.setTexto(st, 2, categoria.getDescricao());
			try (ResultSet rs = st.executeQuery()) {
				rs.next();
				return rs.getLong(1);
			}
		}
	}

	/** Atualiza uma categoria existente. */
	public void atualizarCategoria(Categoria categoria) throws SQLException {
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(
						"UPDATE categoria SET nome = ?, descricao = ? WHERE id_categoria = ?")) {
			st.setString(1, categoria.getNome());
			Sql.setTexto(st, 2, categoria.getDescricao());
			st.setLong(3, categoria.getId());
			if (st.executeUpdate() == 0) throw ErroRequisicao.naoEncontrado("Categoria não encontrada. Atualize a página.");
		}
	}

	/** Apaga a categoria se não tiver produto vinculado. */
	public void excluirCategoria(long id) throws SQLException {
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement("DELETE FROM categoria WHERE id_categoria = ?")) {
			st.setLong(1, id);
			if (st.executeUpdate() == 0) throw ErroRequisicao.naoEncontrado("Categoria não encontrada. Atualize a página.");
		} catch (SQLException e) {
			if (SqlErrors.emUso(e)) {
				throw ErroRequisicao.conflito("Esta categoria tem produtos. Mude os produtos para outra categoria antes de excluí-la.");
			}
			throw e;
		}
	}

	private static void preencher(PreparedStatement st, Produto p) throws SQLException {
		st.setString(1, p.getCodigo());
		st.setString(2, p.getNome());
		Sql.setTexto(st, 3, p.getDescricao());
		st.setLong(4, p.getCategoria().getId());
		st.setLong(5, p.getUnidade().getId());
		st.setBigDecimal(6, p.getPrecoVenda());
		st.setBigDecimal(7, p.getEstoqueMinimo());
		st.setBoolean(8, p.isAtivo());
	}

	private static SQLException categoriaOuUnidadeInvalida(SQLException e) {
		if (SqlErrors.emUso(e)) {
			throw ErroRequisicao.invalido("Categoria ou unidade de medida inválida. Atualize a página.");
		}
		return e;
	}
}