package astro.tool.box.service;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.time.Duration;

import static astro.tool.box.util.Constants.ESA_GAIA_BASE_URL;
import static astro.tool.box.util.ServiceHelper.openConnection;
import static java.nio.charset.StandardCharsets.UTF_8;

final class GaiaQueryService {
	static String fetch(String url) throws IOException {
		String response = fetchWithFallback(url, ESA_GAIA_BASE_URL + "/async");
		if (!response.startsWith("source_id,")) {
			throw new IOException("Unexpected Gaia catalog CSV header");
		}
		return response;
	}

	static String fetchWithFallback(String url, String asyncEndpoint) throws IOException {
		HttpURLConnection sync = openConnection(url, false);
		if (sync.getResponseCode() != HttpURLConnection.HTTP_UNAVAILABLE) {
			return read(sync);
		}
		sync.disconnect();
		return async(asyncEndpoint, URI.create(url).getRawQuery());
	}

	// ESA can reject synchronous searches while still accepting UWS jobs.
	static String async(String endpoint, String query) throws IOException {
		HttpURLConnection submit = openConnection(endpoint, false);
		submit.setInstanceFollowRedirects(false);
		submit.setDoOutput(true);
		submit.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
		try (var output = submit.getOutputStream()) {
			output.write((query + "&PHASE=RUN").getBytes(UTF_8));
		}
		int status = submit.getResponseCode();
		String location = submit.getHeaderField("Location");
		submit.disconnect();
		if (status != 303 || location == null) {
			throw new IOException("Gaia job submission failed (HTTP " + status + ")");
		}
		String job = URI.create(endpoint).resolve(location).toString();
		if (!job.startsWith(endpoint + "/")) {
			throw new IOException("Unexpected Gaia job location");
		}
		long start = System.nanoTime();
		long delay = 1000;
		while (System.nanoTime() - start < Duration.ofSeconds(60).toNanos()) {
			String phase = read(openConnection(job + "/phase", false)).trim();
			switch (phase) {
				case "COMPLETED" -> {
					return read(openConnection(job + "/results/result", false));
				}
				case "PENDING", "QUEUED", "EXECUTING" -> {
					try {
						Thread.sleep(delay);
						delay = Math.min(delay * 2, 5000);
					} catch (InterruptedException ex) {
						Thread.currentThread().interrupt();
						throw new IOException("Gaia search interrupted", ex);
					}
				}
				default -> throw new IOException("Unexpected Gaia job phase " + phase);
			}
		}
		throw new IOException("Timed out waiting for Gaia search");
	}

	private static String read(HttpURLConnection connection) throws IOException {
		try (var input = connection.getInputStream()) {
			return new String(input.readAllBytes(), UTF_8);
		}
	}
}
