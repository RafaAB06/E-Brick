package br.edu.unoesc.ebrick.entities.compras;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.entities.produtos.UnidadeMedida;
import br.edu.unoesc.ebrick.http.Json;

/** Produto de uma compra. Subtotal = quantidade x valor unitário - desconto. */
public class ItemCompra extends Identificador {
	private final long idProduto;
	private final String codigo;
	private final String produto;
	private final String unidade;
	private final BigDecimal quantidade;
	private final BigDecimal valorUnitario;
	private final BigDecimal desconto;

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

	/** Item novo vindo da tela (ainda sem id e sem os dados do produto). */
	public ItemCompra(long idProduto, BigDecimal quantidade, BigDecimal valorUnitario, BigDecimal desconto) {
		this(0, idProduto, null, null, null, quantidade, valorUnitario, desconto);
	}

	public long getIdProduto() {
		return idProduto;
	}

	public String getProduto() {
		return produto;
	}

	public String getUnidade() {
		return unidade;
	}

	public BigDecimal getQuantidade() {
		return quantidade;
	}

	public BigDecimal getValorUnitario() {
		return valorUnitario;
	}

	public BigDecimal getDesconto() {
		return desconto;
	}

	public BigDecimal getSubtotal() {
		return quantidade.multiply(valorUnitario).subtract(desconto);
	}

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
