package br.edu.unoesc.ebrick.http.handlers;

import java.sql.SQLException;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.auth.Permissoes;
import br.edu.unoesc.ebrick.entities.fornecedores.FornecedorFactory;
import br.edu.unoesc.ebrick.entities.fornecedores.FornecedorRepository;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.http.Requisicao;

/** Aba Fornecedores (RF03). */
public final class FornecedoresHandler extends HandlerAba {
	private final FornecedorRepository fornecedores = FornecedorRepository.getInstancia();

	public FornecedoresHandler() {
		super(Aba.FORNECEDORES);

		rota("buscar_fornecedores", null, this::buscarFornecedores);
		rota("adicionar_fornecedor", Permissoes.CADASTRAR_FORNECEDOR, this::adicionarFornecedor);
		rota("atualizar_fornecedor", Permissoes.EDITAR_FORNECEDOR, this::atualizarFornecedor);
		// Não existe permissão própria para excluir fornecedor: quem edita, exclui.
		rota("excluir_fornecedor", Permissoes.EDITAR_FORNECEDOR, this::excluirFornecedor);
	}

	private Object buscarFornecedores(Requisicao r) throws SQLException {
		Pagina p = Pagina.de(r.dados());
		return Json.lista(fornecedores.listar(p.pesquisa(), p.ordem(), p.inicio(), p.qtd()));
	}

	private Object adicionarFornecedor(Requisicao r) throws SQLException {
		long id = fornecedores.inserir(FornecedorFactory.fromDados(r.dados(), 0));
		return Json.objeto().com("id", id).fim();
	}

	private Object atualizarFornecedor(Requisicao r) throws SQLException {
		long id = r.dados().id("id", "Fornecedor inválido.");
		fornecedores.atualizar(FornecedorFactory.fromDados(r.dados(), id));
		return null;
	}

	private Object excluirFornecedor(Requisicao r) throws SQLException {
		fornecedores.excluir(r.dados().id("id", "Fornecedor inválido."));
		return null;
	}
}
