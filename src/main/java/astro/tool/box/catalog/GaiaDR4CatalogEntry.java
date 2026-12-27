package astro.tool.box.catalog;

import astro.tool.box.container.CatalogElement;
import astro.tool.box.container.NumberPair;
import astro.tool.box.enumeration.Alignment;
import astro.tool.box.enumeration.Band;
import astro.tool.box.enumeration.Color;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static astro.tool.box.function.AstrometricFunctions.*;
import static astro.tool.box.function.NumericFunctions.*;
import static astro.tool.box.function.PhotometricFunctions.calculateAbsoluteMagnitudeFromParallax;
import static astro.tool.box.function.PhotometricFunctions.calculateAbsoluteMagnitudeFromParallaxError;
import static astro.tool.box.util.Comparators.getDoubleComparator;
import static astro.tool.box.util.Comparators.getLongComparator;
import static astro.tool.box.util.Comparators.getStringComparator;
import static astro.tool.box.util.Constants.ESA_GAIA_TAP_URL;
import static astro.tool.box.util.ConversionFactors.DEG_ARCSEC;
import static astro.tool.box.util.MiscUtils.*;

public class GaiaDR4CatalogEntry implements CatalogEntry, ProperMotionQuery, ProperMotionCatalog, WhiteDwarf, GaiaCmd {

	public static final String CATALOG_NAME = "Gaia DR4";
	private final List<CatalogElement> catalogElements = new ArrayList<>();
	// Unique source identifier (unique within a particular Data Release)
	private long sourceId;
	// Right ascension
	private double ra;
	// Declination
	private double dec;
	// Parallax
	private double plx;
	// Standard error of parallax
	private double plx_err;
	// Proper motion in right ascension direction
	private double pmra;
	// Standard error of proper motion in right ascension direction
	private double pmra_err;
	// Proper motion in declination direction
	private double pmdec;
	// Standard error of proper motion in declination direction
	private double pmdec_err;
	// G-band mean magnitude
	private double Gmag;
	// Error in G-band mean magnitude
	private double G_err;
	// Integrated BP mean magnitude
	private double BPmag;
	// Error in BP mean magnitude
	private double BP_err;
	// Integrated RP mean magnitude
	private double RPmag;
	// Error in RP mean magnitude
	private double RP_err;
	// BP - RP colour
	private double BP_RP;
	// BP - G colour
	private double BP_G;
	// G - RP colour
	private double G_RP;
	// Radial velocity
	private double radvel;
	// Radial velocity error
	private double radvel_err;
	// Stellar effective temperature
	private double teff;
	// Right ascension used for distance calculation
	private double targetRa;
	// Declination used for distance calculation
	private double targetDec;
	// Pixel RA position
	private double pixelRa;
	// Pixel declination position
	private double pixelDec;
	// Search radius
	private double searchRadius;
	// Total proper motion
	private double tpm;
	// Most likely spectral type
	private String spt;
	private Map<String, Integer> columns;

	private String[] values;

	public GaiaDR4CatalogEntry() {
	}

	public GaiaDR4CatalogEntry(Map<String, Integer> columns, String[] values) {
		this.columns = columns;
		this.values = values;
		for (int i = 0; i < values.length; i++) {
			if ("NaN".equals(values[i]) || "Infinity".equals(values[i]) || "-Infinity".equals(values[i])) {
				values[i] = "";
			}
		}
		sourceId = toLong(values[columns.get("source_id")]);
		ra = toDouble(values[columns.get("ra")]);
		dec = toDouble(values[columns.get("dec")]);
		plx = toDouble(values[columns.get("parallax")]);
		plx_err = toDouble(values[columns.get("parallax_error")]);
		pmra = toDouble(values[columns.get("pmra")]);
		pmra_err = toDouble(values[columns.get("pmra_error")]);
		pmdec = toDouble(values[columns.get("pmdec")]);
		pmdec_err = toDouble(values[columns.get("pmdec_error")]);
		Gmag = toDouble(values[columns.get("phot_g_mean_mag")]);
		BPmag = toDouble(values[columns.get("phot_bp_mean_mag")]);
		RPmag = toDouble(values[columns.get("phot_rp_mean_mag")]);
		BP_RP = toDouble(values[columns.get("bp_rp")]);
		BP_G = BPmag == 0 || Gmag == 0 ? 0 : BPmag - Gmag;
		G_RP = Gmag == 0 || RPmag == 0 ? 0 : Gmag - RPmag;
		G_err = magnitudeError("g");
		BP_err = magnitudeError("bp");
		RP_err = magnitudeError("rp");
		radvel = toDouble(values[columns.get("radial_velocity")]);
		radvel_err = toDouble(values[columns.get("radial_velocity_error")]);
		teff = toDouble(values[columns.get("teff")]);
	}

