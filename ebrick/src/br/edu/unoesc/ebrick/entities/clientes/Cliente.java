package br.edu.unoesc.ebrick.entities.clientes;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

/** Base comum de PF e PJ; o documento fica nas subclasses. */
public abstract class Cliente extends Identificador {
	private final String nome;
	private final String telefone;
	private final String email;
	private final String endereco;
	private final String cidade;
	private final String estado;
	private final boolean ativo;

	/** Preenche os campos base do cliente. */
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

	/** Devolve "PF" ou "PJ". */
	public abstract String getTipoPessoa();

	/** Devolve o documento só com dígitos. */
	public abstract String getDocumento();

	/** Gera o json base do cliente. */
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

	/** Pega o nome. */
	public String getNome() {
		return nome;
	}

	/** Pega o telefone. */
	public String getTelefone() {
		return telefone;
	}

	/** Pega o email. */
	public String getEmail() {
		return email;
	}

	/** Pega o endereço. */
	public String getEndereco() {
		return endereco;
	}

	/** Pega a cidade. */
	public String getCidade() {
		return cidade;
	}

	/** Pega a UF. */
	public String getEstado() {
		return estado;
	}

	/** Diz se tá ativo. */
	public boolean isAtivo() {
		return ativo;
	}
}