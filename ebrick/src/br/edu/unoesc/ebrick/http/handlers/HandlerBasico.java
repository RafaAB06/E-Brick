package br.edu.unoesc.ebrick.http.handlers;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.nio.file.Files;
import java.nio.file.Path;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Resposta;

/**
 * Serve as páginas da pasta {@code web/} que ficam no caminho do handler
 * (ex.: /vendas/index.html, /vendas/vendas.js).
 */
public class HandlerBasico extends Handler {
	/** Pasta das páginas, relativa à pasta onde o sistema é executado (E-Brick). */
	public static final Path PASTA_WEB = Path.of("web").toAbsolutePath().normalize();

	public HandlerBasico(String requestURI) {
		super(requestURI);
	}

	@Override
	protected void tratar(HttpExchange exchange) throws Exception {
		if (HttpUtils.isGet(exchange)) {
			tratarGet(exchange);
		} else {
			tratarOutroMetodo(exchange);
		}
	}

	protected void tratarGet(HttpExchange exchange) throws IOException {
		String caminho = exchange.getRequestURI().getPath();

		if (caminho.equals(getRequestURI()) || caminho.equals(getRequestURI() + "/")) {
			HttpUtils.mudarLocation(exchange, getRequestURI() + "/index.html");
		} else if (!servirArquivo(exchange, caminho)) {
			handleGetSemPagina(exchange);
		}
	}

	protected void tratarOutroMetodo(HttpExchange exchange) throws Exception {
		HttpUtils.send(exchange, Resposta.METODO_INVALIDO);
	}

	protected void handleGetSemPagina(HttpExchange exchange) throws IOException {
		HttpUtils.send(exchange, Resposta.NAO_ENCONTRADO);
	}

	/**
	 * Envia o arquivo de web/ correspondente ao caminho. Recusa qualquer
	 * caminho que saia da pasta web (ex.: /vendas/../../src/...).
	 */
	protected static boolean servirArquivo(HttpExchange exchange, String caminhoUri) throws IOException {
		Path arquivo = PASTA_WEB.resolve(caminhoUri.replaceFirst("^/+", "")).normalize();
		if (!arquivo.startsWith(PASTA_WEB) || !Files.isRegularFile(arquivo)) {
			return false;
		}

		byte[] bytes = Files.readAllBytes(arquivo);
		HttpUtils.send(exchange, HttpURLConnection.HTTP_OK, bytes, HttpUtils.tipoDoArquivo(arquivo.getFileName().toString()));
		return true;
	}
}
