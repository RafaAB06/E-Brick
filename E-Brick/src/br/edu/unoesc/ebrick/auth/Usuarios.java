package br.edu.unoesc.ebrick.auth;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

import br.edu.unoesc.ebrick.auth.entities.Usuario;
import br.edu.unoesc.ebrick.sql.SqlConnection;

/** Autenticação pelo banco (pgcrypto/bcrypt). */
public final class Usuarios {
	private static final Usuarios instancia = new Usuarios();

	public static Usuarios getInstancia() {
		return instancia;
	}

	private Usuarios() {}

	private static final String SEM_PERMISSAO = "SEM PERMISSAO";

	/**
	 * Confere login e senha com fn_autenticar_usuario. Devolve o usuário com as
	 * permissões, ou null se o login ou a senha estiverem errados.
	 */
	public Usuario autenticar(String login, String senha) throws SQLException {
		String sql = "SELECT id_usuario, login, permissoes FROM fn_autenticar_usuario(?, ?)";

		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql)) {
			st.setString(1, login);
			st.setString(2, senha);

			try (ResultSet rs = st.executeQuery()) {
				if (!rs.next()) return null;
				return new Usuario(rs.getLong("id_usuario"), rs.getString("login"), lerPermissoes(rs.getString("permissoes")));
			}
		}
	}

	/** A função devolve as permissões como texto: "A, B, C" ou "SEM PERMISSAO". */
	private static Set<String> lerPermissoes(String texto) {
		Set<String> permissoes = new HashSet<>();
		if (texto == null || texto.equals(SEM_PERMISSAO)) return permissoes;

		for (String permissao : texto.split(",")) {
			String limpa = permissao.trim();
			if (!limpa.isEmpty()) permissoes.add(limpa);
		}
		return permissoes;
	}
}
