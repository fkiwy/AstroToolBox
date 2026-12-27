package astro.tool.box.service;

import astro.tool.box.catalog.CatalogEntry;
import astro.tool.box.util.ServiceHelper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;

/** Single-table cone searches on the Harvard VizieR ASU mirror. */
public record AsuQueryService(String table, List<String> fields) {
	private static final String ENDPOINT = "https://vizier.cfa.harvard.edu/viz-bin/asu-tsv";

	public AsuQueryService {
		fields = List.copyOf(fields);
	}

	public String url(CatalogEntry entry) {
		return ENDPOINT + "?-source=" + URLEncoder.encode(table, UTF_8) + "&-out.max=unlimited&-out="
				+ URLEncoder.encode(String.join(",", fields), UTF_8)
				+ "&-c=" + entry.getRa() + "%20" + entry.getDec() + "&-c.rs=" + entry.getSearchRadius();
	}

	List<CatalogEntry> query(CatalogEntry entry) throws IOException {
		var connection = ServiceHelper.establishHttpConnection(url(entry));
		try (var reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), UTF_8))) {
			return parse(entry, reader);
		}
	}

	List<CatalogEntry> parse(CatalogEntry entry, BufferedReader reader) throws IOException {
		List<CatalogEntry> rows = new ArrayList<>();
		Map<String, Integer> columns = new HashMap<>();
		boolean emptyResource = false;
		List<String> metadata = new ArrayList<>();
		for (String line; (line = reader.readLine()) != null;) {
			if (line.isBlank()) {
				continue;
			}
			if (line.startsWith("#")) {
				if (line.matches("(?i)^#(INFO\\s+)?(error|warning|overflow).*")) {
					throw new IOException(table + " ASU response: " + line);
				}
				if (line.equals("#RESOURCE=")) {
					emptyResource = true;
				} else if (line.startsWith("#Column\t")) {
					metadata.add(line.split("\t", 3)[1].strip());
				}
				continue;
			}
			String[] cells = line.split("\t", -1);
			for (int i = 0; i < cells.length; i++) {
				cells[i] = cells[i].strip();
			}
			if (columns.isEmpty()) {
				for (int i = 0; i < cells.length; i++) {
					columns.put(cells[i], i);
				}
				// ASU follows the column names with units and a dashed separator.
				String units = reader.readLine();
				String separator = reader.readLine();
				if (!columns.keySet().containsAll(fields) || units == null || separator == null
						|| !separator.matches("-+(\\t-+)*")) {
					throw new IOException("Invalid ASU header for " + table);
				}
			} else {
				if (cells.length != columns.size()) {
					throw new IOException("Incomplete ASU row for " + table);
				}
				try {
					rows.add(entry.getInstance(columns, cells));
				} catch (RuntimeException ex) {
					throw new IOException("Invalid ASU row for " + table, ex);
				}
			}
		}
		// Empty cones can return an empty resource or just the column descriptions.
		if (columns.isEmpty() && !emptyResource && !metadata.containsAll(fields)) {
			throw new IOException("Missing ASU table for " + table);
		}
		return rows;
	}
}
