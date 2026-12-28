# Alternatives for AstroToolBox catalog access

Scope covers the 16 entries registered in [ToolboxHelper](src/main/java/astro/tool/box/main/ToolboxHelper.java) at dddde6a2 and the additional [catalog classes](src/main/java/astro/tool/box/catalog). The counts below assume both VizieR and NOIRLab are unavailable.

## NSC DR2

Coordinate and motion searches use the [Astro Data Lab Query Service](https://datalab.noirlab.edu/data/nsc) with anonymous SQL access to `nsc_dr2.object` and a 60-second read timeout. The 29 selected columns and motion filters are unchanged. This avoids the TAP endpoint but still depends on NOIRLab infrastructure.

## Solar System Objects

A live IRSA TAP test centered on asteroid 2004 FY32 (356.387412°, +1.604693°) found one predicted observation in 52.6 seconds with the following filter.

```sql
WHERE spt_ind = 200000221
  AND ra BETWEEN 356.3823 AND 356.3925
  AND dec BETWEEN 1.599693 AND 1.609693
```

The index value came from a sample record. An arbitrary field requires all intersecting cells and a final angular-distance check. The equivalent 18″ cone, enclosing box, coordinate ranges alone and single and multiple HTM index ranges timed out after 90 seconds in this environment. Keep the existing endpoint until an alternative reliably covers arbitrary fields within the interactive timeout. A locally indexed copy of the predicted positions could avoid repeated remote spatial queries.

## Harvard ASU cone searches

The TESS Input Catalog v8.0 (IV/38/tic, 55 fields) and Gaia EDR3 WD (J/MNRAS/508/3877/maincat, 29 fields) use the same Harvard ASU service as DES DR2. These three catalogs share a dependency on the Harvard mirror. The TIC search preserves the existing release. The white dwarf search retains the catalogue probabilities and hydrogen and helium model fits with their uncertainties.

DES queries the [Harvard VizieR mirror](https://vizier.cfa.harvard.edu/viz-bin/asu-tsv) through ASU independently of the TAP preference. It still relies on the mirror's copy of VizieR II/371/des_dr2. The reusable AsuQueryService takes one table and a list of output columns, sends the radius in arcseconds and reads tab-separated results. DES requests the five grizY classifiers, flags, uncorrected AUTO magnitudes and errors, plus the coadd ID and equatorial and Galactic coordinates.

## UKIDSS DR11

UKIDSS now shares the [WFCAM Science Archive](http://wsa.roe.ac.uk/) region search and CSV download path with UHS. Coordinate searches query UKIDSSDR11PLUS for LAS (101), GPS (102), GCS (103), DXS (104) and UDS (105). The radius is converted from arcseconds to arcminutes. Proper-motion searches query only LAS, GCS and GPS and apply the inclusive threshold locally after excluding missing components. A WSA outage affects both UKIDSS and UHS.

## IRSA catalog replacements

All four catalogs now use [IRSA TAP](https://irsa.ipac.caltech.edu/TAP) independently of the VizieR/Other preference. That setting now controls Gaia DR3 only. The IRSA TAP read timeout is 60 seconds.

| Catalog | IRSA table | Mapping |
|---|---|---|
| AllWISE | `allwise_p3as_psd` | Apparent motions are already in mas/yr. Preserve flags and 2MASS links. |
| CatWISE2020 | `catwise_2020` | Convert motion and parallax values and errors from arcseconds to mas. Divide the motion threshold by 1000 for TAP. |
| 2MASS PSC | `fp_psc` | Use xdate for the observing date and cmsig for the three band uncertainties. |
| unWISE | `unwise_2019` | Restrict to primary coadd rows with `"PRIMARY"=1`. Retain single-band sources. |

[unWISE calibration](https://catalog.unwise.me/catalogs.html#absolute) uses native Vega magnitudes 22.5 − 2.5 log₁₀(flux) without optional AllWISE offsets. Nonpositive fluxes do not produce magnitudes. W1−W2 requires both bands. Statistical errors are estimated by first-order propagation of dflux. They do not include calibration systematics and are less reliable at low signal-to-noise.

Live checks used the Java-generated URLs at (269.452°, −24.3°) with a 28.8″ radius. The Java parsers read 6 AllWISE, 12 CatWISE2020, 30 2MASS and 22 unWISE rows. The CatWISE motion query returned 9 rows at ≥30 mas/yr. Offline fixture samples are in src/test/resources/irsa-*.csv.

## Implemented release changes

* **Gaia DR4 replaces DR2.** [ESA’s DR4 overview](https://www.cosmos.esa.int/web/gaia/dr4) confirms epoch J2017.5. The ESA query selects 41 main-table fields and eight optional fields from a left join to `gaiadr4.ap_xp`. The app retries a DR4 HTTP 503 as an asynchronous job. DR3 remains separate. Flux signal-to-noise ratios give first-order magnitude errors. BP−G and G−RP are derived. The tentative parallax bias is displayed separately. FLAME supplies radius, luminosity, mass and flags where available. ESP-UCD temperature, uncertainty, quality flags and youth index remain separate from the main temperature estimate.
* **Gaia GBMS** joins the bottom-of-the-main-sequence sample to Gaia DR4 by source ID. Its geometric distance and absolute G magnitude are distinct from the inverse-parallax estimates. WD model density is a density, not a classification probability.
* **Gaia Nearest Stars Dynamics** uses the dedicated table for stars within 10 pc, including its own coordinates, proper motions and photometry. The table lacks mean flux uncertainties, so magnitude errors are blank. Each astrometric model has its own row. Model distance and tangential velocity are displayed alongside values derived from parallax.
* **Gaia NSS Multiplicity** joins the main DR4 source to `gaiadr4.nss_multiplicity` and lists the number of pairs and related IDs. Pair counts alone do not establish that a multiple system is physically bound.
* **Gaia NSS Resolved Pairs** joins `gaiadr4.nss_resolved_pair` by primary ID. The cone, overlay position, base astrometry and motion threshold refer to the primary in `gaia_source`. Pair fields include the secondary ID, model, separation, position angle, differential motion and flags. Nonpositive mass estimates are blank. Use Multiplicity to look up a component that may be a secondary. The overlays are called NSS multiple and NSS pairs.
* **Finding the catalogs** — Select Gaia GBMS, Gaia Nearest Stars Dynamics, Gaia NSS Multiplicity and Gaia NSS Resolved Pairs in Settings if you have saved catalog preferences. Image Viewer calls their overlays Gaia GBMS and Gaia 10 pc. The photometric classifier skips the four subsets to avoid using Gaia photometry repeatedly.
* **Live validation** — ESA asynchronous queries using TOP 3 and a 10 mas/yr minimum returned two DR4 and two GBMS rows at (10°, −40°) within 0.02°. One DR4 source had an ESP-UCD temperature of 2895 K. A 0.15° cone around (217.4°, −62.68°) returned three Proxima Cen models. A 0.35° cone at (10°, −40°) with the same motion threshold returned three rows per NSS table with TOP 3. Both reported primary 5000125888630288256 and companion 5000125888629584640. The CSV fixtures in src/test/resources retain these results for offline regression checks.
* **VHS DR7 replaces DR5** through the shared UHS/VHS region service. Saved catalog selections and Gaia overlay keys carry forward. The VSA DR7 request timed out, so live availability and default columns still need confirmation. ESO V3 remains a separately documented option because its DR7 equivalence is unverified.
* The offline regression test in src/test/java/astro/tool/box/service/CatalogReleaseTest.java uses a real ESA CSV, simulated region responses and a local UWS server. Run its main method with assertions enabled from the repository root. No live GUI test was performed.

The remaining sections describe the original survey and migration candidates at the baseline commit.

## Live checks from this workspace

These are point-in-time results. The checks used public TAP sync endpoints, CSV and TOP 2.

* **IRSA** returned two rows each using the alternate Java projections for AllWISE, CatWISE2020 and 2MASS at RA 269.452°, Dec −24.3°, radius 0.008°. Only 2MASS needed a column substitution (xdate for date). CatWISE also passed a total-motion filter of at least 0.01 arcsec/yr. TAP metadata confirms pmra in arcsec/yr. Earlier 0.05° requests timed out at 25 seconds. Test larger fields separately.
* **unWISE** returned two rows in the Orion cone below. Map qf_1/2, flags_unwise_1/2 and flags_info_1/2 to W1/W2. IRSA lists flux_1/2 in nMgy. The three Vega magnitude and color columns used by Java are absent. Verify zero points and duplicate handling before enabling.
* **ESO** returned two rows from safcat.VHS_CAT_V3 at (10°, −40°), radius 0.02°. All 16 requested columns are present in uppercase. Normalize headers for the alternate parser and use RA2000, DEC2000 for geometry. Verify DR5 provenance separately.
* **ESA** advertised availability but rejected both Gaia release queries with HTTP 503 because all 150 synchronous queue slots were occupied. AIP returned “no available server”. Neither result validates the proposed Gaia projections.
* **MAST** rejected the previously suggested /catalogs path. Its error listed /tic and /gaiadr3 as supported paths. Both returned HTTP 502 on table discovery. TIC remains unverified.

Additional evidence comes from [Astroquery 0.4.12](https://pypi.org/project/astroquery/0.4.12/) client code and fixtures. No cause or recovery date for the reported incidents was investigated.

## Five existing routes

| Catalog | Route and limitations |
|---|---|
| Gaia DR3 | The non-VizieR branch already sends both cones and proper-motion searches to [ESA Gaia TAP](https://gea.esac.esa.int/tap-server/tap), table `gaiadr3.gaia_source`. Selecting the alternate provider globally also routes other catalogs to NOIRLab. |
| Pan-STARRS | [MAST DR2 mean CSV](https://catalogs.mast.stsci.edu/api/v0.1/panstarrs/dr2/mean.csv) already supplies mean positions and photometry. |
| SDSS DR17 | Keep the existing SDSS query. |
| SIMBAD | Keep SIMBAD TAP and its Harvard mirror. The primary shares CDS infrastructure risk. The separate VizieR lookup in SimbadQueryService still needs graceful failure. |
| UHS DR3 | Keep the WSA region search. Its hardcoded HTTP port 8080 deserves a connectivity check before expanding WSA use. |

Outside the 16, CatWiseRejectEntry and SsoCatalogEntry use [IRSA Simple Cone Search](https://irsa.ipac.caltech.edu/SCS) tables `catwise_2020_reject` and `neowiser_p1ba_mch`. MOCA registration is commented out and its class uses JDBC. GenericCatalogEntry has no fixed survey. Custom overlays in ImageViewerTab can still depend on VizieR.

## Four TAP ports to try first

| Catalog | Proposed table | Changes to the existing alternate branch |
|---|---|---|
| Gaia DR2 | ESA `gaiadr2.gaia_source` | Replace `gaia_dr2.gaia_source` and Q3C with the DR3 ADQL geometry. Keep DR2 stellar fields and mas/yr threshold. Use IS NOT NULL for both motion components. The alternate projection omits magnitude errors. If needed, propagate flux errors as 1.085736 divided by positive flux_over_error and label these as estimates. |
| AllWISE | IRSA `allwise_p3as_psd` | Start with the alternate projection. Compare designation, profile-fit magnitudes, motion-fit positions, contamination flags and 2MASS links. Keep leading zeros in flags. |
| 2MASS PSC | IRSA `fp_psc` | Map `xdate` to `date` in Java. Astroquery's archived ipac/irsa/tests/data/Cone.xml contains xdate and both j_cmsig and j_msigcom. Preserve the current cmsig choice in J/H/K. Check actual TAP headers and date format. |
| CatWISE2020 | IRSA `catwise_2020` | Use the main catalog separately from rejects. Preserve ra/dec versus ra_pm/dec_pm, mean epoch, both parallax solutions and artifact flags. Check pm units. For arcsec/yr divide the UI threshold by 1000 once, as in CatWiseCatalogEntry. |

For a second Gaia host, test [AIP](https://gaia.aip.de/tap) for each release independently. Astroquery mast/collections.py also names Mast.Catalogs.GaiaDR2.Cone and GaiaDR3.Cone. Compare projected fields before enabling either MAST fallback.

## Original service adapter proposals

* **TESS Input Catalog** — Use [MAST API](https://mast.stsci.edu/api/v0/invoke) with Mast.Catalogs.Tess.Cone or Mast.Catalogs.Filtered.Tic. Astroquery mast/collections.py references both. POST a form-encoded request with JSON parameters, page through results and map fields by name. Check TIC version against IV/38/tic, ID, original versus propagated coordinates, magnitudes, stellar parameters and uncertainties. Check [MAST catalogs TAP](https://mast.stsci.edu/vo-tap/api/v0.1/tic) for an equivalent table first if retaining CSV is important.
* **UKIDSS DR11** — Astroquery ukidss/core.py lists UKIDSSDR11PLUS at the [WFCAM Science Archive](http://wsa.roe.ac.uk/). Reuse the UHS region/download pattern with survey-specific selection. Preserve LAS, GCS, GPS, DXS and UDS separately and follow Survey.motionSurveys() for motion queries. Verify release access, radius units, missing-value sentinels and aperture corrections. UHS and UKIDSS would share one failure point.

## Original follow-up candidates

| Catalog | Best next check | Acceptance condition |
|---|---|---|
| unWISE DR1 | Use `unwise_2019` at IRSA and compare with the [unWISE catalog](https://catalog.unwise.me/). | Match unwise_objid, per-band quality fractions and both flag families. Reproduce Data Lab's Vega magnitudes and W1−W2 from documented flux units if needed. Reject nonpositive flux for logarithms. |
| VHS DR5 | [VSA](http://vsa.roe.ac.uk/) published VHSDR5. [ESO TAP](https://archive.eso.org/tap_cat) returned all required fields. | Compare source IDs, band coverage, aperture magnitudes and classification before treating releases as interchangeable. |
| Gaia EDR3 WD | Check the [Gentile Fusillo et al. release](https://doi.org/10.1093/mnras/stab2672) for a downloadable main table matching J/MNRAS/508/3877/maincat. Index locally by sky position if distribution terms permit. | Preserve white-dwarf probabilities and H/He model fits with uncertainties. Gaia source tables alone lack these derived data. |


## VHS through the Vista Science Archive

The [VSA release history](http://vsa.roe.ac.uk/releasehistory.html) identifies VHSDR5 as the public release of VHSv20161007 on 10 January 2018 and VHSDR7 as the final public release. The archive history supersedes Astroquery’s short database list. The upgraded region request selects VHSDR7.

The [region form](http://vsa.roe.ac.uk:8080/vdfs/Vregion_form.jsp) and this [trial DR7 query](http://vsa.roe.ac.uk:8080/vdfs/WSASQL?database=VHSDR7&programmeID=110&from=source&formaction=region&ra=10&dec=-40&sys=J&radius=1.2&xSize=&ySize=&format=CSV&compress=NONE&select=default) both timed out from this workspace. The public home page worked. Current DR7 query access and CSV headers remain unverified.

RegionQueryService now handles the region request and HTML-to-CSV download for both surveys. Astroquery vsa/core.py supplies programme ID 110 and the WSASQL path. Convert arcseconds to arcminutes (72″ becomes 1.2′ for the ESO comparison). Preserve the first commented header, skip subsequent comments, and map columns by name. Check whether default output supplies all 16 fields, especially RA2000/DEC2000 and the four colors. Request explicit vhsSource columns if necessary. Treat a missing download link as an error unless the response explicitly reports zero matches.

## Reproducible discovery checks

Run from a network with archive access. Inspect the response body for TAP errors even on HTTP 200. This example uses a 30 arcsecond cone around the Orion Nebula.

```bash
tap_csv() {
  curl --fail-with-body --silent --show-error --max-time 45 --get "$1/sync" \
    --data-urlencode REQUEST=doQuery --data-urlencode LANG=ADQL \
    --data-urlencode FORMAT=csv --data-urlencode "QUERY=$2"
}
irsa=https://irsa.ipac.caltech.edu/TAP
esa=https://gea.esac.esa.int/tap-server/tap
tap_csv "$irsa" "SELECT table_name FROM TAP_SCHEMA.tables WHERE table_name LIKE '%unwise%' OR table_name LIKE '%catwise%'"
tap_csv https://mast.stsci.edu/vo-tap/api/v0.1/tic "SELECT table_name FROM TAP_SCHEMA.tables WHERE LOWER(table_name) LIKE '%tic%'"
cone="1=CONTAINS(POINT('ICRS',ra,dec),CIRCLE('ICRS',83.8221,-5.3911,0.0083333333))"
tap_csv https://archive.eso.org/tap_cat "SELECT TOP 2 * FROM safcat.VHS_CAT_V3 WHERE 1=CONTAINS(POINT('ICRS',RA2000,DEC2000),CIRCLE('ICRS',10,-40,0.02))"
tap_csv "$irsa" "SELECT TOP 2 source_name,pmra,pmdec FROM catwise_2020 WHERE 1=CONTAINS(POINT('ICRS',ra,dec),CIRCLE('ICRS',269.452,-24.3,0.008)) AND SQRT(pmra*pmra+pmdec*pmdec)>=0.01"
for table in allwise_p3as_psd fp_psc catwise_2020 unwise_2019 gaiadr2.gaia_source gaiadr3.gaia_source
do
  host=$irsa
  case "$table" in gaia*) host=$esa ;; esac
  tap_csv "$host" "SELECT column_name,unit FROM TAP_SCHEMA.columns WHERE table_name='$table'"
  tap_csv "$host" "SELECT TOP 3 * FROM $table WHERE $cone"
done
```

If LOWER is unsupported, list table names and filter locally. Repeat with exact projections, a known high-motion star at each survey epoch, an empty cone and a crowded field. Compare IDs as strings, positions, units, missing values and thresholds against saved reference rows. Check result limits and pagination before accepting a match.

## Original integration order

1. Pair the query builder and decoder per catalog and provider. Several constructors branch on isVizierTAP() and ServiceHelper maps literal CSV headers. Switching only the URL risks incorrect parsing. Keep provider and release visible in results.
2. In [ServiceHelper](src/main/java/astro/tool/box/util/ServiceHelper.java), preserve errors currently converted to an empty string. In [CatalogQueryService](src/main/java/astro/tool/box/service/CatalogQueryService.java), use bounded timeouts and retry an equivalent provider on transport failure, throttling or service errors. Respect Retry-After. A valid zero-row result is final. Report schema failures and truncated results explicitly.
3. Start with Gaia and IRSA. Add TIC and UKIDSS after comparing representative fixtures. For unresolved products show a per-catalog unavailable state while keeping successful searches visible.
