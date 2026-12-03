package br.edu.unoesc.ebrick.entities;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.http.Json;

/**
 * Base simples pra entidade que só tem um {@code id}.
 */
public class Identificador implements Json.JsonSerializavel {
	private final long id;

	/**
	 * Guarda o id.
	 *
	 * @param id identificador
	 */
	public Identificador(long id) {
		this.id = id;
	}

	/**
	 * Devolve o id.
	 *
	 * @return id da entidade
	 */
	public long getId() {
		return id;
	}

	/**
	 * Vira JSON só com o campo {@code id}.
	 *
	 * @return objeto JSON
	 */
	@Override
	public JSONObject toJsonObject() {
		return Json.objeto().com("id", id).fim();
	}
}