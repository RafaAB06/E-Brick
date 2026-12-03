package br.edu.unoesc.ebrick.entities.produtos;

import java.util.Set;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

public class UnidadeMedida extends Identificador {
	/** Unidades que só aceitam quantidade inteira na tela (unidade, saco). */
	private static final Set<String> INTEIRAS = Set.of("UN", "SC");

	private final String sigla;
	private final String descricao;

	public UnidadeMedida(long id, String sigla, String descricao) {
		super(id);
		this.sigla = sigla;
		this.descricao = descricao;
	}

	public String getSigla() {
		return sigla;
	}

	public String getDescricao() {
		return descricao;
	}

	public static boolean inteira(String sigla) {
		return sigla != null && INTEIRAS.contains(sigla.toUpperCase());
	}

	@Override
	public JSONObject toJsonObject() {
		return Json.objeto()
				.com("id", getId())
				.com("sigla", sigla)
				.com("descricao", descricao)
				.com("inteira", inteira(sigla))
				.fim();
	}
}
