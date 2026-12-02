package br.edu.unoesc.ebrick.entities.vendas;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

public class Pagamento extends Identificador {
	/** Valores aceitos pela coluna pagamento.forma_pagamento. */
	public static final List<String> FORMAS = List.of("DINHEIRO", "PIX", "CARTAO_CREDITO", "CARTAO_DEBITO", "BOLETO");

	private final String formaPagamento;
	private final BigDecimal valor;
	private final LocalDateTime dataPagamento;

	public Pagamento(long id, String formaPagamento, BigDecimal valor, LocalDateTime dataPagamento) {
		super(id);
		this.formaPagamento = formaPagamento;
		this.valor = valor;
		this.dataPagamento = dataPagamento;
	}

	@Override
	public JSONObject toJsonObject() {
		return Json.objeto()
				.com("id", getId())
				.com("forma_pagamento", formaPagamento)
				.com("valor", valor)
				.com("data_pagamento", dataPagamento)
				.fim();
	}
}
