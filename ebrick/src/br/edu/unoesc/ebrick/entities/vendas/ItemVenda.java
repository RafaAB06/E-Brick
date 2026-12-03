package br.edu.unoesc.ebrick.entities.vendas;

import java.math.BigDecimal;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.http.Json;

/**
 * Produto de uma venda. O valor unitário é o preço do produto no momento da
 * venda: mudar o preço depois não altera vendas já registradas.
 */
public class ItemVenda {
	private final long idProduto;
	private final String codigo;
	private final String produto;
	private final String unidade;
	private final BigDecimal quantidade;
	private final BigDecimal valorUnitario;
	private final BigDecimal desconto;
	private final BigDecimal subtotal;

	public ItemVenda(long idProduto, String codigo, String produto, String unidade, BigDecimal quantidade,
			BigDecimal valorUnitario, BigDecimal desconto, BigDecimal subtotal) {
		this.idProduto = idProduto;
		this.codigo = codigo;
		this.produto = produto;
		this.unidade = unidade;
		this.quantidade = quantidade;
		this.valorUnitario = valorUnitario;
		this.desconto = desconto;
		this.subtotal = subtotal;
	}

	/** Item novo vindo da tela: só produto e quantidade (o preço vem do banco). */
	public ItemVenda(long idProduto, BigDecimal quantidade) {
		this(idProduto, null, null, null, quantidade, null, BigDecimal.ZERO, null);
	}

	public long getIdProduto() {
		return idProduto;
	}

	public BigDecimal getQuantidade() {
		return quantidade;
	}

	public JSONObject toJsonObject() {
		return Json.objeto()
				.com("id_produto", idProduto)
				.com("codigo", codigo)
				.com("produto", produto)
				.com("unidade", unidade)
				.com("quantidade", quantidade)
				.com("valor_unitario", valorUnitario)
				.com("desconto", desconto)
				.com("subtotal", subtotal)
				.fim();
	}
}
