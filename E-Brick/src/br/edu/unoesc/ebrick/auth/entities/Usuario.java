package br.edu.unoesc.ebrick.auth.entities;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.entities.Identificador;

/**
 * Usuário autenticado. A senha não fica em memória: o login é conferido no
 * banco com bcrypt (fn_autenticar_usuario).
 */
public class Usuario extends Identificador {
	private final String login;
	private final Set<String> permissoes;

	public Usuario(long id, String login, Set<String> permissoes) {
		super(id);
		this.login = login;
		this.permissoes = Collections.unmodifiableSet(new TreeSet<>(permissoes));
	}

	public String getLogin() {
		return login;
	}

	public Set<String> getPermissoes() {
		return permissoes;
	}

	public boolean temPermissao(String permissao) {
		return permissoes.contains(permissao);
	}

	public boolean podeAcessar(Aba aba) {
		for (String permissao : aba.getPermissoes()) {
			if (permissoes.contains(permissao)) return true;
		}
		return false;
	}
}
