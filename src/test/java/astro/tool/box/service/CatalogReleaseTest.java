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
		testAsync(result);
		Overlays overlays = new Overlays();
		overlays.deserialize("GAIADR2,PM_GAIA_DR2");
		assert overlays.isGaiadr4() && overlays.isPmgaiadr4();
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
