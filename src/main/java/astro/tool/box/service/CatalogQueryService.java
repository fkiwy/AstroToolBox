package astro.tool.box.service;

import astro.tool.box.catalog.*;
import astro.tool.box.catalog.UkidssCatalogEntry.Survey;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static astro.tool.box.util.ServiceHelper.*;

public class CatalogQueryService {

	public List<CatalogEntry> getCatalogEntriesByCoords(CatalogEntry catalogEntry) throws IOException {
		if (catalogEntry instanceof UkidssCatalogEntry entry) {
			List<CatalogEntry> catalogEntries = new ArrayList();
			for (Survey survey : UkidssCatalogEntry.Survey.values()) {
				entry.setSurvey(survey);
				catalogEntries.addAll(transformResponseToCatalogEntries(
						readResponse(establishHttpConnection(entry.getCatalogQueryUrl()), entry.getCatalogName()),
						entry));
			}
			return catalogEntries;
		}
		if (catalogEntry instanceof UhsCatalogEntry || catalogEntry instanceof VhsCatalogEntry) {
			return RegionQueryService.query(catalogEntry);
		}
		if (catalogEntry instanceof MocaCatalogEntry entry) {
			return entry.findCatalogEntries();
		}
		if (catalogEntry instanceof GaiaDR4CatalogEntry entry) {
			return transformResponseToCatalogEntries(GaiaQueryService.fetch(entry.getCatalogQueryUrl()), entry);
		}
		return transformResponseToCatalogEntries(
				readResponse(establishHttpConnection(catalogEntry.getCatalogQueryUrl()), catalogEntry.getCatalogName()),
				catalogEntry);
	}

	public List<CatalogEntry> getCatalogEntriesByCoordsAndTpm(ProperMotionQuery catalogEntry) throws IOException {
		if (catalogEntry instanceof UkidssCatalogEntry entry) {
			List<CatalogEntry> catalogEntries = new ArrayList();
			for (Survey survey : UkidssCatalogEntry.Survey.motionSurveys()) {
				entry.setSurvey(survey);
				catalogEntries.addAll(transformResponseToCatalogEntries(
						readResponse(establishHttpConnection(entry.getMotionQueryUrl()), entry.getCatalogName()),
						entry));
			}
			return catalogEntries;
		} else if (catalogEntry instanceof UhsCatalogEntry entry) {
			return RegionQueryService.query(entry).stream().filter(e -> e.getTotalProperMotion() >= entry.getTpm()).toList();
		}
		if (catalogEntry instanceof GaiaDR4CatalogEntry entry) {
			return transformResponseToCatalogEntries(GaiaQueryService.fetch(entry.getMotionQueryUrl()), entry);
		}
		return transformResponseToCatalogEntries(
				readResponse(establishHttpConnection(catalogEntry.getMotionQueryUrl()), catalogEntry.getCatalogName()),
				catalogEntry);
	}

}
