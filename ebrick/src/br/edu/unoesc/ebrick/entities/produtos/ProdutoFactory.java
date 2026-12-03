package br.edu.unoesc.ebrick.entities.produtos;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Dados;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.validator.Validator;

/**
 * Monta produto a partir do banco ou dos dados da tela.
 */
public final class ProdutoFactory {
	private ProdutoFactory() {}

	/**
	 * Monta produto a partir de uma linha da consulta.
	 *
	 * @param rs resultado da consulta
	 * @return produto montado
	 * @throws SQLException se falhar ao ler o resultado
	 */
	public static Produto fromResultSet(ResultSet rs) throws SQLException {
		Categoria categoria = new Categoria(rs.getLong("id_categoria"), rs.getString("categoria_nome"),
				rs.getString("categoria_descricao"));
		UnidadeMedida unidade = new UnidadeMedida(rs.getLong("id_unidade"), rs.getString("unidade_sigla"),
				rs.getString("unidade_descricao"));

		return new Produto(
				rs.getLong("id_produto"),
				rs.getString("codigo"),
				rs.getString("nome"),
				rs.getString("descricao"),
				categoria,
				unidade,
				rs.getBigDecimal("preco_venda"),
				rs.getBigDecimal("estoque_minimo"),
				rs.getBigDecimal("qtd_estoque"),
				rs.getBoolean("ativo"));
	}

	/**
	 * Valida os campos da requisição e cria o produto.
	 *
	 * @param dados dados vindos da requisição
	 * @param id id do produto
	 * @return produto validado
	 */
	public static Produto fromDados(Dados dados, long id) {
		String codigo = dados.textoObrigatorio("codigo", "Informe o código do produto.");
		if (codigo.length() > 30) throw ErroRequisicao.invalido("O código pode ter no máximo 30 caracteres.");
		String nome = dados.textoObrigatorio("nome", "Informe o nome do produto.");
		if (nome.length() > 150) throw ErroRequisicao.invalido("O nome pode ter no máximo 150 caracteres.");
		String descricao = dados.texto("descricao");

		long idCategoria = dados.id("id_categoria", "Escolha a categoria do produto.");
		long idUnidade = dados.id("id_unidade", "Escolha a unidade de medida do produto.");

		BigDecimal precoVenda = Validator.dinheiro(
				dados.decimal("preco_venda", "Informe um preço de venda válido."), "o preço de venda");
		BigDecimal estoqueMinimo = Validator.quantidadeNaoNegativa(
				dados.decimalOpcional("estoque_minimo", BigDecimal.ZERO, "Informe um estoque mínimo válido."), "o estoque mínimo");

		boolean ativo = dados.booleano("ativo", true);

		return new Produto(id, codigo, nome, descricao.isEmpty() ? null : descricao,
				new Identificador(idCategoria), new Identificador(idUnidade),
				precoVenda, estoqueMinimo, null, ativo);
	}
}