package br.edu.unoesc.ebrick.http.handlers;

import java.sql.SQLException;

import br.edu.unoesc.ebrick.auth.Aba;
import br.edu.unoesc.ebrick.entities.compras.ComprasFactory;
import br.edu.unoesc.ebrick.entities.compras.ComprasRepository;
import br.edu.unoesc.ebrick.entities.fornecedores.FornecedorRepository;
import br.edu.unoesc.ebrick.entities.produtos.ProdutoRepository;
import br.edu.unoesc.ebrick.http.Dados;
import br.edu.unoesc.ebrick.http.Json;
import br.edu.unoesc.ebrick.http.Requisicao;

/**
 * Aba Compras (RF07, RF08, RF09, RF12). Todas as ações exigem REALIZAR_COMPRA,
 * que é a permissão da própria aba.
 */
public final class ComprasHandler extends HandlerAba {
	private static final int LIMITE_SELETOR = 8;

	private final ComprasRepository compras = ComprasRepository.getInstancia();

	public ComprasHandler() {
		super(Aba.COMPRAS);

		rota("buscar_compras", null, this::buscarCompras);
		rota("buscar_compra", null, r -> compras.obter(idCompra(r.dados())).toJsonObject());
		rota("criar_compra", null, this::criarCompra);
		rota("atualizar_compra", null, this::atualizarCompra);
		rota("receber_compra", null, this::receberCompra);
		rota("cancelar_compra", null, this::cancelarCompra);

		// Seletores da tela "Nova compra"
		rota("buscar_fornecedores", null, r -> Json.lista(
				FornecedorRepository.getInstancia().selecionar(r.dados().texto("pesquisa"), r.dados().inteiro("qtd", LIMITE_SELETOR))));
		rota("buscar_produtos", null, r -> Json.lista(
				ProdutoRepository.getInstancia().selecionar(r.dados().texto("pesquisa"), r.dados().inteiro("qtd", LIMITE_SELETOR))));
	}

	private Object buscarCompras(Requisicao r) throws SQLException {
		Pagina p = Pagina.de(r.dados());
		return Json.lista(compras.listar(p.pesquisa(), r.dados().texto("situacao"), p.ordem(), p.inicio(), p.qtd()));
	}

	private Object criarCompra(Requisicao r) throws SQLException {
		Dados d = r.dados();
		long id = compras.criar(
				d.id("id_fornecedor", "Escolha o fornecedor da compra."),
				r.usuario().getId(),
				d.texto("observacao"),
				ComprasFactory.itensFromDados(d.lista("itens")));
		return Json.objeto().com("id", id).fim();
	}

	private Object atualizarCompra(Requisicao r) throws SQLException {
		Dados d = r.dados();
		long id = idCompra(d);
		compras.atualizar(
				id,
				d.id("id_fornecedor", "Escolha o fornecedor da compra."),
				d.texto("observacao"),
				ComprasFactory.itensFromDados(d.lista("itens")));
		return Json.objeto().com("id", id).fim();
	}

	private Object receberCompra(Requisicao r) throws SQLException {
		compras.receber(idCompra(r.dados()));
		return null;
	}

	private Object cancelarCompra(Requisicao r) throws SQLException {
		compras.cancelar(idCompra(r.dados()));
		return null;
	}

	private static long idCompra(Dados dados) {
		return dados.id("id_compra", "Compra inválida.");
	}
}
