package br.edu.unoesc.ebrick.entities.clientes;

import java.sql.ResultSet;
import java.sql.SQLException;

import br.edu.unoesc.ebrick.http.Dados;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.validator.Validator;

/** Monta instâncias de cliente a partir do banco ou da requisição. */
public final class ClienteFactory {
	private ClienteFactory() {}

	/** Cria o cliente a partir de uma linha da vw_clientes_completo. */
	public static Cliente fromResultSet(ResultSet rs) throws SQLException {
		long id = rs.getLong("id");
		String nome = rs.getString("nome");
		String telefone = rs.getString("telefone");
		String email = rs.getString("email");
		String endereco = rs.getString("endereco");
		String cidade = rs.getString("cidade");
		String estado = rs.getString("estado");
		boolean ativo = rs.getBoolean("ativo");
		String documento = rs.getString("documento");

		if (PessoaJuridica.TIPO.equals(rs.getString("tipo_pessoa"))) {
			return new PessoaJuridica(id, nome, telefone, email, endereco, cidade, estado, ativo, documento);
		}
		return new PessoaFisica(id, nome, telefone, email, endereco, cidade, estado, ativo, documento);
	}

	/** Valida os dados da requisição e monta um PF ou PJ. */
	public static Cliente fromDados(Dados dados, long id) {
		String tipo = dados.texto("tipo_pessoa").toUpperCase();
		if (!tipo.equals(PessoaFisica.TIPO) && !tipo.equals(PessoaJuridica.TIPO)) {
			throw ErroRequisicao.invalido("Escolha se o cliente é pessoa física ou jurídica.");
		}
		boolean fisica = tipo.equals(PessoaFisica.TIPO);

		String nome = dados.textoObrigatorio("nome", fisica ? "Informe o nome do cliente." : "Informe a razão social do cliente.");
		if (nome.length() > 150) throw ErroRequisicao.invalido("O nome pode ter no máximo 150 caracteres.");

		String telefone = Validator.telefoneFormatado(dados.texto("telefone"));
		String email = Validator.email(dados.texto("email"));
		String endereco = vazioParaNulo(dados.textoMaximo("endereco", 200, "O endereço"));
		String cidade = vazioParaNulo(dados.textoMaximo("cidade", 100, "A cidade"));
		String estado = Validator.uf(dados.texto("estado"));
		boolean ativo = dados.booleano("ativo", true);

		if (fisica) {
			String cpf = Validator.cpf(dados.texto("documento"));
			return new PessoaFisica(id, nome, telefone, email, endereco, cidade, estado, ativo, cpf);
		}
		String cnpj = Validator.cnpj(dados.texto("documento"));
		return new PessoaJuridica(id, nome, telefone, email, endereco, cidade, estado, ativo, cnpj);
	}

	private static String vazioParaNulo(String texto) {
		return texto == null || texto.isBlank() ? null : texto;
	}
}