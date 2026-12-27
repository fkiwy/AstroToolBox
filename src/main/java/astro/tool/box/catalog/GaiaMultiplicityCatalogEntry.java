package astro.tool.box.catalog;

import astro.tool.box.enumeration.JColor;

import java.util.List;
import java.util.Map;

public class GaiaMultiplicityCatalogEntry extends GaiaDR4CatalogEntry {
	public static final String CATALOG_NAME = "Gaia NSS Multiplicity";
	private static final List<Field> FIELDS = List.of(
			new Field("n.number_of_pairs", "number of pairs",
					"Number of pairs in which this source appears"),
			new Field("n.related_sources", "related source ids",
					"Gaia source identifiers of the other members of these pairs", false));

	public GaiaMultiplicityCatalogEntry() {
	}

	public GaiaMultiplicityCatalogEntry(Map<String, Integer> columns, String[] values) {
		super(columns, values);
	}

	@Override
	public CatalogEntry getInstance(Map<String, Integer> columns, String[] values) {
		return new GaiaMultiplicityCatalogEntry(columns, values);
	}

	@Override
	public String getCatalogName() {
		return CATALOG_NAME;
	}

	@Override
	public java.awt.Color getCatalogColor() {
		return JColor.DARK_GREEN.val;
	}

	@Override
	protected List<Field> fields() {
		return FIELDS;
	}

	@Override
	protected String fromClause() {
		return "gaiadr4.gaia_source AS g JOIN gaiadr4.nss_multiplicity AS n ON g.source_id = n.source_id";
	}
}
