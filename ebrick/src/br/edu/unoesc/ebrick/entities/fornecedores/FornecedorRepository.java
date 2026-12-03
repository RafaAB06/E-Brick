package br.edu.unoesc.ebrick.entities.fornecedores;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.sql.Sql;
import br.edu.unoesc.ebrick.sql.SqlConnection;
import br.edu.unoesc.ebrick.sql.SqlErrors;

/**
 * Acesso a fornecedores no banco.
 */
public final class FornecedorRepository {
	private static final FornecedorRepository instancia = new FornecedorRepository();

	/**
	 * Pega a instância.
	 *
	 * @return instância do repositório
	 */
	public static FornecedorRepository getInstancia() {
		return instancia;
	}

	private FornecedorRepository() {}

	private static final String SELECT = """
			SELECT id_fornecedor, razao_social, nome_fantasia, cnpj, telefone, email,
			       endereco, cidade, estado, ativo
			FROM fornecedor f
			""";

	private static final String BUSCA = """
			 AND (f.razao_social ILIKE ? ESCAPE '\\'
			      OR f.nome_fantasia ILIKE ? ESCAPE '\\'
			      OR f.cidade ILIKE ? ESCAPE '\\'
			      OR f.estado ILIKE ? ESCAPE '\\'
			      OR (? <> '' AND regexp_replace(COALESCE(f.cnpj, ''), '\\D', '', 'g') LIKE ?))""";

	private static final Map<String, String> ORDENS = Map.of(
			"nome", "f.razao_social, f.id_fornecedor",
			"cidade", "f.cidade NULLS LAST, f.razao_social",
			"estado", "f.estado NULLS LAST, f.razao_social",
			"cnpj", "f.cnpj NULLS LAST",
			"ativo", "f.ativo DESC, f.razao_social");

	/**
	 * Lista fornecedores com filtro, ordem e paginação.
	 *
	 * @param pesquisa termo de busca
	 * @param ordem ordenação pedida
	 * @param inicio offset inicial
	 * @param qtd limite de registros
	 * @return lista de fornecedores
	 * @throws SQLException se der ruim no banco
	 */
	public List<Fornecedor> listar(String pesquisa, String ordem, int inicio, int qtd) throws SQLException {
		return consultar(pesquisa, false, Sql.ordem(ordem, ORDENS, ORDENS.get("nome")), inicio, Sql.limitar(qtd));
	}

	/**
	 * Busca fornecedores ativos pra usar na compra.
	 *
	 * @param pesquisa termo de busca
	 * @param qtd limite de registros
	 * @return fornecedores ativos
	 * @throws SQLException se der ruim no banco
	 */
	public List<Fornecedor> selecionar(String pesquisa, int qtd) throws SQLException {
		return consultar(pesquisa, true, ORDENS.get("nome"), 0, Math.min(Math.max(qtd, 1), 50));
	}

	private List<Fornecedor> consultar(String pesquisa, boolean soAtivos, String ordem, int inicio, int qtd) throws SQLException {
		StringBuilder sql = new StringBuilder(SELECT).append(" WHERE TRUE");
		if (soAtivos) sql.append(" AND f.ativo");
		if (!pesquisa.isBlank()) sql.append(" ").append(BUSCA);
		sql.append(" ORDER BY ").append(ordem).append(" LIMIT ? OFFSET ?");

		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql.toString())) {
			int i = 1;
			if (!pesquisa.isBlank()) {
				String padrao = Sql.contem(pesquisa);
				String digitos = Sql.contemDigitos(pesquisa);
				for (int n = 0; n < 4; n++) st.setString(i++, padrao);
				st.setString(i++, digitos);
				st.setString(i++, digitos);
			}
			st.setInt(i++, qtd);
			st.setInt(i, Sql.inicio(inicio));

			List<Fornecedor> fornecedores = new ArrayList<>();
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) fornecedores.add(FornecedorFactory.fromResultSet(rs));
			}
			return fornecedores;
		}
	}

	/**
	 * Atualiza os dados do fornecedor.
	 *
	 * @param fornecedor fornecedor com os dados novos
	 * @throws SQLException se der ruim no banco
	 */
	public void atualizar(Fornecedor fornecedor) throws SQLException {
		String sql = """
				UPDATE fornecedor
				SET razao_social = ?, nome_fantasia = ?, cnpj = ?, telefone = ?, email = ?,
				    endereco = ?, cidade = ?, estado = ?, ativo = ?
				WHERE id_fornecedor = ?
				""";
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql)) {
			preencher(st, fornecedor);
			st.setBoolean(9, fornecedor.isAtivo());
			st.setLong(10, fornecedor.getId());
			if (st.executeUpdate() == 0) throw ErroRequisicao.naoEncontrado("Fornecedor não encontrado. Atualize a página.");
		}
	}

	/**
	 * Insere um fornecedor e devolve o id.
	 *
	 * @param fornecedor fornecedor a salvar
	 * @return id gerado
	 * @throws SQLException se der ruim no banco
	 */
	public long inserir(Fornecedor fornecedor) throws SQLException {
		String sql = """
				INSERT INTO fornecedor (razao_social, nome_fantasia, cnpj, telefone, email, endereco, cidade, estado, ativo)
				VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
				RETURNING id_fornecedor
				""";
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql)) {
			preencher(st, fornecedor);
			st.setBoolean(9, fornecedor.isAtivo());
			try (ResultSet rs = st.executeQuery()) {
				rs.next();
				return rs.getLong(1);
			}
		}
	}

	/**
	 * Apaga o fornecedor; barra se tiver compra vinculada.
	 *
	 * @param id id do fornecedor
	 * @throws SQLException se der ruim no banco
	 */
	public void excluir(long id) throws SQLException {
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement("DELETE FROM fornecedor WHERE id_fornecedor = ?")) {
			st.setLong(1, id);
			if (st.executeUpdate() == 0) throw ErroRequisicao.naoEncontrado("Fornecedor não encontrado. Atualize a página.");
		} catch (SQLException e) {
			if (SqlErrors.emUso(e)) {
				throw ErroRequisicao.conflito("Este fornecedor já tem compras registradas e não pode ser excluído. "
						+ "Desative-o para mantê-lo no histórico.");
			}
			throw e;
		}
	}

	private static void preencher(PreparedStatement st, Fornecedor f) throws SQLException {
		st.setString(1, f.getRazaoSocial());
		Sql.setTexto(st, 2, f.getNomeFantasia());
		Sql.setTexto(st, 3, f.getCNPJ());
		Sql.setTexto(st, 4, f.getTelefone());
		Sql.setTexto(st, 5, f.getEmail());
		Sql.setTexto(st, 6, f.getEndereco());
		Sql.setTexto(st, 7, f.getCidade());
		Sql.setTexto(st, 8, f.getEstado());
	}
}