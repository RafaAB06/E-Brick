package br.edu.unoesc.ebrick.entities.vendas;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

/**
 * Representa uma venda nos estados {@code ABERTA}, {@code FINALIZADA} ou {@code CANCELADA}.
 */
public class Venda extends Identificador {
	public static final String ABERTA = "ABERTA";
	public static final String FINALIZADA = "FINALIZADA";
	public static final String CANCELADA = "CANCELADA";

	private final Long idCliente;
	private final String cliente;
	private final String tipoPessoa;
	private final String documento;
	private final String usuario;
	private final LocalDateTime dataVenda;
	private final String status;
	private final BigDecimal subtotal;
	private final BigDecimal desconto;
	private final BigDecimal total;
	private final BigDecimal totalPago;
	private final int qtdItens;
	private final List<ItemVenda> itens;
	private final List<Pagamento> pagamentos;

	/**
	 * Cria uma instância de venda com seus dados resumidos e, opcionalmente, detalhes.
	 *
	 * @param id identificador da venda
	 * @param idCliente identificador do cliente, ou {@code null}
	 * @param cliente nome do cliente
	 * @param tipoPessoa tipo de pessoa do cliente
	 * @param documento documento do cliente
	 * @param usuario login do usuário que registrou a venda
	 * @param dataVenda data e hora da venda
	 * @param status situação atual da venda
	 * @param subtotal subtotal dos itens
	 * @param desconto valor de desconto da venda
	 * @param total valor total líquido da venda
	 * @param totalPago valor total já pago
	 * @param qtdItens quantidade de itens da venda
	 * @param itens lista de itens da venda, ou {@code null}
	 * @param pagamentos lista de pagamentos da venda, ou {@code null}
	 */
	public Venda(long id, Long idCliente, String cliente, String tipoPessoa, String documento, String usuario,
			LocalDateTime dataVenda, String status, BigDecimal subtotal, BigDecimal desconto, BigDecimal total,
			BigDecimal totalPago, int qtdItens, List<ItemVenda> itens, List<Pagamento> pagamentos) {
		super(id);
		this.idCliente = idCliente;
		this.cliente = cliente;
		this.tipoPessoa = tipoPessoa;
		this.documento = documento;
		this.usuario = usuario;
		this.dataVenda = dataVenda;
		this.status = status;
		this.subtotal = subtotal;
		this.desconto = desconto;
		this.total = total;
		this.totalPago = totalPago;
		this.qtdItens = qtdItens;
		this.itens = itens;
		this.pagamentos = pagamentos;
	}

	/**
	 * Retorna uma nova instância da venda preenchida com itens e pagamentos.
	 *
	 * @param itens itens da venda
	 * @param pagamentos pagamentos registrados na venda
	 * @return nova {@link Venda} com os detalhes informados
	 */
	public Venda comDetalhes(List<ItemVenda> itens, List<Pagamento> pagamentos) {
		return new Venda(getId(), idCliente, cliente, tipoPessoa, documento, usuario, dataVenda, status, subtotal,
				desconto, total, totalPago, qtdItens, itens, pagamentos);
	}

	/**
	 * Retorna a situação atual da venda.
	 *
	 * @return status da venda
	 */
	public String getStatus() {
		return status;
	}

	/**
	 * Retorna o valor total líquido da venda.
	 *
	 * @return valor total
	 */
	public BigDecimal getTotal() {
		return total;
	}

	/**
	 * Calcula o saldo restante a pagar, limitado a zero.
	 *
	 * @return saldo pendente não negativo
	 */
	public BigDecimal getSaldo() {
		return total.subtract(totalPago).max(BigDecimal.ZERO);
	}

	/**
	 * Serializa a venda e seus detalhes disponíveis em um {@link JSONObject}.
	 *
	 * @return representação JSON da venda
	 */
	@Override
	public JSONObject toJsonObject() {
		JSONObject clienteJson = idCliente == null ? null : Json.objeto()
				.com("id", idCliente)
				.com("nome", cliente)
				.com("tipo_pessoa", tipoPessoa)
				.com("documento", documento)
				.fim();

		Json json = Json.objeto()
				.com("id", getId())
				.com("cliente", clienteJson)
				.com("usuario", usuario)
				.com("data_venda", dataVenda)
				.com("status", status)
				.com("subtotal", subtotal)
				.com("desconto", desconto)
				.com("total", total)
				.com("total_pago", totalPago)
				.com("saldo", getSaldo())
				.com("qtd_itens", qtdItens);
		if (itens != null) json.com("itens", itens.stream().map(ItemVenda::toJsonObject).toList());
		if (pagamentos != null) json.com("pagamentos", pagamentos);
		return json.fim();
	}
}