package br.edu.unoesc.ebrick.http.handlers;

import java.net.HttpURLConnection;
import java.nio.file.Files;
import java.nio.file.Path;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.http.HttpUtils;
import br.edu.unoesc.ebrick.http.Resposta;

/**
 * Handler que serve um único arquivo em {@code GET} na URI configurada.
 */
public class FileHandler extends Handler {
	private final Path arquivo;

	/**
	 * Cria o handler para servir o arquivo indicado na URI informada.
	 *
	 * @param uri URI exata exposta pelo handler
	 * @param arquivo caminho do arquivo a ser enviado
	 */
	public FileHandler(String uri, String arquivo) {
		super(uri);
		this.arquivo = Path.of(arquivo);
	}

	/**
	 * Envia o conteúdo do arquivo em {@code GET} ou responde com método inválido ou não encontrado.
	 *
	 * @param exchange troca HTTP da requisição
	 * @throws Exception se falhar ao ler o arquivo ou enviar a resposta
	 */
	@Override
	protected void tratar(HttpExchange exchange) throws Exception {
		if (!HttpUtils.isGet(exchange)) {
			HttpUtils.send(exchange, Resposta.METODO_INVALIDO);
		} else if (!exchange.getRequestURI().getPath().equals(getRequestURI())) {
			HttpUtils.send(exchange, Resposta.NAO_ENCONTRADO);
		} else {
			HttpUtils.send(exchange, HttpURLConnection.HTTP_OK, Files.readAllBytes(arquivo),
					HttpUtils.tipoDoArquivo(arquivo.getFileName().toString()));
		}
	}
}