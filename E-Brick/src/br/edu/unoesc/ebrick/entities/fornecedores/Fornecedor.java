package br.edu.unoesc.ebrick.entities.fornecedores;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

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

	public String getRazaoSocial() {
		return razaoSocial;
	}

	public String getNomeFantasia() {
		return nomeFantasia;
	}

	public String getCNPJ() {
		return cnpj;
	}

	public String getTelefone() {
		return telefone;
	}

	public String getEmail() {
		return email;
	}

	public String getEndereco() {
		return endereco;
	}

	public String getCidade() {
		return cidade;
	}

	public String getEstado() {
		return estado;
	}

	public boolean isAtivo() {
		return ativo;
	}
}
