package br.edu.unoesc.ebrick.http;

import java.net.HttpURLConnection;

/**
 * Representa uma resposta HTTP simples com código de status e mensagem.
 */
public class Resposta {
	/** Resposta padrão de sucesso (200). */
	public static final Resposta PADRAO = new Resposta(HttpURLConnection.HTTP_OK, "Sucesso");
	/** Resposta para sessão expirada ou inválida (401). */
	public static final Resposta SESSAO_INVALIDA = new Resposta(HttpURLConnection.HTTP_UNAUTHORIZED, "Sua sessão expirou. Entre novamente.");
	/** Resposta para acesso negado por falta de permissão (403). */
	public static final Resposta SEM_PERMISSAO = new Resposta(HttpURLConnection.HTTP_FORBIDDEN, "Seu usuário não tem permissão para esta ação.");
	/** Resposta para rota ou recurso inexistente (404). */
	public static final Resposta NAO_ENCONTRADO = new Resposta(HttpURLConnection.HTTP_NOT_FOUND, "Recurso não encontrado.");
	/** Resposta para método HTTP não suportado (405). */
	public static final Resposta METODO_INVALIDO = new Resposta(HttpURLConnection.HTTP_BAD_METHOD, "Método não permitido.");
	/** Resposta para falha inesperada no servidor (500). */
	public static final Resposta ERRO_INTERNO = new Resposta(HttpURLConnection.HTTP_INTERNAL_ERROR, "Erro inesperado no servidor. Tente novamente.");

	private final int codigo;
	private final String mensagem;

	/**
	 * Cria uma resposta com código HTTP e mensagem informados.
	 *
	 * @param codigo código de status HTTP
	 * @param mensagem mensagem descritiva da resposta
	 */
	public Resposta(int codigo, String mensagem) {
		this.codigo = codigo;
		this.mensagem = mensagem;
	}

	/**
	 * Retorna o código de status HTTP.
	 *
	 * @return código HTTP
	 */
	public int getCodigo() {
		return codigo;
	}

	/**
	 * Retorna a mensagem da resposta.
	 *
	 * @return mensagem de texto
	 */
	public String getMensagem() {
		return mensagem;
	}

	/**
	 * Retorna a representação textual com código e mensagem.
	 *
	 * @return string formatada da resposta
	 */
	@Override
	public String toString() {
		return "Resposta [codigo=" + codigo + ", mensagem=" + mensagem + "]";
	}
}