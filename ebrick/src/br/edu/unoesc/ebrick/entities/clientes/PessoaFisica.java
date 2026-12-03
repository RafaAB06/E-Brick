package br.edu.unoesc.ebrick.entities.clientes;

import org.json.JSONObject;

/** Cliente pessoa física. */
public class PessoaFisica extends Cliente {
	public static final String TIPO = "PF";

	private final String cpf;

	/** Monta o cliente PF. */
	public PessoaFisica(long id, String nome, String telefone, String email, String endereco, String cidade,
			String estado, boolean ativo, String cpf) {
		super(id, nome, telefone, email, endereco, cidade, estado, ativo);
		this.cpf = cpf;
	}

	/** Devolve o CPF do cliente. */
	public String getCPF() {
		return cpf;
	}

	/** Devolve o tipo PF. */
	@Override
	public String getTipoPessoa() {
		return TIPO;
	}

	/** Devolve o CPF como documento. */
	@Override
	public String getDocumento() {
		return cpf;
	}

	/** Gera o json do cliente com o CPF. */
	@Override
	public JSONObject toJsonObject() {
		JSONObject json = super.toJsonObject();
		json.put("cpf", cpf);
		return json;
	}
}