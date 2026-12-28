package astro.tool.box.util;

import astro.tool.box.catalog.CatalogEntry;
import astro.tool.box.catalog.SdssCatalogEntry;
import astro.tool.box.exception.ADQLException;
import astro.tool.box.tab.AdqlQueryTab;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static astro.tool.box.main.ToolboxHelper.showWarnDialog;
import static astro.tool.box.main.ToolboxHelper.writeErrorLog;
import static astro.tool.box.tab.SettingsTab.*;
import static astro.tool.box.util.Constants.*;

public class ServiceHelper {

	public static final String SERVICE_NOT_AVAILABLE = "%s is currently inaccessible!";

	public static String createSimbadUrl(double degRA, double degDE, double degRadius) {
		return getSimbadBaseUrl()
				+ "SELECT%20DISTINCT%20main_id,%20otype_longname,%20sp_type,%20ra,%20dec,%20plx_value,%20plx_err,%20pmra,%20pmdec,%20rvz_radvel,%20rvz_redshift,%20rvz_type,%20U,%20B,%20V,%20R,%20I,%20G,%20J,%20H,%20K,%20u_,%20g_,%20r_,%20i_,%20z_%20,%27.%27%20FROM%20basic%20AS%20b,%20otypedef%20AS%20o%20LEFT%20JOIN%20allfluxes%20ON%20oid%20=%20oidref%20WHERE%20b.otype=%20o.otype%20AND%20otype_txt%20%3C%3E%20%27err%27%20AND%201=CONTAINS(POINT(%27ICRS%27,%20ra,%20dec),%20CIRCLE(%27ICRS%27,%20"
				+ degRA + ",%20" + degDE + ",%20" + degRadius + "))";
	}

	public static String getSimbadBaseUrl() {
		boolean useSimbadMirror = Boolean.parseBoolean(getUserSetting(USE_SIMBAD_MIRROR, "false"));
		return useSimbadMirror ? SIMBAD_MIRROR_URL : SIMBAD_BASE_URL;
	}

	public static String createVizieRUrl(double degRA, double degDE, double degRadius, String tableName,
	                                     String raColName, String decColName) {
		return VIZIER_TAP_URL + "SELECT%20*%20FROM%20%22" + tableName + "%22%20WHERE%201=CONTAINS(POINT(%27ICRS%27,%20"
				+ raColName + ",%20" + decColName + "),%20CIRCLE(%27ICRS%27,%20" + degRA + ",%20" + degDE + ",%20"
				+ degRadius + "))";
	}

	public static String createIrsaTapUrl(CatalogEntry entry, String table, String columns, String filter) {
		double radius = entry.getSearchRadius() / ConversionFactors.DEG_ARCSEC;
		String query = "SELECT " + columns + " FROM " + table
				+ " WHERE 1=CONTAINS(POINT('ICRS',ra,dec),CIRCLE('ICRS',"
				+ entry.getRa() + "," + entry.getDec() + "," + radius + "))";
		if (!filter.isEmpty()) {
			query += " AND " + filter;
		}
		return IRSA_TAP_URL + TAP_URL_PARAMS + MiscUtils.encodeQuery(query);
	}

	public static String createIrsaUrl(double degRA, double degDE, double degRadius, String catalogId) {
		return IRSA_BASE_URL + "?table=" + catalogId + "&RA=" + degRA + "&DEC=" + degDE + "&SR=" + degRadius
				+ "&format=csv";
	}

	public static String createPanStarrsUrl(double degRA, double degDE, double degRadius) {
		return PANSTARRS_BASE_URL + "?ra=" + degRA + "&dec=" + degDE + "&radius=" + degRadius
				+ "&nDetections.gt=2&sort_by=distance.ASC&columns=[objName,objID,qualityFlag,raMean,decMean,raMeanErr,decMeanErr,epochMean,nDetections,gMeanPSFMag,gMeanPSFMagErr,rMeanPSFMag,rMeanPSFMagErr,iMeanPSFMag,iMeanPSFMagErr,zMeanPSFMag,zMeanPSFMagErr,yMeanPSFMag,yMeanPSFMagErr]";
	}

