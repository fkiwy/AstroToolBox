package astro.tool.box.catalog;

import astro.tool.box.enumeration.JColor;

import java.util.List;
import java.util.Map;

public class GaiaGbmsCatalogEntry extends GaiaDR4CatalogEntry {
	public static final String CATALOG_NAME = "Gaia GBMS";
	private static final List<Field> FIELDS = List.of(
			new Field("b.r_med_geo", "geometric distance (pc)"),
			new Field("b.r_lo_geo", "lower distance (pc)"),
			new Field("b.r_hi_geo", "upper distance (pc)"),
			new Field("b.mg_r_med_geo", "geometric abs G (mag)"),
			new Field("b.astrometric_quality_index", "astrometric quality index"),
			new Field("b.dens_wd", "WD model density"),
			new Field("b.corrected_excess_flux", "corrected flux excess"),
			new Field("b.corrected_excess_flux_sigma", "flux excess sigma"),
			new Field("b.v_tan_med", "median Vtan (km/s)"),
			new Field("b.banyan_best_hyp", "BANYAN best hypothesis", false),
			new Field("b.banyan_best_group_prob", "BANYAN group probability"),
			new Field("b.dr3_source_id", "DR3 source id", false));

	public GaiaGbmsCatalogEntry() {
	}

	public GaiaGbmsCatalogEntry(Map<String, Integer> columns, String[] values) {
		super(columns, values);
	}

	@Override
	public CatalogEntry getInstance(Map<String, Integer> columns, String[] values) {
		return new GaiaGbmsCatalogEntry(columns, values);
	}

	@Override
	public String getCatalogName() {
		return CATALOG_NAME;
	}

	@Override
	public java.awt.Color getCatalogColor() {
		return JColor.OLIVE.val;
	}

	@Override
	protected List<Field> fields() {
		return FIELDS;
	}

	@Override
	protected String fromClause() {
		return "gaiadr4.gaia_source AS g JOIN gaiadr4.gbms AS b ON g.source_id = b.source_id";
	}
}
