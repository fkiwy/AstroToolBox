package astro.tool.box.tab;

import astro.tool.box.catalog.CatalogEntry;
import astro.tool.box.enumeration.LookAndFeel;
import astro.tool.box.enumeration.TabCode;
import astro.tool.box.enumeration.TapProvider;
import astro.tool.box.enumeration.WiseBand;
import astro.tool.box.main.Application;
import astro.tool.box.panel.DualListBox;
import com.formdev.flatlaf.FlatDarculaLaf;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatIntelliJLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.intellijthemes.FlatNordIJTheme;
import com.formdev.flatlaf.intellijthemes.materialthemeuilite.FlatMTMoonlightIJTheme;
import com.formdev.flatlaf.intellijthemes.materialthemeuilite.FlatMTNightOwlIJTheme;
import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import com.formdev.flatlaf.themes.FlatMacLightLaf;

import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.*;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

import static astro.tool.box.main.ToolboxHelper.*;
import static astro.tool.box.util.Constants.LINE_SEP;

public class SettingsTab implements Tab {

	public static final String TAB_NAME = "Settings";
	public static final String COMMENTS = "User settings";
	public static final String RESTART_LABEL = "Restarts after pushing 'Apply settings'";
	public static final String PROP_FILE_NAME = "/AstroToolBox.properties";
	public static final String PROP_PATH = USER_HOME + PROP_FILE_NAME;
	public static final Properties USER_SETTINGS = new Properties();
	// Global settings
	public static final String LOOK_AND_FEEL = "lookAndFeel";
	public static final String TAP_PROVIDER = "tapProvider";
	public static final String PROXY_ADDRESS = "proxyAddress";
	public static final String PROXY_PORT = "proxyPort";
	public static final String USE_PROXY = "useProxy";
	public static final String USE_SIMBAD_MIRROR = "useSimbadMirror";
	public static final String PHOTOMETRIC_ERRORS = "photometricErrors";
	public static final String CUTOUT_SERVICE = "cutoutService";
	public static final String OBJECT_COLLECTION_PATH = "objectCollectionPath";
	public static final String PANSTARRS_FOV = "panstarrsFOV";
	public static final String ALADIN_LITE_FOV = "aladinLiteFOV";
	public static final String WISE_VIEW_FOV = "wiseViewFOV";
	public static final String FINDER_CHART_FOV = "finderChartFOV";
	public static final String SHOW_TOOL_TIPS = "showToolTips";
	public static final String DISALBED_TOOL_TIPS = "disabledToolTips";
	public static final String NEAREST_BYW_SUBJECTS = "nearestBywSubjects";
	// Tabs
	public static final String SOURCE_TABS = "sourceTabs";
	public static final String DEST_TABS = "destTabs";
	// Miscellaneous settings
	private static final String COPY_COORDS_TO_CLIPBOARD = "copyCoordsToClipboard";
	private static final String SEARCH_RADIUS = "searchRadius";
	private static final String USER_NAME = "userName";
	private static final String USER_EMAIL = "userEmail";
	// Image viewer settings
	private static final String WISE_BAND = "wiseBand";
	private static final String SIZE = "imageSize";
	private static final String SPEED = "speed";
	private static final String ZOOM = "zoom";
	private static final String DIFFERENT_SIZE = "differentSize";
	private static final String PROPER_MOTION = "properMotion";
	private static final String ASYNC_DOWNLOADS = "asyncDownloads";
	private static final String LEGACY_IMAGES = "legacyImages";
	private static final String PANSTARRS_IMAGES = "panstarrsImages";
	private static final String VHS_IMAGES = "vhsImages";
	private static final String UHS_IMAGES = "uhsImages";
	private static final String UKIDSS_IMAGES = "ukidssImages";
	private static final String SDSS_IMAGES = "sdssImages";
	private static final String DSS_IMAGES = "dssImages";
	// Image series settings
	private static final String IMAGE_SERIES_LEGACY_IMAGES = "imageSeriesLegacyImages";
	private static final String IMAGE_SERIES_PANSTARRS_IMAGES = "imageSeriesPanstarrsImages";
	private static final String IMAGE_SERIES_VHS_IMAGES = "imageSeriesVhsImages";
	private static final String IMAGE_SERIES_UHS_IMAGES = "imageSeriesUhsImages";
	private static final String IMAGE_SERIES_UKIDSS_IMAGES = "imageSeriesUkidssImages";
	private static final String IMAGE_SERIES_SDSS_IMAGES = "imageSeriesSdssImages";
	private static final String IMAGE_SERIES_DSS_IMAGES = "imageSeriesDssImages";
	private static final String IMAGE_SERIES_TWOMASS_IMAGES = "imageSeriesTwoMassImages";
	private static final String IMAGE_SERIES_SPITZER_IMAGES = "imageSeriesSpitzerImages";
	private static final String IMAGE_SERIES_WISE_IMAGES = "imageSeriesWiseImages";
	private static final String IMAGE_SERIES_WISE_TIME_SERIES = "imageSeriesWiseTimeSeries";
	// Catalogs
	private static final String CATALOGS = "catalogs";
	public static String DEFAULT_TAP_PROVIDER = TapProvider.VIZIER.name();
	public static String DEFAULT_LOOK_AND_FEEL = LookAndFeel.Flat_Light.name();
	private final JFrame baseFrame;
	private final JTabbedPane tabbedPane;
	private final CatalogQueryTab catalogQueryTab;
	private final ImageViewerTab imageViewerTab;
	private final ImageSeriesTab imageSeriesTab;
	private final BatchQueryTab batchQueryTab;
	private LookAndFeel lookAndFeel;
	private TapProvider tapProvider;
	private String proxyAddress;
	private int proxyPort;
	private boolean useProxy;
	private boolean useSimbadMirror;
	private boolean photometricErrors;
	private String cutoutService;
	private String objectCollectionPath;
	private boolean copyCoordsToClipboard;
	private int searchRadius;
	private int panstarrsFOV;
	private int aladinLiteFOV;
	private int wiseViewFOV;
	private int finderChartFOV;
	private boolean showToolTips;
	private WiseBand wiseBand;
	private int size;
	private int speed;
	private int zoom;
	private int differentSize;
	private int properMotion;
	private boolean nearestBywSubjects;
	private boolean asyncDownloads;
	private boolean legacyImages;
	private boolean panstarrsImages;
	private boolean vhsImages;
	private boolean uhsImages;
	private boolean ukidssImages;
	private boolean sdssImages;
	private boolean dssImages;
	private boolean imageSeriesLegacyImages;
	private boolean imageSeriesPanstarrsImages;
	private boolean imageSeriesVhsImages;
	private boolean imageSeriesUhsImages;
	private boolean imageSeriesUkidssImages;
	private boolean imageSeriesSdssImages;
	private boolean imageSeriesDssImages;
	private boolean imageSeriesTwoMassImages;
	private boolean imageSeriesSpitzerImages;
	private boolean imageSeriesWiseImages;
	private boolean imageSeriesWiseTimeSeries;
	private List<String> selectedCatalogs;
	private JPanel catalogPanel;
	private ActionListener actionListener;
	private JComboBox wiseBandsBox;

