package astro.tool.box.service;

import astro.tool.box.catalog.*;
import astro.tool.box.catalog.UkidssCatalogEntry.Survey;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static astro.tool.box.util.ServiceHelper.*;

public class CatalogQueryService {

	public List<CatalogEntry> getCatalogEntriesIfAvailable(CatalogEntry entry) throws IOException {
		try {
			return getCatalogEntriesByCoords(entry);
		} catch (IOException ex) {
			if (!(entry instanceof SimbadCatalogEntry)) {
				throw ex;
			}
			return new ArrayList<>();
		}
	}

	public List<CatalogEntry> getCatalogEntriesByCoords(CatalogEntry catalogEntry) throws IOException {
		if (catalogEntry instanceof SimbadCatalogEntry entry) {
			return SimbadTapService.INSTANCE.query(entry);
		}
		if (catalogEntry instanceof DesCatalogEntry entry) {
			return DesCatalogEntry.ASU.query(entry);
		}
		if (catalogEntry instanceof TessCatalogEntry entry) {
			return TessCatalogEntry.ASU.query(entry);
		}
		if (catalogEntry instanceof GaiaWDCatalogEntry entry) {
			return GaiaWDCatalogEntry.ASU.query(entry);
		}
		if (catalogEntry instanceof UkidssCatalogEntry entry) {
			return queryUkidss(entry, false);
		}
		if (catalogEntry instanceof VhsCatalogEntry entry) {
			return VhsQueryService.query(entry);
		}
		if (catalogEntry instanceof UhsCatalogEntry) {
			return queryRegion(catalogEntry);
		}
		if (catalogEntry instanceof MocaCatalogEntry entry) {
			return entry.findCatalogEntries();
		}
		if (catalogEntry instanceof NoirlabCatalogEntry entry) {
			return NoirlabQueryService.query(entry, entry.getCatalogQueryUrl());
		}
		if (catalogEntry instanceof GaiaDR3CatalogEntry || catalogEntry instanceof GaiaDR4CatalogEntry) {
			return transformResponseToCatalogEntries(GaiaQueryService.fetch(catalogEntry.getCatalogQueryUrl()), catalogEntry);
		}
		return transformResponseToCatalogEntries(
				readResponse(establishHttpConnection(catalogEntry.getCatalogQueryUrl()), catalogEntry.getCatalogName()),
				catalogEntry);
	}

	public List<CatalogEntry> getCatalogEntriesByCoordsAndTpm(ProperMotionQuery catalogEntry) throws IOException {
		if (catalogEntry instanceof UkidssCatalogEntry entry) {
			return queryUkidss(entry, true);
		} else if (catalogEntry instanceof UhsCatalogEntry entry) {
			return queryRegion(entry).stream().filter(e -> e.getTotalProperMotion() >= entry.getTpm()).toList();
		}
		if (catalogEntry instanceof NoirlabCatalogEntry entry) {
			return NoirlabQueryService.query(entry, entry.getMotionQueryUrl());
		}
		if (catalogEntry instanceof GaiaDR3CatalogEntry || catalogEntry instanceof GaiaDR4CatalogEntry) {
			return transformResponseToCatalogEntries(GaiaQueryService.fetch(catalogEntry.getMotionQueryUrl()), catalogEntry);
		}
		return transformResponseToCatalogEntries(
				readResponse(establishHttpConnection(catalogEntry.getMotionQueryUrl()), catalogEntry.getCatalogName()),
				catalogEntry);
	}

	private List<CatalogEntry> queryUkidss(UkidssCatalogEntry request, boolean motionOnly) throws IOException {
		List<CatalogEntry> results = new ArrayList<>();
		for (Survey survey : motionOnly ? Survey.motionSurveys() : Survey.values()) {
			UkidssCatalogEntry query = new UkidssCatalogEntry();
			query.setSurvey(survey);
			query.setRa(request.getRa());
			query.setDec(request.getDec());
			query.setSearchRadius(request.getSearchRadius());
			for (CatalogEntry source : queryRegion(query)) {
				if (!motionOnly || request.matchesMotion((UkidssCatalogEntry) source)) {
					results.add(source);
				}
			}
		}
		return results;
	}

	List<CatalogEntry> queryRegion(CatalogEntry entry) throws IOException {
		return RegionQueryService.query(entry);
	}
}
