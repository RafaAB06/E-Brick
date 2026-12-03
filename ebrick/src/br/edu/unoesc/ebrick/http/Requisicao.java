package br.edu.unoesc.ebrick.http;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.entities.Usuario;

/**
 * Dados de entrada de uma ação de aba: troca HTTP, usuário autenticado e payload JSON.
 *
 * @param exchange troca HTTP da requisição
 * @param usuario usuário autenticado na sessão
 * @param dados dados JSON enviados no corpo da requisição
 */
public record Requisicao(HttpExchange exchange, Usuario usuario, Dados dados) {
}