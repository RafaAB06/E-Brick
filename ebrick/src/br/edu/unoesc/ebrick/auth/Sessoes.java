package br.edu.unoesc.ebrick.auth;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import br.edu.unoesc.ebrick.auth.entities.Sessao;
import br.edu.unoesc.ebrick.auth.entities.Usuario;

/**
 * Controle de sessões em memória. Reiniciou, caiu tudo.
 */
public final class Sessoes {
	private static final Sessoes instancia = new Sessoes();

	/**
	 * Devolve a instância única.
	 *
	 * @return instância de {@code Sessoes}
	 */
	public static Sessoes getInstancia() {
		return instancia;
	}

	/** Tempo máximo de sessão inativa em milissegundos (30 min). */
	public static final long TEMPO_SESSAO = 30L * 60 * 1000;
	private static final SecureRandom RANDOM = new SecureRandom();

	private final Map<String, Sessao> sessaoPorToken = new ConcurrentHashMap<>();

	private Sessoes() {}

	/**
	 * Gera um token e abre uma sessão pro usuário.
	 *
	 * @param usuario usuário que logou
	 * @return token da sessão criada
	 */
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

	/**
	 * Busca o usuário pelo token e renova o tempo da sessão.
	 *
	 * @param token token da sessão
	 * @return usuário logado, ou {@code null} se não existir ou já era
	 */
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

	/**
	 * Diz se o token ainda vale.
	 *
	 * @param token token da sessão
	 * @return {@code true} se ativa
	 */
	public boolean sessaoValida(String token) {
		return getUsuarioPorToken(token) != null;
	}

	/**
	 * Mata uma sessão específica.
	 *
	 * @param token token da sessão
	 */
	public void invalidarSessao(String token) {
		if (token != null) sessaoPorToken.remove(token);
	}

	/**
	 * Derruba as outras sessões do usuário, menos a {@code manter}.
	 *
	 * @param idUsuario id do usuário
	 * @param manter token que fica vivo, ou {@code null} pra derrubar todas
	 */
	public void invalidarUsuario(long idUsuario, String manter) {
		sessaoPorToken.values().removeIf(s ->
				s.getUsuario().getId() == idUsuario && !s.getToken().equals(manter));
	}

	private void removerExpiradas() {
		sessaoPorToken.values().removeIf(Sessao::expirou);
	}
}