package br.edu.unoesc.ebrick.entities.clientes;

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
import br.edu.unoesc.ebrick.sql.Transacao;

/** Acesso a clientes no banco. */
public final class ClienteRepository {
	private static final ClienteRepository instancia = new ClienteRepository();

	/** Devolve a instância. */
	public static ClienteRepository getInstancia() {
		return instancia;
	}

	private ClienteRepository() {}

	private static final String SELECT = """
			SELECT id, tipo_pessoa, nome, documento, telefone, email, endereco, cidade, estado, ativo
			FROM vw_clientes_completo c
			""";

	private static final String BUSCA = """
			 AND (c.nome ILIKE ? ESCAPE '\\'
			      OR c.cidade ILIKE ? ESCAPE '\\'
			      OR c.estado ILIKE ? ESCAPE '\\'
			      OR c.email ILIKE ? ESCAPE '\\'
			      OR (? <> '' AND c.documento LIKE ?))""";

	private static final Map<String, String> ORDENS = Map.of(
			"nome", "c.nome, c.id",
			"cidade", "c.cidade NULLS LAST, c.nome",
			"estado", "c.estado NULLS LAST, c.nome",
			"pf", "c.tipo_pessoa, c.nome",
			"pj", "c.tipo_pessoa DESC, c.nome",
			"ativo", "c.ativo DESC, c.nome");

	/** Lista clientes filtrados e paginados. */
	public List<Cliente> listar(String pesquisa, String ordem, int inicio, int qtd) throws SQLException {
		return consultar(pesquisa, false, Sql.ordem(ordem, ORDENS, ORDENS.get("nome")), inicio, Sql.limitar(qtd));
	}

	/** Busca clientes ativos pra jogar numa venda. */
	public List<Cliente> selecionar(String pesquisa, int qtd) throws SQLException {
		return consultar(pesquisa, true, ORDENS.get("nome"), 0, Math.min(Math.max(qtd, 1), 50));
	}

	private List<Cliente> consultar(String pesquisa, boolean soAtivos, String ordem, int inicio, int qtd) throws SQLException {
		StringBuilder sql = new StringBuilder(SELECT).append(" WHERE TRUE");
		if (soAtivos) sql.append(" AND c.ativo");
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

			List<Cliente> clientes = new ArrayList<>();
			try (ResultSet rs = st.executeQuery()) {
				while (rs.next()) clientes.add(ClienteFactory.fromResultSet(rs));
			}
			return clientes;
		}
	}

	/** Cadastra cliente e documento pela sp_cadastrar_cliente. */
	public long inserir(Cliente cliente) throws SQLException {
		String sql = "CALL sp_cadastrar_cliente(?, ?, ?, ?, ?, ?, ?, CAST(? AS CHAR(2)), NULL)";
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql)) {
			st.setString(1, cliente.getTipoPessoa());
			st.setString(2, cliente.getNome());
			st.setString(3, cliente.getDocumento());
			Sql.setTexto(st, 4, cliente.getTelefone());
			Sql.setTexto(st, 5, cliente.getEmail());
			Sql.setTexto(st, 6, cliente.getEndereco());
			Sql.setTexto(st, 7, cliente.getCidade());
			Sql.setTexto(st, 8, cliente.getEstado());

			try (ResultSet rs = st.executeQuery()) {
				rs.next();
				return rs.getLong("p_id_cliente");
			}
		}
	}

	/** Atualiza dados e documento; não deixa trocar PF/PJ depois. */
	public void atualizar(Cliente cliente) throws SQLException {
		Transacao.executar(conn -> {
			String sql = """
					UPDATE cliente
					SET nome = ?, telefone = ?, email = ?, endereco = ?, cidade = ?, estado = ?, ativo = ?
					WHERE id = ?
					RETURNING tipo_pessoa
					""";
			String tipoAtual;
			try (PreparedStatement st = conn.prepareStatement(sql)) {
				st.setString(1, cliente.getNome());
				Sql.setTexto(st, 2, cliente.getTelefone());
				Sql.setTexto(st, 3, cliente.getEmail());
				Sql.setTexto(st, 4, cliente.getEndereco());
				Sql.setTexto(st, 5, cliente.getCidade());
				Sql.setTexto(st, 6, cliente.getEstado());
				st.setBoolean(7, cliente.isAtivo());
				st.setLong(8, cliente.getId());
				try (ResultSet rs = st.executeQuery()) {
					if (!rs.next()) throw ErroRequisicao.naoEncontrado("Cliente não encontrado. Atualize a página.");
					tipoAtual = rs.getString(1);
				}
			}

			if (!tipoAtual.equals(cliente.getTipoPessoa())) {
				throw ErroRequisicao.invalido("Não é possível trocar o tipo de pessoa de um cliente já cadastrado.");
			}

			boolean fisica = cliente instanceof PessoaFisica;
			String tabela = fisica ? "pessoa_fisica" : "pessoa_juridica";
			String coluna = fisica ? "cpf" : "cnpj";

			try (PreparedStatement st = conn.prepareStatement(
					"UPDATE " + tabela + " SET " + coluna + " = ? WHERE cliente_id = ?")) {
				st.setString(1, cliente.getDocumento());
				st.setLong(2, cliente.getId());
				if (st.executeUpdate() == 0) {
					try (PreparedStatement ins = conn.prepareStatement(
							"INSERT INTO " + tabela + " (" + coluna + ", cliente_id) VALUES (?, ?)")) {
						ins.setString(1, cliente.getDocumento());
						ins.setLong(2, cliente.getId());
						ins.executeUpdate();
					}
				}
			}
			return null;
		});
	}

	/** Apaga cliente e o registro PF/PJ; barra se tiver venda. */
	public void excluir(long id) throws SQLException {
		try {
			Transacao.executar(conn -> {
				for (String sql : new String[] {
						"DELETE FROM pessoa_fisica WHERE cliente_id = ?",
						"DELETE FROM pessoa_juridica WHERE cliente_id = ?" }) {
					try (PreparedStatement st = conn.prepareStatement(sql)) {
						st.setLong(1, id);
						st.executeUpdate();
					}
				}
				try (PreparedStatement st = conn.prepareStatement("DELETE FROM cliente WHERE id = ?")) {
					st.setLong(1, id);
					if (st.executeUpdate() == 0) throw ErroRequisicao.naoEncontrado("Cliente não encontrado. Atualize a página.");
				}
				return null;
			});
		} catch (SQLException e) {
			if (SqlErrors.emUso(e)) {
				throw ErroRequisicao.conflito("Este cliente já tem vendas e não pode ser excluído. "
						+ "Desative-o para tirá-lo das novas vendas.");
			}
			throw e;
		}
	}
}