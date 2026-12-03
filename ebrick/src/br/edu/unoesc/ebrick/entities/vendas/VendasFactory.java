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

/**
 * Fábrica para conversão de {@link ResultSet} e {@link Dados} em entidades de venda.
 */
public final class VendasFactory {
	private VendasFactory() {}

	/**
	 * Converte a linha atual de um {@link ResultSet} em uma {@link Venda}.
	 *
	 * @param rs resultado da consulta de vendas
	 * @return instância de {@link Venda} sem itens e pagamentos carregados
	 * @throws SQLException se ocorrer erro ao ler colunas do {@link ResultSet}
	 */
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

	/**
	 * Converte a linha atual de um {@link ResultSet} em um {@link ItemVenda}.
	 *
	 * @param rs resultado da consulta de itens da venda
	 * @return instância de {@link ItemVenda}
	 * @throws SQLException se ocorrer erro ao ler colunas do {@link ResultSet}
	 */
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

	/**
	 * Converte a linha atual de um {@link ResultSet} em um {@link Pagamento}.
	 *
	 * @param rs resultado da consulta de pagamentos da venda
	 * @return instância de {@link Pagamento}
	 * @throws SQLException se ocorrer erro ao ler colunas do {@link ResultSet}
	 */
	public static Pagamento pagamentoFromResultSet(ResultSet rs) throws SQLException {
		return new Pagamento(
				rs.getLong("id_pagamento"),
				rs.getString("forma_pagamento"),
				rs.getBigDecimal("valor"),
				Sql.dataHora(rs, "data_pagamento"));
	}

	/**
	 * Valida e converte os itens enviados na requisição em uma lista de {@link ItemVenda}.
	 *
	 * @param lista lista de objetos {@link Dados} representando os itens
	 * @return lista validada de itens sem duplicidade de produto
	 * @throws ErroRequisicao se a lista estiver vazia, exceder o limite, repetir produto ou tiver quantidade inválida
	 */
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