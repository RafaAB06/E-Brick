package br.edu.unoesc.ebrick.http;

import java.net.HttpURLConnection;

public class Resposta {
	public static final Resposta PADRAO = new Resposta(HttpURLConnection.HTTP_OK, "Sucesso");
	public static final Resposta SESSAO_INVALIDA = new Resposta(HttpURLConnection.HTTP_UNAUTHORIZED, "Sua sessão expirou. Entre novamente.");
	public static final Resposta SEM_PERMISSAO = new Resposta(HttpURLConnection.HTTP_FORBIDDEN, "Seu usuário não tem permissão para esta ação.");
	public static final Resposta NAO_ENCONTRADO = new Resposta(HttpURLConnection.HTTP_NOT_FOUND, "Recurso não encontrado.");
	public static final Resposta METODO_INVALIDO = new Resposta(HttpURLConnection.HTTP_BAD_METHOD, "Método não permitido.");
	public static final Resposta ERRO_INTERNO = new Resposta(HttpURLConnection.HTTP_INTERNAL_ERROR, "Erro inesperado no servidor. Tente novamente.");

	private final int codigo;
	private final String mensagem;

	public Resposta(int codigo, String mensagem) {
		this.codigo = codigo;
		this.mensagem = mensagem;
	}

	public int getCodigo() {
		return codigo;
	}

	public String getMensagem() {
		return mensagem;
	}

	@Override
	public String toString() {
		return "Resposta [codigo=" + codigo + ", mensagem=" + mensagem + "]";
	}
}
