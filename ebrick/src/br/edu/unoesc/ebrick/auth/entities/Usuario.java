package br.edu.unoesc.ebrick.auth.entities;

import java.util.Collections;
import java.util.Set;
import java.util.TreeSet;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.entities.Identificador;

/**
 * Usuário autenticado, sem senha em memória (valida no banco via bcrypt).
 */
public class Usuario extends Identificador {
	private final String login;
	private final Set<String> permissoes;

	/**
	 * Monta o usuário com suas permissões travadas.
	 *
	 * @param id id do usuário
	 * @param login login de acesso
	 * @param permissoes permissões carregadas
	 */
	public Usuario(long id, String login, Set<String> permissoes) {
		super(id);
		this.login = login;
		this.permissoes = Collections.unmodifiableSet(new TreeSet<>(permissoes));
	}

	/**
	 * Devolve o login.
	 *
	 * @return login do usuário
	 */
	public String getLogin() {
		return login;
	}

	/**
	 * Devolve as permissões ordenadas e imutáveis.
	 *
	 * @return conjunto de permissões
	 */
	public Set<String> getPermissoes() {
		return permissoes;
	}

	/**
	 * Checa se tem a permissão informada.
	 *
	 * @param permissao código da permissão
	 * @return {@code true} se tiver
	 */
	public boolean temPermissao(String permissao) {
		return permissoes.contains(permissao);
	}

	/**
	 * Checa se pode abrir a aba (basta ter uma permissão dela).
	 *
	 * @param aba aba alvo
	 * @return {@code true} se tiver acesso
	 */
	public boolean podeAcessar(Aba aba) {
		for (String permissao : aba.getPermissoes()) {
			if (permissoes.contains(permissao)) return true;
		}
		return false;
	}
}