package br.edu.unoesc.ebrick.http;

import com.sun.net.httpserver.HttpExchange;

import br.edu.unoesc.ebrick.auth.entities.Usuario;

/** O que cada ação de uma aba recebe: a troca HTTP, o usuário logado e os dados enviados. */
public record Requisicao(HttpExchange exchange, Usuario usuario, Dados dados) {
}
