package br.edu.unoesc.ebrick.http.handlers;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.Sessoes;
import br.edu.unoesc.ebrick.http.Cookies;
import br.edu.unoesc.ebrick.http.HttpUtils;

/**
 * Encerra a sessão ativa e manda o usuário de volta pro login.
 */
public class LogoutHandler extends Handler {
	/**
	 * Cria o handler pro caminho informado.
	 *
	 * @param requestURI URI da rota de logout
	 */
	public LogoutHandler(String requestURI) {
		super(requestURI);
	}

	/**
	 * Invalida a sessão, limpa o cookie e redireciona pro login.
	 *
	 * @param exchange troca HTTP da requisição
	 * @throws Exception se falhar ao responder ou redirecionar
	 */
	@Override
	protected void tratar(HttpExchange exchange) throws Exception {
		Sessoes.getInstancia().invalidarSessao(Cookies.getCookieSessao(exchange));
		Cookies.removerCookieSessao(exchange);
		HttpUtils.mudarLocation(exchange, HttpUtils.PAGINA_LOGIN);
	}
}