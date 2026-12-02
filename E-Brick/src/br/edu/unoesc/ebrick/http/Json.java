package br.edu.unoesc.ebrick.http;

import java.time.temporal.Temporal;
import java.util.Collection;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Monta JSON sem perder campos nulos: {@code JSONObject.put(chave, null)}
 * apaga a chave; aqui ela vira {@code null} no JSON.
 */
public final class Json {
	private final JSONObject objeto = new JSONObject();

	private Json() {}

	public static Json objeto() {
		return new Json();
	}

	public Json com(String chave, Object valor) {
		objeto.put(chave, converter(valor));
		return this;
	}

	public JSONObject fim() {
		return objeto;
	}

	public static JSONArray lista(Collection<?> itens) {
		JSONArray array = new JSONArray();
		for (Object item : itens) array.put(converter(item));
		return array;
	}

	private static Object converter(Object valor) {
		if (valor == null) return JSONObject.NULL;
		if (valor instanceof Temporal) return valor.toString();
		if (valor instanceof JsonSerializavel serializavel) return serializavel.toJsonObject();
		if (valor instanceof Collection<?> colecao) return lista(colecao);
		return valor;
	}

	/** Entidades que sabem se transformar em JSON. */
	public interface JsonSerializavel {
		JSONObject toJsonObject();
	}
}
