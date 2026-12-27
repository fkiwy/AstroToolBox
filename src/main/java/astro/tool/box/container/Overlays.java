package astro.tool.box.container;

import java.util.Arrays;
import java.util.List;

public class Overlays {

	private boolean simbad;
	private boolean allwise;
	private boolean catwise;
	private boolean unwise;
	private boolean gaiadr4;
	private boolean gbms;
	private boolean nearest;
	private boolean multiplicity;
	private boolean pairs;
	private boolean gaiadr3;
	private boolean noirlab;
	private boolean panstar;
	private boolean sdss;
	private boolean spectra;
	private boolean vhs;
	private boolean uhs;
	private boolean ukidss;
	private boolean twomass;
	private boolean tess;
	private boolean des;
	private boolean gaiawd;
	private boolean moca;
	private boolean sso;
	private boolean pmgaiadr4;
	private boolean pmgaiadr3;
	private boolean pmnoirlab;
	private boolean pmcatwise;
	private boolean pmukidss;
	private boolean pmuhs;
	private boolean ghosts;
	private boolean latents;
	private boolean halos;
	private boolean spikes;

	public String serialize() {
		StringBuilder overlays = new StringBuilder();
		if (simbad) {
			overlays.append(ID.SIMBAD).append(",");
		}
		if (allwise) {
			overlays.append(ID.ALLWISE).append(",");
		}
		if (catwise) {
			overlays.append(ID.CATWISE).append(",");
		}
		if (unwise) {
			overlays.append(ID.UNWISE).append(",");
		}
		if (gaiadr4) {
			overlays.append(ID.GAIADR4).append(",");
		}
		if (gbms) {
			overlays.append(ID.GAIA_GBMS).append(",");
		}
		if (nearest) {
			overlays.append(ID.GAIA_NEAREST).append(",");
		}
		if (multiplicity) {
			overlays.append(ID.GAIA_MULTIPLICITY).append(",");
		}
		if (pairs) {
			overlays.append(ID.GAIA_PAIRS).append(",");
		}
		if (gaiadr3) {
			overlays.append(ID.GAIADR3).append(",");
		}
		if (noirlab) {
			overlays.append(ID.NOIRLAB).append(",");
		}
		if (panstar) {
			overlays.append(ID.PANSTARRS).append(",");
		}
		if (sdss) {
			overlays.append(ID.SDSS).append(",");
		}
		if (spectra) {
			overlays.append(ID.SPECTRA).append(",");
		}
		if (vhs) {
			overlays.append(ID.VHS).append(",");
		}
		if (uhs) {
			overlays.append(ID.UHS).append(",");
		}
		if (ukidss) {
			overlays.append(ID.UKIDSS).append(",");
		}
		if (twomass) {
			overlays.append(ID.TWOMASS).append(",");
		}
		if (tess) {
			overlays.append(ID.TESS).append(",");
		}
		if (des) {
			overlays.append(ID.DES).append(",");
		}
		if (gaiawd) {
			overlays.append(ID.GAIAWD).append(",");
		}
		if (moca) {
			overlays.append(ID.MOCA).append(",");
		}
		if (sso) {
			overlays.append(ID.SSO).append(",");
		}
		if (pmgaiadr4) {
			overlays.append(ID.PM_GAIA_DR4).append(",");
		}
		if (pmgaiadr3) {
			overlays.append(ID.PM_GAIA_DR3).append(",");
		}
		if (pmnoirlab) {
			overlays.append(ID.PM_NOIRLAB).append(",");
		}
		if (pmcatwise) {
			overlays.append(ID.PM_CATWISE).append(",");
		}
		if (pmukidss) {
			overlays.append(ID.PM_UKIDSS).append(",");
		}
		if (pmuhs) {
			overlays.append(ID.PM_UHS).append(",");
		}
		if (ghosts) {
			overlays.append(ID.GHOSTS).append(",");
		}
		if (latents) {
			overlays.append(ID.LATENTS).append(",");
		}
		if (halos) {
			overlays.append(ID.HALOS).append(",");
		}
		if (spikes) {
			overlays.append(ID.SPIKES).append(",");
		}
		if (overlays.length() > 0) {
			overlays.setLength(overlays.lastIndexOf(","));
		}
		return overlays.toString();
	}

