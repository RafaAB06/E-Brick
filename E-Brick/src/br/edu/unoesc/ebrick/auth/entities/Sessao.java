package br.edu.unoesc.ebrick.auth.entities;

import br.edu.unoesc.ebrick.auth.Sessoes;

/** Sessão de login. Expira após {@link Sessoes#TEMPO_SESSAO} sem uso. */
public final class Sessao {
	private final Usuario usuario;
	private final String token;
	private volatile long ultimoUso;

	public Sessao(Usuario usuario, String token) {
		this.usuario = usuario;
		this.token = token;
		reset();
	}

	public void reset() {
		ultimoUso = System.currentTimeMillis();
	}

	public boolean expirou() {
		return System.currentTimeMillis() >= ultimoUso + Sessoes.TEMPO_SESSAO;
	}

	public String getToken() {
		return token;
	}

	public Usuario getUsuario() {
		return usuario;
	}
}