	public SettingsTab(JFrame baseFrame, JTabbedPane tabbedPane, CatalogQueryTab catalogQueryTab,
	                   ImageViewerTab imageViewerTab, ImageSeriesTab imageSeriesTab, BatchQueryTab batchQueryTab) {
		this.baseFrame = baseFrame;
		this.tabbedPane = tabbedPane;
		this.catalogQueryTab = catalogQueryTab;
		this.imageViewerTab = imageViewerTab;
		this.imageSeriesTab = imageSeriesTab;
		this.batchQueryTab = batchQueryTab;
	}

	public static LookAndFeel getLookAndFeel() {
		return LookAndFeel.valueOf(getUserSetting(LOOK_AND_FEEL, DEFAULT_LOOK_AND_FEEL));
	}

	public static void setLookAndFeel(LookAndFeel lookAndFeel) {
		boolean isFlatLaf = false;
		try {
			switch (lookAndFeel) {
				case OS -> UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
				case Flat_Light -> {
					UIManager.setLookAndFeel(new FlatLightLaf());
					isFlatLaf = true;
				}
				case Flat_Dark -> {
					UIManager.setLookAndFeel(new FlatDarkLaf());
					isFlatLaf = true;
				}
				case Flat_Darcula -> {
					UIManager.setLookAndFeel(new FlatDarculaLaf());
					isFlatLaf = true;
				}
				case Flat_IntelliJ -> {
					UIManager.setLookAndFeel(new FlatIntelliJLaf());
					isFlatLaf = true;
				}
				case Flat_Mac_Light -> {
					UIManager.setLookAndFeel(new FlatMacLightLaf());
					isFlatLaf = true;
				}
				case Flat_Mac_Dark -> {
					UIManager.setLookAndFeel(new FlatMacDarkLaf());
					isFlatLaf = true;
				}
				case Nord -> {
					UIManager.setLookAndFeel(new FlatNordIJTheme());
					isFlatLaf = true;
				}
				case NightOwl -> {
					UIManager.setLookAndFeel(new FlatMTNightOwlIJTheme());
					isFlatLaf = true;
				}
				case Moonlight -> {
					UIManager.setLookAndFeel(new FlatMTMoonlightIJTheme());
					isFlatLaf = true;
				}
			}
			if (isFlatLaf) {
				UIManager.put("Button.arc", 0);
				UIManager.put("CheckBox.arc", 0);
				UIManager.put("Component.arc", 0);
				UIManager.put("ProgressBar.arc", 0);
				UIManager.put("TextComponent.arc", 0);
				UIManager.put("Component.arrowType", "triangle");
				UIManager.put("ScrollBar.showButtons", true);
				UIManager.put("ScrollBar.width", 15);
			}
		} catch (ClassNotFoundException | IllegalAccessException | InstantiationException
		         | UnsupportedLookAndFeelException e) {
		}
	}

	private void setImageSeriesImageDisplay() {
		imageSeriesTab.setLegacyImages(imageSeriesLegacyImages);
		imageSeriesTab.setPanstarrsImages(imageSeriesPanstarrsImages);
		imageSeriesTab.setVhsImages(imageSeriesVhsImages);
		imageSeriesTab.setUhsImages(imageSeriesUhsImages);
		imageSeriesTab.setUkidssImages(imageSeriesUkidssImages);
		imageSeriesTab.setSdssImages(imageSeriesSdssImages);
		imageSeriesTab.setDssImages(imageSeriesDssImages);
		imageSeriesTab.setTwoMassImages(imageSeriesTwoMassImages);
		imageSeriesTab.setSpitzerImages(imageSeriesSpitzerImages);
		imageSeriesTab.setWiseImages(imageSeriesWiseImages);
		imageSeriesTab.setWiseTimeSeries(imageSeriesWiseTimeSeries);
	}

	public static void loadUserSettings() {
		try (InputStream input = new FileInputStream(PROP_PATH)) {
			USER_SETTINGS.load(input);
		} catch (IOException ex) {
		}
	}

	public static void setUserSetting(String key, String value) {
		USER_SETTINGS.setProperty(key, value);
	}

	public static String getUserSetting(String key) {
		return USER_SETTINGS.getProperty(key);
	}

	public static String getUserSetting(String key, String defaultValue) {
		String property = USER_SETTINGS.getProperty(key);
		return property == null || property.isEmpty() ? defaultValue : property;
	}

	public static List<String> getSelectedCatalogs(Map<String, CatalogEntry> catalogInstances) {
		String defaultCatalogs = catalogInstances.keySet().stream().collect(Collectors.joining(","));
		String catalogs = USER_SETTINGS.getProperty(CATALOGS, defaultCatalogs)
				.replace("Gaia DR2", "Gaia DR4").replace("VHS DR5", "VHS DR7");
		return Arrays.asList(catalogs.split(","));
	}

	public static void saveSettings() {
		try (OutputStream output = new FileOutputStream(PROP_PATH)) {
			USER_SETTINGS.store(output, COMMENTS);
		} catch (IOException ex) {
		}
	}

	@Override
	public void init(boolean visible) {
		try {
			JPanel settingsPanel = new JPanel(new BorderLayout());

			JPanel containerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
			settingsPanel.add(containerPanel, BorderLayout.PAGE_START);

			int panelHeight = 360;
			int gridRows = 12;

			// Global settings
			JPanel globalSettings = new JPanel(new GridLayout(gridRows, 2));
			globalSettings.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(),
					"Global Settings", TitledBorder.LEFT, TitledBorder.TOP));
			globalSettings.setPreferredSize(new Dimension(475, panelHeight));
			containerPanel.add(globalSettings);

