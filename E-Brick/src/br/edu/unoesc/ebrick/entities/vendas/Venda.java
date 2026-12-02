package br.edu.unoesc.ebrick.entities.vendas;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

/**
 * Venda. Situações: ABERTA (aguardando pagamento; os itens já estão reservados
 * no estoque), FINALIZADA (paga) e CANCELADA (itens voltam ao estoque).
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

	public Venda comDetalhes(List<ItemVenda> itens, List<Pagamento> pagamentos) {
		return new Venda(getId(), idCliente, cliente, tipoPessoa, documento, usuario, dataVenda, status, subtotal,
				desconto, total, totalPago, qtdItens, itens, pagamentos);
	}

	public String getStatus() {
		return status;
	}

	public BigDecimal getTotal() {
		return total;
	}

	public BigDecimal getSaldo() {
		return total.subtract(totalPago).max(BigDecimal.ZERO);
	}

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
