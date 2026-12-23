package com.lesco.process.util;

import java.util.logging.Level;

import org.adempiere.webui.adwindow.ADWindow;
import org.adempiere.webui.adwindow.IADTabbox;
import org.adempiere.webui.adwindow.IADTabpanel;
import org.adempiere.webui.adwindow.LescoTestingPage;
import org.adempiere.webui.apps.AEnv;
import org.adempiere.webui.desktop.IDesktop;
import org.adempiere.webui.session.SessionManager;
import org.compiere.model.GridTab;
import org.compiere.model.MQuery;
import org.compiere.util.CLogger;

/**
 * Opens AD window 1000409 "Bill Installment" on the ZK desktop for the helper rows of one panel id.
 * <p>
 * The window has 7 tabs, all TabLevel 0, without parent link and without WhereClause, so every tab would show all
 * rows of its table. The filter CS_PANELFILTER_ID = newRec is therefore applied in code to EVERY tab (nothing is changed
 * in the Application Dictionary, which is shared with Compiere). The first tab gets it through the open-window query;
 * the other tabs get it with GridTab.setQuery before they are loaded (tabs are loaded lazily when first selected;
 * a tab that is already open is re-queried).
 * <p>
 * The process runs in a background thread, so everything runs on the ZK desktop thread via AEnv.executeAsyncDesktopTask.
 */
public final class BillInstalmentWindow {

	private static final CLogger log = CLogger.getCLogger(BillInstalmentWindow.class);

	public static final String KEY_COLUMN = "CS_PANELFILTER_ID";

	private BillInstalmentWindow() {
	}

