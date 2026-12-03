package br.edu.unoesc.ebrick.auth.entities;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.http.Json;

/**
 * Permissão do sistema.
 */
public class Permissao implements Json.JsonSerializavel {
	private final String id;
	private final String nome;

	/**
	 * Cria a permissão.
	 *
	 * @param id código da permissão
	 * @param nome descrição curta
	 */
	public Permissao(String id, String nome) {
		this.id = id;
		this.nome = nome;
	}

	/**
	 * Devolve o id.
	 *
	 * @return código da permissão
	 */
	public String getId() {
		return id;
	}

	/**
	 * Devolve o nome.
	 *
	 * @return nome da permissão
	 */
	public String getNome() {
		return nome;
	}

	/**
	 * Vira JSON com id e nome.
	 *
	 * @return objeto JSON
	 */
	@Override
	public JSONObject toJsonObject() {
		return Json.objeto().com("id", id).com("nome", nome).fim();
	}

	/**
	 * Compara pelo id.
	 *
	 * @param other outro objeto
	 * @return {@code true} se for o mesmo id
	 */
	@Override
	public boolean equals(Object other) {
		return other instanceof Permissao p && p.id.equals(id);
	}

	/**
	 * Hash baseado no id.
	 *
	 * @return hash do id
	 */
	@Override
	public int hashCode() {
		return id.hashCode();
	}

	/**
	 * Devolve o id como texto.
	 *
	 * @return id da permissão
	 */
	@Override
	public String toString() {
		return id;
	}
}