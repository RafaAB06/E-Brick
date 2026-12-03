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

/**
 * Utilitários de SQL para filtro, ordenação, paginação e leitura/escrita segura.
 */
public final class Sql {
	private Sql() {}

	/**
	 * Escapa curingas de LIKE e envolve o texto em porcentagem para busca parcial.
	 *
	 * @param texto termo digitado
	 * @return padrão pronto para ILIKE
	 */
	public static String contem(String texto) {
		String limpo = texto == null ? "" : texto.trim();
		return "%" + limpo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
	}

	/**
	 * Extrai só os dígitos em formato de busca parcial, ou vazio se não houver nenhum.
	 *
	 * @param texto texto de entrada
	 * @return padrão numérico com porcentagens, ou vazio
	 */
	public static String contemDigitos(String texto) {
		String digitos = texto == null ? "" : texto.replaceAll("\\D", "");
		return digitos.isEmpty() ? "" : "%" + digitos + "%";
	}

	/**
	 * Lê um número inteiro de busca (com prefixo opcional tipo nº ou #), ou -1.
	 *
	 * @param texto texto digitado
	 * @return número encontrado, ou -1 se não for válido
	 */
	public static long numero(String texto) {
		String limpo = texto == null ? "" : texto.trim().replaceFirst("^(?i)(n[ºo°]?\\s*|#)", "");
		if (!limpo.matches("\\d{1,15}")) return -1;
		return Long.parseLong(limpo);
	}

	/**
	 * Resolve a expressão de ORDER BY a partir de uma chave permitida.
	 *
	 * @param chave chave enviada pela tela
	 * @param opcoes mapa de chaves para cláusulas SQL seguras
	 * @param padrao cláusula usada se a chave não existir
	 * @return cláusula SQL de ordenação
	 */
	public static String ordem(String chave, Map<String, String> opcoes, String padrao) {
		String sql = chave == null ? null : opcoes.get(chave);
		return sql != null ? sql : padrao;
	}

	/**
	 * Grava texto no PreparedStatement ou NULL se estiver vazio/nulo.
	 *
	 * @param st statement preparado
	 * @param indice índice do parâmetro
	 * @param valor texto a gravar
	 * @throws SQLException se falhar ao setar o parâmetro
	 */
	public static void setTexto(PreparedStatement st, int indice, String valor) throws SQLException {
		if (valor == null || valor.isBlank()) st.setNull(indice, Types.VARCHAR);
		else st.setString(indice, valor);
	}

	/**
	 * Grava Long no PreparedStatement ou NULL se for nulo.
	 *
	 * @param st statement preparado
	 * @param indice índice do parâmetro
	 * @param valor número ou nulo
	 * @throws SQLException se falhar ao setar o parâmetro
	 */
	public static void setLong(PreparedStatement st, int indice, Long valor) throws SQLException {
		if (valor == null) st.setNull(indice, Types.BIGINT);
		else st.setLong(indice, valor);
	}

	/**
	 * Grava BigDecimal no PreparedStatement ou NULL se for nulo.
	 *
	 * @param st statement preparado
	 * @param indice índice do parâmetro
	 * @param valor valor decimal ou nulo
	 * @throws SQLException se falhar ao setar o parâmetro
	 */
	public static void setDecimal(PreparedStatement st, int indice, BigDecimal valor) throws SQLException {
		if (valor == null) st.setNull(indice, Types.NUMERIC);
		else st.setBigDecimal(indice, valor);
	}

	/**
	 * Converte coluna timestamp do ResultSet para LocalDateTime.
	 *
	 * @param rs resultado da consulta
	 * @param coluna nome da coluna
	 * @return data e hora, ou null se a coluna vier nula
	 * @throws SQLException se falhar ao ler a coluna
	 */
	public static LocalDateTime dataHora(ResultSet rs, String coluna) throws SQLException {
		Timestamp ts = rs.getTimestamp(coluna);
		return ts == null ? null : ts.toLocalDateTime();
	}

	/**
	 * Lê coluna numérica do ResultSet aceitando SQL NULL como Long nulo.
	 *
	 * @param rs resultado da consulta
	 * @param coluna nome da coluna
	 * @return valor longo, ou null se for SQL NULL
	 * @throws SQLException se falhar ao ler a coluna
	 */
	public static Long longOuNulo(ResultSet rs, String coluna) throws SQLException {
		long valor = rs.getLong(coluna);
		return rs.wasNull() ? null : valor;
	}

	/**
	 * Ajusta o limite de linhas por página entre 1 e 200 (padrão 25).
	 *
	 * @param qtd quantidade pedida
	 * @return limite seguro para LIMIT
	 */
	public static int limitar(int qtd) {
		if (qtd < 1) return 25;
		return Math.min(qtd, 200);
	}

	/**
	 * Valida o offset inicial da paginação.
	 *
	 * @param inicio offset pedido
	 * @return offset válido maior ou igual a zero
	 */
	public static int inicio(int inicio) {
		if (inicio < 0) throw ErroRequisicao.invalido("Página inválida.");
		return inicio;
	}
}