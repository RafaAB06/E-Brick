package br.edu.unoesc.ebrick.auth;

import java.util.List;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.http.Json;

/**
 * Abas (módulos) do sistema. O usuário vê a aba se tiver QUALQUER uma das
 * permissões listadas; cada ação dentro da aba confere a sua permissão.
 */
public enum Aba {
	ESTOQUE("estoque", "Estoque",
			Permissoes.CONSULTAR_ESTOQUE, Permissoes.CADASTRAR_PRODUTO, Permissoes.EDITAR_PRODUTO,
			Permissoes.EXCLUIR_PRODUTO, Permissoes.ALTERAR_ESTOQUE),
	COMPRAS("compras", "Compras", Permissoes.REALIZAR_COMPRA),
	VENDAS("vendas", "Vendas", Permissoes.REALIZAR_VENDA),
	CLIENTES("clientes", "Clientes", Permissoes.CADASTRAR_CLIENTE, Permissoes.EDITAR_CLIENTE),
	FORNECEDORES("fornecedores", "Fornecedores", Permissoes.CADASTRAR_FORNECEDOR, Permissoes.EDITAR_FORNECEDOR),
	USUARIOS("usuarios", "Usuários", Permissoes.GERENCIAR_USUARIOS, Permissoes.GERENCIAR_PERMISSOES);

	private final String id;
	private final String nome;
	private final List<String> permissoes;

	Aba(String id, String nome, String... permissoes) {
		this.id = id;
		this.nome = nome;
		this.permissoes = List.of(permissoes);
	}

	public String getId() {
		return id;
	}

	public String getNome() {
		return nome;
	}

	public List<String> getPermissoes() {
		return permissoes;
	}

	/** Caminho da aba no servidor, ex.: "/compras". */
	public String getCaminho() {
		return "/" + id;
	}

	public JSONObject toJsonObject() {
		return Json.objeto().com("id", id).com("nome", nome).fim();
	}
}
