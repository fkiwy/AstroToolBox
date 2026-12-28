package astro.tool.box.service;

import astro.tool.box.catalog.*;
import astro.tool.box.container.Overlays;
import astro.tool.box.enumeration.Band;
import astro.tool.box.enumeration.TapProvider;

import com.sun.net.httpserver.HttpServer;
import astro.tool.box.util.ServiceHelper;
import java.io.*;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Offline regression checks. Run with java -ea. */
public class CatalogReleaseTest {
	private static void checkSimbad() throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		String root = "http://127.0.0.1:" + server.getAddress().getPort();
		List<String> endpoints = List.of(root + "/a?", root + "/b?", root + "/c?");
		List<String> calls = new java.util.concurrent.CopyOnWriteArrayList<>();
		String header = "main_id,otype_longname,sp_type,ra,dec,plx_value,plx_err,pmra,pmdec,rvz_radvel,"
				+ "rvz_redshift,rvz_type,U,B,V,R,I,G,J,H,K,u_,g_,r_,i_,z_,dummy\n";
		var pool = java.util.concurrent.Executors.newCachedThreadPool();
		server.setExecutor(pool);
		server.createContext("/", exchange -> {
			try (exchange) {
				String path = exchange.getRequestURI().getPath();
				String query = exchange.getRequestURI().getQuery();
				calls.add(path);
				if (path.equals("/b") && query.equals("slow")) {
					try {
						Thread.sleep(1000);
					} catch (InterruptedException ex) {
						Thread.currentThread().interrupt();
						return;
					}
				}
				if (path.equals("/b") || query.equals("down")) {
					exchange.sendResponseHeaders(503, -1);
					return;
				}
				String csv = switch (query) {
					case "empty" -> header;
					case "star" -> path.equals("/a") ? "<html>Maintenance</html>" :
							header + "Star,Star,M,10,20" + ",".repeat(22) + ".\n";
					default -> "ids\nStar\n";
				};
				byte[] body = csv.getBytes(StandardCharsets.UTF_8);
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
			}
		});
		server.start();
		try {
			var client = new SimbadTapService(endpoints, 500);
			var target = new SimbadCatalogEntry() {
				@Override
				public String getCatalogQueryUrl() {
					return endpoints.get(1) + "star";
				}
			};
			assert client.query(target).get(0).getSourceId().equals("Star");
			assert calls.equals(List.of("/b", "/a", "/c"));
			calls.clear();
			assert client.fetch(endpoints.get(1) + "details").contains("Star");
			assert calls.equals(List.of("/c"));
			calls.clear();
			client = new SimbadTapService(endpoints, 500);
			assert client.query(new SimbadCatalogEntry() {
				@Override
				public String getCatalogQueryUrl() {
					return endpoints.get(0) + "empty";
				}
			}).isEmpty();
			assert calls.equals(List.of("/a"));
			calls.clear();
			assert client.fetch(endpoints.get(1) + "slow").contains("Star");
			assert calls.equals(List.of("/b", "/a"));
			calls.clear();
			client = new SimbadTapService(endpoints, 500);
			for (int i = 0; i < 2; i++) {
				try {
					client.fetch(endpoints.get(0) + "down");
					throw new AssertionError("Outage treated as successful search");
				} catch (IOException expected) {
					assert expected.getSuppressed().length == (i == 0 ? 3 : 0);
				}
			}
			assert calls.equals(List.of("/a", "/b", "/c"));
			var batch = new CatalogQueryService() {
				@Override
				public List<CatalogEntry> getCatalogEntriesByCoords(CatalogEntry entry) throws IOException {
					if (entry instanceof SimbadCatalogEntry) {
						throw new IOException("SIMBAD unavailable");
					}
					return List.of(entry);
				}
			};
			assert batch.getCatalogEntriesIfAvailable(target).isEmpty();
			assert batch.getCatalogEntriesIfAvailable(new TessCatalogEntry()).size() == 1;
		} finally {
			server.stop(0);
			pool.shutdownNow();
		}
	}

	private static BufferedReader csv(String text) {
		return new BufferedReader(new StringReader(text));
	}

	private static void checkTessAndGaiaWd() throws IOException {
		var tic = new TessCatalogEntry();
		var wd = new GaiaWDCatalogEntry();
		assert tic.getCatalogQueryUrl().equals(TessCatalogEntry.ASU.url(tic));
		assert wd.getCatalogQueryUrl().equals(GaiaWDCatalogEntry.ASU.url(wd));
		assert TessCatalogEntry.ASU.table().equals("IV/38/tic");
		assert GaiaWDCatalogEntry.ASU.table().equals("J/MNRAS/508/3877/maincat");

		// RA is last in these samples to exercise name-based mapping with empty measurements.
		String tess = Files.readString(Path.of("src/test/resources/tess-asu.tsv"));
		var star = (TessCatalogEntry) TessCatalogEntry.ASU.parse(tic, csv(tess)).get(0).copy();
		assert star.getSourceId().equals("667297953") && star.getRa() == 76.36746627997;
		assert star.getTeff() == 0 && star.getPlx() == 0.4927;

		String gaia = Files.readString(Path.of("src/test/resources/gaiawd-asu.tsv"));
		var dwarf = (GaiaWDCatalogEntry) GaiaWDCatalogEntry.ASU.parse(wd, csv(gaia)).get(0).copy();
		assert dwarf.getSourceId().equals("266077145295627520") && dwarf.getRa() == 76.37766883947;
		assert dwarf.getPwd() == 0.991564;
		assert field(dwarf, "WD id").equals("WDJ050530.62+524951.92");
		assert Double.parseDouble(field(dwarf, "teff H (K)")) == 65545.58;
		assert field(dwarf, "teff He (K)").isEmpty();
	}

	private static void checkNsc() throws IOException {
		var nsc = new NoirlabCatalogEntry();
		nsc.setRa(0.125);
		nsc.setDec(-1.82);
		nsc.setSearchRadius(90);
		nsc.setTpm(100);
		String cone = URLDecoder.decode(nsc.getCatalogQueryUrl(), StandardCharsets.UTF_8);
		String motion = URLDecoder.decode(nsc.getMotionQueryUrl(), StandardCharsets.UTF_8);
		assert cone.startsWith("https://datalab.noirlab.edu/query/query?ofmt=csv&out=&async=False&drop=False&sql=SELECT ");
		assert cone.endsWith(" FROM nsc_dr2.object WHERE 't'=q3c_radial_query(ra,dec,0.125,-1.82,0.025)");
		assert motion.equals(cone + " AND class_star > 0.5 AND ndet > 2 AND deltamjd > 180"
				+ " AND SQRT(pmra * pmra + pmdec * pmdec) >= 100.0");

		String sample = Files.readString(Path.of("src/test/resources/nsc-dr2.csv"));
		String header = sample.lines().findFirst().orElseThrow();
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/", exchange -> {
			try (exchange) {
				if (!"anonymous.0.0.anon_access".equals(exchange.getRequestHeaders().getFirst("X-DL-AuthToken"))) {
					exchange.sendResponseHeaders(401, -1);
					return;
				}
				String result = switch (exchange.getRequestURI().getPath()) {
					case "/cone" -> sample;
					case "/empty" -> header;
					case "/invalid" -> header + "\ntruncated";
					default -> "Error: Query failed";
				};
				byte[] body = result.getBytes(StandardCharsets.UTF_8);
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
			}
		});
		server.start();
		try {
			String base = "http://127.0.0.1:" + server.getAddress().getPort();
			var rows = NoirlabQueryService.query(nsc, base + "/cone");
			assert rows.size() == 1 && rows.get(0).getSourceId().equals("101120_3786");
			assert rows.get(0).getTotalProperMotion() > 100;
			assert NoirlabQueryService.query(nsc, base + "/empty").isEmpty();
			for (String path : List.of("/invalid", "/error")) {
				try {
					NoirlabQueryService.query(nsc, base + path);
					throw new AssertionError("Invalid NSC response accepted");
				} catch (IOException expected) {
					assert expected.getMessage().contains("NSC DR2");
				}
			}
		} finally {
			server.stop(0);
		}
	}

	private static void checkSsoDates() throws IOException {
		String csv = Files.readString(Path.of("src/test/resources/neowise-sso.csv"));
		for (String date : List.of("2456986.63092", "56986.13092", "", "0")) {
			var entry = ServiceHelper.transformResponseToCatalogEntries(csv.replace("2456986.63092", date),
					new SsoCatalogEntry()).get(0);
			entry.loadCatalogElements();
			String expected = date.isEmpty() || date.equals("0") ? "" : "2014-11-25 03:08:31";
			assert entry.getColumnValues().length == entry.getColumnTitles().length;
			assert field(entry, "type").equals("Asteroid, numbered");
			assert field(entry, "perih. passage time").equals(expected);
			assert field(entry, "observation time").equals("2013-12-16 15:48:46");
			assert entry.getCatalogElements().stream().anyMatch(e ->
					e.getName().equals("perih. passage time") && e.getValue().equals(expected));
		}
	}

	private static void checkDes() throws IOException {
		var des = new DesCatalogEntry();
		des.setRa(0.125);
		des.setDec(-1.82);
		des.setSearchRadius(10);
		String url = URLDecoder.decode(des.getCatalogQueryUrl(), StandardCharsets.UTF_8);
		assert url.startsWith("https://vizier.cfa.harvard.edu/viz-bin/asu-tsv?-source=II/371/des_dr2&");
		assert url.contains("&-c=0.125 -1.82&-c.rs=10.0");
		var asu = DesCatalogEntry.ASU;
		String tsv = Files.readString(Path.of("src/test/resources/des-asu.tsv"));
		var rows = asu.parse(des, csv(tsv));
		assert rows.size() == 3;
		var star = (DesCatalogEntry) rows.get(2).copy();
		star.loadCatalogElements();
		assert star.getCatalogElements().size() == star.getColumnTitles().length;
		assert star.getColumnValues().length == star.getColumnTitles().length;
		assert star.getSourceId().equals("1031852465");
		assert field(star, "i Galaxy-Star (0-1)").equals("0.21");
		assert field(star, "Y Galaxy-Star (0-1)").equals("0.44");
		assert field(star, "g (mag)").equals("24.293");
		assert field(star, "Y cautionary flag").equals("3");
		var missing = (DesCatalogEntry) asu.parse(des, csv(tsv.replace("24.2934", "       ")
				.replace("95.039825000", "195.039825000"))).get(2);
		assert missing.getGlon() == 195.039825 && missing.get_g_r() == 0;
		assert asu.parse(des, csv("#RESOURCE=\n#Name:\n#Title:\n")).isEmpty();
		assert asu.parse(des, csv(tsv.substring(0, tsv.indexOf("CoadID\tRA_ICRS")))).isEmpty();
		for (String bad : List.of("<html>Unavailable</html>", "#INFO\tError=Failed\n#RESOURCE=", tsv + "1\t2\n",
				tsv.replace("S/Gi", "bad"))) {
			try {
				asu.parse(des, csv(bad));
				throw new AssertionError("Invalid ASU result accepted");
			} catch (IOException expected) {
				assert expected.getMessage().contains("II/371/des_dr2");
			}
		}
	}

	private static void checkUkidss() throws IOException {
		var programmes = new ArrayList<Integer>();
		var service = new CatalogQueryService() {
			@Override
			List<CatalogEntry> queryRegion(CatalogEntry entry) throws IOException {
				String url = entry.getCatalogQueryUrl();
				assert url.startsWith("http://wsa.roe.ac.uk:8080/wsa/WSASQL?database=UKIDSSDR11PLUS&programmeID=");
				assert url.contains("&ra=180.0&dec=-1.0&sys=J&radius=1.2&");
				int id = Integer.parseInt(url.split("programmeID=")[1].split("&")[0]);
				programmes.add(id);
				String header = "# sourceID,ra,dec,mergedClass,jAperMag3,jAperMag3Err,hAperMag3,hAperMag3Err,"
						+ "kAperMag3,kAperMag3Err,jmhPnt,hmkPnt";
				String row = ",180,-1,-1,16,.1,15,.1,14,.1,1,1";
				if (id >= 104) {
					return RegionQueryService.parse(entry, csv(header + "\n1" + row));
				}
				return RegionQueryService.parse(entry, csv(header + ",muRa,muDec,sigMuRa,sigMuDec,epoch\n"
						+ "1" + row + ",0,30,1,1,2010\n2" + row + ",-9.999995E008,55,1,1,2010\n"
						+ "3" + row + ",3,4,1,1,2010\n4" + row + ",60,,1,1,2010"));
			}
		};
		var request = new UkidssCatalogEntry();
		request.setRa(180);
		request.setDec(-1);
		request.setSearchRadius(72);
		var all = service.getCatalogEntriesByCoords(request);
		assert programmes.equals(List.of(101, 103, 102, 104, 105));
		assert all.size() == 14;
		assert List.of(all.get(0).copy().getColumnValues()).contains("Large Area Survey");
		assert List.of(all.get(13).copy().getColumnValues()).contains("Ultra Deep Survey");
		programmes.clear();
		request.setTpm(30);
		var motion = service.getCatalogEntriesByCoordsAndTpm(request);
		assert programmes.equals(List.of(101, 103, 102));
		assert motion.size() == 3 && motion.stream().allMatch(e -> e.getTotalProperMotion() == 30);
		request.setTpm(0);
		assert service.getCatalogEntriesByCoordsAndTpm(request).size() == 6;
	}

	private static boolean covers(String sql, long id) {
		var matcher = java.util.regex.Pattern.compile("htmID BETWEEN ([0-9]+) AND ([0-9]+)").matcher(sql);
		while (matcher.find()) {
			if (Long.parseLong(matcher.group(1)) <= id && id <= Long.parseLong(matcher.group(2))) {
				return true;
			}
		}
		return false;
	}

	private static void checkVhs() throws IOException {
		var vhs = new VhsCatalogEntry();
		vhs.setRa(10);
		vhs.setDec(-40);
		vhs.setSearchRadius(72);
		String query = URLDecoder.decode(vhs.getCatalogQueryUrl(), StandardCharsets.UTF_8);
		assert query.startsWith("http://tap.roe.ac.uk/vsa/sync?");
		assert query.contains("FROM VHSDR7.vhsSource WHERE (htmID BETWEEN");
		assert query.contains("dec BETWEEN -40.02 AND -39.98") && query.contains("ra BETWEEN");
		assert covers(query, 9767999106640L);
		assert covers(VhsQueryService.htmRanges(348.0371935559814, -18.95889931500927, 0.001), 12878674607468L);
		String sample = Files.readString(Path.of("src/test/resources/vhs-dr7.csv"));
		var rows = VhsQueryService.parse(vhs, csv(sample));
		assert rows.size() == 15; // Seven more sources lie in the corners of the search box.
		assert rows.stream().allMatch(row -> row.copy().getSourceId().equals(row.getSourceId()));

		String header = "sourceID,ra,dec,mergedClass,yAperMag3,yAperMag3Err,jAperMag3,jAperMag3Err,"
				+ "hAperMag3,hAperMag3Err,ksAperMag3,ksAperMag3Err\n";
		String tail = ",-1,17,.1,16,.1,-999999488,0,15,.1\n";
		vhs.setRa(0);
		query = URLDecoder.decode(vhs.getCatalogQueryUrl(), StandardCharsets.UTF_8);
		assert query.contains("OR ra <=") && covers(query, 12782930240336L) && covers(query, 8866977289120L);
		rows = VhsQueryService.parse(vhs, csv(header + "1,359.999,-40" + tail + "2,0.001,-40" + tail));
		assert rows.size() == 2;
		var source = (VhsCatalogEntry) rows.get(0).copy();
		assert source.getJmag() == 16 && source.getHmag() == 0 && source.getKmag() == 15;
		for (int sign : new int[]{-1, 1}) {
			vhs.setDec(sign * 89.99);
			query = URLDecoder.decode(vhs.getCatalogQueryUrl(), StandardCharsets.UTF_8);
			assert !query.contains("ra BETWEEN") && !query.contains("NaN");
			assert covers(query, sign > 0 ? 14568529069094L : 10170482557990L);
			assert VhsQueryService.parse(vhs, csv(header + "3,180," + sign * 89.995 + tail)).size() == 1;
		}
		assert VhsQueryService.parse(vhs, csv(header)).isEmpty();
		try {
			VhsQueryService.parse(vhs, csv("<html>error</html>"));
			throw new AssertionError("HTML accepted as empty result");
		} catch (IOException expected) {
			assert expected.getMessage().contains("sourceID");
		}
	}

	public static void main(String[] args) throws IOException {
		checkSimbad();
		checkUkidss();
		checkDes();
		checkSsoDates();
		checkNsc();
		checkTessAndGaiaWd();
		checkVhs();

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
		assert entry.getCatalogElements().stream().anyMatch(e -> e.getName().equals("RUWE")
				&& e.getToolTip().contains("Renormalised unit weight error"));
		assert field(entry, "A_G (mag)").equals("0");
		assert field(entry, "ESP-UCD flags").equals("001");
		assert field(entry.copy(), "ESP-UCD youth index").equals("0.6");
		assert field(entry, "FLAME radius (Rsun)").isEmpty();
		testGaiaDR3();
		testGaiaCatalogs();
		testIrsaCatalogs();
		testAsync(result);
		testMetadataFallback();
		Overlays overlays = new Overlays();
		overlays.deserialize("GAIADR2,PM_GAIA_DR2");
		assert overlays.isGaiadr4() && overlays.isPmgaiadr4();
	}

	private static String field(CatalogEntry entry, String name) {
		return entry.getColumnValues()[java.util.Arrays.asList(entry.getColumnTitles()).indexOf(name)];
	}

	private static String irsaQuery(CatalogEntry catalog, String table) {
		catalog.setRa(269.452);
		catalog.setDec(-24.3);
		catalog.setSearchRadius(28.8);
		String url = URLDecoder.decode(catalog.getCatalogQueryUrl(), StandardCharsets.UTF_8);
		assert url.startsWith("https://irsa.ipac.caltech.edu/TAP/sync?");
		assert url.contains(" FROM " + table + " WHERE ");
		assert url.contains("CIRCLE('ICRS',269.452,-24.3,0.008)");
		return url;
	}

	private static void testIrsaCatalogs() throws IOException {
		var all = new AllWiseCatalogEntry();
		irsaQuery(all, "allwise_p3as_psd");
		var wise = fixture("irsa-AllWise", all).get(0);
		assert wise.getPmra() == -945 && wise.getPmdec() == -1184;
		assert field(wise, "cc flags").equals("hdhd");

		var cat = new CatWiseCatalogEntry();
		irsaQuery(cat, "catwise_2020");
		cat.setTpm(30);
		String query = URLDecoder.decode(cat.getMotionQueryUrl(), StandardCharsets.UTF_8);
		assert query.contains("FROM catwise_2020") && query.endsWith("SQRT(pmra * pmra + pmdec * pmdec) >= 0.03");
		var motion = fixture("irsa-CatWise", cat);
		assert Math.abs(motion.get(0).getPmra() - 4.81) < 1e-8;
		assert field(motion.get(0), "ab flags").equals("00");
		assert Double.parseDouble(field(motion.get(0), "plx PM desc-asc (mas)")) == 255;
		assert motion.get(0).getTotalProperMotion() < 30 && motion.get(1).getTotalProperMotion() > 30;

		var psc = new TwoMassCatalogEntry();
		assert irsaQuery(psc, "fp_psc").contains("xdate");
		var mass = (TwoMassCatalogEntry) fixture("irsa-TwoMass", psc).get(0);
		assert mass.getObsDate().toLocalDate().toString().equals("1998-07-16");
		assert mass.getJmag() == 15.184 && mass.getJ_err() == 0.077;

		var unwise = new UnWiseCatalogEntry();
		assert irsaQuery(unwise, "unwise_2019").endsWith("AND \"PRIMARY\"=1");
		var rows = fixture("irsa-UnWise", unwise);
		assert field(rows.get(0), "W1 (mag)").isEmpty() && field(rows.get(0), "W1-W2").isEmpty();
		assert field(rows.get(1), "info flags W2").isEmpty();
		var both = (UnWiseCatalogEntry) rows.get(2);
		assert Math.abs(both.getW1mag() - (22.5 - 2.5 * Math.log10(6254.4))) < 1e-8;
		assert Math.abs(both.getW1_w2_vg() - 2.5 * Math.log10(8658.5 / 6254.4)) < 1e-8;
		assert Math.abs(both.getBands().get(Band.W1).y() - 1.0857362 * 43.925 / 6254.4) < 1e-8;
		String csv = Files.readString(Path.of("src/test/resources/irsa-UnWise.csv"));
		var invalid = ServiceHelper.transformResponseToCatalogEntries(csv.replace("6.2544e+03", "-1"), unwise);
		assert field(invalid.get(2), "W1-W2").isEmpty();
		assert ServiceHelper.transformResponseToCatalogEntries(csv.lines().findFirst().orElseThrow(), unwise).isEmpty();
		try {
			ServiceHelper.transformResponseToCatalogEntries("<VOTABLE/>", unwise);
			throw new AssertionError("TAP error accepted as an empty result");
		} catch (IOException expected) {
			assert expected.getMessage().contains("CSV");
		}
	}

	private static void testGaiaDR3() throws IOException {
		var gaia = new GaiaDR3CatalogEntry();
		gaia.setRa(269.452);
		gaia.setDec(4.7394);
		gaia.setSearchRadius(30);
		gaia.setTpm(1000);
		for (String url : List.of(gaia.getCatalogQueryUrl(), gaia.getMotionQueryUrl())) {
			assert url.startsWith("https://gea.esac.esa.int/tap-server/tap/sync?");
			String query = URLDecoder.decode(url, StandardCharsets.UTF_8);
			assert query.contains("gaiadr3.gaia_source");
			assert query.contains("phot_g_mean_flux_over_error");
		}
		assert !gaia.getCatalogQueryUrl().contains("SQRT");
		assert URLDecoder.decode(gaia.getMotionQueryUrl(), StandardCharsets.UTF_8)
				.contains("SQRT(pmra * pmra + pmdec * pmdec) >= 1000.0");
		var star = (GaiaDR3CatalogEntry) fixture("gaia-dr3-esa", gaia).get(0);
		assert star.getSourceId().equals("4472832130942575872");
		assert star.getTotalProperMotion() > 10000;
		assert Math.abs(star.getG_err() - 2.5 / Math.log(10) / 1553.9851) < 1e-10;
		assert star.getBP_err() > 0 && star.getRP_err() > 0;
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
			if (row instanceof GaiaDR4CatalogEntry) {
				var elements = row.getCatalogElements();
				String tooltip = elements.get(elements.size() - 1).getToolTip();
				assert tooltip != null && tooltip.contains(" ") : name;
			}
			assert row.copy().getClass() == catalog.getClass();
			assert row.copy().equals(row);
		}
		return rows;
	}

	private static void testMetadataFallback() throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/sync", exchange -> {
			try (exchange) {
				exchange.sendResponseHeaders(503, -1);
			}
		});
		server.createContext("/async", exchange -> {
			try (exchange) {
				String path = exchange.getRequestURI().getPath();
				if (path.equals("/async")) {
					String form = URLDecoder.decode(new String(exchange.getRequestBody().readAllBytes(),
							StandardCharsets.UTF_8), StandardCharsets.UTF_8);
					assert form.endsWith("&PHASE=RUN");
					String job = form.contains("tap_schema.tables") ? "tables" : "columns";
					exchange.getResponseHeaders().set("Location", "/async/" + job);
					exchange.sendResponseHeaders(303, -1);
					return;
				}
				String result = path.endsWith("/phase") ? "COMPLETED"
						: path.contains("/tables/") ? "schema_name,table_name,table_type,description\n"
						+ "gaiadr3,gaiadr3.gaia_source,table,\"First line,\nsecond line\"\n"
						: "table_name,column_name\ngaiadr3.gaia_source,source_id\n";
				byte[] body = result.getBytes(StandardCharsets.UTF_8);
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
			}
		});
		server.start();
		try {
			String endpoint = "http://127.0.0.1:" + server.getAddress().getPort();
			String tables = TapMetadataService.fetch(TapProvider.ESA_GAIA, endpoint, null);
			assert tables.lines().count() == 2 && tables.contains("First line, second line");
			String columns = TapMetadataService.fetch(TapProvider.ESA_GAIA, endpoint, "gaiadr3.gaia_source");
			assert columns.contains("gaiadr3.gaia_source,source_id");
			try {
				TapMetadataService.fetch(TapProvider.IRSA, endpoint, null);
				throw new AssertionError("Unexpected fallback for another provider");
			} catch (IOException expected) {
				assert expected.getMessage().contains("503");
			}
		} finally {
			server.stop(0);
		}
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
