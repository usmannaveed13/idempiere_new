package com.lesco.process.util.cs;

import java.util.logging.Level;

import org.adempiere.webui.adwindow.ADWindow;
import org.adempiere.webui.adwindow.IADTabbox;
import org.adempiere.webui.adwindow.IADTabpanel;
import org.adempiere.webui.apps.AEnv;
import org.adempiere.webui.desktop.IDesktop;
import org.adempiere.webui.session.SessionManager;
import org.compiere.model.GridTab;
import org.compiere.model.MQuery;
import org.compiere.util.CLogger;

/**
 * Opens AD window 1000731 (CP-52) on the ZK desktop for one CU_NAMECONTACTS_DETAIL record.
 * <p>
 * All tabs of the window are TabLevel 0 without parent link and without WhereClause, so each tab would show all rows of
 * its table. CU_NAMECONTACTS_DETAIL_ID = RecordID is therefore set in code (GridTab.setQuery) on EVERY tab; the
 * Application Dictionary is not changed. GridTab keeps this query, so a refresh / re-query keeps the filter.
 * Same pattern as {@link com.lesco.process.util.BillInstalmentWindow}.
 */
public final class Cp52Window {

	private static final CLogger log = CLogger.getCLogger(Cp52Window.class);

	public static final int AD_WINDOW_ID = 1000731;
	/** "CP-52(RO)": read-only variant of the CP-52 window, opened by Queue View Detail (same 10 tables as 1000731) */
	public static final int AD_WINDOW_ID_READONLY = 1000743;
	public static final String KEY_COLUMN = "CU_NAMECONTACTS_DETAIL_ID";
	public static final String FIRST_TABLE = "CU_NAMECONTACTS_DETAIL";

	private Cp52Window() {
	}

	/** Open window 1000731 filtered to newRec; schedules the work on the ZK desktop thread. */
	public static void open(final int newRec) {
		open(AD_WINDOW_ID, newRec);
	}

	/** Open the given CP-52 window (1000731 or 1000743) filtered to newRec; schedules the work on the ZK desktop thread. */
	public static void open(final int windowId, final int newRec) {
		open(null, windowId, newRec);
	}

	/**
	 * Same, opened by a button process: pi tells the testing page (LescoTestingPage) which box the button was clicked in, so the window is shown
	 * in its box of the page. Outside a testing page (or pi null) it opens in a new tab as before.
	 */
	public static void open(org.compiere.process.ProcessInfo pi, final int windowId, final int newRec) {
		final int callerNo = pi != null && pi.getProcessUI() instanceof org.adempiere.webui.apps.AbstractProcessDialog
				? ((org.adempiere.webui.apps.AbstractProcessDialog) pi.getProcessUI()).getWindowNo() : 0;
		try {
			AEnv.executeAsyncDesktopTask(() -> doOpen(callerNo, windowId, newRec));
		} catch (Exception e) {
			log.log(Level.SEVERE, "Could not schedule opening of window " + windowId, e);
		}
	}

	private static void doOpen(final int callerNo, final int windowId, final int newRec) {
		try {
			IDesktop desktop = SessionManager.getAppDesktop();
			if (desktop == null) {
				log.warning("No desktop - window " + windowId + " not opened");
				return;
			}
			org.adempiere.util.Callback<ADWindow> filter = window -> filterAllTabs(windowId, window, newRec);
			if (org.adempiere.webui.adwindow.LescoTestingPage.openInPage(callerNo, windowId, query(FIRST_TABLE, newRec), filter))
				return; // testing page: shown in its box
			desktop.openWindow(windowId, query(FIRST_TABLE, newRec), filter);
		} catch (Exception e) {
			log.log(Level.SEVERE, "Could not open window " + windowId, e);
		}
	}

	private static MQuery query(String tableName, int newRec) {
		MQuery q = new MQuery(tableName);
		q.addRestriction(KEY_COLUMN, MQuery.EQUAL, Integer.valueOf(newRec));
		return q;
	}

	/** set the filter on every (active) tab; a tab that is already loaded is re-queried, others use it when first selected */
	private static void filterAllTabs(int windowId, ADWindow window, int newRec) {
		if (window == null || window.getADWindowContent() == null)
			return;
		IADTabbox tabbox = window.getADWindowContent().getADTab();
		for (int i = 0; i < tabbox.getTabCount(); i++) {
			try {
				IADTabpanel panel = tabbox.getADTabpanel(i);
				GridTab tab = panel == null ? null : panel.getGridTab();
				if (tab == null)
					continue;
				tab.setQuery(query(tab.getTableName(), newRec));
				if (i > 0 && tab.isOpen())
					panel.query(); // first tab is already opened with the same query
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not filter tab " + i + " of window " + windowId, e);
			}
		}
	}
}
