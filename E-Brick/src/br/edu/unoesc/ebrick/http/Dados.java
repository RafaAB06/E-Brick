package br.edu.unoesc.ebrick.http;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Leitura validada do JSON enviado pela tela. Qualquer campo faltando ou
 * com formato errado vira um {@link ErroRequisicao} com mensagem clara.
 */
public final class Dados {
	private final JSONObject json;

	public Dados(JSONObject json) {
		this.json = json == null ? new JSONObject() : json;
	}

	public boolean tem(String chave) {
		return json.has(chave) && !json.isNull(chave);
	}

	/** Texto sem espaços nas pontas; "" quando ausente. */
	public String texto(String chave) {
		if (!tem(chave)) return "";
		Object valor = json.get(chave);
		return String.valueOf(valor).trim();
	}

	public String textoObrigatorio(String chave, String mensagem) {
		String valor = texto(chave);
		if (valor.isEmpty()) throw ErroRequisicao.invalido(mensagem);
		return valor;
	}

	public String textoMaximo(String chave, int maximo, String nomeCampo) {
		String valor = texto(chave);
		if (valor.length() > maximo) {
			throw ErroRequisicao.invalido(nomeCampo + " pode ter no máximo " + maximo + " caracteres.");
		}
		return valor;
	}

	/** Identificador obrigatório (número inteiro maior que zero). */
	public long id(String chave, String mensagem) {
		Long valor = idOpcional(chave);
		if (valor == null) throw ErroRequisicao.invalido(mensagem);
		return valor;
	}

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

	public int inteiro(String chave, int padrao) {
		if (!tem(chave)) return padrao;
		try {
			return new BigDecimal(String.valueOf(json.get(chave)).trim()).intValueExact();
		} catch (NumberFormatException | ArithmeticException e) {
			throw ErroRequisicao.invalido("Número inteiro inválido em \"" + chave + "\".");
		}
	}

	/** Número decimal obrigatório. */
	public BigDecimal decimal(String chave, String mensagem) {
		BigDecimal valor = decimalOpcional(chave, null, mensagem);
		if (valor == null) throw ErroRequisicao.invalido(mensagem);
		return valor;
	}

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

	public boolean booleano(String chave, boolean padrao) {
		if (!tem(chave)) return padrao;
		return json.optBoolean(chave, padrao);
	}

	/** Lista de objetos (ex.: itens da compra). */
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

	/** Lista de textos (ex.: códigos de permissão). */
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
