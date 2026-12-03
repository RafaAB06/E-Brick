package br.edu.unoesc.ebrick.http.handlers;

import java.io.IOException;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Resposta;

/**
 * Handler base que garante uma resposta HTTP para toda requisição e centraliza o tratamento de erros.
 */
public abstract class Handler implements HttpHandler {
	private final String requestURI;

	/**
	 * Cria o handler associado à URI informada.
	 *
	 * @param requestURI URI base do handler
	 */
	protected Handler(String requestURI) {
		this.requestURI = requestURI;
	}

	/**
	 * Retorna a URI base do handler.
	 *
	 * @return URI configurada
	 */
	public String getRequestURI() {
		return requestURI;
	}

	/**
	 * Executa {@link #tratar(HttpExchange)}, trata exceções e fecha a troca HTTP ao finalizar.
	 *
	 * @param exchange troca HTTP da requisição
	 */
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

	/**
	 * Processa a lógica específica da requisição.
	 *
	 * @param exchange troca HTTP da requisição
	 * @throws Exception se ocorrer erro durante o processamento
	 */
	protected abstract void tratar(HttpExchange exchange) throws Exception;

	/**
	 * Envia a resposta de erro caso a resposta ainda não tenha sido iniciada.
	 *
	 * @param exchange troca HTTP da requisição
	 * @param resposta resposta de erro a ser enviada
	 */
	private static void responderErro(HttpExchange exchange, Resposta resposta) {
		if (exchange.getResponseCode() != -1) return; // a resposta já tinha começado
		try {
			HttpUtils.send(exchange, resposta);
		} catch (IOException ignorada) {
			// o navegador fechou a conexão
		}
	}
}