package br.edu.unoesc.ebrick.sql;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.Map;

import br.edu.unoesc.ebrick.http.ErroRequisicao;

/** Pequenos utilitários para montar consultas com segurança. */
public final class Sql {
	private Sql() {}

	/**
	 * Padrão para {@code ILIKE ? ESCAPE '\'}: escapa % e _ digitados pelo usuário
	 * e envolve em %...% (busca por "contém").
	 */
	public static String contem(String texto) {
		String limpo = texto == null ? "" : texto.trim();
		return "%" + limpo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
	}

	/** Só os dígitos do texto em %...%, ou "" quando não há dígitos (desliga o filtro). */
	public static String contemDigitos(String texto) {
		String digitos = texto == null ? "" : texto.replaceAll("\\D", "");
		return digitos.isEmpty() ? "" : "%" + digitos + "%";
	}

	/** Número exato digitado na busca (ex.: nº da compra), ou -1. */
	public static long numero(String texto) {
		String limpo = texto == null ? "" : texto.trim().replaceFirst("^(?i)(n[ºo°]?\\s*|#)", "");
		if (!limpo.matches("\\d{1,15}")) return -1;
		return Long.parseLong(limpo);
	}

	/**
	 * ORDER BY vindo da tela: só aceita as chaves da lista (nunca concatena o
	 * texto recebido). Chave desconhecida usa a primeira opção.
	 */
	public static String ordem(String chave, Map<String, String> opcoes, String padrao) {
		String sql = chave == null ? null : opcoes.get(chave);
		return sql != null ? sql : padrao;
	}

	public static void setTexto(PreparedStatement st, int indice, String valor) throws SQLException {
		if (valor == null || valor.isBlank()) st.setNull(indice, Types.VARCHAR);
		else st.setString(indice, valor);
	}

	public static void setLong(PreparedStatement st, int indice, Long valor) throws SQLException {
		if (valor == null) st.setNull(indice, Types.BIGINT);
		else st.setLong(indice, valor);
	}

	public static void setDecimal(PreparedStatement st, int indice, BigDecimal valor) throws SQLException {
		if (valor == null) st.setNull(indice, Types.NUMERIC);
		else st.setBigDecimal(indice, valor);
	}

	public static LocalDateTime dataHora(ResultSet rs, String coluna) throws SQLException {
		Timestamp ts = rs.getTimestamp(coluna);
		return ts == null ? null : ts.toLocalDateTime();
	}

	public static Long longOuNulo(ResultSet rs, String coluna) throws SQLException {
		long valor = rs.getLong(coluna);
		return rs.wasNull() ? null : valor;
	}

	/** Paginação recebida da tela, com limites para não pedir milhares de linhas. */
	public static int limitar(int qtd) {
		if (qtd < 1) return 25;
		return Math.min(qtd, 200);
	}

	public static int inicio(int inicio) {
		if (inicio < 0) throw ErroRequisicao.invalido("Página inválida.");
		return inicio;
	}
}
