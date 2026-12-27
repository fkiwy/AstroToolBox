package astro.tool.box.catalog;

import astro.tool.box.enumeration.JColor;

import java.util.List;
import java.util.Map;

public class GaiaGbmsCatalogEntry extends GaiaDR4CatalogEntry {
	public static final String CATALOG_NAME = "Gaia GBMS";
	private static final List<Field> FIELDS = List.of(
			new Field("b.r_med_geo", "geometric distance (pc)",
					"Percentile 50 of the geometric distance posterior distribution"),
			new Field("b.r_lo_geo", "lower distance (pc)",
					"Percentile 16 of the geometric distance posterior distribution"),
			new Field("b.r_hi_geo", "upper distance (pc)",
					"Percentile 84 of the geometric distance posterior distribution"),
			new Field("b.mg_r_med_geo", "geometric abs G (mag)",
					"Absolute magnitude of the source calculated using the median geometric distance"),
			new Field("b.astrometric_quality_index", "astrometric quality index",
					"Astrometric quality score from a random forest classifier"),
			new Field("b.dens_wd", "WD model density",
					"Probability density of the White Dwarf model at the source location"),
			new Field("b.corrected_excess_flux", "corrected flux excess",
					"Corrected excess flux in the BP+RP bands compared to the G band flux"),
			new Field("b.corrected_excess_flux_sigma", "flux excess sigma",
					"Standard deviation of excess fluxes at the G band of the source"),
			new Field("b.v_tan_med", "median Vtan (km/s)",
					"Percentile 50 of the tangential velocity (kinegeometric posterior)"),
			new Field("b.banyan_best_hyp", "BANYAN best hypothesis",
					"Most probable Bayesian hypothesis from Banyan Sigma", false),
			new Field("b.banyan_best_group_prob", "BANYAN group probability",
					"Probability of the most probable group in Banyan Sigma"),
			new Field("b.dr3_source_id", "DR3 source id",
					"Identifier of the corresponding source in Gaia DR3", false));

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
