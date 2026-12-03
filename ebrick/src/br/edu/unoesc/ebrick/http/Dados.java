package br.edu.unoesc.ebrick.http;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Leitura e validação de campos de um {@link JSONObject}, lançando {@link ErroRequisicao} em falhas.
 */
public final class Dados {
	private final JSONObject json;

	/**
	 * Cria um wrapper sobre o {@link JSONObject} informado (ou vazio se {@code null}).
	 *
	 * @param json objeto JSON de origem
	 */
	public Dados(JSONObject json) {
		this.json = json == null ? new JSONObject() : json;
	}

	/**
	 * Indica se a chave existe e não é nula no JSON.
	 *
	 * @param chave nome do campo
	 * @return {@code true} se presente e não nulo
	 */
	public boolean tem(String chave) {
		return json.has(chave) && !json.isNull(chave);
	}

	/**
	 * Lê um campo textual aparado ou {@code ""} se ausente.
	 *
	 * @param chave nome do campo
	 * @return texto sem espaços nas extremidades ou {@code ""}
	 */
	public String texto(String chave) {
		if (!tem(chave)) return "";
		Object valor = json.get(chave);
		return String.valueOf(valor).trim();
	}

	/**
	 * Lê um campo textual obrigatório e não vazio.
	 *
	 * @param chave nome do campo
	 * @param mensagem mensagem de erro se vazio ou ausente
	 * @return texto válido aparado
	 * @throws ErroRequisicao se estiver ausente ou vazio
	 */
	public String textoObrigatorio(String chave, String mensagem) {
		String valor = texto(chave);
		if (valor.isEmpty()) throw ErroRequisicao.invalido(mensagem);
		return valor;
	}

	/**
	 * Lê um campo textual limitando seu comprimento máximo.
	 *
	 * @param chave nome do campo
	 * @param maximo quantidade máxima de caracteres permitida
	 * @param nomeCampo rótulo do campo na mensagem de erro
	 * @return texto válido aparado
	 * @throws ErroRequisicao se exceder {@code maximo}
	 */
	public String textoMaximo(String chave, int maximo, String nomeCampo) {
		String valor = texto(chave);
		if (valor.length() > maximo) {
			throw ErroRequisicao.invalido(nomeCampo + " pode ter no máximo " + maximo + " caracteres.");
		}
		return valor;
	}

	/**
	 * Lê um identificador inteiro positivo obrigatório.
	 *
	 * @param chave nome do campo
	 * @param mensagem mensagem de erro se ausente
	 * @return identificador maior que zero
	 * @throws ErroRequisicao se ausente ou inválido
	 */
	public long id(String chave, String mensagem) {
		Long valor = idOpcional(chave);
		if (valor == null) throw ErroRequisicao.invalido(mensagem);
		return valor;
	}

	/**
	 * Lê um identificador inteiro positivo opcional.
	 *
	 * @param chave nome do campo
	 * @return identificador maior que zero ou {@code null} se ausente
	 * @throws ErroRequisicao se o valor não for um inteiro positivo válido
	 */
	public Long idOpcional(String chave) {
		if (!tem(chave)) return null;
		long valor;
		try {
			valor = new BigDecimal(String.valueOf(json.get(chave)).trim()).longValueExact();
		} catch (NumberFormatException | ArithmeticException e) {
			throw ErroRequisicao.invalido("Identificador inválido em \"" + chave + "\".");
		}
		if (valor <= 0) throw ErroRequisicao.invalido("Identificador inválido em \"" + chave + "\".");
		return valor;
	}

	/**
	 * Lê um número inteiro ou retorna o valor padrão quando ausente.
	 *
	 * @param chave nome do campo
	 * @param padrao valor retornado se a chave não existir
	 * @return inteiro lido ou {@code padrao}
	 * @throws ErroRequisicao se o valor não for um inteiro válido
	 */
	public int inteiro(String chave, int padrao) {
		if (!tem(chave)) return padrao;
		try {
			return new BigDecimal(String.valueOf(json.get(chave)).trim()).intValueExact();
		} catch (NumberFormatException | ArithmeticException e) {
			throw ErroRequisicao.invalido("Número inteiro inválido em \"" + chave + "\".");
		}
	}

	/**
	 * Lê um número decimal obrigatório.
	 *
	 * @param chave nome do campo
	 * @param mensagem mensagem de erro se ausente ou inválido
	 * @return valor {@link BigDecimal} lido
	 * @throws ErroRequisicao se ausente ou inválido
	 */
	public BigDecimal decimal(String chave, String mensagem) {
		BigDecimal valor = decimalOpcional(chave, null, mensagem);
		if (valor == null) throw ErroRequisicao.invalido(mensagem);
		return valor;
	}

	/**
	 * Lê um número decimal opcional (aceitando vírgula como separador decimal).
	 *
	 * @param chave nome do campo
	 * @param padrao valor retornado se ausente ou vazio
	 * @param mensagem mensagem de erro se o formato for inválido
	 * @return valor {@link BigDecimal} lido ou {@code padrao}
	 * @throws ErroRequisicao se o formato numérico for inválido
	 */
	public BigDecimal decimalOpcional(String chave, BigDecimal padrao, String mensagem) {
		if (!tem(chave)) return padrao;
		String texto = String.valueOf(json.get(chave)).trim().replace(',', '.');
		if (texto.isEmpty()) return padrao;
		try {
			return new BigDecimal(texto);
		} catch (NumberFormatException e) {
			throw ErroRequisicao.invalido(mensagem);
		}
	}

	/**
	 * Lê um booleano ou retorna o padrão quando ausente.
	 *
	 * @param chave nome do campo
	 * @param padrao valor retornado se a chave não existir
	 * @return valor booleano
	 */
	public boolean booleano(String chave, boolean padrao) {
		if (!tem(chave)) return padrao;
		return json.optBoolean(chave, padrao);
	}

	/**
	 * Lê uma lista de objetos JSON convertida em {@link Dados}.
	 *
	 * @param chave nome do campo de array
	 * @return lista de {@link Dados} (vazia se ausente)
	 * @throws ErroRequisicao se algum elemento não for objeto JSON
	 */
	public List<Dados> lista(String chave) {
		JSONArray array = json.optJSONArray(chave);
		List<Dados> itens = new ArrayList<>();
		if (array == null) return itens;
		for (int i = 0; i < array.length(); i++) {
			JSONObject item = array.optJSONObject(i);
			if (item == null) throw ErroRequisicao.invalido("Formato inválido na lista \"" + chave + "\".");
			itens.add(new Dados(item));
		}
		return itens;
	}

	/**
	 * Lê uma lista de textos não vazios aparados.
	 *
	 * @param chave nome do campo de array
	 * @return lista de textos (vazia se ausente)
	 */
	public List<String> textos(String chave) {
		JSONArray array = json.optJSONArray(chave);
		List<String> itens = new ArrayList<>();
		if (array == null) return itens;
		for (int i = 0; i < array.length(); i++) {
			String valor = array.optString(i, "").trim();
			if (!valor.isEmpty()) itens.add(valor);
		}
		return itens;
	}
}