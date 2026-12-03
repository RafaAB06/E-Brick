package br.edu.unoesc.ebrick.http;

import java.time.temporal.Temporal;
import java.util.Collection;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Construtor de JSON que preserva valores {@code null} como {@code JSONObject.NULL}.
 */
public final class Json {
	private final JSONObject objeto = new JSONObject();

	private Json() {}

	/**
	 * Inicia a construção de um objeto JSON.
	 *
	 * @return nova instância de {@link Json}
	 */
	public static Json objeto() {
		return new Json();
	}

	/**
	 * Adiciona ou atualiza um campo no objeto JSON em construção.
	 *
	 * @param chave nome do campo
	 * @param valor valor associado ao campo
	 * @return a própria instância para encadeamento
	 */
	public Json com(String chave, Object valor) {
		objeto.put(chave, converter(valor));
		return this;
	}

	/**
	 * Finaliza e retorna o {@link JSONObject} montado.
	 *
	 * @return objeto JSON resultante
	 */
	public JSONObject fim() {
		return objeto;
	}

	/**
	 * Converte uma coleção de elementos em um {@link JSONArray}.
	 *
	 * @param itens coleção de valores a converter
	 * @return array JSON com os itens convertidos
	 */
	public static JSONArray lista(Collection<?> itens) {
		JSONArray array = new JSONArray();
		for (Object item : itens) array.put(converter(item));
		return array;
	}

	/**
	 * Converte um valor Java para um tipo compatível com {@link JSONObject} e {@link JSONArray}.
	 *
	 * @param valor valor a ser convertido
	 * @return valor convertido para representação JSON
	 */
	private static Object converter(Object valor) {
		if (valor == null) return JSONObject.NULL;
		if (valor instanceof Temporal) return valor.toString();
		if (valor instanceof JsonSerializavel serializavel) return serializavel.toJsonObject();
		if (valor instanceof Collection<?> colecao) return lista(colecao);
		return valor;
	}

	/**
	 * Contrato para objetos que se convertem em {@link JSONObject}.
	 */
	public interface JsonSerializavel {

		/**
		 * Converte a instância atual em {@link JSONObject}.
		 *
		 * @return representação JSON do objeto
		 */
		JSONObject toJsonObject();
	}
}