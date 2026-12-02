package br.edu.unoesc.ebrick.http.handlers;

import java.sql.SQLException;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.auth.Permissoes;
import br.edu.unoesc.ebrick.entities.produtos.Categoria;
import br.edu.unoesc.ebrick.entities.produtos.ProdutoFactory;
import br.edu.unoesc.ebrick.entities.produtos.ProdutoRepository;
import br.edu.unoesc.ebrick.http.Dados;
import br.edu.unoesc.ebrick.http.ErroRequisicao;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.http.Requisicao;

/** Aba Estoque: produtos, categorias, preços e quantidades (RF01, RF02, RF13, RF14). */
public final class EstoqueHandler extends HandlerAba {
	private final ProdutoRepository produtos = ProdutoRepository.getInstancia();

	public EstoqueHandler() {
		super(Aba.ESTOQUE);

		rota("buscar_produtos", null, this::buscarProdutos);
		rota("categorias", null, r -> Json.lista(produtos.getCategorias()));
		rota("unidades", null, r -> Json.lista(produtos.getUnidadesMedida()));
		rota("adicionar_produto", Permissoes.CADASTRAR_PRODUTO, this::adicionarProduto);
		rota("atualizar_produto", Permissoes.EDITAR_PRODUTO, this::atualizarProduto);
		rota("excluir_produto", Permissoes.EXCLUIR_PRODUTO, this::excluirProduto);

		// Categorias (RF02): mesmas permissões dos produtos.
		rota("buscar_categorias", null, r -> Json.lista(produtos.listarCategorias()));
		rota("adicionar_categoria", Permissoes.CADASTRAR_PRODUTO, this::adicionarCategoria);
		rota("atualizar_categoria", Permissoes.EDITAR_PRODUTO, this::atualizarCategoria);
		rota("excluir_categoria", Permissoes.EXCLUIR_PRODUTO, this::excluirCategoria);
	}

	private Object adicionarCategoria(Requisicao r) throws SQLException {
		long id = produtos.inserirCategoria(categoria(r.dados(), 0));
		return Json.objeto().com("id", id).fim();
	}

	private Object atualizarCategoria(Requisicao r) throws SQLException {
		produtos.atualizarCategoria(categoria(r.dados(), r.dados().id("id", "Categoria inválida.")));
		return null;
	}

	private Object excluirCategoria(Requisicao r) throws SQLException {
		produtos.excluirCategoria(r.dados().id("id", "Categoria inválida."));
		return null;
	}

	private static Categoria categoria(Dados dados, long id) {
		String nome = dados.textoObrigatorio("nome", "Informe o nome da categoria.");
		if (nome.length() > 100) throw ErroRequisicao.invalido("O nome pode ter no máximo 100 caracteres.");
		String descricao = dados.textoMaximo("descricao", 255, "A descrição");
		return new Categoria(id, nome, descricao.isEmpty() ? null : descricao);
	}

	private Object buscarProdutos(Requisicao r) throws SQLException {
		Pagina p = Pagina.de(r.dados());
		return Json.lista(produtos.listar(p.pesquisa(), r.dados().texto("situacao"), p.ordem(), p.inicio(), p.qtd()));
	}

	private Object adicionarProduto(Requisicao r) throws SQLException {
		long id = produtos.inserir(ProdutoFactory.fromDados(r.dados(), 0));
		return Json.objeto().com("id", id).fim();
	}

	private Object atualizarProduto(Requisicao r) throws SQLException {
		long id = r.dados().id("id", "Produto inválido.");
		produtos.atualizar(ProdutoFactory.fromDados(r.dados(), id));
		return null;
	}

	private Object excluirProduto(Requisicao r) throws SQLException {
		produtos.excluir(r.dados().id("id", "Produto inválido."));
		return null;
	}
}
