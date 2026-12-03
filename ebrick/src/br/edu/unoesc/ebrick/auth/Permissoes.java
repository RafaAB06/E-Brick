package br.edu.unoesc.ebrick.auth;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import br.edu.unoesc.ebrick.auth.entities.Permissao;
import br.edu.unoesc.ebrick.sql.SqlConnection;

/**
 * Constantes de permissão do sistema (bate com {@code ebrick.sql}).
 */
public final class Permissoes {
	private Permissoes() {}

	public static final String CADASTRAR_PRODUTO = "CADASTRAR_PRODUTO";
	public static final String EDITAR_PRODUTO = "EDITAR_PRODUTO";
	public static final String EXCLUIR_PRODUTO = "EXCLUIR_PRODUTO";
	public static final String CADASTRAR_CLIENTE = "CADASTRAR_CLIENTE";
	public static final String EDITAR_CLIENTE = "EDITAR_CLIENTE";
	public static final String CADASTRAR_FORNECEDOR = "CADASTRAR_FORNECEDOR";
	public static final String EDITAR_FORNECEDOR = "EDITAR_FORNECEDOR";
	public static final String REALIZAR_COMPRA = "REALIZAR_COMPRA";
	public static final String REALIZAR_VENDA = "REALIZAR_VENDA";
	public static final String CONSULTAR_ESTOQUE = "CONSULTAR_ESTOQUE";
	public static final String ALTERAR_ESTOQUE = "ALTERAR_ESTOQUE";
	public static final String GERAR_RELATORIO = "GERAR_RELATORIO";
	public static final String GERENCIAR_USUARIOS = "GERENCIAR_USUARIOS";
	public static final String GERENCIAR_PERMISSOES = "GERENCIAR_PERMISSOES";

	/**
	 * Puxa as permissões do banco ordenadas por nome.
	 *
	 * @return lista de permissões
	 * @throws SQLException se der ruim no banco
	 */
	public static List<Permissao> todas() throws SQLException {
		List<Permissao> permissoes = new ArrayList<>();
		String sql = "SELECT id, nome FROM permissao ORDER BY nome";

		try (Connection conn = SqlConnection.getConnection();
				PreparedStatement st = conn.prepareStatement(sql);
				ResultSet rs = st.executeQuery()) {
			while (rs.next()) {
				permissoes.add(new Permissao(rs.getString("id"), rs.getString("nome")));
			}
		}
		return permissoes;
	}
}