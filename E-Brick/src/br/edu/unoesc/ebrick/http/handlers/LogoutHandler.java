package br.edu.unoesc.ebrick.http.handlers;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.Sessoes;
import br.edu.unoesc.ebrick.http.Cookies;
import br.edu.unoesc.ebrick.http.HttpUtils;

public class LogoutHandler extends Handler {
	public LogoutHandler(String requestURI) {
		super(requestURI);
	}

	@Override
	protected void tratar(HttpExchange exchange) throws Exception {
		Sessoes.getInstancia().invalidarSessao(Cookies.getCookieSessao(exchange));
		Cookies.removerCookieSessao(exchange);
		HttpUtils.mudarLocation(exchange, HttpUtils.PAGINA_LOGIN);
	}
}
