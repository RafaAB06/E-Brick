package br.edu.unoesc.ebrick.http;

import java.net.HttpURLConnection;

/**
 * Erro que deve chegar ao usuário: carrega o código HTTP e uma mensagem
 * em português, pronta para ser mostrada na tela.
 */
public class ErroRequisicao extends RuntimeException {
	private static final long serialVersionUID = 1L;

	private final int codigo;

	public ErroRequisicao(int codigo, String mensagem) {
		super(mensagem);
		this.codigo = codigo;
	}

	public int getCodigo() {
		return codigo;
	}

	/** Dado enviado não passou na validação (400). */
	public static ErroRequisicao invalido(String mensagem) {
		return new ErroRequisicao(HttpURLConnection.HTTP_BAD_REQUEST, mensagem);
	}

	/** Operação não pode ser feita no estado atual do registro (409). */
	public static ErroRequisicao conflito(String mensagem) {
		return new ErroRequisicao(HttpURLConnection.HTTP_CONFLICT, mensagem);
	}

	public static ErroRequisicao naoEncontrado(String mensagem) {
		return new ErroRequisicao(HttpURLConnection.HTTP_NOT_FOUND, mensagem);
	}

	public static ErroRequisicao proibido(String mensagem) {
		return new ErroRequisicao(HttpURLConnection.HTTP_FORBIDDEN, mensagem);
	}
}
