package br.edu.unoesc.ebrick.http;

import java.util.List;

import com.sun.net.httpserver.HttpExchange;

/**
 * Utilitário para leitura e manipulação do cookie de sessão HTTP.
 */
public final class Cookies {
	private Cookies() {}

	private static final String NOME_SESSAO = "sessionid";

	/**
	 * Adiciona o cookie de sessão com flags {@code HttpOnly} e {@code SameSite=Strict}.
	 *
	 * @param exchange troca HTTP da resposta
	 * @param token identificador da sessão
	 */
	public static void addCookieSessao(HttpExchange exchange, String token) {
		String cookie = String.format("%s=%s; Path=/; HttpOnly; SameSite=Strict", NOME_SESSAO, token);
		exchange.getResponseHeaders().add("Set-Cookie", cookie);
	}

	/**
	 * Expira o cookie de sessão definindo {@code Max-Age=0}.
	 *
	 * @param exchange troca HTTP da resposta
	 */
	public static void removerCookieSessao(HttpExchange exchange) {
		exchange.getResponseHeaders().add("Set-Cookie",
				NOME_SESSAO + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");
	}

	/**
	 * Extrai o valor do cookie de sessão da requisição, ou {@code null} se ausente.
	 *
	 * @param exchange troca HTTP da requisição
	 * @return token da sessão ou {@code null}
	 */
	public static String getCookieSessao(HttpExchange exchange) {
		List<String> cabecalhos = exchange.getRequestHeaders().get("Cookie");
		if (cabecalhos == null) return null;

		for (String cabecalho : cabecalhos) {
			for (String par : cabecalho.split(";")) {
				String[] partes = par.trim().split("=", 2);
				if (partes.length == 2 && partes[0].equals(NOME_SESSAO) && !partes[1].isEmpty()) {
					return partes[1];
				}
			}
		}
		return null;
	}
}