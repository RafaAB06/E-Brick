package br.edu.unoesc.ebrick.entities.fornecedores;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

/**
 * Fornecedor cadastrado no sistema.
 */
public class Fornecedor extends Identificador {
	private final String razaoSocial;
	private final String nomeFantasia;
	private final String cnpj;
	private final String telefone;
	private final String email;
	private final String endereco;
	private final String cidade;
	private final String estado;
	private final boolean ativo;

	/**
	 * Monta o fornecedor.
	 *
	 * @param id id do fornecedor
	 * @param razaoSocial razão social
	 * @param nomeFantasia nome fantasia
	 * @param cnpj CNPJ formatado ou nulo
	 * @param telefone telefone
	 * @param email e-mail
	 * @param endereco endereço
	 * @param cidade cidade
	 * @param estado UF
	 * @param ativo se tá ativo
	 */
	public Fornecedor(long id, String razaoSocial, String nomeFantasia, String cnpj, String telefone, String email,
			String endereco, String cidade, String estado, boolean ativo) {
		super(id);
		this.razaoSocial = razaoSocial;
		this.nomeFantasia = nomeFantasia;
		this.cnpj = cnpj;
		this.telefone = telefone;
		this.email = email;
		this.endereco = endereco;
		this.cidade = cidade;
		this.estado = estado;
		this.ativo = ativo;
	}

	/**
	 * Gera o json do fornecedor.
	 *
	 * @return objeto json
	 */
	@Override
	public JSONObject toJsonObject() {
		return Json.objeto()
				.com("id", getId())
				.com("razao_social", razaoSocial)
				.com("nome_fantasia", nomeFantasia)
				.com("cnpj", cnpj)
				.com("telefone", telefone)
				.com("email", email)
				.com("endereco", endereco)
				.com("cidade", cidade)
				.com("estado", estado)
				.com("ativo", ativo)
				.fim();
	}

	/**
	 * Pega a razão social.
	 *
	 * @return razão social
	 */
	public String getRazaoSocial() {
		return razaoSocial;
	}

	/**
	 * Pega o nome fantasia.
	 *
	 * @return nome fantasia
	 */
	public String getNomeFantasia() {
		return nomeFantasia;
	}

	/**
	 * Pega o CNPJ.
	 *
	 * @return CNPJ
	 */
	public String getCNPJ() {
		return cnpj;
	}

	/**
	 * Pega o telefone.
	 *
	 * @return telefone
	 */
	public String getTelefone() {
		return telefone;
	}

	/**
	 * Pega o e-mail.
	 *
	 * @return e-mail
	 */
	public String getEmail() {
		return email;
	}

	/**
	 * Pega o endereço.
	 *
	 * @return endereço
	 */
	public String getEndereco() {
		return endereco;
	}

	/**
	 * Pega a cidade.
	 *
	 * @return cidade
	 */
	public String getCidade() {
		return cidade;
	}

	/**
	 * Pega a UF.
	 *
	 * @return UF
	 */
	public String getEstado() {
		return estado;
	}

	/**
	 * Diz se tá ativo.
	 *
	 * @return {@code true} se ativo
	 */
	public boolean isAtivo() {
		return ativo;
	}
}