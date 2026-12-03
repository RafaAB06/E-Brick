package br.edu.unoesc.ebrick.http.handlers;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.AuthUtils;
import br.edu.unoesc.ebrick.auth.entities.Usuario;
import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Resposta;

/**
 * Exige login. Sem sessão: páginas vão para o login; chamadas da tela
 * (POST) recebem 401, e o lib.js leva o usuário ao login.
 */
public class HandlerAutenticado extends HandlerBasico {
	public HandlerAutenticado(String requestPath) {
		super(requestPath);
	}

	@Override
	protected final void tratar(HttpExchange exchange) throws Exception {
		Usuario usuario = AuthUtils.getUsuarioAutenticado(exchange);

		if (usuario != null) {
			tratarAutenticado(exchange, usuario);
		} else if (HttpUtils.isGet(exchange)) {
			HttpUtils.mudarLocation(exchange, HttpUtils.PAGINA_LOGIN);
		} else {
			HttpUtils.send(exchange, Resposta.SESSAO_INVALIDA);
		}
	}

	protected void tratarAutenticado(HttpExchange exchange, Usuario usuario) throws Exception {
		super.tratar(exchange);
	}
}
