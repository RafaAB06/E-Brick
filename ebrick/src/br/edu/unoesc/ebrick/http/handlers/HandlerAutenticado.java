package br.edu.unoesc.ebrick.http.handlers;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.AuthUtils;
import br.edu.unoesc.ebrick.auth.entities.Usuario;
import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Resposta;

/**
 * Handler base que exige usuário autenticado, redirecionando {@code GET} ao login ou retornando sessão inválida.
 */
public class HandlerAutenticado extends HandlerBasico {

	/**
	 * Cria o handler autenticado para a rota informada.
	 *
	 * @param requestPath URI base associada ao handler
	 */
	public HandlerAutenticado(String requestPath) {
		super(requestPath);
	}

	/**
	 * Valida a sessão do usuário antes de delegar, redirecionar {@code GET} ao login ou rejeitar a requisição.
	 *
	 * @param exchange troca HTTP da requisição
	 * @throws Exception se falhar ao verificar a autenticação ou responder
	 */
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

	/**
	 * Trata a requisição para um usuário já autenticado, delegando ao {@link HandlerBasico} por padrão.
	 *
	 * @param exchange troca HTTP da requisição
	 * @param usuario usuário autenticado na sessão
	 * @throws Exception se falhar ao processar ou responder a requisição
	 */
	protected void tratarAutenticado(HttpExchange exchange, Usuario usuario) throws Exception {
		super.tratar(exchange);
	}
}