package br.edu.unoesc.ebrick.entities.compras;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

/**
 * Compra de fornecedor nos status ABERTA, RECEBIDA ou CANCELADA.
 */
public class Compra extends Identificador {
	public static final String ABERTA = "ABERTA";
	public static final String RECEBIDA = "RECEBIDA";
	public static final String CANCELADA = "CANCELADA";

	private final long idFornecedor;
	private final String fornecedor;
	private final String nomeFantasia;
	private final String cnpj;
	private final String usuario;
	private final LocalDateTime dataCompra;
	private final String status;
	private final String observacao;
	private final BigDecimal total;
	private final int qtdItens;
	private final List<ItemCompra> itens;

	/**
	 * Monta a compra com os dados do cabeçalho e itens opcionais.
	 *
	 * @param id id da compra
	 * @param idFornecedor id do fornecedor
	 * @param fornecedor razão social do fornecedor
	 * @param nomeFantasia nome fantasia do fornecedor
	 * @param cnpj CNPJ do fornecedor
	 * @param usuario login de quem registrou
	 * @param dataCompra data e hora da compra
	 * @param status status atual da compra
	 * @param observacao observação opcional
	 * @param total valor total da compra
	 * @param qtdItens quantidade de itens
	 * @param itens lista de itens ou nulo
	 */
	public Compra(long id, long idFornecedor, String fornecedor, String nomeFantasia, String cnpj, String usuario,
			LocalDateTime dataCompra, String status, String observacao, BigDecimal total, int qtdItens,
			List<ItemCompra> itens) {
		super(id);
		this.idFornecedor = idFornecedor;
		this.fornecedor = fornecedor;
		this.nomeFantasia = nomeFantasia;
		this.cnpj = cnpj;
		this.usuario = usuario;
		this.dataCompra = dataCompra;
		this.status = status;
		this.observacao = observacao;
		this.total = total;
		this.qtdItens = qtdItens;
		this.itens = itens;
	}

	/**
	 * Devolve uma cópia da compra com a lista de itens preenchida.
	 *
	 * @param itens itens da compra
	 * @return nova instância de compra
	 */
	public Compra comItens(List<ItemCompra> itens) {
		return new Compra(getId(), idFornecedor, fornecedor, nomeFantasia, cnpj, usuario, dataCompra, status,
				observacao, total, qtdItens, itens);
	}

	/**
	 * Pega o status da compra.
	 *
	 * @return status atual
	 */
	public String getStatus() {
		return status;
	}

	/**
	 * Gera o json da compra.
	 *
	 * @return objeto json
	 */
	@Override
	public JSONObject toJsonObject() {
		Json json = Json.objeto()
				.com("id", getId())
				.com("fornecedor", Json.objeto()
						.com("id", idFornecedor)
						.com("razao_social", fornecedor)
						.com("nome_fantasia", nomeFantasia)
						.com("cnpj", cnpj)
						.fim())
				.com("usuario", usuario)
				.com("data_compra", dataCompra)
				.com("status", status)
				.com("observacao", observacao)
				.com("total", total)
				.com("qtd_itens", qtdItens);
		if (itens != null) json.com("itens", itens);
		return json.fim();
	}
}