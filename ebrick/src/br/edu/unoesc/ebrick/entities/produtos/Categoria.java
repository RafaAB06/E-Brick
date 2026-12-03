package br.edu.unoesc.ebrick.entities.produtos;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

/**
 * Categoria de produto.
 */
public class Categoria extends Identificador {
	private final String nome;
	private final String descricao;

	/**
	 * Monta a categoria.
	 *
	 * @param id id da categoria
	 * @param nome nome da categoria
	 * @param descricao descrição opcional
	 */
	public Categoria(long id, String nome, String descricao) {
		super(id);
		this.nome = nome;
		this.descricao = descricao;
	}

	/**
	 * Pega o nome.
	 *
	 * @return nome da categoria
	 */
	public String getNome() {
		return nome;
	}

	/**
	 * Pega a descrição.
	 *
	 * @return descrição da categoria
	 */
	public String getDescricao() {
		return descricao;
	}

	/**
	 * Gera o json da categoria.
	 *
	 * @return objeto json
	 */
	@Override
	public JSONObject toJsonObject() {
		return Json.objeto().com("id", getId()).com("nome", nome).com("descricao", descricao).fim();
	}
}