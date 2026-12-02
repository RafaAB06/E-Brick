package br.edu.unoesc.ebrick.http.handlers;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.AuthUtils;
import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Resposta;

/** Raiz do site: manda para o início (logado) ou para o login. Qualquer outro caminho: 404. */
public class HandlerPadrao extends Handler {
	public HandlerPadrao(String requestURI) {
		super(requestURI);
	}

	@Override
	protected void tratar(HttpExchange exchange) throws Exception {
		String caminho = exchange.getRequestURI().getPath();

		if (!caminho.equals("/")) {
			HttpUtils.send(exchange, Resposta.NAO_ENCONTRADO);
		} else if (!HttpUtils.isGet(exchange)) {
			HttpUtils.send(exchange, Resposta.METODO_INVALIDO);
		} else {
			HttpUtils.mudarLocation(exchange, AuthUtils.autenticado(exchange) ? HttpUtils.PAGINA_INICIO : HttpUtils.PAGINA_LOGIN);
		}
	}
}
