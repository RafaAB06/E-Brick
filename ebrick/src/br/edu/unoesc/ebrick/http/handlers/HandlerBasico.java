package br.edu.unoesc.ebrick.http.handlers;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.nio.file.Files;
import java.nio.file.Path;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Resposta;

/**
 * Handler base para servir arquivos estáticos de {@code web/} associados a uma rota.
 */
public class HandlerBasico extends Handler {

	/** Pasta das páginas, relativa à pasta de execução do sistema. */
	public static final Path PASTA_WEB = Path.of("web").toAbsolutePath().normalize();

	/**
	 * Cria o handler para a rota informada.
	 *
	 * @param requestURI URI base associada ao handler
	 */
	public HandlerBasico(String requestURI) {
		super(requestURI);
	}

	/**
	 * Trata requisições {@code GET} ou delega outros métodos HTTP.
	 *
	 * @param exchange troca HTTP da requisição
	 * @throws Exception se falhar ao processar ou responder a requisição
	 */
	@Override
	protected void tratar(HttpExchange exchange) throws Exception {
		if (HttpUtils.isGet(exchange)) {
			tratarGet(exchange);
		} else {
			tratarOutroMetodo(exchange);
		}
	}

	/**
	 * Redireciona para {@code index.html} na raiz da rota ou serve o arquivo solicitado.
	 *
	 * @param exchange troca HTTP da requisição {@code GET}
	 * @throws IOException se falhar ao ler o arquivo ou enviar a resposta
	 */
	protected void tratarGet(HttpExchange exchange) throws IOException {
		String caminho = exchange.getRequestURI().getPath();

		if (caminho.equals(getRequestURI()) || caminho.equals(getRequestURI() + "/")) {
			HttpUtils.mudarLocation(exchange, getRequestURI() + "/index.html");
		} else if (!servirArquivo(exchange, caminho)) {
			handleGetSemPagina(exchange);
		}
	}

	/**
	 * Responde com método HTTP inválido para requisições não {@code GET}.
	 *
	 * @param exchange troca HTTP da requisição
	 * @throws Exception se falhar ao enviar a resposta
	 */
	protected void tratarOutroMetodo(HttpExchange exchange) throws Exception {
		HttpUtils.send(exchange, Resposta.METODO_INVALIDO);
	}

	/**
	 * Responde com recurso não encontrado quando não há página ou arquivo correspondente.
	 *
	 * @param exchange troca HTTP da requisição {@code GET}
	 * @throws IOException se falhar ao enviar a resposta
	 */
	protected void handleGetSemPagina(HttpExchange exchange) throws IOException {
		HttpUtils.send(exchange, Resposta.NAO_ENCONTRADO);
	}

	/**
	 * Envia o arquivo de {@code web/} bloqueando tentativas de sair do diretório base.
	 *
	 * @param exchange troca HTTP da requisição
	 * @param caminhoUri caminho da URI solicitado
	 * @return {@code true} se o arquivo foi encontrado e enviado; {@code false} caso contrário
	 * @throws IOException se falhar ao ler o arquivo ou enviar a resposta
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