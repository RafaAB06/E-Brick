package br.edu.unoesc.ebrick.entities.usuarios;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.sql.SqlConnection;
import br.edu.unoesc.ebrick.sql.SqlErrors;
import br.edu.unoesc.ebrick.sql.Transacao;

/**
 * Repositório de usuários e suas permissões com senhas armazenadas via bcrypt no banco.
 */
public final class UsuarioRepository {
	private static final UsuarioRepository instancia = new UsuarioRepository();

	private UsuarioRepository() {}

	/**
	 * Retorna a instância singleton do repositório de usuários.
	 *
	 * @return instância de {@link UsuarioRepository}
	 */
	public static UsuarioRepository getInstancia() {
		return instancia;
	}

	public static final int SENHA_MINIMA = 6;
	/** bcrypt só considera os primeiros 72 bytes. */
	public static final int SENHA_MAXIMA = 72;

	/**
	 * Lista usuários ordenados por login com permissões e indicador de movimentação.
	 *
	 * @return lista de objetos JSON com dados de cada usuário
	 * @throws SQLException se ocorrer erro de banco de dados
	 */
	public List<JSONObject> listar() throws SQLException {
		String sql = """
				SELECT u.id, u.login,
				       COALESCE(ARRAY_AGG(up.permissao_id ORDER BY up.permissao_id)
				                FILTER (WHERE up.permissao_id IS NOT NULL), '{}') AS permissoes,
				       EXISTS (SELECT 1 FROM venda v WHERE v.id_usuario = u.id)
				       OR EXISTS (SELECT 1 FROM compra c WHERE c.id_usuario = u.id) AS tem_movimento
				FROM usuario u
				LEFT JOIN usuario_permissao up ON up.usuario_id = u.id
				GROUP BY u.id, u.login
				ORDER BY LOWER(u.login)
				""";
		List<JSONObject> usuarios = new ArrayList<>();
		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql);
				ResultSet rs = st.executeQuery()) {
			while (rs.next()) {
				String[] permissoes = (String[]) rs.getArray("permissoes").getArray();
				usuarios.add(Json.objeto()
						.com("id", rs.getLong("id"))
						.com("login", rs.getString("login"))
						.com("permissoes", Arrays.asList(permissoes))
						.com("tem_movimento", rs.getBoolean("tem_movimento"))
						.fim());
			}
		}
		return usuarios;
	}

	/**
	 * Cria um usuário com senha criptografada e vincula suas permissões.
	 *
	 * @param login login do usuário
	 * @param senha senha em texto puro
	 * @param permissoes códigos de permissão a atribuir
	 * @return identificador do usuário criado
	 * @throws SQLException se ocorrer erro de banco de dados
	 * @throws ErroRequisicao se login, senha ou permissões forem inválidos
	 */
	public long criar(String login, String senha, Collection<String> permissoes) throws SQLException {
		validarLogin(login);
		validarSenha(senha);
		return Transacao.executar(conn -> {
			long id;
			try (PreparedStatement st = conn.prepareStatement(
					"INSERT INTO usuario (login, senha) VALUES (?, crypt(?, gen_salt('bf', 12))) RETURNING id")) {
				st.setString(1, login);
				st.setString(2, senha);
				try (ResultSet rs = st.executeQuery()) {
					rs.next();
					id = rs.getLong(1);
				}
			}
			gravarPermissoes(conn, id, permissoes);
			return id;
		});
	}

	/**
	 * Atualiza os campos não nulos do usuário (login, senha e permissões).
	 *
	 * @param id identificador do usuário
	 * @param login novo login, ou {@code null} para manter
	 * @param senha nova senha, ou {@code null} para manter
	 * @param permissoes nova coleção de permissões, ou {@code null} para manter
	 * @throws SQLException se ocorrer erro de banco de dados
	 * @throws ErroRequisicao se o usuário não existir ou algum dado for inválido
	 */
	public void atualizar(long id, String login, String senha, Collection<String> permissoes) throws SQLException {
		if (login != null) validarLogin(login);
		if (senha != null) validarSenha(senha);

		Transacao.executar(conn -> {
			try (PreparedStatement st = conn.prepareStatement("SELECT 1 FROM usuario WHERE id = ? FOR UPDATE")) {
				st.setLong(1, id);
				try (ResultSet rs = st.executeQuery()) {
					if (!rs.next()) throw ErroRequisicao.naoEncontrado("Usuário não encontrado. Atualize a página.");
				}
			}
			if (login != null) {
				try (PreparedStatement st = conn.prepareStatement("UPDATE usuario SET login = ? WHERE id = ?")) {
					st.setString(1, login);
					st.setLong(2, id);
					st.executeUpdate();
				}
			}
			if (senha != null) {
				try (PreparedStatement st = conn.prepareStatement(
						"UPDATE usuario SET senha = crypt(?, gen_salt('bf', 12)) WHERE id = ?")) {
					st.setString(1, senha);
					st.setLong(2, id);
					st.executeUpdate();
				}
			}
			if (permissoes != null) {
				try (PreparedStatement st = conn.prepareStatement("DELETE FROM usuario_permissao WHERE usuario_id = ?")) {
					st.setLong(1, id);
					st.executeUpdate();
				}
				gravarPermissoes(conn, id, permissoes);
			}
			return null;
		});
	}

	/**
	 * Exclui o usuário e suas permissões, bloqueando se houver compras ou vendas vinculadas.
	 *
	 * @param id identificador do usuário
	 * @throws SQLException se ocorrer erro de banco de dados não tratado
	 * @throws ErroRequisicao se o usuário não existir ou possuir movimentações
	 */
	public void excluir(long id) throws SQLException {
		try {
			Transacao.executar(conn -> {
				try (PreparedStatement st = conn.prepareStatement("DELETE FROM usuario_permissao WHERE usuario_id = ?")) {
					st.setLong(1, id);
					st.executeUpdate();
				}
				try (PreparedStatement st = conn.prepareStatement("DELETE FROM usuario WHERE id = ?")) {
					st.setLong(1, id);
					if (st.executeUpdate() == 0) throw ErroRequisicao.naoEncontrado("Usuário não encontrado. Atualize a página.");
				}
				return null;
			});
		} catch (SQLException e) {
			if (SqlErrors.emUso(e)) {
				throw ErroRequisicao.conflito("Este usuário já registrou compras ou vendas e não pode ser excluído. "
						+ "Tire todas as permissões dele para bloquear o acesso.");
			}
			throw e;
		}
	}

	/**
	 * Grava as permissões válidas informadas para o usuário.
	 *
	 * @param conn conexão JDBC ativa
	 * @param idUsuario identificador do usuário
	 * @param permissoes códigos de permissão
	 * @throws SQLException se ocorrer erro de banco de dados
	 * @throws ErroRequisicao se alguma permissão não existir
	 */
	private static void gravarPermissoes(Connection conn, long idUsuario, Collection<String> permissoes) throws SQLException {
		if (permissoes.isEmpty()) return;

		Array array = conn.createArrayOf("varchar", permissoes.toArray());
		try (PreparedStatement st = conn.prepareStatement("""
				INSERT INTO usuario_permissao (usuario_id, permissao_id)
				SELECT ?, p.id FROM permissao p WHERE p.id = ANY(?)
				""")) {
			st.setLong(1, idUsuario);
			st.setArray(2, array);
			if (st.executeUpdate() != permissoes.size()) {
				throw ErroRequisicao.invalido("Alguma permissão escolhida não existe. Atualize a página.");
			}
		} finally {
			array.free();
		}
	}

	/**
	 * Valida o formato e o tamanho do login.
	 *
	 * @param login login a validar
	 * @throws ErroRequisicao se o login for nulo ou não atender ao padrão permitido
	 */
	private static void validarLogin(String login) {
		if (login == null || !login.matches("^[A-Za-z0-9._-]{3,64}$")) {
			throw ErroRequisicao.invalido("O login deve ter de 3 a 64 caracteres: letras sem acento, números, ponto, hífen ou sublinhado.");
		}
	}

	/**
	 * Valida o tamanho mínimo em caracteres e máximo em bytes UTF-8 da senha.
	 *
	 * @param senha senha a validar
	 * @throws ErroRequisicao se a senha for nula, curta ou exceder 72 bytes
	 */
	private static void validarSenha(String senha) {
		if (senha == null || senha.length() < SENHA_MINIMA) {
			throw ErroRequisicao.invalido("A senha deve ter pelo menos " + SENHA_MINIMA + " caracteres.");
		}
		if (senha.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > SENHA_MAXIMA) {
			throw ErroRequisicao.invalido("A senha pode ter no máximo " + SENHA_MAXIMA + " caracteres.");
		}
	}
}