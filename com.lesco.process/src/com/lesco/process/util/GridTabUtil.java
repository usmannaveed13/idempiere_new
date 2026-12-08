package com.lesco.process.util;

import java.util.logging.Level;

import org.compiere.model.GridTab;
import org.compiere.model.GridWindow;
import org.compiere.util.CLogger;

/**
 * Replacements for Compiere-only GridField.refreshWindow(GridTab,int) and GridTab.dynamicDisplayTab(int,int).
 */
public final class GridTabUtil {

	private static final CLogger log = CLogger.getCLogger(GridTabUtil.class);

	private GridTabUtil() {
	}

	/**
	 * was mField.refreshWindow(mTab, tabIndex): reload the tab with the given index (same window)
	 * from the database. Tabs that are not open yet are skipped (they load fresh when opened).
	 */
	public static void refreshTab(GridTab mTab, int tabIndex) {
		try {
			GridWindow gw = mTab.getGridWindow();
			if (gw == null || tabIndex < 0 || tabIndex >= gw.getTabCount())
				return;
			GridTab tab = gw.getTab(tabIndex);
			if (tab == null || !tab.isOpen())
				return;
			tab.dataRefresh();
		} catch (Exception e) {
			log.log(Level.WARNING, "refreshTab " + tabIndex, e);
		}
	}

	/**
	 * was mTab.dynamicDisplayTab(a, b): Compiere showed/hid tabs at runtime. iDempiere has no such API;
	 * tab visibility must be driven by AD_Tab.DisplayLogic (AD change). Logged only.
	 */
	public static void dynamicDisplayTab(GridTab mTab, int a, int b) {
		if (log.isLoggable(Level.FINE))
			log.fine("dynamicDisplayTab(" + a + "," + b + ") ignored - use AD_Tab.DisplayLogic");
	}
}
