package br.edu.unoesc.ebrick.auth;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.entities.Usuario;
import br.edu.unoesc.ebrick.http.Cookies;

/**
 * Funções auxiliares para verificar autenticação de requisições HTTP.
 */
public final class AuthUtils {

	private AuthUtils() {}

	/**
	 * Recupera o usuário associado ao cookie de sessão da requisição.
	 *
	 * @param exchange troca HTTP da requisição atual
	 * @return usuário autenticado ou {@code null} se a sessão for inválida ou inexistente
	 */
	public static Usuario getUsuarioAutenticado(HttpExchange exchange) {
		return Sessoes.getInstancia().getUsuarioPorToken(Cookies.getCookieSessao(exchange));
	}

	/**
	 * Informa se a requisição pertence a um usuário autenticado.
	 *
	 * @param exchange troca HTTP da requisição atual
	 * @return {@code true} se houver um usuário autenticado na sessão
	 */
	public static boolean autenticado(HttpExchange exchange) {
		return getUsuarioAutenticado(exchange) != null;
	}
}