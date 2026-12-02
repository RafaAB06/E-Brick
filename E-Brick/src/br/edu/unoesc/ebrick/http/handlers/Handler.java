package br.edu.unoesc.ebrick.http.handlers;

import java.io.IOException;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Resposta;

/**
 * Base de todos os handlers. Garante que toda requisição recebe resposta:
 * se algo der errado no meio, o navegador recebe a mensagem de erro em vez de
 * ficar esperando até estourar o tempo.
 */
public abstract class Handler implements HttpHandler {
	private final String requestURI;

	protected Handler(String requestURI) {
		this.requestURI = requestURI;
	}

	public String getRequestURI() {
		return requestURI;
	}

	@Override
	public final void handle(HttpExchange exchange) {
		try {
			tratar(exchange);
			if (exchange.getResponseCode() == -1) {
				HttpUtils.send(exchange, Resposta.NAO_ENCONTRADO);
			}
		} catch (ErroRequisicao e) {
			responderErro(exchange, new Resposta(e.getCodigo(), e.getMessage()));
		} catch (Exception e) {
			System.err.println("Erro em " + exchange.getRequestMethod() + " " + exchange.getRequestURI());
			e.printStackTrace();
			responderErro(exchange, Resposta.ERRO_INTERNO);
		} finally {
			exchange.close();
		}
	}

	protected abstract void tratar(HttpExchange exchange) throws Exception;

	private static void responderErro(HttpExchange exchange, Resposta resposta) {
		if (exchange.getResponseCode() != -1) return; // a resposta já tinha começado
		try {
			HttpUtils.send(exchange, resposta);
		} catch (IOException ignorada) {
			// o navegador fechou a conexão
		}
	}
}
