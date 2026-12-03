package br.edu.unoesc.ebrick.http;

import java.net.HttpURLConnection;

/**
 * Exceção de requisição com código de status HTTP e mensagem voltada ao usuário.
 */
public class ErroRequisicao extends RuntimeException {
	private static final long serialVersionUID = 1L;

	private final int codigo;

	/**
	 * Cria uma exceção com código HTTP e mensagem para o cliente.
	 *
	 * @param codigo código de status HTTP
	 * @param mensagem mensagem de erro para exibição
	 */
	public ErroRequisicao(int codigo, String mensagem) {
		super(mensagem);
		this.codigo = codigo;
	}

	/**
	 * Retorna o código de status HTTP associado ao erro.
	 *
	 * @return código HTTP
	 */
	public int getCodigo() {
		return codigo;
	}

	/**
	 * Cria erro de requisição inválida (400).
	 *
	 * @param mensagem mensagem de validação
	 * @return exceção com status 400
	 */
	public static ErroRequisicao invalido(String mensagem) {
		return new ErroRequisicao(HttpURLConnection.HTTP_BAD_REQUEST, mensagem);
	}

	/**
	 * Cria erro de conflito com o estado atual do recurso (409).
	 *
	 * @param mensagem mensagem de conflito
	 * @return exceção com status 409
	 */
	public static ErroRequisicao conflito(String mensagem) {
		return new ErroRequisicao(HttpURLConnection.HTTP_CONFLICT, mensagem);
	}

	/**
	 * Cria erro de recurso não encontrado (404).
	 *
	 * @param mensagem mensagem de recurso ausente
	 * @return exceção com status 404
	 */
	public static ErroRequisicao naoEncontrado(String mensagem) {
		return new ErroRequisicao(HttpURLConnection.HTTP_NOT_FOUND, mensagem);
	}

	/**
	 * Cria erro de acesso proibido (403).
	 *
	 * @param mensagem mensagem de acesso negado
	 * @return exceção com status 403
	 */
	public static ErroRequisicao proibido(String mensagem) {
		return new ErroRequisicao(HttpURLConnection.HTTP_FORBIDDEN, mensagem);
	}
}