package astro.tool.box.catalog;

import astro.tool.box.enumeration.JColor;

import java.util.List;
import java.util.Map;

public class GaiaPairsCatalogEntry extends GaiaDR4CatalogEntry {
	public static final String CATALOG_NAME = "Gaia NSS Resolved Pairs";
	private static final List<Field> FIELDS = List.of(
			new Field("n.source_id_secondary", "secondary source id", false),
			new Field("n.solution_type", "pair model", false),
			new Field("n.separation", "separation (mas)"),
			new Field("n.separation_au", "separation (AU)"),
			new Field("n.position_angle", "position angle (deg)"),
			new Field("n.pmra_diff", "secondary − primary pmra (mas/yr)"),
			new Field("n.pmdec_diff", "secondary − primary pmdec (mas/yr)"),
			new Field("n.total_mass_from_separation_au", "pair mass (Msun)"),
			new Field("n.curvature_relative_motion_significance", "relative curvature significance"),
			new Field("n.astrometric_jitter", "astrometric jitter (mas)"),
			new Field("n.flags", "solution flags", false),
			new Field("n.physical_flags", "physical flags", false));

	private final String secondaryId;
	private final String model;

	public GaiaPairsCatalogEntry() {
		secondaryId = "";
		model = "";
	}

	public GaiaPairsCatalogEntry(Map<String, Integer> columns, String[] values) {
		super(columns, values);
		// Linear solutions can report zero where no positive mass estimate is available.
		int mass = columns.get("total_mass_from_separation_au");
		if (!values[mass].isBlank() && Double.parseDouble(values[mass]) <= 0) {
			values[mass] = "";
		}
		secondaryId = values[columns.get("source_id_secondary")];
		model = values[columns.get("solution_type")];
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof GaiaPairsCatalogEntry pair && super.equals(pair)
				&& secondaryId.equals(pair.secondaryId) && model.equals(pair.model);
	}

	@Override
	public int hashCode() {
		return java.util.Objects.hash(super.hashCode(), secondaryId, model);
	}

	@Override
	public CatalogEntry getInstance(Map<String, Integer> columns, String[] values) {
		return new GaiaPairsCatalogEntry(columns, values);
	}

	@Override
	public String getCatalogName() {
		return CATALOG_NAME;
	}

	@Override
	public java.awt.Color getCatalogColor() {
		return JColor.LINK_BLUE.val;
	}

	@Override
	protected List<Field> fields() {
		return FIELDS;
	}

	@Override
	protected String fromClause() {
		return "gaiadr4.gaia_source AS g JOIN gaiadr4.nss_resolved_pair AS n ON g.source_id = n.source_id";
	}
}
