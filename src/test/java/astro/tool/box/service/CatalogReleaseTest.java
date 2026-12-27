package astro.tool.box.service;

import astro.tool.box.catalog.*;
import astro.tool.box.container.Overlays;

import com.sun.net.httpserver.HttpServer;
import astro.tool.box.util.ServiceHelper;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/** Offline regression checks. Run with java -ea. */
public class CatalogReleaseTest {
	private static BufferedReader csv(String text) {
		return new BufferedReader(new StringReader(text));
	}

	public static void main(String[] args) throws IOException {
		VhsCatalogEntry vhs = new VhsCatalogEntry();
		vhs.setSearchRadius(72);
		assert vhs.getCatalogQueryUrl().contains("database=VHSDR7&programmeID=110");
		assert vhs.getCatalogQueryUrl().contains("&radius=1.2&");
		String header = "# sourceID,ra,dec,mergedClass,yAperMag3,yAperMag3Err,jAperMag3,jAperMag3Err,"
				+ "hAperMag3,hAperMag3Err,ksAperMag3,ksAperMag3Err\n";
		var rows = RegionQueryService.parse(vhs, csv(header + "# comment\n123,10,-40,-1,17,.1,16,.1,-999999488,0,15,.1\n"));
		var source = (VhsCatalogEntry) rows.get(0).copy();
		assert source.getJmag() == 16 && source.getHmag() == 0 && source.getKmag() == 15;
		assert RegionQueryService.parse(vhs, csv(header)).isEmpty();
		try {
			RegionQueryService.parse(vhs, csv("<html>error</html>"));
			throw new AssertionError("HTML accepted as empty result");
		} catch (IOException expected) {
			assert expected.getMessage().contains("sourceID");
		}

		UhsCatalogEntry uhs = new UhsCatalogEntry();
		assert uhs.getCatalogQueryUrl().contains("database=UHSDR3&programmeID=107");
		String data = "# sourceID,ra,dec,sigRa,sigDec,muRa,sigMuRa,muDec,sigMuDec,epoch,mergedClass,"
				+ "jAperMag3,jAperMag3Err,hAperMag3,hAperMag3Err,kAperMag3,kAperMag3Err,jmhPnt,hmkPnt\n"
				+ "123,10,40,1,1,30,1,40,1,2015,-1,16,.1,15,.1,14,.1,1,1\n";
		assert RegionQueryService.parse(uhs, csv(data)).get(0).getTotalProperMotion() == 50;

		GaiaDR4CatalogEntry gaia = new GaiaDR4CatalogEntry();
		gaia.setTpm(42);
		String query = URLDecoder.decode(gaia.getMotionQueryUrl(), StandardCharsets.UTF_8);
		assert query.contains("gaiadr4.gaia_source") && query.contains(">= 42");
		String result = Files.readString(Path.of("src/test/resources/gaia-dr4.csv"));
		var stars = ServiceHelper.transformResponseToCatalogEntries(result, gaia);
		assert stars.size() == 2;
		var star = (GaiaDR4CatalogEntry) stars.get(0);
		assert star.getSourceId().equals("5000130351100831616");
		assert Math.abs(star.getG_err() - 2.5 / Math.log(10) / 578.444) < 1e-8;
		assert star.getColumnTitles().length == star.getColumnValues().length;
		assert query.contains("LEFT OUTER JOIN gaiadr4.ap_xp");
		String enriched = result.lines().findFirst().orElseThrow()
				+ ",ruwe,unreliable_astrometry,ag,phot_variable_score,teff_espucd,youthindex_espucd,flags_espucd,radius_flame\n"
				+ result.lines().skip(1).findFirst().orElseThrow() + ",1.03,false,0,0.2,2150,0.6,001,\n";
		var entry = ServiceHelper.transformResponseToCatalogEntries(enriched, gaia).get(0);
		entry.loadCatalogElements();
		assert entry.getCatalogElements().size() == entry.getColumnValues().length;
		assert field(entry, "RUWE").equals("1.03");
		assert field(entry, "A_G (mag)").equals("0");
		assert field(entry, "ESP-UCD flags").equals("001");
		assert field(entry.copy(), "ESP-UCD youth index").equals("0.6");
		assert field(entry, "FLAME radius (Rsun)").isEmpty();
		testGaiaCatalogs();
		testAsync(result);
		Overlays overlays = new Overlays();
		overlays.deserialize("GAIADR2,PM_GAIA_DR2");
		assert overlays.isGaiadr4() && overlays.isPmgaiadr4();
	}

	private static String field(CatalogEntry entry, String name) {
		return entry.getColumnValues()[java.util.Arrays.asList(entry.getColumnTitles()).indexOf(name)];
	}

