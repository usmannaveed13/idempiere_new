package com.lesco.process.util;

import java.util.logging.Level;

import org.adempiere.util.IProcessUI;
import org.adempiere.webui.adwindow.ADWindow;
import org.adempiere.webui.adwindow.IADTabbox;
import org.adempiere.webui.adwindow.IADTabpanel;
import org.adempiere.webui.apps.AEnv;
import org.adempiere.webui.apps.AbstractProcessDialog;
import org.compiere.model.GridTab;
import org.compiere.process.ProcessInfo;
import org.compiere.util.CLogger;

/**
 * iDempiere replacement for the Compiere <code>ProcessInfo.refreshWindow(tabIndex)</code> calls: after a
 * process changed rows of the helper tables, reload every opened tab of the window the button was
 * clicked in, so the new data is visible without pressing Refresh.
 * <p>
 * The process runs in a background thread, so the reload is scheduled on the ZK UI thread.
 */
public final class ProcessWindowRefresh {

	private static final CLogger log = CLogger.getCLogger(ProcessWindowRefresh.class);

	private ProcessWindowRefresh() {
	}

	/** Reload all opened tabs of the window that started the process (no-op when there is no web window). */
	public static void refreshAllTabs(ProcessInfo pi) {
		IProcessUI ui = pi.getProcessUI();
		if (!(ui instanceof AbstractProcessDialog))
			return;
		final int windowNo = ((AbstractProcessDialog) ui).getWindowNo();
		try {
			AEnv.executeAsyncDesktopTask(() -> refreshAllTabs(windowNo));
		} catch (Exception e) {
			log.log(Level.WARNING, "Could not schedule window refresh", e);
		}
	}

	/**
	 * Like {@link #refreshAllTabs(ProcessInfo)} but also re-evaluates display / read-only logic of every refreshed tab
	 * (needed when only the values behind a ReadOnlyLogic changed, e.g. the Customer Services Queue buttons).
	 */
	public static void refreshAllTabsAndDisplay(ProcessInfo pi) {
		IProcessUI ui = pi.getProcessUI();
		if (!(ui instanceof AbstractProcessDialog))
			return;
		final int windowNo = ((AbstractProcessDialog) ui).getWindowNo();
		try {
			AEnv.executeAsyncDesktopTask(() -> CsQueueButtons.refreshTabs(windowNo, null));
		} catch (Exception e) {
			log.log(Level.WARNING, "Could not schedule window refresh", e);
		}
	}

	/** Runs on the UI thread. */
	private static void refreshAllTabs(int windowNo) {
		ADWindow window = ADWindow.get(windowNo);
		if (window == null || window.getADWindowContent() == null)
			return;
		IADTabbox tabbox = window.getADWindowContent().getADTab();
		for (int i = 0; i < tabbox.getTabCount(); i++) {
			try {
				IADTabpanel panel = tabbox.getADTabpanel(i);
				GridTab tab = panel == null ? null : panel.getGridTab();
				if (tab != null && tab.isOpen())
					tab.dataRefreshAll(true, true);
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not refresh tab " + i, e);
			}
		}
	}
}