			lookAndFeel = LookAndFeel.valueOf(USER_SETTINGS.getProperty(LOOK_AND_FEEL, DEFAULT_LOOK_AND_FEEL));
			tapProvider = TapProvider.valueOf(USER_SETTINGS.getProperty(TAP_PROVIDER, DEFAULT_TAP_PROVIDER));
			proxyAddress = USER_SETTINGS.getProperty(PROXY_ADDRESS, "");
			String port = USER_SETTINGS.getProperty(PROXY_PORT, "0");
			proxyPort = port.isEmpty() ? 0 : Integer.parseInt(port);
			useProxy = Boolean.parseBoolean(USER_SETTINGS.getProperty(USE_PROXY, "false"));
			useSimbadMirror = Boolean.parseBoolean(USER_SETTINGS.getProperty(USE_SIMBAD_MIRROR, "false"));
			photometricErrors = Boolean.parseBoolean(USER_SETTINGS.getProperty(PHOTOMETRIC_ERRORS, "false"));
			cutoutService = USER_SETTINGS.getProperty(CUTOUT_SERVICE);
			objectCollectionPath = USER_SETTINGS.getProperty(OBJECT_COLLECTION_PATH, "");

			globalSettings.add(new JLabel("Look & Feel: ", SwingConstants.RIGHT));

			JComboBox themes = new JComboBox(LookAndFeel.values());
			themes.setSelectedItem(lookAndFeel);
			globalSettings.add(themes);

			globalSettings.add(new JLabel("AllWISE, CatWISE, unWISE and 2MASS: ", SwingConstants.RIGHT));
			globalSettings.add(new JLabel("IRSA"));

			globalSettings.add(new JLabel("TAP provider for Gaia DR3 and DES: ", SwingConstants.RIGHT));

			JPanel radioPanel = new JPanel(new GridLayout(1, 2));
			globalSettings.add(radioPanel);

			boolean isVizierTap = tapProvider.equals(TapProvider.VIZIER);
			boolean isNoaoTap = tapProvider.equals(TapProvider.NOIRLAB);

			if (!isVizierTap && !isNoaoTap) {
				isNoaoTap = true;
			}

			JRadioButton vizierButton = new JRadioButton("VizieR", isVizierTap);
			radioPanel.add(vizierButton);

			JRadioButton noirlabButton = new JRadioButton("Other", isNoaoTap);
			radioPanel.add(noirlabButton);

			ButtonGroup buttonGroup = new ButtonGroup();

			buttonGroup.add(vizierButton);
			buttonGroup.add(noirlabButton);

			globalSettings.add(new JLabel("Proxy host name: ", SwingConstants.RIGHT));
			JTextField proxyAddressField = new JTextField(proxyAddress);
			globalSettings.add(proxyAddressField);

			globalSettings.add(new JLabel("Proxy port: ", SwingConstants.RIGHT));
			JTextField proxyPortField = new JTextField(String.valueOf(proxyPort));
			globalSettings.add(proxyPortField);

			globalSettings.add(new JLabel("Use proxy: ", SwingConstants.RIGHT));
			JCheckBox useProxyCheckBox = new JCheckBox();
			useProxyCheckBox.setSelected(useProxy);
			globalSettings.add(useProxyCheckBox);

			globalSettings.add(new JLabel("Use SIMBAD mirror: ", SwingConstants.RIGHT));
			JCheckBox useSimbadMirrorCheckBox = new JCheckBox();
			useSimbadMirrorCheckBox.setSelected(useSimbadMirror);
			globalSettings.add(useSimbadMirrorCheckBox);

			globalSettings.add(new JLabel("Consider phot. errors in SpT estimates: ", SwingConstants.RIGHT));
			JCheckBox photometricErrorsBox = new JCheckBox(html("<span color='red'>" + RESTART_LABEL + "</span>"));
			photometricErrorsBox.setSelected(photometricErrors);
			globalSettings.add(photometricErrorsBox);

			globalSettings.add(new JLabel("WiseView cutout service URL: ", SwingConstants.RIGHT));
			JTextField cutoutServiceField = new JTextField(cutoutService);
			globalSettings.add(cutoutServiceField);

			globalSettings.add(new JLabel("File location of object collection (*): ", SwingConstants.RIGHT));
			JTextField collectionPathField = new JTextField(objectCollectionPath);
			globalSettings.add(collectionPathField);

			globalSettings.add(new JLabel("(*) The file will be created by the tool. ", SwingConstants.RIGHT));
			globalSettings.add(new JLabel("Example: C:/Folder/MyCollection.csv", SwingConstants.LEFT));

