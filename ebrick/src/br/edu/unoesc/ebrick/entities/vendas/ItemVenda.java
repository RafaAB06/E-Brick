package br.edu.unoesc.ebrick.entities.vendas;

import java.math.BigDecimal;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.http.Json;

/**
 * Item de uma venda com o valor unitário registrado no momento da operação.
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

	/**
	 * Cria um item de venda completo com dados do produto e totais calculados.
	 *
	 * @param idProduto identificador do produto
	 * @param codigo código do produto
	 * @param produto nome do produto
	 * @param unidade sigla da unidade de medida
	 * @param quantidade quantidade vendida
	 * @param valorUnitario valor unitário na venda
	 * @param desconto valor de desconto do item
	 * @param subtotal subtotal líquido do item
	 */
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

	/**
	 * Cria um item de venda inicial com produto e quantidade para consulta de preço e estoque.
	 *
	 * @param idProduto identificador do produto
	 * @param quantidade quantidade solicitada
	 */
	public ItemVenda(long idProduto, BigDecimal quantidade) {
		this(idProduto, null, null, null, quantidade, null, BigDecimal.ZERO, null);
	}

	/**
	 * Retorna o identificador do produto.
	 *
	 * @return identificador do produto
	 */
	public long getIdProduto() {
		return idProduto;
	}

	/**
	 * Retorna a quantidade do item.
	 *
	 * @return quantidade vendida ou solicitada
	 */
	public BigDecimal getQuantidade() {
		return quantidade;
	}

	/**
	 * Serializa o item de venda em {@link JSONObject}.
	 *
	 * @return representação JSON do item
	 */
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