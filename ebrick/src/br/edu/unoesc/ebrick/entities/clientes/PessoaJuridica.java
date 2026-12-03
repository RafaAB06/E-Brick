package br.edu.unoesc.ebrick.entities.clientes;

import org.json.JSONObject;

/**
 * Cliente pessoa jurídica.
 */
public class PessoaJuridica extends Cliente {
	public static final String TIPO = "PJ";

	private final String cnpj;

	/**
	 * Cria um cliente PJ.
	 *
	 * @param id id do cliente
	 * @param nome razão social ou nome
	 * @param telefone telefone de contato
	 * @param email e-mail
	 * @param endereco logradouro/endereço
	 * @param cidade cidade
	 * @param estado UF
	 * @param ativo se tá ativo
	 * @param cnpj CNPJ do cliente
	 */
	public PessoaJuridica(long id, String nome, String telefone, String email, String endereco, String cidade,
			String estado, boolean ativo, String cnpj) {
		super(id, nome, telefone, email, endereco, cidade, estado, ativo);
		this.cnpj = cnpj;
	}

	/**
	 * Devolve o CNPJ.
	 *
	 * @return CNPJ
	 */
	public String getCNPJ() {
		return cnpj;
	}

	/**
	 * Devolve o tipo {@code "PJ"}.
	 *
	 * @return tipo de pessoa
	 */
	@Override
	public String getTipoPessoa() {
		return TIPO;
	}

	/**
	 * Devolve o CNPJ como documento principal.
	 *
	 * @return CNPJ
	 */
	@Override
	public String getDocumento() {
		return cnpj;
	}

	/**
	 * Monta o JSON do cliente incluindo o CNPJ.
	 *
	 * @return objeto JSON
	 */
	@Override
	public JSONObject toJsonObject() {
		JSONObject json = super.toJsonObject();
		json.put("cnpj", cnpj);
		return json;
	}
}