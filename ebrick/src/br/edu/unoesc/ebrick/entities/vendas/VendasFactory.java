package br.edu.unoesc.ebrick.entities.vendas;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import br.edu.unoesc.ebrick.http.Dados;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.sql.Sql;
import br.edu.unoesc.ebrick.validator.Validator;

public final class VendasFactory {
	private VendasFactory() {}

	public static Venda fromResultSet(ResultSet rs) throws SQLException {
		return new Venda(
				rs.getLong("id_venda"),
				Sql.longOuNulo(rs, "id_cliente"),
				rs.getString("cliente"),
				rs.getString("tipo_pessoa"),
				rs.getString("documento"),
				rs.getString("usuario"),
				Sql.dataHora(rs, "data_venda"),
				rs.getString("status"),
				rs.getBigDecimal("subtotal"),
				rs.getBigDecimal("desconto"),
				rs.getBigDecimal("total"),
				rs.getBigDecimal("total_pago"),
				rs.getInt("qtd_itens"),
				null,
				null);
	}

	/** Linha da consulta de itens do VendasRepository. */
	public static ItemVenda itemFromResultSet(ResultSet rs) throws SQLException {
		return new ItemVenda(
				rs.getLong("id_produto"),
				rs.getString("codigo"),
				rs.getString("produto"),
				rs.getString("unidade"),
				rs.getBigDecimal("quantidade"),
				rs.getBigDecimal("valor_unitario"),
				rs.getBigDecimal("desconto"),
				rs.getBigDecimal("subtotal"));
	}

	public static Pagamento pagamentoFromResultSet(ResultSet rs) throws SQLException {
		return new Pagamento(
				rs.getLong("id_pagamento"),
				rs.getString("forma_pagamento"),
				rs.getBigDecimal("valor"),
				Sql.dataHora(rs, "data_pagamento"));
	}

	/** Itens da nova venda: produto e quantidade. Preço e estoque são conferidos no banco. */
	public static List<ItemVenda> itensFromDados(List<Dados> lista) {
		if (lista.isEmpty()) throw ErroRequisicao.invalido("Adicione pelo menos um produto à venda.");
		if (lista.size() > 500) throw ErroRequisicao.invalido("Uma venda pode ter no máximo 500 produtos.");

		List<ItemVenda> itens = new ArrayList<>();
		Set<Long> produtos = new HashSet<>();
		for (Dados dados : lista) {
			long idProduto = dados.id("id_produto", "Produto inválido na lista de itens.");
			if (!produtos.add(idProduto)) {
				throw ErroRequisicao.invalido("O mesmo produto aparece duas vezes. Junte as quantidades em um item só.");
			}
			String nome = dados.texto("nome").isEmpty() ? "um dos produtos" : dados.texto("nome");
			BigDecimal quantidade = Validator.quantidade(
					dados.decimal("quantidade", "Quantidade inválida em " + nome + "."), nome);
			itens.add(new ItemVenda(idProduto, quantidade));
		}
		return itens;
	}
}
