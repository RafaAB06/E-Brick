package br.edu.unoesc.ebrick.http.handlers;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.AuthUtils;
import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Resposta;

/**
 * Handler padrão: redireciona {@code /} para início ou login e retorna 404 para outros caminhos.
 */
public class HandlerPadrao extends Handler {

	/**
	 * Cria o handler padrão para a URI informada.
	 *
	 * @param requestURI URI base associada ao handler
	 */
	public HandlerPadrao(String requestURI) {
		super(requestURI);
	}

	/**
	 * Trata {@code GET /} redirecionando conforme autenticação, ou retorna 404/método inválido.
	 *
	 * @param exchange troca HTTP da requisição
	 * @throws Exception se falhar ao enviar a resposta ou redirecionar
	 */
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