package astro.tool.box.catalog;

import astro.tool.box.enumeration.JColor;

import java.util.List;
import java.util.Map;

public class GaiaNearestCatalogEntry extends GaiaDR4CatalogEntry {
	public static final String CATALOG_NAME = "Gaia Nearest Stars Dynamics";
	private static final List<Field> FIELDS = List.of(
			new Field("n.common_name", "common name", false),
			new Field("n.sptype", "spectral type", false),
			new Field("n.model_type", "astrometric model", false),
			new Field("n.multiplicity", "system multiplicity"),
			new Field("n.ref_epoch", "reference epoch (yr)"),
			new Field("n.distance_pc", "model distance (pc)"),
			new Field("n.distance_pc_error", "distance err (pc)"),
			new Field("n.vtan", "model Vtan (km/s)"),
			new Field("n.vtan_error", "Vtan err (km/s)"),
			new Field("n.mass", "mass (Msun)"),
			new Field("n.radius", "radius (Rsun)"),
			new Field("n.teff_error", "Teff err (K)"),
			new Field("n.rv_astrom", "astrometric RV (km/s)"),
			new Field("n.accel_tan", "tangential accel (mas/yr²)"),
			new Field("n.accel_tan_error", "accel err (mas/yr²)"),
			new Field("n.dr3_source_id", "DR3 source id", false));

	private String model = "";

	public GaiaNearestCatalogEntry() {
	}

	public GaiaNearestCatalogEntry(Map<String, Integer> columns, String[] values) {
		super(columns, values);
		model = values[columns.get("model_type")];
	}

	@Override
	public boolean equals(Object other) {
		return super.equals(other) && model.equals(((GaiaNearestCatalogEntry) other).model);
	}

	@Override
	public int hashCode() {
		return 31 * super.hashCode() + model.hashCode();
	}

	@Override
	public CatalogEntry getInstance(Map<String, Integer> columns, String[] values) {
		return new GaiaNearestCatalogEntry(columns, values);
	}

	@Override
	public String getCatalogName() {
		return CATALOG_NAME;
	}

	@Override
	public java.awt.Color getCatalogColor() {
		return JColor.PURPLE.val;
	}

	@Override
	protected List<Field> fields() {
		return FIELDS;
	}

	@Override
	protected String positionAlias() {
		return "n";
	}

	@Override
	protected String photometryColumns() {
		return "n.g_mag AS phot_g_mean_mag,n.bp_mag AS phot_bp_mean_mag,n.rp_mag AS phot_rp_mean_mag,"
				+ "n.bp_rp,n.rv_spect AS radial_velocity,n.rv_spect_tot_error AS radial_velocity_error,n.teff";
	}

	@Override
	protected String fromClause() {
		return "gaiadr4.nearest_stars_dynamics AS n";
	}
}
