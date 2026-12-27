package astro.tool.box.catalog;

import astro.tool.box.container.CatalogElement;
import astro.tool.box.container.NumberPair;
import astro.tool.box.enumeration.Alignment;
import astro.tool.box.enumeration.Band;
import astro.tool.box.enumeration.Color;
import astro.tool.box.enumeration.JColor;

import java.util.*;

import static astro.tool.box.function.AstrometricFunctions.calculateAngularDistance;
import static astro.tool.box.function.NumericFunctions.*;
import static astro.tool.box.util.Comparators.getDoubleComparator;
import static astro.tool.box.util.Comparators.getStringComparator;
import static astro.tool.box.util.Constants.*;
import static astro.tool.box.util.ConversionFactors.DEG_ARCSEC;
import static astro.tool.box.util.MiscUtils.replaceNanValuesByZero;
import static astro.tool.box.util.ServiceHelper.createIrsaTapUrl;

public class UnWiseCatalogEntry implements CatalogEntry, Extinction {

	public static final String CATALOG_NAME = "unWISE";
	private static final String IRSA_COLUMNS = "unwise_objid,ra,dec,flux_1,flux_2,dflux_1,dflux_2,"
			+ "qf_1,qf_2,flags_unwise_1,flags_unwise_2,flags_info_1,flags_info_2";
	private final List<CatalogElement> catalogElements = new ArrayList<>();
	// Unique object id
	private String unwise_objid;
	// W1 position, if available; otherwise W2 position
	private double ra;
	// W1 position, if available; otherwise W2 position
	private double dec;
	// W1 magnitude (Vega)
	private double mag_w1_vg;
	// W2 magnitude (Vega)
	private double mag_w2_vg;
	private double w1Error;
	private double w2Error;
	// quality factor for W1
	private String qf_w1;
	// quality factor for W2
	private String qf_w2;
	// unWISE Coadd flags at central pixel for W1
	private String flags_unwise_w1;
	// unWISE Coadd flags at central pixel for W2
	private String flags_unwise_w2;
	// Additional informational flags at central pixel for W1
	private String flags_info_w1;
	// Additional informational flags at central pixel for W2
	private String flags_info_w2;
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
	// Most likely spectral type
	private String spt;
	private Map<String, Integer> columns;

	private String[] values;

	public UnWiseCatalogEntry() {
	}

	public UnWiseCatalogEntry(Map<String, Integer> columns, String[] values) {
		this.columns = columns;
		this.values = values;
		replaceNanValuesByZero(values);
		unwise_objid = values[columns.get("unwise_objid")];
		ra = toDouble(values[columns.get("ra")]);
		dec = toDouble(values[columns.get("dec")]);
		double flux1 = toDouble(values[columns.get("flux_1")]);
		mag_w1_vg = vegaMagnitude(flux1);
		w1Error = magnitudeError(flux1, toDouble(values[columns.get("dflux_1")]));
		double flux2 = toDouble(values[columns.get("flux_2")]);
		mag_w2_vg = vegaMagnitude(flux2);
		w2Error = magnitudeError(flux2, toDouble(values[columns.get("dflux_2")]));
		qf_w1 = values[columns.get("qf_1")];
		qf_w2 = values[columns.get("qf_2")];
		flags_unwise_w1 = values[columns.get("flags_unwise_1")];
		flags_unwise_w2 = values[columns.get("flags_unwise_2")];
		flags_info_w1 = values[columns.get("flags_info_1")];
		flags_info_w2 = values[columns.get("flags_info_2")];
	}

	// Native Vega nanomaggies, per https://catalog.unwise.me/catalogs.html#absolute
	private static double vegaMagnitude(double flux) {
		return flux > 0 && Double.isFinite(flux) ? 22.5 - 2.5 * Math.log10(flux) : 0;
	}

	// First-order propagation of the catalog's statistical flux uncertainty.
	private static double magnitudeError(double flux, double error) {
		return flux > 0 && error > 0 ? 2.5 / Math.log(10) * error / flux : 0;
	}

	@Override
	public CatalogEntry copy() {
		return new UnWiseCatalogEntry(columns, values);
	}

	@Override
	public void loadCatalogElements() {
		catalogElements.add(new CatalogElement("dist (arcsec)", roundTo3DecNZLZ(getTargetDistance()), Alignment.RIGHT,
				getDoubleComparator()));
		catalogElements.add(new CatalogElement("source id", unwise_objid, Alignment.LEFT, getStringComparator()));
		catalogElements.add(new CatalogElement("ra", roundTo7DecNZ(ra), Alignment.LEFT, getDoubleComparator()));
		catalogElements.add(new CatalogElement("dec", roundTo7DecNZ(dec), Alignment.LEFT, getDoubleComparator()));
		catalogElements.add(
				new CatalogElement("W1 (mag)", roundTo3DecNZ(mag_w1_vg), Alignment.RIGHT, getDoubleComparator(), true));
		catalogElements.add(
				new CatalogElement("W2 (mag)", roundTo3DecNZ(mag_w2_vg), Alignment.RIGHT, getDoubleComparator(), true));
		catalogElements.add(new CatalogElement("quality factor W1", qf_w1, Alignment.RIGHT,
				getDoubleComparator()));
		catalogElements.add(new CatalogElement("quality factor W2", qf_w2, Alignment.RIGHT,
				getDoubleComparator()));
		catalogElements.add(new CatalogElement("coadd flags W1", flags_unwise_w1, Alignment.RIGHT,
				getDoubleComparator()));
		catalogElements.add(new CatalogElement("coadd flags W2", flags_unwise_w2, Alignment.RIGHT,
				getDoubleComparator()));
		catalogElements.add(new CatalogElement("info flags W1", flags_info_w1, Alignment.RIGHT,
				getDoubleComparator()));
		catalogElements.add(new CatalogElement("info flags W2", flags_info_w2, Alignment.RIGHT,
				getDoubleComparator()));
		catalogElements.add(
				new CatalogElement("W1-W2", roundTo3DecNZ(getW1_w2_vg()), Alignment.RIGHT, getDoubleComparator(), true));
		catalogElements.add(new CatalogElement("W1 stat. err", roundTo3DecNZ(w1Error), Alignment.RIGHT, getDoubleComparator()));
		catalogElements.add(new CatalogElement("W2 stat. err", roundTo3DecNZ(w2Error), Alignment.RIGHT, getDoubleComparator()));
	}

