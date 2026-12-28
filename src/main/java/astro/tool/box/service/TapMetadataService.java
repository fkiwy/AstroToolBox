package astro.tool.box.service;

import astro.tool.box.enumeration.TapProvider;
import astro.tool.box.util.CSVParser;
import astro.tool.box.util.ServiceHelper;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.Arrays;

import static astro.tool.box.util.Constants.TAP_URL_PARAMS;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class TapMetadataService {
	private TapMetadataService() {
	}

	public static String fetch(TapProvider provider, String table) throws IOException {
		return fetch(provider, provider.val, table);
	}

	static String fetch(TapProvider provider, String endpoint, String table) throws IOException {
		String query = table == null
				? "select schema_name, table_name, table_type, description from tap_schema.tables where schema_name != 'mydb' order by table_name"
				: "select * from tap_schema.columns where table_name = '" + table.replace("'", "''") + "' order by column_name";
		String url = endpoint + TAP_URL_PARAMS + URLEncoder.encode(query, UTF_8);
		String csv;
		if (provider == TapProvider.ESA_GAIA) {
			csv = GaiaQueryService.fetchWithFallback(url, endpoint + "/async");
		} else {
			try (var input = ServiceHelper.establishHttpConnection(url).getInputStream()) {
				csv = new String(input.readAllBytes(), UTF_8);
			}
		}
		String expected = table == null ? "table_name" : "column_name";
		String[] header = CSVParser.parseLine(csv.lines().findFirst().orElse(""));
		if (Arrays.stream(header).noneMatch(expected::equalsIgnoreCase)) {
			throw new IOException("Unexpected TAP response. Missing " + expected + " in the CSV header.");
		}
		// The table renderer expects one physical line per record, including for multiline descriptions.
		StringBuilder result = new StringBuilder(csv.length());
		boolean quoted = false;
		for (int i = 0; i < csv.length(); i++) {
			char c = csv.charAt(i);
			if (c == '"') {
				quoted = !quoted;
			}
			result.append(quoted && (c == '\r' || c == '\n') ? ' ' : c);
		}
		if (quoted) {
			throw new IOException("Incomplete TAP metadata response");
		}
		return result.toString();
	}
}
