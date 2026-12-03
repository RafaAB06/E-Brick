package br.edu.unoesc.ebrick.http.handlers;

import java.math.BigDecimal;
import java.sql.SQLException;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.entities.clientes.ClienteRepository;
import br.edu.unoesc.ebrick.entities.produtos.ProdutoRepository;
import br.edu.unoesc.ebrick.entities.vendas.Pagamento;
import br.edu.unoesc.ebrick.entities.vendas.VendasFactory;
import br.edu.unoesc.ebrick.entities.vendas.VendasRepository;
import br.edu.unoesc.ebrick.http.Dados;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.http.Requisicao;
import br.edu.unoesc.ebrick.validator.Validator;

/** Aba Vendas (RF10, RF11, RF12). Todas as ações exigem REALIZAR_VENDA. */
public final class VendasHandler extends HandlerAba {
	private static final int LIMITE_SELETOR = 8;

	private final VendasRepository vendas = VendasRepository.getInstancia();

	public VendasHandler() {
		super(Aba.VENDAS);

		rota("buscar_vendas", null, this::buscarVendas);
		rota("buscar_venda", null, r -> vendas.obter(idVenda(r.dados())).toJsonObject());
		rota("criar_venda", null, this::criarVenda);
		rota("pagar_venda", null, this::pagarVenda);
		rota("cancelar_venda", null, this::cancelarVenda);

		// Seletores da tela "Nova venda"
		rota("buscar_clientes", null, r -> Json.lista(
				ClienteRepository.getInstancia().selecionar(r.dados().texto("pesquisa"), r.dados().inteiro("qtd", LIMITE_SELETOR))));
		rota("buscar_produtos", null, r -> Json.lista(
				ProdutoRepository.getInstancia().selecionar(r.dados().texto("pesquisa"), r.dados().inteiro("qtd", LIMITE_SELETOR))));
	}

	private Object buscarVendas(Requisicao r) throws SQLException {
		Pagina p = Pagina.de(r.dados());
		return Json.lista(vendas.listar(p.pesquisa(), r.dados().texto("situacao"), p.ordem(), p.inicio(), p.qtd()));
	}

	private Object criarVenda(Requisicao r) throws SQLException {
		Dados d = r.dados();
		BigDecimal desconto = Validator.dinheiro(
				d.decimalOpcional("desconto", BigDecimal.ZERO, "Desconto inválido."), "o desconto");

		long id = vendas.criar(
				d.idOpcional("id_cliente"), // sem cliente = consumidor não identificado
				r.usuario().getId(),
				desconto,
				VendasFactory.itensFromDados(d.lista("itens")));
		return Json.objeto().com("id", id).fim();
	}

	private Object pagarVenda(Requisicao r) throws SQLException {
		Dados d = r.dados();
		String forma = d.texto("forma_pagamento").toUpperCase();
		if (!Pagamento.FORMAS.contains(forma)) throw ErroRequisicao.invalido("Escolha a forma de pagamento.");

		BigDecimal valor = d.tem("valor")
				? Validator.dinheiro(d.decimal("valor", "Valor inválido."), "o valor")
				: null;
		return vendas.pagar(idVenda(d), forma, valor);
	}

	private Object cancelarVenda(Requisicao r) throws SQLException {
		vendas.cancelar(idVenda(r.dados()));
		return null;
	}

	private static long idVenda(Dados dados) {
		return dados.id("id_venda", "Venda inválida.");
	}
}
