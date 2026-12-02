package br.edu.unoesc.ebrick.entities;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.http.Json;

public class Identificador implements Json.JsonSerializavel {
	private final long id;

	public Identificador(long id) {
		this.id = id;
	}

	public long getId() {
		return id;
	}

	@Override
	public JSONObject toJsonObject() {
		return Json.objeto().com("id", id).fim();
	}
}