	/** Open the window filtered to newRec (no-op with a warning when there is no web desktop). */
	public static void open(final int newRec) {
		open(BillInstalment.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
	}

	/**
	 * Same for any Customer Services helper window whose tabs are all TabLevel 0 without link column (for example 1000414 "Withdraw
	 * Installment": first tab CS_CUSTOMERDETAIL).
	 */
	public static void open(final int windowId, final String firstTable, final int newRec) {
		open(windowId, firstTable, KEY_COLUMN, newRec);
	}

	/**
	 * Same with another key column shared by all tabs (e.g. MR_VD_TAB1_ID of window 1000211 "MR View Details", MR_LF_TAB0_ID of 1000882
	 * "LOAD FACTOR ENTRY"): Compiere StartWindowFromProcess + pi.setWindowRecID(id).
	 */
	public static void open(final int windowId, final String firstTable, final String keyColumn, final int id) {
		open(windowId, firstTable, keyColumn, id, new String[0]);
	}

	/**
	 * Same; the tabs of the tables in emptyTables are known to have no row for this id (e.g. the General meter tab of an industrial MR
	 * document): they are queried with 1=0, so the DB is not scanned (MR_VD_TAB2 has 24 million rows and no index on MR_VD_TAB1_ID; its
	 * count ran past GRIDTABLE_INITIAL_COUNT_TIMEOUT_IN_SECONDS and iDempiere then reported "No Records found" as an error).
	 */
	public static void open(final int windowId, final String firstTable, final String keyColumn, final int id, final String... emptyTables) {
		open(null, windowId, firstTable, keyColumn, id, emptyTables);
	}

	/**
	 * Customer Services helper window (key CS_PANELFILTER_ID) opened by a button process: pi tells the testing page (LescoTestingPage) which box
	 * the button was clicked in, so the window is shown in its box of the page. Outside a testing page it opens in a new tab as before.
	 */
	public static void open(org.compiere.process.ProcessInfo pi, final int windowId, final String firstTable, final int newRec) {
		open(pi, windowId, firstTable, KEY_COLUMN, newRec);
	}

	/** Same; if the button was clicked in a testing page (LescoTestingPage) that holds the window, it is shown there instead of in a new tab. */
	public static void open(org.compiere.process.ProcessInfo pi, final int windowId, final String firstTable, final String keyColumn, final int id,
			final String... emptyTables) {
		final int callerNo = pi != null && pi.getProcessUI() instanceof org.adempiere.webui.apps.AbstractProcessDialog
				? ((org.adempiere.webui.apps.AbstractProcessDialog) pi.getProcessUI()).getWindowNo() : 0;
		try {
			AEnv.executeAsyncDesktopTask(() -> doOpen(callerNo, windowId, firstTable, keyColumn, id, emptyTables));
		} catch (Exception e) {
			log.log(Level.SEVERE, "Could not schedule opening of window " + windowId, e);
		}
	}

	/**
	 * Replacement for Compiere pi.setCloseWindow(): show the message and close ONLY the window the Submit button was clicked
	 * in (windowNo of the process dialog's parent window), not the Customer Services Panel. The close is delayed a little so
	 * the process dialog can finish its own result handling first. No-op when there is no web window.
	 */
	public static void closeAfterSubmit(org.compiere.process.ProcessInfo pi, final String message) {
		org.adempiere.util.IProcessUI ui = pi.getProcessUI();
		if (!(ui instanceof org.adempiere.webui.apps.AbstractProcessDialog))
			return;
		final int windowNo = ((org.adempiere.webui.apps.AbstractProcessDialog) ui).getWindowNo();
		final org.zkoss.zk.ui.Desktop desktop = AEnv.getDesktop();
		if (desktop == null)
			return;
		Thread t = new Thread(() -> {
			try {
				Thread.sleep(1500);
				new org.adempiere.webui.util.ServerPushTemplate(desktop).executeAsync(() -> {
					try {
						// testing page: only its box is emptied, and no second message (the page already popped up the process result)
						if (LescoTestingPage.closeSection(windowNo))
							return;
						org.zkoss.zk.ui.util.Clients.showNotification(message, "info", null, "middle_center", 4000);
						IDesktop d = SessionManager.getAppDesktop();
						if (d != null)
							d.closeWindow(windowNo);
					} catch (Exception e) {
						log.log(Level.WARNING, "Could not close window " + windowNo, e);
					}
				});
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not schedule closing of window " + windowNo, e);
			}
		}, "BillInstalmentSubmit-close");
		t.setDaemon(true);
		t.start();
	}

	/** runs on the UI thread */
	private static void doOpen(final int callerNo, final int windowId, final String firstTable, final String keyColumn, final int newRec, final String[] emptyTables) {
		try {
			IDesktop desktop = SessionManager.getAppDesktop();
			if (desktop == null) {
				log.warning("No desktop - window " + windowId + " not opened");
				return;
			}
			org.adempiere.util.Callback<ADWindow> filter = window -> filterAllTabs(window, keyColumn, newRec, emptyTables);
			if (LescoTestingPage.openInPage(callerNo, windowId, query(firstTable, keyColumn, newRec), filter))
				return;
			desktop.openWindow(windowId, query(firstTable, keyColumn, newRec), filter);
		} catch (Exception e) {
			log.log(Level.SEVERE, "Could not open window " + windowId, e);
		}
	}

	private static MQuery query(String tableName, String keyColumn, int newRec) {
		MQuery q = new MQuery(tableName);
		q.addRestriction(keyColumn, MQuery.EQUAL, Integer.valueOf(newRec));
		return q;
	}

	/** set keyColumn (CS_PANELFILTER_ID, MR_VD_TAB1_ID ...) = newRec on all tabs of the opened window */
	private static void filterAllTabs(ADWindow window, String keyColumn, int newRec, String[] emptyTables) {
		if (window == null || window.getADWindowContent() == null)
			return;
		final IADTabbox tabbox = window.getADWindowContent().getADTab();
		// data events also come from GridTable's background loader thread, which has no current desktop: keep this one
		final org.zkoss.zk.ui.Desktop zkDesktop = AEnv.getDesktop();
		for (int i = 0; i < tabbox.getTabCount(); i++) {
			try {
				IADTabpanel panel = tabbox.getADTabpanel(i);
				GridTab tab = panel == null ? null : panel.getGridTab();
				if (tab == null)
					continue;
				if (i == 0)
					continue; // already opened with the query
				tab.setUpdateWindowContext(true); // Compiere: every tab writes the window context (see shareTabContext)
				// Consolidated View loads the tabs one after the other (deferred activate events): whenever a tab gets its data, share
				// it and re-evaluate the logic of all tabs, so a tab loaded earlier sees the values of a tab loaded later
				tab.addDataStatusListener(e -> onTabData(tabbox, zkDesktop));
				MQuery q = query(tab.getTableName(), keyColumn, newRec);
				boolean empty = false;
				for (String t : emptyTables)
					if (t != null && t.equalsIgnoreCase(tab.getTableName()))
						empty = true;
				if (empty) {
					q.addRestriction("1=0"); // no row for this id: answered by Oracle without reading the table
					if (tab.isDetail())
						rememberLinkValue(panel, tab);
				}
				tab.setQuery(q);
				if (tab.isOpen())
					panel.query(); // tab already loaded: reload it with the new filter (unloaded tabs use the query when first selected)
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not filter tab " + i + " of the window", e);
			}
		}
		// after all tabs are loaded: share their values and re-evaluate display / read-only logic of every tab
		try {
			AEnv.executeAsyncDesktopTask(() -> shareTabContextAndDisplay(tabbox));
		} catch (Exception e) {
			log.log(Level.WARNING, "Could not schedule the display update", e);
		}
	}

	/**
	 * GridTab.query drops the tab's query (setQuery(null)) the first time a detail tab gets its link value, so a "1=0" query set before would be
	 * lost and the table would be scanned. Run that first query here with the tab where clause "1=0" (no scan): afterwards the link value is
	 * known and the query set by the caller is kept. The where clause is restored at once: GridTabVO can be the instance of the session cache.
	 */
	private static void rememberLinkValue(IADTabpanel panel, GridTab tab) {
		panel.createUI(); // same order as CompositeADTabbox.onActivateDetail
		org.compiere.model.GridTabVO vo = tab.getVO();
		String where = vo.WhereClause;
		try {
			vo.WhereClause = "1=0";
			tab.query(false, 0, 0);
		} finally {
			vo.WhereClause = where;
		}
	}

	/** data of a tab changed (loaded / refreshed / edited): on the UI thread share all tabs and re-evaluate their logic */
	private static void onTabData(final IADTabbox tabbox, final org.zkoss.zk.ui.Desktop zkDesktop) {
		try {
			if (org.zkoss.zk.ui.Executions.getCurrent() != null)
				shareTabContextAndDisplay(tabbox);
			else if (zkDesktop != null && zkDesktop.isAlive()) // loader thread: schedule on the window's desktop
				new org.adempiere.webui.util.ServerPushTemplate(zkDesktop).executeAsync(() -> shareTabContextAndDisplay(tabbox));
		} catch (Exception e) {
			log.log(Level.WARNING, "Could not update the display after a data change", e);
		}
	}

	/**
	 * Compiere kept ONE window context for all tabs, so the ReadOnly / Display logic of one tab could use a column of another tab (e.g.
	 * window 1001173: the Show button of tab "MDI Detail" has ReadOnlyLogic @BSTATUS@!0, and BSTATUS is in tab "Button"). iDempiere writes
	 * only the first tab into the window context (AbstractADWindowContent sets UpdateWindowContext false for the others), so such a logic
	 * saw an empty value. For the Customer Services helper windows (one row per tab) every loaded tab now writes its current row into the
	 * window context again, then the logic of every tab is re-evaluated. A tab's own values still win inside that tab (tab context first).
	 */
	public static void shareTabContextAndDisplay(IADTabbox tabbox) {
		if (tabbox == null || Boolean.TRUE.equals(SHARING.get()))
			return; // re-entry from a data event raised while re-displaying
		SHARING.set(Boolean.TRUE);
		try {
			doShareTabContextAndDisplay(tabbox);
		} finally {
			SHARING.remove();
		}
	}

	private static final ThreadLocal<Boolean> SHARING = new ThreadLocal<>();

	private static void doShareTabContextAndDisplay(IADTabbox tabbox) {
		// a data event can arrive after the window was closed / replaced (e.g. testing page: Submit empties the box and opens a new window
		// there); the old window is no longer registered then and its toolbar would fail (NPE in ADWindowToolbar.dynamicDisplay): skip it
		try {
			IADTabpanel first = tabbox.getTabCount() > 0 ? tabbox.getADTabpanel(0) : null;
			GridTab firstTab = first == null ? null : first.getGridTab();
			if (firstTab == null || ADWindow.get(firstTab.getWindowNo()) == null)
				return;
		} catch (Exception e) {
			return;
		}
		for (int i = 0; i < tabbox.getTabCount(); i++) {
			try {
				IADTabpanel panel = tabbox.getADTabpanel(i);
				GridTab tab = panel == null ? null : panel.getGridTab();
				if (tab == null || !tab.isOpen() || tab.getRowCount() == 0)
					continue;
				tab.setUpdateWindowContext(true);
				for (org.compiere.model.GridField f : tab.getFields())
					f.updateContext();
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not share the context of tab " + i, e);
			}
		}
		for (int i = 0; i < tabbox.getTabCount(); i++) {
			try {
				IADTabpanel panel = tabbox.getADTabpanel(i);
				if (panel != null && panel.getGridTab() != null && panel.getGridTab().isOpen())
					panel.dynamicDisplay(0);
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not update the display of tab " + i, e);
			}
		}
	}
}