	public void deserialize(String str) {
		List<String> overlays = Arrays.asList(str.split(","));
		if (overlays.contains(ID.SIMBAD.name())) {
			simbad = true;
		}
		if (overlays.contains(ID.ALLWISE.name())) {
			allwise = true;
		}
		if (overlays.contains(ID.CATWISE.name())) {
			catwise = true;
		}
		if (overlays.contains(ID.UNWISE.name())) {
			unwise = true;
		}
		if (overlays.contains(ID.GAIADR4.name()) || overlays.contains("GAIADR2")) {
			gaiadr4 = true;
		}
		gbms = overlays.contains(ID.GAIA_GBMS.name());
		nearest = overlays.contains(ID.GAIA_NEAREST.name());
		multiplicity = overlays.contains(ID.GAIA_MULTIPLICITY.name());
		pairs = overlays.contains(ID.GAIA_PAIRS.name());
		if (overlays.contains(ID.GAIADR3.name())) {
			gaiadr3 = true;
		}
		if (overlays.contains(ID.NOIRLAB.name())) {
			noirlab = true;
		}
		if (overlays.contains(ID.PANSTARRS.name())) {
			panstar = true;
		}
		if (overlays.contains(ID.SDSS.name())) {
			sdss = true;
		}
		if (overlays.contains(ID.SPECTRA.name())) {
			spectra = true;
		}
		if (overlays.contains(ID.VHS.name())) {
			vhs = true;
		}
		if (overlays.contains(ID.UHS.name())) {
			uhs = true;
		}
		if (overlays.contains(ID.UKIDSS.name())) {
			ukidss = true;
		}
		if (overlays.contains(ID.TWOMASS.name())) {
			twomass = true;
		}
		if (overlays.contains(ID.TESS.name())) {
			tess = true;
		}
		if (overlays.contains(ID.DES.name())) {
			des = true;
		}
		if (overlays.contains(ID.GAIAWD.name())) {
			gaiawd = true;
		}
		if (overlays.contains(ID.MOCA.name())) {
			moca = true;
		}
		if (overlays.contains(ID.SSO.name())) {
			sso = true;
		}
		if (overlays.contains(ID.PM_GAIA_DR4.name()) || overlays.contains("PM_GAIA_DR2")) {
			pmgaiadr4 = true;
		}
		if (overlays.contains(ID.PM_GAIA_DR3.name())) {
			pmgaiadr3 = true;
		}
		if (overlays.contains(ID.PM_NOIRLAB.name())) {
			pmnoirlab = true;
		}
		if (overlays.contains(ID.PM_CATWISE.name())) {
			pmcatwise = true;
		}
		if (overlays.contains(ID.PM_UKIDSS.name())) {
			pmukidss = true;
		}
		if (overlays.contains(ID.PM_UHS.name())) {
			pmuhs = true;
		}
		if (overlays.contains(ID.GHOSTS.name())) {
			ghosts = true;
		}
		if (overlays.contains(ID.LATENTS.name())) {
			latents = true;
		}
		if (overlays.contains(ID.HALOS.name())) {
			halos = true;
		}
		if (overlays.contains(ID.SPIKES.name())) {
			spikes = true;
		}
	}

	public boolean isSimbad() {
		return simbad;
	}

	public void setSimbad(boolean simbad) {
		this.simbad = simbad;
	}

	public boolean isAllwise() {
		return allwise;
	}

	public void setAllwise(boolean allwise) {
		this.allwise = allwise;
	}

	public boolean isCatwise() {
		return catwise;
	}

	public void setCatwise(boolean catwise) {
		this.catwise = catwise;
	}

	public boolean isUnwise() {
		return unwise;
	}

	public void setUnwise(boolean unwise) {
		this.unwise = unwise;
	}

	public boolean isGaiadr4() {
		return gaiadr4;
	}

	public void setGaiadr4(boolean gaiadr4) {
		this.gaiadr4 = gaiadr4;
	}

	public boolean isGbms() {
		return gbms;
	}

	public void setGbms(boolean gbms) {
		this.gbms = gbms;
	}

	public boolean isNearest() {
		return nearest;
	}

	public void setNearest(boolean nearest) {
		this.nearest = nearest;
	}

	public boolean isMultiplicity() {
		return multiplicity;
	}

	public void setMultiplicity(boolean multiplicity) {
		this.multiplicity = multiplicity;
	}

	public boolean isPairs() {
		return pairs;
	}

