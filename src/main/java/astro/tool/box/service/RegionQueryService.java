package astro.tool.box.service;

import astro.tool.box.catalog.CatalogEntry;
import astro.tool.box.util.CSVParser;
import astro.tool.box.util.ServiceHelper;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static astro.tool.box.util.ConversionFactors.ARCMIN_ARCSEC;

/** Edinburgh region searches return an HTML page linking to the result CSV. */
public enum RegionQueryService {
	UHS("wsa.roe.ac.uk:8080/wsa", "UHSDR3", 107),
	VHS("vsa.roe.ac.uk:8080/vdfs", "VHSDR7", 110);

	private final String endpoint;

	RegionQueryService(String host, String database, int programme) {
		endpoint = "http://" + host + "/WSASQL?database=" + database + "&programmeID=" + programme;
	}

	public String url(CatalogEntry entry) {
		return url(entry, endpoint);
	}

	public static String ukidssUrl(CatalogEntry entry, int programme) {
		return url(entry, "http://wsa.roe.ac.uk:8080/wsa/WSASQL?database=UKIDSSDR11PLUS&programmeID=" + programme);
	}

	private static String url(CatalogEntry entry, String endpoint) {
		return endpoint + "&from=source&formaction=region&ra=" + entry.getRa() + "&dec=" + entry.getDec()
				+ "&sys=J&radius=" + entry.getSearchRadius() / ARCMIN_ARCSEC
				+ "&xSize=&ySize=&format=CSV&compress=NONE&select=default";
	}

	private static BufferedReader open(String url) throws IOException {
		HttpURLConnection connection = ServiceHelper.establishHttpConnection(url);
		return new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8));
	}

	static List<CatalogEntry> query(CatalogEntry entry) throws IOException {
		String url = entry.getCatalogQueryUrl();
		StringBuilder html = new StringBuilder();
		try (BufferedReader reader = open(url)) {
			for (String line; (line = reader.readLine()) != null;) {
				html.append(line).append('\n');
			}
		}
		var page = Jsoup.parse(html.toString(), url);
		for (Element link : page.select("a[href]")) {
			String href = link.absUrl("href");
			if (!href.startsWith("http://") && !href.startsWith("https://")) {
				continue;
			}
			URI uri = URI.create(href);
			String host = uri.getHost();
			if (host != null && host.endsWith(".roe.ac.uk") && uri.getPath().endsWith(".csv")
					&& ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))) {
				try (BufferedReader reader = open(href)) {
					return parse(entry, reader);
				}
			}
		}
		if (page.text().matches("(?i).*\\b(no|0) (rows|objects|sources) (found|returned|matched).*")) {
			return List.of();
		}
		throw new IOException(entry.getCatalogName() + " returned no CSV download");
	}

	static List<CatalogEntry> parse(CatalogEntry entry, BufferedReader reader) throws IOException {
		List<CatalogEntry> results = new ArrayList<>();
		Map<String, Integer> columns = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
		for (String line; (line = reader.readLine()) != null;) {
			line = line.strip();
			if (line.isEmpty()) {
				continue;
			}
			if (columns.isEmpty()) {
				String[] names = CSVParser.parseLine(line.replaceFirst("^#", ""));
				if (Arrays.stream(names).noneMatch("sourceID"::equalsIgnoreCase)) {
					if (line.startsWith("#")) {
						continue;
					}
					throw new IOException("Missing sourceID in " + entry.getCatalogName());
				}
				for (int i = 0; i < names.length; i++) {
					columns.put(names[i], i);
				}
			} else if (!line.startsWith("#")) {
				try {
					results.add(entry.getInstance(columns, CSVParser.parseLine(line)));
				} catch (RuntimeException ex) {
					throw new IOException("Invalid " + entry.getCatalogName() + " CSV row", ex);
				}
			}
		}
		if (columns.isEmpty()) {
			throw new IOException("Missing CSV header for " + entry.getCatalogName());
		}
		return results;
	}
}