	// First-order propagation of the reported mean flux uncertainty.
	private double magnitudeError(String band) {
		Integer index = columns.get("phot_" + band + "_mean_flux_over_error");
		double snr = index == null ? 0 : toDouble(values[index]);
		return snr > 0 ? 2.5 / Math.log(10) / snr : 0;
	}

	@Override
	public CatalogEntry copy() {
		return getInstance(columns, values);
	}

	@Override
	public void loadCatalogElements() {
		catalogElements.add(new CatalogElement("dist (arcsec)", roundTo3DecNZLZ(getTargetDistance()), Alignment.RIGHT,
				getDoubleComparator()));
		catalogElements
				.add(new CatalogElement("source id", String.valueOf(sourceId), Alignment.LEFT, getLongComparator()));
		catalogElements.add(new CatalogElement("ra", roundTo7DecNZ(ra), Alignment.LEFT, getDoubleComparator()));
		catalogElements.add(new CatalogElement("dec", roundTo7DecNZ(dec), Alignment.LEFT, getDoubleComparator()));
		catalogElements
				.add(new CatalogElement("plx (mas)", roundTo4DecNZ(plx), Alignment.RIGHT, getDoubleComparator(), true));
		catalogElements
				.add(new CatalogElement("plx err", roundTo4DecNZ(plx_err), Alignment.RIGHT, getDoubleComparator()));
		catalogElements.add(
				new CatalogElement("pmra (mas/yr)", roundTo3DecNZ(pmra), Alignment.RIGHT, getDoubleComparator(), true));
		catalogElements.add(new CatalogElement("pmra err", roundTo3DecNZ(pmra_err), Alignment.RIGHT,
				getDoubleComparator(), false, false, isProperMotionSpurious(pmra, pmra_err)));
		catalogElements.add(new CatalogElement("pmdec (mas/yr)", roundTo3DecNZ(pmdec), Alignment.RIGHT,
				getDoubleComparator(), true));
		catalogElements.add(new CatalogElement("pmdec err", roundTo3DecNZ(pmdec_err), Alignment.RIGHT,
				getDoubleComparator(), false, false, isProperMotionSpurious(pmdec, pmdec_err)));
		catalogElements
				.add(new CatalogElement("G (mag)", roundTo3DecNZ(Gmag), Alignment.RIGHT, getDoubleComparator(), true));
		catalogElements.add(new CatalogElement("G err", roundTo3DecNZ(G_err), Alignment.RIGHT, getDoubleComparator()));
		catalogElements
				.add(new CatalogElement("BP (mag)", roundTo3DecNZ(BPmag), Alignment.RIGHT, getDoubleComparator()));
		catalogElements
				.add(new CatalogElement("BP err", roundTo3DecNZ(BP_err), Alignment.RIGHT, getDoubleComparator()));
		catalogElements
				.add(new CatalogElement("RP (mag)", roundTo3DecNZ(RPmag), Alignment.RIGHT, getDoubleComparator()));
		catalogElements
				.add(new CatalogElement("RP err", roundTo3DecNZ(RP_err), Alignment.RIGHT, getDoubleComparator()));
		catalogElements.add(new CatalogElement("BP-RP", roundTo3DecNZ(BP_RP), Alignment.RIGHT, getDoubleComparator()));
		catalogElements.add(new CatalogElement("BP-G", roundTo3DecNZ(BP_G), Alignment.RIGHT, getDoubleComparator()));
		catalogElements
				.add(new CatalogElement("G-RP", roundTo3DecNZ(G_RP), Alignment.RIGHT, getDoubleComparator(), true));
		catalogElements.add(new CatalogElement("rad vel (km/s)", roundTo3DecNZ(radvel), Alignment.RIGHT,
				getDoubleComparator(), true));
		catalogElements.add(
				new CatalogElement("rad vel err", roundTo3DecNZ(radvel_err), Alignment.RIGHT, getDoubleComparator()));
		catalogElements
				.add(new CatalogElement("teff (K)", roundTo2DecNZ(teff), Alignment.RIGHT, getDoubleComparator(), true));
		catalogElements.add(new CatalogElement("dist (1/plx)", roundTo3DecNZ(getParallacticDistance()), Alignment.RIGHT,
				getDoubleComparator(), false, true));
		catalogElements.add(new CatalogElement("Absolute G (mag)", roundTo3DecNZ(getAbsoluteGmag()), Alignment.RIGHT,
				getDoubleComparator(), false, true));
		catalogElements.add(new CatalogElement("tpm (mas/yr)", roundTo3DecNZ(getTotalProperMotion()), Alignment.RIGHT,
				getDoubleComparator(), false, true));
		catalogElements.add(new CatalogElement("tang vel (km/s)", roundTo3DecNZ(getTangentialVelocity()),
				Alignment.RIGHT, getDoubleComparator(), false, true));
		catalogElements.add(new CatalogElement("tot vel (km/s)", roundTo3DecNZ(getTotalVelocity()), Alignment.RIGHT,
				getDoubleComparator(), false, true));
		for (Field field : fields()) {
			catalogElements.add(new CatalogElement(field.title(), value(field),
					field.numeric() ? Alignment.RIGHT : Alignment.LEFT,
					field.numeric() ? getDoubleComparator() : getStringComparator(), field.description()));
		}
	}

