package astro.tool.box.tab;

import astro.tool.box.catalog.CatalogEntry;
import astro.tool.box.catalog.GaiaDR4CatalogEntry;
import astro.tool.box.container.CustomOverlay;

import javax.swing.*;
import java.awt.Color;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Exercise the viewer's click routing without creating windows or contacting archives. */
public class OverlayClickTest extends ImageViewerTab {
	private final List<CatalogEntry> displayed = new ArrayList<>();

	private OverlayClickTest() throws ReflectiveOperationException {
		super(null, null);
		// Supply only the controls used for hit testing, without starting the image loader.
		for (Field field : ImageViewerTab.class.getDeclaredFields()) {
			if (field.getType() == JCheckBox.class) {
				set(field.getName(), new JCheckBox());
			}
		}
		set("desiCutouts", new JRadioButton());
		set("ps1Cutouts", new JRadioButton());
	}

	private void set(String name, Object value) throws ReflectiveOperationException {
		Field field = ImageViewerTab.class.getDeclaredField(name);
		field.setAccessible(true);
		field.set(this, value);
	}

	@Override
	void displayCatalogPanel(CatalogEntry entry, Color color, boolean extinction) {
		displayed.add(entry);
	}

	public static void main(String[] args) throws Exception {
		OverlayClickTest viewer = new OverlayClickTest();
		assert !viewer.handleOverlayClick(10, 10);
		CatalogEntry marker = new GaiaDR4CatalogEntry();
		marker.setPixelRa(10);
		marker.setPixelDec(10);
		for (String name : List.of("gbms", "nearest", "multiplicity", "pairs", "gaia")) {
			JCheckBox box = new JCheckBox("", true);
			viewer.set(name + "Overlay", box);
			assert viewer.handleOverlayClick(10, 10); // loading
			viewer.set(name + "Entries", List.of(marker));
			assert viewer.handleOverlayClick(100, 100); // miss
			assert viewer.displayed.isEmpty();
			assert viewer.handleOverlayClick(10, 10); // hit
			assert viewer.displayed.equals(List.of(marker));
			viewer.displayed.clear();
			box.setSelected(false);
			assert !viewer.handleOverlayClick(10, 10); // cached but deselected
		}
		for (String name : List.of("ghost", "halo", "latent", "spike")) {
			JCheckBox artifact = new JCheckBox("", true);
			viewer.set(name + "Overlay", artifact);
			assert viewer.handleOverlayClick(10, 10);
			assert viewer.displayed.isEmpty();
			viewer.getPairsOverlay().setSelected(true);
			assert viewer.handleOverlayClick(10, 10);
			assert viewer.displayed.equals(List.of(marker));
			viewer.displayed.clear();
			viewer.getPairsOverlay().setSelected(false);
			artifact.setSelected(false);
			assert !viewer.handleOverlayClick(10, 10);
		}
		viewer.getPairsOverlay().setSelected(true);
		viewer.getNearestOverlay().setSelected(true);
		assert viewer.handleOverlayClick(10, 10);
		assert viewer.displayed.size() == 2;
		viewer.getPairsOverlay().setSelected(false);
		viewer.getNearestOverlay().setSelected(false);
		CustomOverlay custom = new CustomOverlay();
		custom.setCheckBox(new JCheckBox("", true));
		viewer.setCustomOverlays(Map.of("test", custom));
		viewer.set("useCustomOverlays", new JCheckBox("", true));
		assert viewer.handleOverlayClick(10, 10);
		custom.getCheckBox().setSelected(false);
		assert !viewer.handleOverlayClick(10, 10);
	}
}
