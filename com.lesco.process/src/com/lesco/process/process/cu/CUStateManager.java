package com.lesco.process.process.cu;

import java.util.logging.Level;

import org.compiere.model.MTable;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;

import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cu.CuQueueButtons;

/**
 * Port of Compiere <code>org.compiere.lesco.CUStateManager</code> (E:\lesco), buttons Select All (1001581) and Unselect All (1001583)
 * of window 1000304 "Customer Updates Queue": ticks / unticks every queue row of the filter.
 * <p>
 * Differences to Compiere: Record_ID (CUQUEUE_BUTTONS_ID) is mapped to the filter id, and afterwards the button counters are
 * recalculated (Compiere left them as they were, so Approve / Reject stayed read-only until a row was clicked).
 */
public class CUStateManager extends SvrProcess {

	public static final int PROCESS_SELECT_ALL = 1001581;
	public static final int PROCESS_UNSELECT_ALL = 1001583;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		if (pid != PROCESS_SELECT_ALL && pid != PROCESS_UNSELECT_ALL)
			return CSPanelFilterButton.NOT_PORTED;
		String table = getTable_ID() > 0 ? MTable.getTableName(getCtx(), getTable_ID()) : null;
		int filterId = CuQueueButtons.filterId(table, getRecord_ID());
		String flag = pid == PROCESS_SELECT_ALL ? "Y" : "N";
		try {
			int n = DB.executeUpdateEx("update cuqueue set SELECTED=? where CUQUEUE_FILTER_ID=?", new Object[] { flag, filterId }, null);
			if (log.isLoggable(Level.INFO))
				log.info("CUQUEUE_FILTER_ID=" + filterId + " SELECTED=" + flag + " rows=" + n);
			return "";
		} finally {
			try {
				CuQueueButtons.update(filterId);
			} catch (Exception e) {
				log.log(Level.WARNING, "button counters", e);
			}
			ProcessWindowRefresh.refreshAllTabs(getProcessInfo());
		}
	}
}