	@Override
	public int hashCode() {
		int hash = 7;
		hash = 59 * hash + (int) (this.sourceId ^ (this.sourceId >>> 32));
		return hash;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj) {
			return true;
		}
		if ((obj == null) || (getClass() != obj.getClass())) {
			return false;
		}
		final GaiaDR4CatalogEntry other = (GaiaDR4CatalogEntry) obj;
		return this.sourceId == other.sourceId;
	}

	@Override
	public CatalogEntry getInstance(Map<String, Integer> columns, String[] values) {
		return new GaiaDR4CatalogEntry(columns, values);
	}

	@Override
	public String getCatalogName() {
		return CATALOG_NAME;
	}

	@Override
	public java.awt.Color getCatalogColor() {
		return java.awt.Color.CYAN.darker();
	}

	@Override
	public String getCatalogQueryUrl() {
		return ESA_GAIA_TAP_URL + encodeQuery(createCatalogQuery());
	}

	@Override
	public String getMotionQueryUrl() {
		return ESA_GAIA_TAP_URL + encodeQuery(createProperMotionQuery());
	}

	private static final String ASTROMETRY = "source_id,ra,dec,parallax,parallax_error,pmra,pmra_error,pmdec,pmdec_error";
	private static final String PHOTOMETRY = "phot_g_mean_mag,phot_bp_mean_mag,phot_rp_mean_mag,"
			+ "phot_g_mean_flux_over_error,phot_bp_mean_flux_over_error,phot_rp_mean_flux_over_error,"
			+ "bp_rp,radial_velocity,radial_velocity_error,teff";

	protected record Field(String column, String title, String description, boolean numeric) {
		Field(String column, String title, String description) {
			this(column, title, description, true);
		}

		String key() {
			return column.substring(column.indexOf('.') + 1);
		}
	}

	private static final List<Field> MAIN_FIELDS = List.of(
			new Field("g.ruwe", "RUWE",
					"Renormalised unit weight error, a measure of how well the astrometric model fits the observations"),
			new Field("g.unreliable_astrometry", "unreliable astrometry",
					"Whether Gaia flags the astrometric solution as unreliable", false),
			new Field("g.unreliable_g_photometry", "unreliable G",
					"Whether Gaia flags the mean G-band flux as unreliable", false),
			new Field("g.astrometry_origin", "astrometry origin",
					"Flag indicating which module provided the astrometry for this source", false),
			new Field("g.tentative_parallax_bias", "tentative plx bias (mas)",
					"Provisional correction for systematic bias in the measured parallax"),
			new Field("g.blended", "blended flag",
					"Source update flag indicating use of blended transits"),
			new Field("g.ipd_frac_multi_peak", "IPD multi-peak (%)",
					"Percentage of successful image fits with more than one brightness peak"),
			new Field("g.ipd_frac_high_gof", "IPD high GoF (%)",
					"Percentage of successful image fits with a single peak but a poor fit to the observed image"),
			new Field("g.logg", "log g (dex)",
					"Base-10 logarithm of the stellar surface gravity in cm/s²"),
			new Field("g.mh", "[M/H] (dex)",
					"Stellar metallicity relative to the Sun on a logarithmic scale"),
			new Field("g.ap_origin", "AP origin",
					"Origin of effective temperature, surface gravity, and metallicity", false),
			new Field("g.ag", "A_G (mag)",
					"Extinction in G band"),
			new Field("g.ebpminrp", "E(BP-RP) (mag)",
					"Reddening in BP minus RP colour"),
			new Field("g.extinction_origin", "extinction origin",
					"Origin of extinction in G band and reddening", false),
			new Field("g.phot_variable_flag", "variability flag",
					"Photometric variability flag", false),
			new Field("g.phot_variable_score", "variability score",
					"Photometric variability score between 0 and 1"),
			new Field("g.phot_variable_best_class", "variability class",
					"Most likely type of variability based on changes in brightness", false),
			new Field("g.rv_assumed_sb2", "assumed SB2",
					"Whether Gaia treated the source as a double-lined spectroscopic binary (SB2)", false),
			new Field("g.fraction_double_lined", "double-lined fraction",
					"Ratio of occurrences of multiple components in radial velocity"),
			new Field("g.fraction_emission_lines", "emission-line fraction",
					"Ratio of occurrences of emission lines"),
			new Field("g.has_systemic_rv", "systemic RV available",
					"Indicates whether the source has a systemic radial velocity", false),
			new Field("g.rv_single_outlier_probability", "RV outlier probability",
					"Probability for radial velocity to be an outlier"),
			new Field("x.teff_espucd", "ESP-UCD Teff (K)",
					"Effective temperature estimate from ESP-UCD based on the RP spectrum"),
			new Field("x.teff_espucd_uncertainty", "ESP-UCD Teff err (K)",
					"Uncertainty of the effective temperature estimate produced by ESP-UCD"),
			new Field("x.flags_espucd", "ESP-UCD flags",
					"Quality flags of the ESP-UCD parameter estimates", false),
			new Field("x.youthindex_espucd", "ESP-UCD youth index",
					"Youth index for ultracool dwarfs"),
			new Field("x.radius_flame", "FLAME radius (Rsun)",
					"Radius of the star from FLAME using effective temperature from GSP-Phot and luminosity from FLAME"),
			new Field("x.lum_flame", "FLAME luminosity (Lsun)",
					"Luminosity of the star from FLAME using G band magnitude, extinction, parallax or distance, and a bolometric correction"),
			new Field("x.mass_flame", "FLAME mass (Msun)",
					"Mass of the star from FLAME using stellar models, the FLAME luminosity and GSP-Phot parameters"),
			new Field("x.flags_flame", "FLAME flags",
					"Flags indicating quality and processing information from FLAME", false));

	protected List<Field> fields() {
		return MAIN_FIELDS;
	}

	private String value(Field field) {
		Integer index = columns.get(field.key());
		return index == null ? "" : values[index];
	}

	private String[] appendFields(String[] base, boolean titles) {
		String[] result = Arrays.copyOf(base, base.length + fields().size());
		int i = base.length;
		for (Field field : fields()) {
			result[i++] = titles ? field.title() : value(field);
		}
		return result;
	}

	protected String fromClause() {
		return "gaiadr4.gaia_source AS g LEFT OUTER JOIN gaiadr4.ap_xp AS x ON g.source_id = x.source_id";
	}

	protected String positionAlias() {
		return "g";
	}

	protected String photometryColumns() {
		return "g." + PHOTOMETRY.replace(",", ",g.");
	}

	private String createCatalogQuery() {
		String a = positionAlias() + ".";
		String base = a + ASTROMETRY.replace(",", "," + a) + "," + photometryColumns();
		String extra = fields().stream().map(Field::column).collect(Collectors.joining(","));
		return "SELECT " + base + "," + extra + " FROM " + fromClause()
				+ " WHERE 1=CONTAINS(POINT('ICRS', " + a + "ra, " + a + "dec), CIRCLE('ICRS', " + ra + ", " + dec + ", "
				+ searchRadius / DEG_ARCSEC + "))";
	}

	private String createProperMotionQuery() {
		StringBuilder query = new StringBuilder();
		addRow(query, createCatalogQuery());
		String a = positionAlias();
		addRow(query, "AND SQRT(%1$s.pmra * %1$s.pmra + %1$s.pmdec * %1$s.pmdec) >= ".formatted(a) + tpm);
		return query.toString();
	}

	@Override
	public void setTpm(double tpm) {
		this.tpm = tpm;
	}

	@Override
	public String[] getColumnValues() {
		String columnValues = roundTo3DecLZ(getTargetDistance()) + "," + sourceId + "," + roundTo7Dec(ra) + ","
				+ roundTo7Dec(dec) + "," + roundTo4Dec(plx) + "," + roundTo4Dec(plx_err) + "," + roundTo3Dec(pmra) + ","
				+ roundTo3Dec(pmra_err) + "," + roundTo3Dec(pmdec) + "," + roundTo3Dec(pmdec_err) + ","
				+ roundTo3Dec(Gmag) + "," + roundTo3Dec(G_err) + "," + roundTo3Dec(BPmag) + "," + roundTo3Dec(BP_err)
				+ "," + roundTo3Dec(RPmag) + "," + roundTo3Dec(RP_err) + "," + roundTo3Dec(BP_RP) + ","
				+ roundTo3Dec(BP_G) + "," + roundTo3Dec(G_RP) + "," + roundTo3Dec(radvel) + ","
				+ roundTo3Dec(radvel_err) + "," + roundTo2Dec(teff) + ","
				+ roundTo3Dec(getParallacticDistance()) + ","
				+ roundTo3Dec(getAbsoluteGmag()) + "," + roundTo3Dec(getTotalProperMotion()) + ","
				+ roundTo3Dec(getTangentialVelocity()) + "," + roundTo3Dec(getTotalVelocity());
		return appendFields(columnValues.split(",", -1), false);
	}

	@Override
	public String[] getColumnTitles() {
		String columnTitles = """
				dist (arcsec),\
				source id,\
				ra,\
				dec,\
				plx (mas),\
				plx err,\
				pmra (mas/yr),\
				pmra err,\
				pmdec (mas/yr),\
				pmdec err,\
				G (mag),\
				G err,\
				BP (mag),\
				BP err,\
				RP (mag),\
				RP err,\
				BP-RP,\
				BP-G,\
				G-RP,\
				rad vel (km/s),\
				rad vel err,\
				teff (K),\
				dist (1/plx),\
				Absolute G (mag),\
				tpm (mas/yr),\
				tang vel (km/s),\
				tot vel (km/s)\
				""";
		return appendFields(columnTitles.split(",", -1), true);
	}

	@Override
	public Map<Band, NumberPair> getBands() {
		Map<Band, NumberPair> bands = new LinkedHashMap<>();
		bands.put(Band.G, new NumberPair(Gmag, G_err));
		bands.put(Band.BP, new NumberPair(BPmag, BP_err));
		bands.put(Band.RP, new NumberPair(RPmag, RP_err));
		return bands;
	}

	@Override
	public Map<Color, Double> getColors(boolean toVega) {
		Map<Color, Double> colors = new LinkedHashMap<>();
		colors.put(Color.M_G, getAbsoluteGmag());
		colors.put(Color.M_BP, getAbsoluteBPmag());
		colors.put(Color.M_RP, getAbsoluteRPmag());
		colors.put(Color.G_RP, G_RP);
		colors.put(Color.BP_RP, BP_RP);
		colors.put(Color.BP_G, BP_G);
		colors.put(Color.e_M_G, getAbsoluteGmag() - getAbsoluteGmagError());
		colors.put(Color.e_M_BP, getAbsoluteBPmag() - getAbsoluteBPmagError());
		colors.put(Color.e_M_RP, getAbsoluteRPmag() - getAbsoluteRPmagError());
		colors.put(Color.e_G_RP, G_RP - getG_RP_err());
		colors.put(Color.e_BP_RP, BP_RP - getBP_RP_err());
		colors.put(Color.e_BP_G, BP_G - getBP_G_err());
		colors.put(Color.E_M_G, getAbsoluteGmag() + getAbsoluteGmagError());
		colors.put(Color.E_M_BP, getAbsoluteBPmag() + getAbsoluteBPmagError());
		colors.put(Color.E_M_RP, getAbsoluteRPmag() + getAbsoluteRPmagError());
		colors.put(Color.E_G_RP, G_RP + getG_RP_err());
		colors.put(Color.E_BP_RP, BP_RP + getBP_RP_err());
		colors.put(Color.E_BP_G, BP_G + getBP_G_err());
		return colors;
	}

	@Override
	public String getMagnitudes() {
		StringBuilder mags = new StringBuilder();
		if (Gmag != 0) {
			mags.append("G=").append(roundTo3DecNZ(Gmag)).append(" ");
		}
		if (BPmag != 0) {
			mags.append("BP=").append(roundTo3DecNZ(BPmag)).append(" ");
		}
		if (RPmag != 0) {
			mags.append("RP=").append(roundTo3DecNZ(RPmag)).append(" ");
		}
		return mags.toString();
	}

	@Override
	public String getPhotometry() {
		StringBuilder mags = new StringBuilder();
		if (Gmag != 0) {
			mags.append(roundTo3DecNZ(Gmag)).append(",").append(roundTo3DecNZ(G_err)).append(",");
		} else {
			mags.append(",");
		}
		if (BPmag != 0) {
			mags.append(roundTo3DecNZ(BPmag)).append(",").append(roundTo3DecNZ(BP_err)).append(",");
		} else {
			mags.append(",");
		}
		if (RPmag != 0) {
			mags.append(roundTo3DecNZ(RPmag)).append(",").append(roundTo3DecNZ(RP_err)).append(",");
		} else {
			mags.append(",");
		}
		return mags.toString();
	}

	@Override
	public String getSourceId() {
		return String.valueOf(sourceId);
	}

	@Override
	public double getRa() {
		return ra;
	}

	@Override
	public void setRa(double ra) {
		this.ra = ra;
	}

	@Override
	public double getDec() {
		return dec;
	}

	@Override
	public void setDec(double dec) {
		this.dec = dec;
	}

	@Override
	public double getSearchRadius() {
		return searchRadius;
	}

	@Override
	public void setSearchRadius(double searchRadius) {
		this.searchRadius = searchRadius;
	}

	@Override
	public double getTargetRa() {
		return targetRa;
	}

	@Override
	public void setTargetRa(double targetRa) {
		this.targetRa = targetRa;
	}

	@Override
	public double getTargetDec() {
		return targetDec;
	}

	@Override
	public void setTargetDec(double targetDec) {
		this.targetDec = targetDec;
	}

	@Override
	public double getPixelRa() {
		return pixelRa;
	}

	@Override
	public void setPixelRa(double pixelRa) {
		this.pixelRa = pixelRa;
	}

	@Override
	public double getPixelDec() {
		return pixelDec;
	}

	@Override
	public void setPixelDec(double pixelDec) {
		this.pixelDec = pixelDec;
	}

	@Override
	public String getSpt() {
		return spt;
	}

	@Override
	public void setSpt(String spt) {
		this.spt = spt;
	}

	@Override
	public List<CatalogElement> getCatalogElements() {
		return catalogElements;
	}

	@Override
	public double getPlx() {
		return plx;
	}

	@Override
	public double getPmra() {
		return pmra;
	}

	@Override
	public double getPmdec() {
		return pmdec;
	}

	@Override
	public double getPmraErr() {
		return pmra_err;
	}

	@Override
	public double getPmdecErr() {
		return pmdec_err;
	}

	@Override
	public double getTargetDistance() {
		return calculateAngularDistance(new NumberPair(targetRa, targetDec), new NumberPair(ra, dec), DEG_ARCSEC);
	}

	@Override
	public double getParallacticDistance() {
		return calculateParallacticDistance(plx);
	}

	@Override
	public double getTotalProperMotion() {
		return calculateTotalProperMotion(pmra, pmdec);
	}

	public double getTangentialVelocity() {
		return calculateTangentialVelocityFromParallax(pmra, pmdec, plx);
	}

	public double getTotalVelocity() {
		return calculateTotalVelocity(radvel, getTangentialVelocity());
	}

	public double getAbsoluteRPmag() {
		return calculateAbsoluteMagnitudeFromParallax(RPmag, plx);
	}

	public double getAbsoluteBPmag() {
		return calculateAbsoluteMagnitudeFromParallax(BPmag, plx);
	}

	public double getAbsoluteGmagError() {
		return calculateAbsoluteMagnitudeFromParallaxError(Gmag, G_err, plx, plx_err);
	}

	public double getAbsoluteRPmagError() {
		return calculateAbsoluteMagnitudeFromParallaxError(RPmag, RP_err, plx, plx_err);
	}

	public double getAbsoluteBPmagError() {
		return calculateAbsoluteMagnitudeFromParallaxError(BPmag, BP_err, plx, plx_err);
	}

	@Override
	public double getAbsoluteGmag() {
		return calculateAbsoluteMagnitudeFromParallax(Gmag, plx);
	}

	@Override
	public double getBP_RP() {
		return BP_RP;
	}

	@Override
	public double getG_RP() {
		return G_RP;
	}

	public double getBP_RP_err() {
		if (BP_err == 0 || RP_err == 0) {
			return 0;
		} else {
			return calculateAdditionError(BP_err, RP_err);
		}
	}

	public double getG_RP_err() {
		if (G_err == 0 || RP_err == 0) {
			return 0;
		} else {
			return calculateAdditionError(G_err, RP_err);
		}
	}

	public double getBP_G_err() {
		if (BP_err == 0 || G_err == 0) {
			return 0;
		} else {
			return calculateAdditionError(BP_err, G_err);
		}
	}

	public double getGmag() {
		return Gmag;
	}

	public double getBPmag() {
		return BPmag;
	}

	public double getRPmag() {
		return RPmag;
	}

	public double getG_err() {
		return G_err;
	}

	public double getBP_err() {
		return BP_err;
	}

	public double getRP_err() {
		return RP_err;
	}

}
