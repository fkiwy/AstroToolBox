package astro.tool.box.catalog;

import astro.tool.box.enumeration.JColor;

import java.util.List;
import java.util.Map;

public class GaiaPairsCatalogEntry extends GaiaDR4CatalogEntry {
	public static final String CATALOG_NAME = "Gaia NSS Resolved Pairs";
	private static final List<Field> FIELDS = List.of(
			new Field("n.source_id_secondary", "secondary source id",
					"Source Identifier for the secondary source", false),
			new Field("n.solution_type", "pair model",
					"Model Gaia adopted for this non-single star system", false),
			new Field("n.separation", "separation (mas)",
					"Angular separation at the reference epoch"),
			new Field("n.separation_au", "separation (AU)",
					"Linear separation at the reference epoch"),
			new Field("n.position_angle", "position angle (deg)",
					"Position angle of the secondary as seen from the primary at the reference epoch"),
			new Field("n.pmra_diff", "secondary − primary pmra (mas/yr)",
					"Difference in proper motion in right ascension between the secondary and the primary source"),
			new Field("n.pmdec_diff", "secondary − primary pmdec (mas/yr)",
					"Difference in proper motion in declination between the secondary and the primary source"),
			new Field("n.total_mass_from_separation_au", "pair mass (Msun)",
					"Estimated combined mass of the two components in solar masses"),
			new Field("n.curvature_relative_motion_significance", "relative curvature significance",
					"Significance of the relative-motion curvature"),
			new Field("n.astrometric_jitter", "astrometric jitter (mas)",
					"Uncorrelated astrometric jitter term"),
			new Field("n.flags", "solution flags",
					"Quality flags for the fitted non-single star model", false),
			new Field("n.physical_flags", "physical flags",
					"Flags describing the physical properties of the resolved pair solution", false));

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
