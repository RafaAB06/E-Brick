package br.edu.unoesc.ebrick.http.handlers;

import java.sql.SQLException;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.auth.Permissoes;
import br.edu.unoesc.ebrick.entities.clientes.ClienteFactory;
import br.edu.unoesc.ebrick.entities.clientes.ClienteRepository;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.http.Requisicao;

/** Aba Clientes (RF04). */
public final class ClientesHandler extends HandlerAba {
	private final ClienteRepository clientes = ClienteRepository.getInstancia();

	public ClientesHandler() {
		super(Aba.CLIENTES);

		rota("buscar_clientes", null, this::buscarClientes);
		rota("adicionar_cliente", Permissoes.CADASTRAR_CLIENTE, this::adicionarCliente);
		rota("atualizar_cliente", Permissoes.EDITAR_CLIENTE, this::atualizarCliente);
		// Não existe permissão própria para excluir cliente: quem edita, exclui.
		rota("excluir_cliente", Permissoes.EDITAR_CLIENTE, this::excluirCliente);
	}

	private Object buscarClientes(Requisicao r) throws SQLException {
		Pagina p = Pagina.de(r.dados());
		return Json.lista(clientes.listar(p.pesquisa(), p.ordem(), p.inicio(), p.qtd()));
	}

	private Object adicionarCliente(Requisicao r) throws SQLException {
		long id = clientes.inserir(ClienteFactory.fromDados(r.dados(), 0));
		return Json.objeto().com("id", id).fim();
	}

	private Object atualizarCliente(Requisicao r) throws SQLException {
		long id = r.dados().id("id", "Cliente inválido.");
		clientes.atualizar(ClienteFactory.fromDados(r.dados(), id));
		return null;
	}

	private Object excluirCliente(Requisicao r) throws SQLException {
		clientes.excluir(r.dados().id("id", "Cliente inválido."));
		return null;
	}
}
