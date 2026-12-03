package br.edu.unoesc.ebrick.entities.compras;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.entities.produtos.UnidadeMedida;
import br.edu.unoesc.ebrick.http.Json;

/**
 * Item de compra; subtotal é quantidade vezes valor unitário menos desconto.
 */
public class ItemCompra extends Identificador {
	private final long idProduto;
	private final String codigo;
	private final String produto;
	private final String unidade;
	private final BigDecimal quantidade;
	private final BigDecimal valorUnitario;
	private final BigDecimal desconto;

	/**
	 * Monta o item com todos os campos.
	 *
	 * @param id id do item
	 * @param idProduto id do produto
	 * @param codigo código do produto
	 * @param produto nome do produto
	 * @param unidade sigla da unidade
	 * @param quantidade quantidade comprada
	 * @param valorUnitario preço unitário
	 * @param desconto desconto aplicado
	 */
	public ItemCompra(long id, long idProduto, String codigo, String produto, String unidade,
			BigDecimal quantidade, BigDecimal valorUnitario, BigDecimal desconto) {
		super(id);
		this.idProduto = idProduto;
		this.codigo = codigo;
		this.produto = produto;
		this.unidade = unidade;
		this.quantidade = quantidade;
		this.valorUnitario = valorUnitario;
		this.desconto = desconto;
	}

	/**
	 * Monta item novo vindo da tela, sem id nem dados do produto.
	 *
	 * @param idProduto id do produto
	 * @param quantidade quantidade comprada
	 * @param valorUnitario preço unitário
	 * @param desconto desconto aplicado
	 */
	public ItemCompra(long idProduto, BigDecimal quantidade, BigDecimal valorUnitario, BigDecimal desconto) {
		this(0, idProduto, null, null, null, quantidade, valorUnitario, desconto);
	}

	/**
	 * Pega o id do produto.
	 *
	 * @return id do produto
	 */
	public long getIdProduto() {
		return idProduto;
	}

	/**
	 * Pega o nome do produto.
	 *
	 * @return nome do produto
	 */
	public String getProduto() {
		return produto;
	}

	/**
	 * Pega a unidade de medida.
	 *
	 * @return sigla da unidade
	 */
	public String getUnidade() {
		return unidade;
	}

	/**
	 * Pega a quantidade.
	 *
	 * @return quantidade comprada
	 */
	public BigDecimal getQuantidade() {
		return quantidade;
	}

	/**
	 * Pega o valor unitário.
	 *
	 * @return valor unitário
	 */
	public BigDecimal getValorUnitario() {
		return valorUnitario;
	}

	/**
	 * Pega o desconto.
	 *
	 * @return valor do desconto
	 */
	public BigDecimal getDesconto() {
		return desconto;
	}

	/**
	 * Calcula o subtotal do item.
	 *
	 * @return subtotal sem arredondamento final
	 */
	public BigDecimal getSubtotal() {
		return quantidade.multiply(valorUnitario).subtract(desconto);
	}

	/**
	 * Gera o json do item.
	 *
	 * @return objeto json
	 */
	@Override
	public JSONObject toJsonObject() {
		return Json.objeto()
				.com("id", getId())
				.com("id_produto", idProduto)
				.com("codigo", codigo)
				.com("produto", produto)
				.com("unidade", unidade)
				.com("unidade_inteira", UnidadeMedida.inteira(unidade))
				.com("quantidade", quantidade)
				.com("valor_unitario", valorUnitario)
				.com("desconto", desconto)
				.com("subtotal", getSubtotal().setScale(2, RoundingMode.HALF_UP))
				.fim();
	}
}