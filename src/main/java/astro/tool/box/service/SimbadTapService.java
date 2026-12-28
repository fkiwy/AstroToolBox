package astro.tool.box.service;

import astro.tool.box.catalog.CatalogEntry;
import astro.tool.box.catalog.SimbadCatalogEntry;
import astro.tool.box.util.CSVParser;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

import static astro.tool.box.util.Constants.*;
import static astro.tool.box.util.ServiceHelper.*;

final class SimbadTapService {

	static final SimbadTapService INSTANCE = new SimbadTapService(
			List.of(SIMBAD_BASE_URL, SIMBAD_MIRROR_URL, SIMBAD_IDIA_URL), 6000);
	private static final long COOLDOWN = TimeUnit.SECONDS.toNanos(30);
	private static final List<String> COLUMNS = List.of("main_id", "otype_longname", "sp_type", "ra", "dec",
			"plx_value", "plx_err", "pmra", "pmdec", "rvz_radvel", "rvz_redshift", "rvz_type",
			"U", "B", "V", "R", "I", "G", "J", "H", "K", "u_", "g_", "r_", "i_", "z_");

	private final List<String> endpoints;
	private final int timeout;
	private final Map<String, Long> retryAfter = new ConcurrentHashMap<>();

	SimbadTapService(List<String> endpoints, int timeout) {
		this.endpoints = endpoints;
		this.timeout = timeout;
	}

	List<CatalogEntry> query(SimbadCatalogEntry entry) throws IOException {
		return request(entry.getCatalogQueryUrl(), (csv, header) -> {
			if (!Arrays.asList(header).containsAll(COLUMNS)) {
				throw new IOException("Incomplete SIMBAD catalog header");
			}
			return transformResponseToCatalogEntries(csv, entry);
		});
	}

	String fetch(String url) throws IOException {
		return request(url, (csv, header) -> csv);
	}

	private interface Decoder<T> {
		T decode(String csv, String[] header) throws IOException;
	}

	private <T> T request(String url, Decoder<T> decoder) throws IOException {
		String preferred = endpoints.stream().filter(url::startsWith).findFirst().orElseThrow();
		String query = url.substring(preferred.length());
		IOException unavailable = new IOException("SIMBAD is unavailable. Please try again later.");
		List<String> ordered = new ArrayList<>(endpoints);
		ordered.remove(preferred);
		ordered.add(0, preferred);
		for (String endpoint : ordered) {
			Long until = retryAfter.get(endpoint);
			if (until != null && until - System.nanoTime() > 0) {
				continue;
			}
			HttpURLConnection connection = null;
			try {
				connection = openConnection(endpoint + query, false);
				connection.setConnectTimeout(timeout);
				connection.setReadTimeout(timeout);
				// A rejected query does not imply an outage for other targets.
				if (connection.getResponseCode() == HttpURLConnection.HTTP_BAD_REQUEST) {
					unavailable.addSuppressed(new IOException("SIMBAD rejected the query at " + endpoint));
					continue;
				}
				String csv;
				try (var input = connection.getInputStream()) {
					csv = new String(input.readAllBytes(), StandardCharsets.UTF_8);
				}
				String[] header = CSVParser.parseLine(csv.lines().findFirst().orElse(""));
				if (header.length == 0 || !header[0].matches("(?i)main_id|ids|year|abstract|name|filter|otypes|otype_shortname"
						+ "|vartyp|dist|pmra|veltype|upvsini|sptype|plx|teff")) {
					throw new IOException("Unexpected SIMBAD response");
				}
				T result = decoder.decode(csv, header);
				retryAfter.remove(endpoint);
				return result;
			} catch (IOException | RuntimeException ex) {
				unavailable.addSuppressed(new IOException("Failed SIMBAD request at " + endpoint, ex));
				retryAfter.put(endpoint, System.nanoTime() + COOLDOWN);
			} finally {
				if (connection != null) {
					connection.disconnect();
				}
			}
		}
		throw unavailable;
	}
}
