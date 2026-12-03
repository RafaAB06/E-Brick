package br.edu.unoesc.ebrick.entities.compras;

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
 * Monta compra e itens do banco ou da requisição.
 */
public final class ComprasFactory {
	private ComprasFactory() {}

	/**
	 * Cria compra a partir da linha do banco.
	 *
	 * @param rs linha da consulta
	 * @return compra montada
	 * @throws SQLException se falhar ao ler a linha
	 */
	public static Compra fromResultSet(ResultSet rs) throws SQLException {
		return new Compra(
				rs.getLong("id_compra"),
				rs.getLong("id_fornecedor"),
				rs.getString("fornecedor"),
				rs.getString("nome_fantasia"),
				rs.getString("cnpj"),
				rs.getString("usuario"),
				Sql.dataHora(rs, "data_compra"),
				rs.getString("status"),
				rs.getString("observacao"),
				rs.getBigDecimal("total"),
				rs.getInt("qtd_itens"),
				null);
	}

	/**
	 * Cria item de compra a partir da linha do banco.
	 *
	 * @param rs linha da consulta
	 * @return item montado
	 * @throws SQLException se falhar ao ler a linha
	 */
	public static ItemCompra itemFromResultSet(ResultSet rs) throws SQLException {
		return new ItemCompra(
				rs.getLong("id_item_compra"),
				rs.getLong("id_produto"),
				rs.getString("codigo"),
				rs.getString("produto"),
				rs.getString("unidade"),
				rs.getBigDecimal("quantidade"),
				rs.getBigDecimal("valor_unitario"),
				rs.getBigDecimal("desconto"));
	}

	/**
	 * Valida e converte os itens enviados pela tela.
	 *
	 * @param lista itens recebidos na requisição
	 * @return lista de itens validados
	 */
	public static List<ItemCompra> itensFromDados(List<Dados> lista) {
		if (lista.isEmpty()) throw ErroRequisicao.invalido("Adicione pelo menos um produto à compra.");
		if (lista.size() > 500) throw ErroRequisicao.invalido("Uma compra pode ter no máximo 500 produtos.");

		List<ItemCompra> itens = new ArrayList<>();
		Set<Long> produtos = new HashSet<>();

		for (Dados dados : lista) {
			long idProduto = dados.id("id_produto", "Produto inválido na lista de itens.");
			if (!produtos.add(idProduto)) {
				throw ErroRequisicao.invalido("O mesmo produto aparece duas vezes. Junte as quantidades em um item só.");
			}
			String nome = dados.texto("nome").isEmpty() ? "um dos produtos" : dados.texto("nome");

			BigDecimal quantidade = Validator.quantidade(
					dados.decimal("quantidade", "Quantidade inválida em " + nome + "."), nome);
			BigDecimal valorUnitario = Validator.dinheiro(
					dados.decimal("valor_unitario", "Informe o valor unitário de " + nome + "."), "o valor unitário de " + nome);
			BigDecimal desconto = Validator.dinheiro(
					dados.decimalOpcional("desconto", BigDecimal.ZERO, "Desconto inválido em " + nome + "."), "o desconto de " + nome);

			if (desconto.compareTo(quantidade.multiply(valorUnitario)) > 0) {
				throw ErroRequisicao.invalido("O desconto de " + nome + " é maior que o valor do item.");
			}
			itens.add(new ItemCompra(idProduto, quantidade, valorUnitario, desconto));
		}
		return itens;
	}
}