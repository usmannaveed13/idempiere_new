package com.lesco.process.util;

import java.util.logging.Level;

import org.adempiere.webui.adwindow.ADWindow;
import org.adempiere.webui.adwindow.DetailPane;
import org.adempiere.webui.adwindow.IADTabbox;
import org.adempiere.webui.adwindow.IADTabpanel;
import org.compiere.model.GridTab;
import org.compiere.util.CLogger;
import org.compiere.util.DB;

/**
 * Button state of the Customer Services Queue window (CS_QUEUEBUTTONS: NO_OF_REC, BSTATUS), shared by the callouts
 * pbl_str_QueueCheckBox / pbl_str_CSQueueButtonStatus and the Select All / Un Select All buttons.
 * <p>
 * Compiere rule (pbl_cls_CalloutsCS.pbl_str_CSQueueButtonStatus): NO_OF_REC = count of CS_QUEUE rows with SELECTED='Y' of the filter;
 * BSTATUS = number of those rows with STATUS='Submitted': 0 stays 0, equal to NO_OF_REC -> 1, otherwise 3.
 */
public final class CsQueueButtons {

	private static final CLogger log = CLogger.getCLogger(CsQueueButtons.class);

	public static final String TABLE_BUTTONS = "CS_QUEUEBUTTONS";
	/** finalized queue (window 1000420): rows CS_FQUEUE, button row CS_FQUEUEBUTTONS (only NO_OF_REC, no BSTATUS) */
	public static final String TABLE_FQUEUE = "CS_FQUEUE";
	public static final String TABLE_FBUTTONS = "CS_FQUEUEBUTTONS";

	/** finalized queue: NO_OF_REC = selected CS_FQUEUE rows of the filter (Compiere pbl_str_CSFQueueButtonStatus) */
	public static int stateFinalized(int filterId) {
		return Math.max(0, DB.getSQLValue(null, "select NVL(count(*),0) from cs_FQueue where selected='Y' and CS_QUEUEFILTER_ID = ?", filterId));
	}

	/** finalized queue: write NO_OF_REC of the filter's CS_FQUEUEBUTTONS row (autocommit) */
	public static int updateFinalized(int filterId) {
		int n = stateFinalized(filterId);
		DB.executeUpdateEx("UPDATE CS_FQUEUEBUTTONS SET NO_OF_REC = ?, UPDATED = SYSDATE WHERE CS_QUEUEFILTER_ID = ?",
				new Object[] { n, filterId }, null);
		return n;
	}

	private CsQueueButtons() {
	}

	/** @return { NO_OF_REC, BSTATUS } */
	public static int[] state(int filterId) {
		int selected = Math.max(0, DB.getSQLValue(null, "select count(*) from cs_queue where selected='Y' and CS_QUEUEFILTER_ID = ?", filterId));
		int submitted = Math.max(0, DB.getSQLValue(null,
				"select count(*) from cs_queue where selected='Y' and status='Submitted' and CS_QUEUEFILTER_ID = ?", filterId));
		int bstatus = submitted == 0 ? 0 : (submitted == selected ? 1 : 3);
		return new int[] { selected, bstatus };
	}

	/** write NO_OF_REC / BSTATUS of the filter's button row (autocommit, like Compiere's saved callout result) */
	public static int[] update(int filterId) {
		int[] s = state(filterId);
		DB.executeUpdateEx("UPDATE CS_QUEUEBUTTONS SET NO_OF_REC = ?, BSTATUS = ?, UPDATED = SYSDATE WHERE CS_QUEUEFILTER_ID = ?",
				new Object[] { s[0], s[1], filterId }, null);
		return s;
	}

	/**
	 * Reload every opened tab of the window and re-evaluate display / read-only logic. Must run on the UI thread.
	 * @param tableName only tabs of this table (null = all tabs)
	 */
	public static void refreshTabs(int windowNo, String tableName) {
		ADWindow window = ADWindow.get(windowNo);
		if (window == null || window.getADWindowContent() == null)
			return;
		IADTabbox tabbox = window.getADWindowContent().getADTab();
		for (int i = 0; i < tabbox.getTabCount(); i++) {
			try {
				IADTabpanel panel = tabbox.getADTabpanel(i);
				GridTab tab = panel == null ? null : panel.getGridTab();
				if (tab == null || !tab.isOpen())
					continue;
				if (tableName != null && !tableName.equalsIgnoreCase(tab.getTableName()))
					continue;
				tab.dataRefreshAll(true, true);
				panel.dynamicDisplay(0);
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not refresh tab " + i, e);
			}
		}
		// logic that uses a column of a later tab (Compiere's shared window context), e.g. Show of window 1001173
		BillInstalmentWindow.shareTabContextAndDisplay(tabbox);
		redrawConsolidated(tabbox);
	}

	/**
	 * Consolidated View shows multi-row child tabs as a static HTML snapshot that a GridTab reload does not redraw:
	 * redraw it (no-op when the window is in Tab View).
	 */
	private static void redrawConsolidated(IADTabbox tabbox) {
		try {
			for (int i = 0; i < tabbox.getTabCount(); i++) {
				IADTabpanel panel = tabbox.getADTabpanel(i);
				DetailPane detail = panel == null ? null : panel.getDetailPane();
				if (detail != null && detail.isConsolidatedMode())
					detail.activateAllConsolidatedPanels();
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "Could not redraw the consolidated view", e);
		}
	}
}
