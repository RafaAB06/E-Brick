package br.edu.unoesc.ebrick.entities.fornecedores;

import java.sql.ResultSet;
import java.sql.SQLException;

import br.edu.unoesc.ebrick.http.Dados;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.validator.Validator;

/**
 * Monta fornecedor do banco ou dos dados enviados.
 */
public final class FornecedorFactory {
	private FornecedorFactory() {}

	/**
	 * Cria fornecedor a partir da linha do banco.
	 *
	 * @param rs linha da consulta
	 * @return fornecedor montado
	 * @throws SQLException se falhar ao ler a linha
	 */
	public static Fornecedor fromResultSet(ResultSet rs) throws SQLException {
		return new Fornecedor(
				rs.getLong("id_fornecedor"),
				rs.getString("razao_social"),
				rs.getString("nome_fantasia"),
				rs.getString("cnpj"),
				rs.getString("telefone"),
				rs.getString("email"),
				rs.getString("endereco"),
				rs.getString("cidade"),
				rs.getString("estado"),
				rs.getBoolean("ativo"));
	}

	/**
	 * Valida os dados da requisição e monta o fornecedor.
	 *
	 * @param dados dados da requisição
	 * @param id id do fornecedor
	 * @return fornecedor pronto pra salvar
	 */
	public static Fornecedor fromDados(Dados dados, long id) {
		String razaoSocial = dados.textoObrigatorio("razao_social", "Informe a razão social do fornecedor.");
		if (razaoSocial.length() > 150) throw ErroRequisicao.invalido("A razão social pode ter no máximo 150 caracteres.");

		return new Fornecedor(
				id,
				razaoSocial,
				vazioParaNulo(dados.textoMaximo("nome_fantasia", 150, "O nome fantasia")),
				Validator.cnpjFormatado(dados.texto("cnpj")),
				Validator.telefoneFormatado(dados.texto("telefone")),
				Validator.email(dados.texto("email")),
				vazioParaNulo(dados.textoMaximo("endereco", 200, "O endereço")),
				vazioParaNulo(dados.textoMaximo("cidade", 100, "A cidade")),
				Validator.uf(dados.texto("estado")),
				dados.booleano("ativo", true));
	}

	private static String vazioParaNulo(String texto) {
		return texto == null || texto.isBlank() ? null : texto;
	}
}