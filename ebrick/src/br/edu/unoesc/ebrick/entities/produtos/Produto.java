package br.edu.unoesc.ebrick.entities.produtos;

import java.math.BigDecimal;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

/**
 * Produto do estoque.
 */
public class Produto extends Identificador {
	private final String codigo;
	private final String nome;
	private final String descricao;

	private final Identificador categoria;
	private final Identificador unidade;

	private final BigDecimal precoVenda;
	private final BigDecimal estoqueMinimo;
	private final BigDecimal qtdEstoque;
	private final boolean ativo;

	/**
	 * Monta o produto com os dados básicos e de estoque.
	 *
	 * @param id id do produto
	 * @param codigo código de identificação
	 * @param nome nome do produto
	 * @param descricao descrição opcional
	 * @param categoria categoria vinculada
	 * @param unidade unidade de medida
	 * @param precoVenda preço de venda
	 * @param estoqueMinimo estoque mínimo pra alerta
	 * @param qtdEstoque saldo atual em estoque (pode ser nulo antes de salvar)
	 * @param ativo se tá ativo
	 */
	public Produto(long id, String codigo, String nome, String descricao, Identificador categoria, Identificador unidade,
			BigDecimal precoVenda, BigDecimal estoqueMinimo, BigDecimal qtdEstoque, boolean ativo) {
		super(id);
		this.codigo = codigo;
		this.nome = nome;
		this.descricao = descricao;
		this.categoria = categoria;
		this.unidade = unidade;
		this.precoVenda = precoVenda;
		this.estoqueMinimo = estoqueMinimo;
		this.qtdEstoque = qtdEstoque;
		this.ativo = ativo;
	}

	/**
	 * Pega o código.
	 *
	 * @return código do produto
	 */
	public String getCodigo() {
		return codigo;
	}

	/**
	 * Pega o nome.
	 *
	 * @return nome do produto
	 */
	public String getNome() {
		return nome;
	}

	/**
	 * Pega a descrição.
	 *
	 * @return descrição do produto
	 */
	public String getDescricao() {
		return descricao;
	}

	/**
	 * Pega a categoria.
	 *
	 * @return categoria vinculada
	 */
	public Identificador getCategoria() {
		return categoria;
	}

	/**
	 * Pega a unidade de medida.
	 *
	 * @return unidade vinculada
	 */
	public Identificador getUnidade() {
		return unidade;
	}

	/**
	 * Pega o preço de venda.
	 *
	 * @return preço de venda
	 */
	public BigDecimal getPrecoVenda() {
		return precoVenda;
	}

	/**
	 * Pega o estoque mínimo.
	 *
	 * @return estoque mínimo
	 */
	public BigDecimal getEstoqueMinimo() {
		return estoqueMinimo;
	}

	/**
	 * Pega a quantidade em estoque.
	 *
	 * @return quantidade em estoque ou nulo
	 */
	public BigDecimal getQtdEstoque() {
		return qtdEstoque;
	}

	/**
	 * Diz se o produto tá ativo.
	 *
	 * @return {@code true} se ativo
	 */
	public boolean isAtivo() {
		return ativo;
	}

	/**
	 * Gera o json do produto.
	 *
	 * @return objeto json
	 */
	@Override
	public JSONObject toJsonObject() {
		return Json.objeto()
				.com("id", getId())
				.com("codigo", codigo)
				.com("nome", nome)
				.com("descricao", descricao)
				.com("categoria", categoria)
				.com("unidade", unidade)
				.com("preco_venda", precoVenda)
				.com("estoque_minimo", estoqueMinimo)
				.com("qtd_estoque", qtdEstoque)
				.com("ativo", ativo)
				.fim();
	}
}