	@Override
	public int hashCode() {
		int hash = 7;
		hash = 13 * hash + Objects.hashCode(this.unwise_objid);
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
		final UnWiseCatalogEntry other = (UnWiseCatalogEntry) obj;
		return Objects.equals(this.unwise_objid, other.unwise_objid);
	}

	@Override
	public CatalogEntry getInstance(Map<String, Integer> columns, String[] values) {
		return new UnWiseCatalogEntry(columns, values);
	}

	@Override
	public String getCatalogName() {
		return CATALOG_NAME;
	}

	@Override
	public java.awt.Color getCatalogColor() {
		return JColor.MINT.val;
	}

	@Override
	public String getCatalogQueryUrl() {
		return createIrsaTapUrl(this, "unwise_2019", IRSA_COLUMNS, "\"PRIMARY\"=1");
	}

	@Override
	public String[] getColumnValues() {
		String columnValues = roundTo3DecLZ(getTargetDistance()) + "," + unwise_objid + "," + roundTo7Dec(ra) + ","
				+ roundTo7Dec(dec) + "," + roundTo3Dec(mag_w1_vg) + "," + roundTo3Dec(mag_w2_vg) + ","
				+ qf_w1 + "," + qf_w2 + "," + flags_unwise_w1 + "," + flags_unwise_w2
				+ "," + flags_info_w1 + "," + flags_info_w2 + "," + roundTo3Dec(getW1_w2_vg())
				+ "," + roundTo3Dec(w1Error) + "," + roundTo3Dec(w2Error);
		return columnValues.split(",", -1);
	}

	@Override
	public String[] getColumnTitles() {
		String columnTitles = "dist (arcsec),source id,ra,dec,W1 (mag),W2 (mag),qual. fact. W1,qual. fact. W2,coadd flags W1,coadd flags W2,info flags W1,info flags W2,W1-W2,W1 stat. err,W2 stat. err";
		return columnTitles.split(",", -1);
	}

	@Override
	public void applyExtinctionCorrection(Map<String, Double> extinctionsByBand) {
		if (mag_w1_vg != 0) {
			mag_w1_vg = mag_w1_vg - extinctionsByBand.get(WISE_1);
		}
		if (mag_w2_vg != 0) {
			mag_w2_vg = mag_w2_vg - extinctionsByBand.get(WISE_2);
		}
	}

	@Override
	public Map<Band, NumberPair> getBands() {
		Map<Band, NumberPair> bands = new LinkedHashMap<>();
		bands.put(Band.W1, new NumberPair(mag_w1_vg, w1Error));
		bands.put(Band.W2, new NumberPair(mag_w2_vg, w2Error));
		return bands;
	}

	@Override
	public Map<Color, Double> getColors(boolean toVega) {
		Map<Color, Double> colors = new LinkedHashMap<>();
		colors.put(Color.W1_W2, getW1_w2_vg());
		return colors;
	}

	@Override
	public String getMagnitudes() {
		StringBuilder mags = new StringBuilder();
		if (mag_w1_vg != 0) {
			mags.append("W1=").append(roundTo3DecNZ(mag_w1_vg)).append(" ");
		}
		if (mag_w2_vg != 0) {
			mags.append("W2=").append(roundTo3DecNZ(mag_w2_vg)).append(" ");
		}
		return mags.toString();
	}

	@Override
	public String getPhotometry() {
		StringBuilder mags = new StringBuilder();
		if (mag_w1_vg != 0) {
			mags.append(roundTo3DecNZ(mag_w1_vg)).append(",");
		} else {
			mags.append(",");
		}
		if (mag_w2_vg != 0) {
			mags.append(roundTo3DecNZ(mag_w2_vg)).append(",");
		} else {
			mags.append(",");
		}
		return mags.toString();
	}

	@Override
	public String getSourceId() {
		return unwise_objid;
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
		return 0;
	}

	@Override
	public double getPmra() {
		return 0;
	}

	@Override
	public double getPmdec() {
		return 0;
	}

	@Override
	public double getTargetDistance() {
		return calculateAngularDistance(new NumberPair(targetRa, targetDec), new NumberPair(ra, dec), DEG_ARCSEC);
	}

	@Override
	public double getParallacticDistance() {
		return 0;
	}

	@Override
	public double getTotalProperMotion() {
		return 0;
	}

	public double getW1_w2_vg() {
		return mag_w1_vg == 0 || mag_w2_vg == 0 ? 0 : mag_w1_vg - mag_w2_vg;
	}

	public double getW1mag() {
		return mag_w1_vg;
	}

	public double getW2mag() {
		return mag_w2_vg;
	}

}
