package astro.tool.box.service;

import astro.tool.box.catalog.CatalogEntry;
import astro.tool.box.catalog.VhsCatalogEntry;
import astro.tool.box.util.ServiceHelper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URLEncoder;
import java.util.List;
import java.util.StringJoiner;

import static astro.tool.box.util.ConversionFactors.DEG_ARCSEC;
import static java.lang.Math.*;
import static java.nio.charset.StandardCharsets.UTF_8;

public final class VhsQueryService {
	private static final String ENDPOINT = "http://tap.roe.ac.uk/vsa/sync?REQUEST=doQuery&LANG=ADQL&FORMAT=csv&QUERY=";
	private static final String SELECT = "SELECT sourceID,ra,dec,mergedClass,yAperMag3,yAperMag3Err,"
			+ "jAperMag3,jAperMag3Err,hAperMag3,hAperMag3Err,ksAperMag3,ksAperMag3Err,"
			+ "ymjPnt,jmhPnt,hmksPnt,jmksPnt FROM VHSDR7.vhsSource WHERE ";
	private static final int HTM_DEPTH = 20;

	private VhsQueryService() {
	}

	public static String url(VhsCatalogEntry entry) {
		double ra = (entry.getRa() % 360 + 360) % 360;
		double dec = entry.getDec();
		double radius = entry.getSearchRadius() / DEG_ARCSEC;
		String sql = SELECT + "(" + htmRanges(ra, dec, radius) + ")"
				+ " AND dec BETWEEN " + max(-90, dec - radius) + " AND " + min(90, dec + radius);
		// A cone touching a pole can span every right ascension.
		if (abs(dec) + radius < 90) {
			double width = toDegrees(asin(sin(toRadians(radius)) / cos(toRadians(dec))));
			double low = ra - width;
			double high = ra + width;
			if (low < 0 || high >= 360) {
				sql += " AND (ra >= " + (low < 0 ? low + 360 : low) + " OR ra <= " + (high % 360) + ")";
			} else {
				sql += " AND ra BETWEEN " + low + " AND " + high;
			}
		}
		return ENDPOINT + URLEncoder.encode(sql, UTF_8);
	}

	static List<CatalogEntry> query(VhsCatalogEntry entry) throws IOException {
		var connection = ServiceHelper.openConnection(entry.getCatalogQueryUrl(), false);
		connection.setReadTimeout(60_000);
		try (var reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), UTF_8))) {
			return parse(entry, reader);
		}
	}

	static List<CatalogEntry> parse(VhsCatalogEntry entry, BufferedReader reader) throws IOException {
		var rows = RegionQueryService.parse(entry, reader);
		double limit = 2 * sin(toRadians(entry.getSearchRadius() / DEG_ARCSEC) / 2);
		Vector center = Vector.sky(entry.getRa(), entry.getDec());
		// Chord length remains accurate for sub-arcsecond separations.
		rows.removeIf(row -> center.distance(Vector.sky(row.getRa(), row.getDec())) > limit + 1e-14);
		return rows;
	}

	private record Vector(double x, double y, double z) {
		static Vector sky(double ra, double dec) {
			double a = toRadians(ra);
			double d = toRadians(dec);
			return new Vector(cos(a) * cos(d), sin(a) * cos(d), sin(d));
		}

		double distance(Vector b) {
			return hypot(hypot(x - b.x, y - b.y), z - b.z);
		}

		Vector midpoint(Vector b) {
			double norm = hypot(hypot(x + b.x, y + b.y), z + b.z);
			return new Vector((x + b.x) / norm, (y + b.y) / norm, (z + b.z) / norm);
		}

		// Signed projection on the inward normal of the great-circle edge a -> b.
		double projection(Vector a, Vector b) {
			double nx = a.y * b.z - a.z * b.y;
			double ny = a.z * b.x - a.x * b.z;
			double nz = a.x * b.y - a.y * b.x;
			return (x * nx + y * ny + z * nz) / hypot(hypot(nx, ny), nz);
		}
	}

	// Edinburgh indexes sources with depth-20 Hierarchical Triangular Mesh IDs.
	// Keep cells wider than the cone diameter to bound the number of SQL predicates.
	static String htmRanges(double ra, double dec, double radius) {
		int depth = 0;
		while (depth < HTM_DEPTH && 90.0 / (1 << (depth + 1)) >= 2 * radius) {
			depth++;
		}
		Vector[] equator = {new Vector(1, 0, 0), new Vector(0, 1, 0), new Vector(-1, 0, 0), new Vector(0, -1, 0)};
		Vector north = new Vector(0, 0, 1);
		Vector south = new Vector(0, 0, -1);
		var cover = new Cover(Vector.sky(ra, dec), -sin(toRadians(min(radius, 90))) - 1e-12, depth, new StringJoiner(" OR "));
		for (int i = 0; i < 4; i++) {
			Vector a = equator[i], b = equator[(i + 1) % 4];
			cover.visit(8 + i, 0, a, south, b);
			cover.visit(15 - i, 0, b, north, a);
		}
		return cover.ranges.toString();
	}

	private record Cover(Vector center, double minimum, int depth, StringJoiner ranges) {
		void visit(long id, int level, Vector a, Vector b, Vector c) {
			if (center.projection(a, b) < minimum || center.projection(b, c) < minimum
					|| center.projection(c, a) < minimum) {
				return;
			}
			if (level == depth) {
				// Each child appends two bits, so descendants form a contiguous interval.
				int shift = 2 * (HTM_DEPTH - level);
				ranges.add("htmID BETWEEN " + (id << shift) + " AND " + (((id + 1) << shift) - 1));
				return;
			}
			Vector x = b.midpoint(c), y = c.midpoint(a), z = a.midpoint(b);
			visit(id * 4, level + 1, a, z, y);
			visit(id * 4 + 1, level + 1, b, x, z);
			visit(id * 4 + 2, level + 1, c, y, x);
			visit(id * 4 + 3, level + 1, x, y, z);
		}
	}
}
