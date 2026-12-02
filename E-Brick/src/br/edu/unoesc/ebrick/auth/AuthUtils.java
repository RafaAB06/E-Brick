package br.edu.unoesc.ebrick.auth;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.entities.Usuario;
import br.edu.unoesc.ebrick.http.Cookies;

public final class AuthUtils {
	private AuthUtils() {}

	/** Usuário logado nesta requisição, ou null. */
	public static Usuario getUsuarioAutenticado(HttpExchange exchange) {
		return Sessoes.getInstancia().getUsuarioPorToken(Cookies.getCookieSessao(exchange));
	}

	public static boolean autenticado(HttpExchange exchange) {
		return getUsuarioAutenticado(exchange) != null;
	}
}
