package br.edu.unoesc.ebrick.http;

import java.util.List;

import com.sun.net.httpserver.HttpExchange;

public final class Cookies {
	private Cookies() {}

	private static final String NOME_SESSAO = "sessionid";

	/**
	 * HttpOnly: o JavaScript da página não lê o token.
	 * SameSite=Strict: outro site não consegue enviar requisições com a sessão.
	 */
	public static void addCookieSessao(HttpExchange exchange, String token) {
		String cookie = String.format("%s=%s; Path=/; HttpOnly; SameSite=Strict", NOME_SESSAO, token);
		exchange.getResponseHeaders().add("Set-Cookie", cookie);
	}

	public static void removerCookieSessao(HttpExchange exchange) {
		exchange.getResponseHeaders().add("Set-Cookie",
				NOME_SESSAO + "=; Path=/; Max-Age=0; HttpOnly; SameSite=Strict");
	}

	/**
	 * O navegador manda todos os cookies juntos: "a=1; sessionid=xyz; b=2".
	 * Cada par é separado por ";" e só o primeiro "=" divide nome e valor.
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
