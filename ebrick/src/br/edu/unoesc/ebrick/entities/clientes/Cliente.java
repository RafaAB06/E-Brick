package br.edu.unoesc.ebrick.entities.clientes;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

/** Dados comuns a pessoa física e jurídica. O documento fica nas subclasses. */
public abstract class Cliente extends Identificador {
	private final String nome;
	private final String telefone;
	private final String email;
	private final String endereco;
	private final String cidade;
	private final String estado;
	private final boolean ativo;

	protected Cliente(long id, String nome, String telefone, String email, String endereco, String cidade,
			String estado, boolean ativo) {
		super(id);
		this.nome = nome;
		this.telefone = telefone;
		this.email = email;
		this.endereco = endereco;
		this.cidade = cidade;
		this.estado = estado;
		this.ativo = ativo;
	}

	/** "PF" ou "PJ", como na coluna cliente.tipo_pessoa. */
	public abstract String getTipoPessoa();

	/** CPF ou CNPJ, só dígitos. */
	public abstract String getDocumento();

	@Override
	public JSONObject toJsonObject() {
		return Json.objeto()
				.com("id", getId())
				.com("tipo_pessoa", getTipoPessoa())
				.com("nome", nome)
				.com("documento", getDocumento())
				.com("telefone", telefone)
				.com("email", email)
				.com("endereco", endereco)
				.com("cidade", cidade)
				.com("estado", estado)
				.com("ativo", ativo)
				.fim();
	}

	public String getNome() {
		return nome;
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
