package br.edu.unoesc.ebrick.entities.produtos;

import java.math.BigDecimal;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

public class Produto extends Identificador {
	private final String codigo;
	private final String nome;
	private final String descricao;

	private final Identificador categoria;
	private final Identificador unidade;

	private final BigDecimal precoVenda;
	private final BigDecimal estoqueMinimo;
	/** Calculado pela vw_estoque; null quando o produto ainda não foi salvo. */
	private final BigDecimal qtdEstoque;
	private final boolean ativo;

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

	public String getCodigo() {
		return codigo;
	}

	public String getNome() {
		return nome;
	}

	public String getDescricao() {
		return descricao;
	}

	public Identificador getCategoria() {
		return categoria;
	}

	public Identificador getUnidade() {
		return unidade;
	}

	public BigDecimal getPrecoVenda() {
		return precoVenda;
	}

	public BigDecimal getEstoqueMinimo() {
		return estoqueMinimo;
	}

	public BigDecimal getQtdEstoque() {
		return qtdEstoque;
	}

	public boolean isAtivo() {
		return ativo;
	}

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
