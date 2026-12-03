package br.edu.unoesc.ebrick.auth;

import java.util.List;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.http.Json;

/**
 * Módulos navegáveis do sistema e as permissões que habilitam seu acesso.
 * Basta possuir ao menos uma das permissões associadas para visualizar a aba;
 * as permissões específicas de cada operação continuam validadas por ação.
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

	/**
	 * Retorna o identificador interno da aba.
	 *
	 * @return identificador da aba
	 */
	public String getId() {
		return id;
	}

	/**
	 * Retorna o nome de exibição da aba.
	 *
	 * @return nome da aba
	 */
	public String getNome() {
		return nome;
	}

	/**
	 * Retorna a lista imutável de permissões vinculadas à aba.
	 *
	 * @return permissões da aba
	 */
	public List<String> getPermissoes() {
		return permissoes;
	}

	/**
	 * Monta a rota base da aba no servidor, por exemplo {@code "/compras"}.
	 *
	 * @return caminho HTTP da aba
	 */
	public String getCaminho() {
		return "/" + id;
	}

	/**
	 * Converte os dados básicos da aba para um objeto JSON com {@code id} e {@code nome}.
	 *
	 * @return representação JSON da aba
	 */
	public JSONObject toJsonObject() {
		return Json.objeto().com("id", id).com("nome", nome).fim();
	}
}