package br.edu.unoesc.ebrick.auth;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import br.edu.unoesc.ebrick.auth.entities.Sessao;
import br.edu.unoesc.ebrick.auth.entities.Usuario;

/** Sessões ativas, guardadas em memória (reiniciar o servidor desloga todos). */
public final class Sessoes {
	private static final Sessoes instancia = new Sessoes();

	public static Sessoes getInstancia() {
		return instancia;
	}

	/** 30 minutos sem uso. */
	public static final long TEMPO_SESSAO = 30L * 60 * 1000;
	private static final SecureRandom RANDOM = new SecureRandom();

	private final Map<String, Sessao> sessaoPorToken = new ConcurrentHashMap<>();

	private Sessoes() {}

	public String criarSessao(Usuario usuario) {
		removerExpiradas();

		byte[] bytes = new byte[32];
		String token;
		do {
			RANDOM.nextBytes(bytes);
			token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		} while (sessaoPorToken.putIfAbsent(token, new Sessao(usuario, token)) != null);

		return token;
	}

	/** Usuário dono do token, ou null se a sessão não existe ou expirou. Renova o prazo. */
	public Usuario getUsuarioPorToken(String token) {
		if (token == null) return null;

		Sessao sessao = sessaoPorToken.get(token);
		if (sessao == null) return null;
		if (sessao.expirou()) {
			sessaoPorToken.remove(token);
			return null;
		}
		sessao.reset();
		return sessao.getUsuario();
	}

	public boolean sessaoValida(String token) {
		return getUsuarioPorToken(token) != null;
	}

	public void invalidarSessao(String token) {
		if (token != null) sessaoPorToken.remove(token);
	}

	/**
	 * Desloga um usuário de todos os navegadores, exceto a sessão {@code manter}.
	 * Usado quando as permissões ou a senha dele mudam.
	 */
	public void invalidarUsuario(long idUsuario, String manter) {
		sessaoPorToken.values().removeIf(s ->
				s.getUsuario().getId() == idUsuario && !s.getToken().equals(manter));
	}

	private void removerExpiradas() {
		sessaoPorToken.values().removeIf(Sessao::expirou);
	}
}
