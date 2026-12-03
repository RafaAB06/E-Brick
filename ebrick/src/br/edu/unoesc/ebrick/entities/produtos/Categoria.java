package br.edu.unoesc.ebrick.entities.produtos;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

public class Categoria extends Identificador {
	private final String nome;
	private final String descricao;

	public Categoria(long id, String nome, String descricao) {
		super(id);
		this.nome = nome;
		this.descricao = descricao;
	}

	public String getNome() {
		return nome;
	}

	public String getDescricao() {
		return descricao;
	}

	@Override
	public JSONObject toJsonObject() {
		return Json.objeto().com("id", getId()).com("nome", nome).com("descricao", descricao).fim();
	}
}