	private static void testGaiaCatalogs() throws IOException {
		var xp = fixture("gaia-dr4-xp", new GaiaDR4CatalogEntry());
		assert field(xp.get(0), "ESP-UCD Teff (K)").equals("2895.1333");
		assert field(xp.get(1), "ESP-UCD Teff (K)").isEmpty();

		var gbms = new GaiaGbmsCatalogEntry();
		assert URLDecoder.decode(gbms.getCatalogQueryUrl(), StandardCharsets.UTF_8).contains("JOIN gaiadr4.gbms");
		var dwarfs = fixture("gaia-gbms", gbms);
		assert field(dwarfs.get(0), "geometric distance (pc)").equals("286.80865");
		assert field(dwarfs.get(0), "DR3 source id").equals("5000130561554090624");

		var nearest = new GaiaNearestCatalogEntry();
		String query = URLDecoder.decode(nearest.getMotionQueryUrl(), StandardCharsets.UTF_8);
		assert query.contains("nearest_stars_dynamics") && query.contains("n.pmra") && !query.contains("JOIN");
		var models = fixture("gaia-nearest", nearest);
		assert models.stream().distinct().count() == 3;
		assert field(models.get(0), "common name").equals("Proxima Cen");
		assert field(models.get(1), "astrometric model").equals("lin");
		assert field(models.get(2), "astrometric model").equals("jrk");

		var multiplicity = new GaiaMultiplicityCatalogEntry();
		assert multiplicity.getCatalogQueryUrl().contains("gaiadr4.nss_multiplicity");
		var systems = fixture("gaia-multiplicity", multiplicity);
		assert field(systems.get(2), "number of pairs").equals("1");

		var resolved = new GaiaPairsCatalogEntry();
		assert resolved.getMotionQueryUrl().contains("gaiadr4.nss_resolved_pair");
		var pairs = fixture("gaia-pairs", resolved);
		assert systems.get(2).getSourceId().equals(pairs.get(1).getSourceId());
		String companion = field(pairs.get(1), "secondary source id");
		assert companion.equals("5000125888629584640");
		assert field(systems.get(2), "related source ids").contains(companion);
		assert field(pairs.get(1), "separation (mas)").equals("2534.057");
		assert field(pairs.get(1), "pair mass (Msun)").isEmpty();
		assert field(pairs.get(1), "physical flags").equals("(false; false; false)");

		String csv = Files.readString(Path.of("src/test/resources/gaia-pairs.csv"));
		var other = ServiceHelper.transformResponseToCatalogEntries(csv.replace(companion, "5000125888629584641"), resolved);
		assert !pairs.get(1).equals(other.get(1));
		String multiple = Files.readString(Path.of("src/test/resources/gaia-multiplicity.csv"))
				.replace(",1,(" + companion + ")", ",2,\"(" + companion + ", 5000125888629584641)\"");
		var triple = ServiceHelper.transformResponseToCatalogEntries(multiple, multiplicity).get(2);
		assert field(triple, "related source ids").contains("5000125888629584641");

		var overlays = new Overlays();
		overlays.setMultiplicity(true);
		overlays.setPairs(true);
		overlays.setGbms(true);
		overlays.setNearest(true);
		var restored = new Overlays();
		restored.deserialize(overlays.serialize());
		assert restored.isMultiplicity() && restored.isPairs();
		assert restored.isGbms() && restored.isNearest();
	}

	private static java.util.List<CatalogEntry> fixture(String name, CatalogEntry catalog) throws IOException {
		String csv = Files.readString(Path.of("src/test/resources", name + ".csv"));
		var rows = ServiceHelper.transformResponseToCatalogEntries(csv, catalog);
		for (CatalogEntry row : rows) {
			row.loadCatalogElements();
			assert row.getCatalogElements().size() == row.getColumnTitles().length;
			assert row.getColumnValues().length == row.getColumnTitles().length;
			assert row.copy().getClass() == catalog.getClass();
			assert row.copy().equals(row);
		}
		return rows;
	}

	private static void testAsync(String result) throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/async", exchange -> {
			try (exchange) {
				String path = exchange.getRequestURI().getPath();
				if (path.equals("/async")) {
					String form = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
					assert form.endsWith("&PHASE=RUN");
					exchange.getResponseHeaders().set("Location", "/async/job");
					exchange.sendResponseHeaders(303, -1);
				} else {
					String text = path.endsWith("/phase") ? "COMPLETED" : result;
					byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
					exchange.sendResponseHeaders(200, bytes.length);
					exchange.getResponseBody().write(bytes);
				}
			}
		});
		server.start();
		try {
			String endpoint = "http://127.0.0.1:" + server.getAddress().getPort() + "/async";
			assert GaiaQueryService.async(endpoint, "request=doQuery").equals(result);
		} finally {
			server.stop(0);
		}
	}
}