	public static String createSdssUrl(double degRA, double degDE, double degRadius) {
		return SDSS_BASE_URL + "/SkyServerWS/ImagingQuery/Cone?ra=" + degRA + "&dec=" + degDE + "&radius=" + degRadius
				+ "&limit=0&format=csv&imgparams=objid,run,rerun,camcol,field,obj,ra,dec,raErr,decErr,type,clean,mjd,specObjID,u,g,r,i,z,Err_u,Err_g,Err_r,Err_i,Err_z";
	}

	public static HttpURLConnection establishHttpConnection(String url) throws IOException {
		return openConnection(url, true);
	}

	public static HttpURLConnection openConnection(String url, boolean probeProxy) throws IOException {
		Proxy webProxy = null;
		boolean useProxy = Boolean.parseBoolean(getUserSetting(USE_PROXY));
		if (useProxy) {
			String proxyAddress = getUserSetting(PROXY_ADDRESS);
			int proxyPort = Integer.parseInt(getUserSetting(PROXY_PORT));
			if (!proxyAddress.isEmpty() && proxyPort != 0) {
				webProxy = new Proxy(Proxy.Type.HTTP, new InetSocketAddress(proxyAddress, proxyPort));
			}
		}
		HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection(webProxy == null ? Proxy.NO_PROXY : webProxy);
		configureHttpConnection(connection);
		try {
			if (probeProxy && webProxy != null && connection.getResponseCode() == HttpURLConnection.HTTP_INTERNAL_ERROR) {
				// Some legacy endpoints can return 500 via a configured HTTP proxy even though
				// the same URL is accessible directly without the proxy.
				connection.disconnect();
				connection = (HttpURLConnection) new URL(url).openConnection(Proxy.NO_PROXY);
				configureHttpConnection(connection);
			}
		} catch (IOException ex) {
			connection.disconnect();
			throw ex;
		}
		return connection;
	}

	private static void configureHttpConnection(HttpURLConnection connection) {
		connection.setConnectTimeout(10000);
		// IRSA cone searches can take tens of seconds, particularly in crowded fields.
		connection.setReadTimeout(connection.getURL().toString().startsWith(IRSA_TAP_URL + "/") ? 60000 : 15000);
	}

	public static String readResponse(HttpURLConnection connection, String serviceProvider) {
		try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
			return reader.lines().collect(Collectors.joining(LINE_SEP));
		} catch (Exception ex) {
			if (AdqlQueryTab.QUERY_SERVICE.equals(serviceProvider)) {
				throw new ADQLException(ex);
			}
			writeErrorLog(ex);
			showWarnDialog(null, SERVICE_NOT_AVAILABLE.formatted(serviceProvider));
			return "";
		}
	}

	public static List<CatalogEntry> transformResponseToCatalogEntries(String response, CatalogEntry catalogEntry)
			throws IOException {
		List<CatalogEntry> entries = new ArrayList<>();
		try (BufferedReader reader = new BufferedReader(new StringReader(response))) {
			if (catalogEntry instanceof SdssCatalogEntry) {
				reader.readLine();
			}
			String headerLine = reader.readLine();
			// A TAP service can return an XML error document with HTTP status 200.
			if (headerLine != null && headerLine.stripLeading().startsWith("<")) {
				throw new IOException(catalogEntry.getCatalogName() + " returned XML or HTML instead of CSV");
			}
			String[] headers = CSVParser.parseLine(headerLine);
			Map<String, Integer> columns = new HashMap<>();
			for (int i = 0; i < headers.length; i++) {
				columns.put(headers[i], i);
			}
			String line;
			try {
				while ((line = reader.readLine()) != null) {
					String[] values = CSVParser.parseLine(line);
					for (int i = 0; i < values.length; i++) {
						values[i] = values[i].replace(SPLIT_CHAR, SPLIT_CHAR_REPLACEMENT);
					}
					entries.add(catalogEntry.getInstance(columns, values));
				}
			} catch (IOException ex) {
				throw new RuntimeException(response, ex);
			}
		}
		return entries;
	}

}