	public void setPairs(boolean pairs) {
		this.pairs = pairs;
	}

	public boolean isGaiadr3() {
		return gaiadr3;
	}

	public void setGaiadr3(boolean gaiadr3) {
		this.gaiadr3 = gaiadr3;
	}

	public boolean isNoirlab() {
		return noirlab;
	}

	public void setNoirlab(boolean noirlab) {
		this.noirlab = noirlab;
	}

	public boolean isPanstar() {
		return panstar;
	}

	public void setPanstar(boolean panstar) {
		this.panstar = panstar;
	}

	public boolean isSdss() {
		return sdss;
	}

	public void setSdss(boolean sdss) {
		this.sdss = sdss;
	}

	public boolean isSpectra() {
		return spectra;
	}

	public void setSpectra(boolean spectra) {
		this.spectra = spectra;
	}

	public boolean isVhs() {
		return vhs;
	}

	public void setVhs(boolean vhs) {
		this.vhs = vhs;
	}

	public boolean isUhs() {
		return uhs;
	}

	public void setUhs(boolean uhs) {
		this.uhs = uhs;
	}

	public boolean isUkidss() {
		return ukidss;
	}

	public void setUkidss(boolean ukidss) {
		this.ukidss = ukidss;
	}

	public boolean isTwomass() {
		return twomass;
	}

	public void setTwomass(boolean twomass) {
		this.twomass = twomass;
	}

	public boolean isTess() {
		return tess;
	}

	public void setTess(boolean tess) {
		this.tess = tess;
	}

	public boolean isDes() {
		return des;
	}

	public void setDes(boolean des) {
		this.des = des;
	}

	public boolean isGaiawd() {
		return gaiawd;
	}

	public void setGaiawd(boolean gaiawd) {
		this.gaiawd = gaiawd;
	}

	public boolean isMoca() {
		return moca;
	}

	public void setMoca(boolean moca) {
		this.moca = moca;
	}

	public boolean isSso() {
		return sso;
	}

	public void setSso(boolean sso) {
		this.sso = sso;
	}

	public boolean isPmgaiadr4() {
		return pmgaiadr4;
	}

	public void setPmgaiadr4(boolean pmgaiadr4) {
		this.pmgaiadr4 = pmgaiadr4;
	}

	public boolean isPmgaiadr3() {
		return pmgaiadr3;
	}

	public void setPmgaiadr3(boolean pmgaiadr3) {
		this.pmgaiadr3 = pmgaiadr3;
	}

	public boolean isPmnoirlab() {
		return pmnoirlab;
	}

	public void setPmnoirlab(boolean pmnoirlab) {
		this.pmnoirlab = pmnoirlab;
	}

	public boolean isPmcatwise() {
		return pmcatwise;
	}

	public void setPmcatwise(boolean pmcatwise) {
		this.pmcatwise = pmcatwise;
	}

	public boolean isPmukidss() {
		return pmukidss;
	}

	public void setPmukidss(boolean pmukidss) {
		this.pmukidss = pmukidss;
	}

	public boolean isPmuhs() {
		return pmuhs;
	}

	public void setPmuhs(boolean pmuhs) {
		this.pmuhs = pmuhs;
	}

	public boolean isGhosts() {
		return ghosts;
	}

	public void setGhosts(boolean ghosts) {
		this.ghosts = ghosts;
	}

	public boolean isLatents() {
		return latents;
	}

	public void setLatents(boolean latents) {
		this.latents = latents;
	}

	public boolean isHalos() {
		return halos;
	}

	public void setHalos(boolean halos) {
		this.halos = halos;
	}

	public boolean isSpikes() {
		return spikes;
	}

	public void setSpikes(boolean spikes) {
		this.spikes = spikes;
	}

	enum ID {
		SIMBAD, ALLWISE, CATWISE, UNWISE, GAIADR4, GAIADR3, GAIA_PAIRS, GAIA_MULTIPLICITY, GAIA_NEAREST, GAIA_GBMS, NOIRLAB, PANSTARRS, SDSS, SPECTRA, VHS, UHS, UKIDSS,
		TWOMASS, TESS, DES, GAIAWD, MOCA, SSO, PM_GAIA_DR4, PM_GAIA_DR3, PM_NOIRLAB, PM_CATWISE, PM_UKIDSS, PM_UHS,
		GHOSTS, LATENTS, HALOS, SPIKES
	}

}
