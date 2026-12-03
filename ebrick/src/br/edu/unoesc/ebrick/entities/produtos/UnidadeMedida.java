package br.edu.unoesc.ebrick.entities.produtos;

import java.util.Set;

import org.json.JSONObject;

import br.edu.unoesc.ebrick.entities.Identificador;
import br.edu.unoesc.ebrick.http.Json;

/** Unidade de medida de produto. */
public class UnidadeMedida extends Identificador {
	private static final Set<String> INTEIRAS = Set.of("UN", "SC");

	private final String sigla;
	private final String descricao;

	/** Cria a unidade de medida. */
	public UnidadeMedida(long id, String sigla, String descricao) {
		super(id);
		this.sigla = sigla;
		this.descricao = descricao;
	}

	/** Pega a sigla. */
	public String getSigla() {
		return sigla;
	}

	/** Pega a descrição. */
	public String getDescricao() {
		return descricao;
	}

	/** Diz se a sigla só aceita quantidade inteira. */
	public static boolean inteira(String sigla) {
		return sigla != null && INTEIRAS.contains(sigla.toUpperCase());
	}

	/** Gera o json da unidade de medida. */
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