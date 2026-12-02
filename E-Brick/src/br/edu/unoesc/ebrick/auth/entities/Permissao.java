package br.edu.unoesc.ebrick.auth.entities;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.http.Json;

public class Permissao implements Json.JsonSerializavel {
	private final String id;
	private final String nome;

	public Permissao(String id, String nome) {
		this.id = id;
		this.nome = nome;
	}

	public String getId() {
		return id;
	}

	public String getNome() {
		return nome;
	}

	@Override
	public JSONObject toJsonObject() {
		return Json.objeto().com("id", id).com("nome", nome).fim();
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof Permissao p && p.id.equals(id);
	}

	@Override
	public int hashCode() {
		return id.hashCode();
	}

	@Override
	public String toString() {
		return id;
	}
}
