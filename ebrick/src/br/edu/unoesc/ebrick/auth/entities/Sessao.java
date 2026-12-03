package br.edu.unoesc.ebrick.auth.entities;

import br.edu.unoesc.ebrick.auth.Sessoes;

/**
 * Sessão de login; cai depois de um tempo parada.
 */
public final class Sessao {
	private final Usuario usuario;
	private final String token;
	private volatile long ultimoUso;

	/**
	 * Cria a sessão e já marca o horário inicial.
	 *
	 * @param usuario usuário logado
	 * @param token token da sessão
	 */
	public Sessao(Usuario usuario, String token) {
		this.usuario = usuario;
		this.token = token;
		reset();
	}

	/**
	 * Atualiza o último uso pra agora.
	 */
	public void reset() {
		ultimoUso = System.currentTimeMillis();
	}

	/**
	 * Vê se passou do limite sem uso.
	 *
	 * @return {@code true} se expirou
	 */
	public boolean expirou() {
		return System.currentTimeMillis() >= ultimoUso + Sessoes.TEMPO_SESSAO;
	}

	/**
	 * Devolve o token.
	 *
	 * @return token da sessão
	 */
	public String getToken() {
		return token;
	}

	/**
	 * Devolve o usuário.
	 *
	 * @return usuário da sessão
	 */
	public Usuario getUsuario() {
		return usuario;
	}
}