			// Miscellaneous settings
			JPanel catalogQuerySettings = new JPanel(new GridLayout(gridRows, 2));
			catalogQuerySettings.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(),
					"Miscellaneous settings", TitledBorder.LEFT, TitledBorder.TOP));
			catalogQuerySettings.setPreferredSize(new Dimension(350, panelHeight));
			containerPanel.add(catalogQuerySettings);

			copyCoordsToClipboard = Boolean.parseBoolean(USER_SETTINGS.getProperty(COPY_COORDS_TO_CLIPBOARD, "true"));
			searchRadius = Integer.parseInt(USER_SETTINGS.getProperty(SEARCH_RADIUS, "10"));
			panstarrsFOV = Integer.parseInt(USER_SETTINGS.getProperty(PANSTARRS_FOV, "30"));
			aladinLiteFOV = Integer.parseInt(USER_SETTINGS.getProperty(ALADIN_LITE_FOV, "300"));
			wiseViewFOV = Integer.parseInt(USER_SETTINGS.getProperty(WISE_VIEW_FOV, "100"));
			finderChartFOV = Integer.parseInt(USER_SETTINGS.getProperty(FINDER_CHART_FOV, "100"));
			String userName = USER_SETTINGS.getProperty(USER_NAME, "");
			String userEmail = USER_SETTINGS.getProperty(USER_EMAIL, "");
			showToolTips = Boolean.parseBoolean(USER_SETTINGS.getProperty(SHOW_TOOL_TIPS, "true"));

			catalogQueryTab.getRadiusField().setText(String.valueOf(searchRadius));
			catalogQueryTab.setCopyCoordsToClipboard(copyCoordsToClipboard);

			imageViewerTab.getPanstarrsField().setText(String.valueOf(panstarrsFOV));
			imageViewerTab.getAladinLiteField().setText(String.valueOf(aladinLiteFOV));
			imageViewerTab.getWiseViewField().setText(String.valueOf(wiseViewFOV));
			imageViewerTab.getFinderChartField().setText(String.valueOf(finderChartFOV));

			catalogQuerySettings.add(new JLabel("Copy coordinates to clipboard: ", SwingConstants.RIGHT));
			JCheckBox clipboardCheckBox = new JCheckBox();
			clipboardCheckBox.setSelected(copyCoordsToClipboard);
			catalogQuerySettings.add(clipboardCheckBox);

			catalogQuerySettings.add(new JLabel("Catalog search radius: ", SwingConstants.RIGHT));
			JTextField searchRadiusField = new JTextField(String.valueOf(searchRadius));
			catalogQuerySettings.add(searchRadiusField);

			catalogQuerySettings.add(new JLabel("PanSTARRS FoV: ", SwingConstants.RIGHT));
			JTextField panstarrsFovField = new JTextField(String.valueOf(panstarrsFOV));
			catalogQuerySettings.add(panstarrsFovField);

			catalogQuerySettings.add(new JLabel("Aladin Lite FoV: ", SwingConstants.RIGHT));
			JTextField aladinLiteFovField = new JTextField(String.valueOf(aladinLiteFOV));
			catalogQuerySettings.add(aladinLiteFovField);

			catalogQuerySettings.add(new JLabel("WiseView FoV: ", SwingConstants.RIGHT));
			JTextField wiseViewFovField = new JTextField(String.valueOf(wiseViewFOV));
			catalogQuerySettings.add(wiseViewFovField);

			catalogQuerySettings.add(new JLabel("IRSA Finder Chart FoV: ", SwingConstants.RIGHT));
			JTextField finderChartFovField = new JTextField(String.valueOf(finderChartFOV));
			catalogQuerySettings.add(finderChartFovField);

			catalogQuerySettings.add(new JLabel("Your name (*): ", SwingConstants.RIGHT));
			JTextField userNameField = new JTextField(userName);
			catalogQuerySettings.add(userNameField);

			catalogQuerySettings.add(new JLabel("Your email (*): ", SwingConstants.RIGHT));
			JTextField userEmailField = new JTextField(userEmail);
			catalogQuerySettings.add(userEmailField);

			catalogQuerySettings.add(new JLabel("(*) Required only for automatic", SwingConstants.RIGHT));
			catalogQuerySettings.add(new JLabel(" BYW-TYGO form filling", SwingConstants.LEFT));

			catalogQuerySettings.add(new JLabel("Show tooltips: ", SwingConstants.RIGHT));
			JCheckBox toolTipCheckBox = new JCheckBox();
			toolTipCheckBox.setSelected(showToolTips);
			catalogQuerySettings.add(toolTipCheckBox);

			JLabel toolTipMessage = createMessageLabel();
			Timer toolTipTimer = new Timer(3000, (ActionEvent e) -> {
				toolTipMessage.setText("");
			});

			JButton enableToolTipButton = new JButton("Re-enable all tooltips");
			catalogQuerySettings.add(enableToolTipButton);
			catalogQuerySettings.add(toolTipMessage);
			enableToolTipButton.addActionListener((ActionEvent evt) -> {
				USER_SETTINGS.setProperty(DISALBED_TOOL_TIPS, "");
				saveSettings();
				toolTipMessage.setText("All tooltips enabled!");
				toolTipTimer.restart();
			});

			// Image viewer settings
			JPanel imageViewerSettings = new JPanel(new GridLayout(gridRows, 2));
			imageViewerSettings.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(),
					ImageViewerTab.TAB_NAME + " Settings", TitledBorder.LEFT, TitledBorder.TOP));
			imageViewerSettings.setPreferredSize(new Dimension(475, panelHeight));
			containerPanel.add(imageViewerSettings);

			wiseBand = WiseBand.valueOf(USER_SETTINGS.getProperty(WISE_BAND, ImageViewerTab.WISE_BAND.name()));
			size = Integer.parseInt(USER_SETTINGS.getProperty(SIZE, String.valueOf(ImageViewerTab.SIZE)));
			speed = Integer.parseInt(USER_SETTINGS.getProperty(SPEED, String.valueOf(ImageViewerTab.SPEED)));
			zoom = Integer.parseInt(USER_SETTINGS.getProperty(ZOOM, String.valueOf(ImageViewerTab.ZOOM)));
			differentSize = Integer
					.parseInt(USER_SETTINGS.getProperty(DIFFERENT_SIZE, String.valueOf(ImageViewerTab.DIFFERENT_SIZE)));
			properMotion = Integer
					.parseInt(USER_SETTINGS.getProperty(PROPER_MOTION, String.valueOf(ImageViewerTab.PROPER_MOTION)));
			nearestBywSubjects = Boolean.parseBoolean(USER_SETTINGS.getProperty(NEAREST_BYW_SUBJECTS, "true"));
			asyncDownloads = Boolean.parseBoolean(USER_SETTINGS.getProperty(ASYNC_DOWNLOADS, "true"));
			legacyImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(LEGACY_IMAGES, "true"));
			panstarrsImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(PANSTARRS_IMAGES, "true"));
			vhsImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(VHS_IMAGES, "true"));
			uhsImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(UHS_IMAGES, "true"));
			ukidssImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(UKIDSS_IMAGES, "true"));
			sdssImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(SDSS_IMAGES, "true"));
			dssImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(DSS_IMAGES, "true"));
			imageSeriesLegacyImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(IMAGE_SERIES_LEGACY_IMAGES, "true"));
			imageSeriesPanstarrsImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(IMAGE_SERIES_PANSTARRS_IMAGES, "true"));
			imageSeriesVhsImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(IMAGE_SERIES_VHS_IMAGES, "true"));
			imageSeriesUhsImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(IMAGE_SERIES_UHS_IMAGES, "true"));
			imageSeriesUkidssImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(IMAGE_SERIES_UKIDSS_IMAGES, "true"));
			imageSeriesSdssImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(IMAGE_SERIES_SDSS_IMAGES, "true"));
			imageSeriesDssImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(IMAGE_SERIES_DSS_IMAGES, "true"));
			imageSeriesTwoMassImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(IMAGE_SERIES_TWOMASS_IMAGES, "true"));
			imageSeriesSpitzerImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(IMAGE_SERIES_SPITZER_IMAGES, "true"));
			imageSeriesWiseImages = Boolean.parseBoolean(USER_SETTINGS.getProperty(IMAGE_SERIES_WISE_IMAGES, "true"));
			imageSeriesWiseTimeSeries = Boolean.parseBoolean(USER_SETTINGS.getProperty(IMAGE_SERIES_WISE_TIME_SERIES, "true"));

			wiseBandsBox = imageViewerTab.getWiseBands();
			actionListener = wiseBandsBox.getActionListeners()[0];
			wiseBandsBox.removeActionListener(actionListener);
			wiseBandsBox.setSelectedItem(wiseBand);
			wiseBandsBox.addActionListener(actionListener);

			imageViewerTab.getSizeField().setText(String.valueOf(size));
			imageViewerTab.getSpeedSlider().setValue(speed);
			imageViewerTab.getZoomSlider().setValue(zoom);
			imageViewerTab.getDifferentSizeField().setText(String.valueOf(differentSize));
			imageViewerTab.getProperMotionField().setText(String.valueOf(properMotion));
			imageViewerTab.setWiseBand(wiseBand);
			imageViewerTab.setSize(size);
			imageViewerTab.setSpeed(speed);
			imageViewerTab.setZoom(zoom);
			imageViewerTab.setAsyncDownloads(asyncDownloads);
			enableStopDownloadButton();
			imageViewerTab.setLegacyImages(legacyImages);
			imageViewerTab.setPanstarrsImages(panstarrsImages);
			imageViewerTab.setVhsImages(vhsImages);
			imageViewerTab.setUhsImages(uhsImages);
			imageViewerTab.setUkidssImages(ukidssImages);
			imageViewerTab.setSdssImages(sdssImages);
			imageViewerTab.setDssImages(dssImages);
			setImageSeriesImageDisplay();

			imageViewerSettings.add(new JLabel("Bands: ", SwingConstants.RIGHT));
			JComboBox wiseBands = new JComboBox(WiseBand.values());
			wiseBands.setSelectedItem(wiseBand);
			imageViewerSettings.add(wiseBands);

			imageViewerSettings.add(new JLabel("Field of view (arcsec): ", SwingConstants.RIGHT));
			JTextField sizeField = new JTextField(String.valueOf(size));
			imageViewerSettings.add(sizeField);

			imageViewerSettings.add(new JLabel("Speed (ms): ", SwingConstants.RIGHT));
			JTextField speedField = new JTextField(String.valueOf(speed));
			imageViewerSettings.add(speedField);

			imageViewerSettings.add(new JLabel("Zoom: ", SwingConstants.RIGHT));
			JTextField zoomField = new JTextField(String.valueOf(zoom));
			imageViewerSettings.add(zoomField);

			imageViewerSettings.add(new JLabel("Different field of view (arcsec): ", SwingConstants.RIGHT));
			JTextField differentSizeField = new JTextField(String.valueOf(differentSize));
			imageViewerSettings.add(differentSizeField);

			imageViewerSettings.add(new JLabel("Total proper motion (mas/yr): ", SwingConstants.RIGHT));
			JTextField properMotionField = new JTextField(String.valueOf(properMotion));
			imageViewerSettings.add(properMotionField);

			imageViewerSettings.add(new JLabel("Show nearest BYW subjects: ", SwingConstants.RIGHT));
			JCheckBox nearestBywSubjectsCheckBox = new JCheckBox(
					html("<span color='red'>" + RESTART_LABEL + "</span>"));
			nearestBywSubjectsCheckBox.setSelected(nearestBywSubjects);
			imageViewerSettings.add(nearestBywSubjectsCheckBox);

			imageViewerSettings.add(new JLabel("Async download of WISE images: ", SwingConstants.RIGHT));
			JCheckBox asynchDownloadsCheckBox = new JCheckBox();
			asynchDownloadsCheckBox.setSelected(asyncDownloads);
			imageViewerSettings.add(asynchDownloadsCheckBox);

			imageViewerSettings.add(new JLabel("Download color images: ", SwingConstants.RIGHT));
			JPanel downloadPanel = new JPanel(new GridLayout(1, 2));
			imageViewerSettings.add(downloadPanel);
			JCheckBox legacyImagesCheckBox = new JCheckBox("DECaLS", legacyImages);
			downloadPanel.add(legacyImagesCheckBox);
			JCheckBox panstarrsImagesCheckBox = new JCheckBox("Pan-STARRS", panstarrsImages);
			downloadPanel.add(panstarrsImagesCheckBox);

			imageViewerSettings.add(new JLabel());
			downloadPanel = new JPanel(new GridLayout(1, 2));
			imageViewerSettings.add(downloadPanel);
			JCheckBox vhsImagesCheckBox = new JCheckBox("VHS", vhsImages);
			downloadPanel.add(vhsImagesCheckBox);
			JCheckBox uhsImagesCheckBox = new JCheckBox("UHS", uhsImages);
			downloadPanel.add(uhsImagesCheckBox);

			imageViewerSettings.add(new JLabel());
			downloadPanel = new JPanel(new GridLayout(1, 2));
			imageViewerSettings.add(downloadPanel);
			JCheckBox ukidssImagesCheckBox = new JCheckBox("UKIDSS", ukidssImages);
			downloadPanel.add(ukidssImagesCheckBox);
			JCheckBox sdssImagesCheckBox = new JCheckBox("SDSS", sdssImages);
			downloadPanel.add(sdssImagesCheckBox);

			imageViewerSettings.add(new JLabel());
			downloadPanel = new JPanel(new GridLayout(1, 2));
			imageViewerSettings.add(downloadPanel);
			JCheckBox dssImagesCheckBox = new JCheckBox("DSS", dssImages);
			downloadPanel.add(dssImagesCheckBox);

			JPanel imageSeriesSettings = new JPanel(new GridLayout(gridRows, 1));
			imageSeriesSettings.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(),
					ImageSeriesTab.TAB_NAME + " Settings", TitledBorder.LEFT, TitledBorder.TOP));
			imageSeriesSettings.setPreferredSize(new Dimension(200, panelHeight));
			containerPanel.add(imageSeriesSettings);

			imageSeriesSettings.add(new JLabel("Download selected surveys:"));
			JCheckBox imageSeriesDssImagesCheckBox = new JCheckBox("DSS", imageSeriesDssImages);
			imageSeriesSettings.add(imageSeriesDssImagesCheckBox);
			JCheckBox imageSeriesTwoMassImagesCheckBox = new JCheckBox("2MASS", imageSeriesTwoMassImages);
			imageSeriesSettings.add(imageSeriesTwoMassImagesCheckBox);
			JCheckBox imageSeriesSdssImagesCheckBox = new JCheckBox("SDSS", imageSeriesSdssImages);
			imageSeriesSettings.add(imageSeriesSdssImagesCheckBox);
			JCheckBox imageSeriesSpitzerImagesCheckBox = new JCheckBox("Spitzer", imageSeriesSpitzerImages);
			imageSeriesSettings.add(imageSeriesSpitzerImagesCheckBox);
			JCheckBox imageSeriesWiseImagesCheckBox = new JCheckBox("WISE", imageSeriesWiseImages);
			imageSeriesSettings.add(imageSeriesWiseImagesCheckBox);
			JCheckBox imageSeriesWiseTimeSeriesCheckBox = new JCheckBox("WISE time series", imageSeriesWiseTimeSeries);
			imageSeriesSettings.add(imageSeriesWiseTimeSeriesCheckBox);
			JCheckBox imageSeriesUkidssImagesCheckBox = new JCheckBox("UKIDSS", imageSeriesUkidssImages);
			imageSeriesSettings.add(imageSeriesUkidssImagesCheckBox);
			JCheckBox imageSeriesUhsImagesCheckBox = new JCheckBox("UHS", imageSeriesUhsImages);
			imageSeriesSettings.add(imageSeriesUhsImagesCheckBox);
			JCheckBox imageSeriesVhsImagesCheckBox = new JCheckBox("VHS", imageSeriesVhsImages);
			imageSeriesSettings.add(imageSeriesVhsImagesCheckBox);
			JCheckBox imageSeriesPanstarrsImagesCheckBox = new JCheckBox("Pan-STARRS", imageSeriesPanstarrsImages);
			imageSeriesSettings.add(imageSeriesPanstarrsImagesCheckBox);
			JCheckBox imageSeriesLegacyImagesCheckBox = new JCheckBox("DECaLS", imageSeriesLegacyImages);
			imageSeriesSettings.add(imageSeriesLegacyImagesCheckBox);

			JPanel centerLayout = new JPanel(new GridLayout(2, 1));
			settingsPanel.add(centerLayout, BorderLayout.CENTER);

			containerPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
			centerLayout.add(containerPanel);

			// Tabs
			String sourceTabs = USER_SETTINGS.getProperty(SOURCE_TABS, "");
			String destTabs = USER_SETTINGS.getProperty(DEST_TABS, TabCode.getTabCodes());

			DualListBox dualListBox = new DualListBox(450, 225);
			dualListBox.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(),
					html("Rearrange tabs (<span color='red'>" + RESTART_LABEL + "</span>)"), TitledBorder.LEFT,
					TitledBorder.TOP));
			dualListBox.setAllElements(TabCode.getTabLabels());
			dualListBox.addSourceElements(TabCode.convertTabCodeToLabel(sourceTabs));
			dualListBox.addDestinationElements(TabCode.convertTabCodeToLabel(destTabs));
			containerPanel.add(dualListBox);

			// Catalogs
			catalogPanel = new JPanel(new GridLayout(7, 3));
			catalogPanel.setPreferredSize(new Dimension(450, 249));
			catalogPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(),
					"Select catalogs", TitledBorder.LEFT, TitledBorder.TOP));
			containerPanel.add(catalogPanel);

			Map<String, CatalogEntry> catalogInstances = getCatalogInstances();
			selectedCatalogs = getSelectedCatalogs(catalogInstances);

			setCheckBoxValue(catalogQueryTab.getTopPanel(), selectedCatalogs);
			setCheckBoxValue(batchQueryTab.getBottomRow(), selectedCatalogs);

			for (String catalogKey : catalogInstances.keySet()) {
				JCheckBox checkbox = new JCheckBox(catalogKey);
				checkbox.setSelected(selectedCatalogs.contains(catalogKey));
				catalogPanel.add(checkbox);
			}

			JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
			centerLayout.add(buttonPanel);

			JLabel message = createMessageLabel();
			Timer timer = new Timer(3000, (ActionEvent e) -> {
				message.setText("");
			});

			JButton applyButton = new JButton("Click to apply settings");
			applyButton.setFont(new Font(message.getFont().getName(), Font.BOLD, 14));

			Border redBorder = BorderFactory.createLineBorder(Color.RED, 2);
			Border padding = BorderFactory.createEmptyBorder(10, 15, 10, 15);
			applyButton.setBorder(BorderFactory.createCompoundBorder(redBorder, padding));

			buttonPanel.add(applyButton);
			applyButton.addActionListener((ActionEvent evt) -> {
				boolean requiresRestart = false;
				try {
					// Global settings
					lookAndFeel = (LookAndFeel) themes.getSelectedItem();
					tapProvider = noirlabButton.isSelected() ? TapProvider.IRSA : TapProvider.VIZIER;
					proxyAddress = proxyAddressField.getText();
					String text = proxyPortField.getText();
					proxyPort = text.isEmpty() ? 0 : Integer.parseInt(text);
					useProxy = useProxyCheckBox.isSelected();
					if (useProxy) {
						List<String> errorMessages = new ArrayList<>();
						if (proxyAddress.isEmpty()) {
							errorMessages.add("You must specify a proxy host name.");
						}
						if (proxyPort == 0) {
							errorMessages.add("You must specify a proxy port.");
						}
						if (!errorMessages.isEmpty()) {
							String errorMessage = String.join(LINE_SEP, errorMessages);
							showErrorDialog(baseFrame, errorMessage);
							return;
						}
					}
					useSimbadMirror = useSimbadMirrorCheckBox.isSelected();
					if (photometricErrors != photometricErrorsBox.isSelected()) {
						requiresRestart = true;
					}
					photometricErrors = photometricErrorsBox.isSelected();

					// Miscellaneous settings
					copyCoordsToClipboard = clipboardCheckBox.isSelected();
					searchRadius = Integer.parseInt(searchRadiusField.getText());
					panstarrsFOV = Integer.parseInt(panstarrsFovField.getText());
					aladinLiteFOV = Integer.parseInt(aladinLiteFovField.getText());
					wiseViewFOV = Integer.parseInt(wiseViewFovField.getText());
					finderChartFOV = Integer.parseInt(finderChartFovField.getText());
					showToolTips = toolTipCheckBox.isSelected();

					// Image viewer settings
					wiseBand = (WiseBand) wiseBands.getSelectedItem();
					size = Integer.parseInt(sizeField.getText());
					speed = Integer.parseInt(speedField.getText());
					zoom = Integer.parseInt(zoomField.getText());
					differentSize = Integer.parseInt(differentSizeField.getText());
					properMotion = Integer.parseInt(properMotionField.getText());
					if (nearestBywSubjects != nearestBywSubjectsCheckBox.isSelected()) {
						requiresRestart = true;
					}
					nearestBywSubjects = nearestBywSubjectsCheckBox.isSelected();
					asyncDownloads = asynchDownloadsCheckBox.isSelected();
					legacyImages = legacyImagesCheckBox.isSelected();
					panstarrsImages = panstarrsImagesCheckBox.isSelected();
					vhsImages = vhsImagesCheckBox.isSelected();
					uhsImages = uhsImagesCheckBox.isSelected();
					ukidssImages = ukidssImagesCheckBox.isSelected();
					sdssImages = sdssImagesCheckBox.isSelected();
					dssImages = dssImagesCheckBox.isSelected();
					imageSeriesDssImages = imageSeriesDssImagesCheckBox.isSelected();
					imageSeriesTwoMassImages = imageSeriesTwoMassImagesCheckBox.isSelected();
					imageSeriesSdssImages = imageSeriesSdssImagesCheckBox.isSelected();
					imageSeriesSpitzerImages = imageSeriesSpitzerImagesCheckBox.isSelected();
					imageSeriesWiseImages = imageSeriesWiseImagesCheckBox.isSelected();
					imageSeriesWiseTimeSeries = imageSeriesWiseTimeSeriesCheckBox.isSelected();
					imageSeriesUkidssImages = imageSeriesUkidssImagesCheckBox.isSelected();
					imageSeriesUhsImages = imageSeriesUhsImagesCheckBox.isSelected();
					imageSeriesVhsImages = imageSeriesVhsImagesCheckBox.isSelected();
					imageSeriesPanstarrsImages = imageSeriesPanstarrsImagesCheckBox.isSelected();
					imageSeriesLegacyImages = imageSeriesLegacyImagesCheckBox.isSelected();
				} catch (NumberFormatException ex) {
					showErrorDialog(baseFrame, "Invalid input: " + ex.getMessage());
					return;
				}

				// Global settings
				setLookAndFeel(lookAndFeel);
				SwingUtilities.updateComponentTreeUI(baseFrame);

				USER_SETTINGS.setProperty(LOOK_AND_FEEL, lookAndFeel.name());
				USER_SETTINGS.setProperty(TAP_PROVIDER, tapProvider.name());
				USER_SETTINGS.setProperty(PROXY_ADDRESS, proxyAddressField.getText());
				USER_SETTINGS.setProperty(PROXY_PORT, proxyPortField.getText());
				USER_SETTINGS.setProperty(USE_PROXY, String.valueOf(useProxy));
				USER_SETTINGS.setProperty(USE_SIMBAD_MIRROR, String.valueOf(useSimbadMirror));
				USER_SETTINGS.setProperty(PHOTOMETRIC_ERRORS, String.valueOf(photometricErrors));
				USER_SETTINGS.setProperty(CUTOUT_SERVICE, cutoutServiceField.getText());
				USER_SETTINGS.setProperty(OBJECT_COLLECTION_PATH, collectionPathField.getText());

				// Miscellaneous settings
				catalogQueryTab.getRadiusField().setText(String.valueOf(searchRadius));
				catalogQueryTab.setCopyCoordsToClipboard(copyCoordsToClipboard);

				imageViewerTab.getPanstarrsField().setText(String.valueOf(panstarrsFOV));
				imageViewerTab.getAladinLiteField().setText(String.valueOf(aladinLiteFOV));
				imageViewerTab.getWiseViewField().setText(String.valueOf(wiseViewFOV));
				imageViewerTab.getFinderChartField().setText(String.valueOf(finderChartFOV));
				imageViewerTab.getChangeFovButton().getActionListeners()[0].actionPerformed(null);

				USER_SETTINGS.setProperty(COPY_COORDS_TO_CLIPBOARD, String.valueOf(copyCoordsToClipboard));
				USER_SETTINGS.setProperty(SEARCH_RADIUS, searchRadiusField.getText());
				USER_SETTINGS.setProperty(PANSTARRS_FOV, panstarrsFovField.getText());
				USER_SETTINGS.setProperty(ALADIN_LITE_FOV, aladinLiteFovField.getText());
				USER_SETTINGS.setProperty(WISE_VIEW_FOV, wiseViewFovField.getText());
				USER_SETTINGS.setProperty(FINDER_CHART_FOV, finderChartFovField.getText());
				USER_SETTINGS.setProperty(USER_NAME, userNameField.getText());
				USER_SETTINGS.setProperty(USER_EMAIL, userEmailField.getText());
				USER_SETTINGS.setProperty(SHOW_TOOL_TIPS, String.valueOf(showToolTips));

				// Image viewer settings
				imageViewerTab.initCatalogEntries();
				imageViewerTab.getTimer().stop();

				wiseBandsBox = imageViewerTab.getWiseBands();
				actionListener = wiseBandsBox.getActionListeners()[0];
				wiseBandsBox.removeActionListener(actionListener);
				wiseBandsBox.setSelectedItem(wiseBand);
				wiseBandsBox.addActionListener(actionListener);

				imageViewerTab.getSizeField().setText(String.valueOf(size));
				imageViewerTab.getSpeedSlider().setValue(speed);
				imageViewerTab.getZoomSlider().setValue(zoom);
				imageViewerTab.getDifferentSizeField().setText(String.valueOf(differentSize));
				imageViewerTab.getProperMotionField().setText(String.valueOf(properMotion));
				imageViewerTab.setWiseBand(wiseBand);
				imageViewerTab.setSize(size);
				imageViewerTab.setSpeed(speed);
				imageViewerTab.setZoom(zoom);
				imageViewerTab.setAsyncDownloads(asyncDownloads);
				enableStopDownloadButton();
				imageViewerTab.setLegacyImages(legacyImages);
				imageViewerTab.setPanstarrsImages(panstarrsImages);
				imageViewerTab.setVhsImages(vhsImages);
				imageViewerTab.setUhsImages(uhsImages);
				imageViewerTab.setUkidssImages(ukidssImages);
				imageViewerTab.setSdssImages(sdssImages);
				imageViewerTab.setDssImages(dssImages);
				setImageSeriesImageDisplay();

				USER_SETTINGS.setProperty(WISE_BAND, wiseBand.name());
				USER_SETTINGS.setProperty(SIZE, sizeField.getText());
				USER_SETTINGS.setProperty(SPEED, speedField.getText());
				USER_SETTINGS.setProperty(ZOOM, zoomField.getText());
				USER_SETTINGS.setProperty(DIFFERENT_SIZE, differentSizeField.getText());
				USER_SETTINGS.setProperty(PROPER_MOTION, properMotionField.getText());
				USER_SETTINGS.setProperty(NEAREST_BYW_SUBJECTS, String.valueOf(nearestBywSubjects));
				USER_SETTINGS.setProperty(ASYNC_DOWNLOADS, String.valueOf(asyncDownloads));
				USER_SETTINGS.setProperty(LEGACY_IMAGES, String.valueOf(legacyImages));
				USER_SETTINGS.setProperty(PANSTARRS_IMAGES, String.valueOf(panstarrsImages));
				USER_SETTINGS.setProperty(VHS_IMAGES, String.valueOf(vhsImages));
				USER_SETTINGS.setProperty(UHS_IMAGES, String.valueOf(uhsImages));
				USER_SETTINGS.setProperty(UKIDSS_IMAGES, String.valueOf(ukidssImages));
				USER_SETTINGS.setProperty(SDSS_IMAGES, String.valueOf(sdssImages));
				USER_SETTINGS.setProperty(DSS_IMAGES, String.valueOf(dssImages));
				USER_SETTINGS.setProperty(IMAGE_SERIES_LEGACY_IMAGES, String.valueOf(imageSeriesLegacyImages));
				USER_SETTINGS.setProperty(IMAGE_SERIES_PANSTARRS_IMAGES, String.valueOf(imageSeriesPanstarrsImages));
				USER_SETTINGS.setProperty(IMAGE_SERIES_VHS_IMAGES, String.valueOf(imageSeriesVhsImages));
				USER_SETTINGS.setProperty(IMAGE_SERIES_UHS_IMAGES, String.valueOf(imageSeriesUhsImages));
				USER_SETTINGS.setProperty(IMAGE_SERIES_UKIDSS_IMAGES, String.valueOf(imageSeriesUkidssImages));
				USER_SETTINGS.setProperty(IMAGE_SERIES_SDSS_IMAGES, String.valueOf(imageSeriesSdssImages));
				USER_SETTINGS.setProperty(IMAGE_SERIES_DSS_IMAGES, String.valueOf(imageSeriesDssImages));
				USER_SETTINGS.setProperty(IMAGE_SERIES_TWOMASS_IMAGES, String.valueOf(imageSeriesTwoMassImages));
				USER_SETTINGS.setProperty(IMAGE_SERIES_SPITZER_IMAGES, String.valueOf(imageSeriesSpitzerImages));
				USER_SETTINGS.setProperty(IMAGE_SERIES_WISE_IMAGES, String.valueOf(imageSeriesWiseImages));
				USER_SETTINGS.setProperty(IMAGE_SERIES_WISE_TIME_SERIES, String.valueOf(imageSeriesWiseTimeSeries));

				// Catalogs
				selectedCatalogs = new ArrayList<>();
				for (Component component : catalogPanel.getComponents()) {
					if (component instanceof JCheckBox catalogBox) {
						if (catalogBox.isSelected()) {
							selectedCatalogs.add(catalogBox.getText());
						}
					}
				}

				setCheckBoxValue(catalogQueryTab.getTopPanel(), selectedCatalogs);
				setCheckBoxValue(batchQueryTab.getBottomRow(), selectedCatalogs);

				String catalogs = selectedCatalogs.stream().collect(Collectors.joining(","));
				USER_SETTINGS.setProperty(CATALOGS, catalogs);

				// Tabs
				String sourceElements = TabCode.convertTabLabelToCode(dualListBox.getSourceElements());
				String destElements = TabCode.convertTabLabelToCode(dualListBox.getDestinationElements());
				if (!destTabs.equals(destElements)) {
					requiresRestart = true;
				}

				USER_SETTINGS.setProperty(SOURCE_TABS, sourceElements);
				USER_SETTINGS.setProperty(DEST_TABS, destElements);

				saveSettings();
				message.setText("Settings applied!");
				timer.restart();

				if (requiresRestart) {
					restartApplication();
				}
			});

			buttonPanel.add(message);

			tabbedPane.addTab(TAB_NAME, new JScrollPane(settingsPanel));
		} catch (NumberFormatException ex) {
			showExceptionDialog(baseFrame, ex);
		}
	}

	private void enableStopDownloadButton() {
		imageViewerTab.getStopDownloadButton().setEnabled(asyncDownloads);
	}

	private void setCheckBoxValue(JPanel panel, List<String> catalogList) {
		for (Component component : panel.getComponents()) {
			if (component instanceof JCheckBox catalogBox) {
				catalogBox.setSelected(catalogList.contains(catalogBox.getText()));
			}
		}
	}

	private void restartApplication() {
		Application application = new Application();
		application.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
		application.init();
		baseFrame.setVisible(false);
	}

}
