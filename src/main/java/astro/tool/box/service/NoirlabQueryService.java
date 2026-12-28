package astro.tool.box.service;

import astro.tool.box.catalog.CatalogEntry;
import astro.tool.box.catalog.NoirlabCatalogEntry;
import astro.tool.box.util.ServiceHelper;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.List;

final class NoirlabQueryService {
	private NoirlabQueryService() {
	}

	static List<CatalogEntry> query(NoirlabCatalogEntry entry, String url) throws IOException {
		// Configure anonymous access before any proxy probe can send the request.
		HttpURLConnection connection = ServiceHelper.openConnection(url, false);
		connection.setReadTimeout(60_000);
		// Public anonymous token from Astro Data Lab's dl/Util.py.
		connection.setRequestProperty("X-DL-AuthToken", "anonymous.0.0.anon_access");
		try (var input = connection.getInputStream()) {
			String csv = new String(input.readAllBytes(), StandardCharsets.UTF_8);
			// A header alone is a valid empty cone. A plain-text service error is not.
			if (!csv.lines().findFirst().orElse("").equals(NoirlabCatalogEntry.QUERY_COLUMNS)) {
				throw new IOException("Unexpected NSC DR2 response from NOIRLab Query Service");
			}
			try {
				return ServiceHelper.transformResponseToCatalogEntries(csv, entry);
			} catch (RuntimeException ex) {
				throw new IOException("Invalid NSC DR2 CSV row", ex);
			}
		} finally {
			connection.disconnect();
		}
	}
}
