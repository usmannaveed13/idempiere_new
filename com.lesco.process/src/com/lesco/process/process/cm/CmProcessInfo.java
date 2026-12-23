package com.lesco.process.process.cm;

import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.ProcessInfo;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.ProcessWindowRefresh;

/**
 * Stands in for Compiere's LESCO <code>ProcessInfo</code> in the ported Customer Metering processes, so their code stays unchanged:
 * <ul>
 * <li><code>refreshWindow(n)</code> - Compiere reloaded tab n of the window the button was clicked in: recorded, all tabs are reloaded at the end</li>
 * <li><code>setWindowRecID(id)</code> + result "StartWindowFromProcess: &lt;AD_Window_ID&gt;" - open that window on id (key of its first tab)</li>
 * <li><code>setCloseWindow()</code> - close the window the button was clicked in, after the message</li>
 * <li>result "RtnError: msg" - Compiere's error dialog: thrown as an error (nothing else is done)</li>
 * </ul>
 * {@link #finish(String)} turns the Compiere result into the iDempiere one.
 */
public class CmProcessInfo {

	private static final CLogger log = CLogger.getCLogger(CmProcessInfo.class);

	public static final String RTN_ERROR = "RtnError:";
	public static final String START_WINDOW = "StartWindowFromProcess:";

	private final ProcessInfo pi;
	private boolean refresh = false;
	private boolean close = false;
	private int windowRecID = 0;

	/** the adapter created during the current button run (some Compiere classes keep it in a local variable) */
	private static final ThreadLocal<CmProcessInfo> CURRENT = new ThreadLocal<>();

	public CmProcessInfo(ProcessInfo pi) {
		this.pi = pi;
		CURRENT.set(this);
	}

	/** @return the adapter of this run (removed), or a fresh one */
	public static CmProcessInfo takeCurrent(ProcessInfo pi) {
		CmProcessInfo c = CURRENT.get();
		CURRENT.remove();
		return c != null && c.pi == pi ? c : new CmProcessInfo(pi);
	}

	/**
	 * Shared doIt of the ported Customer Metering processes: run Compiere's doIt, close what it left open, convert its result.
	 */
	public static String run(ProcessInfo pi, java.util.concurrent.Callable<String> legacyDoIt) throws Exception {
		CURRENT.remove();
		String result;
		try {
			result = legacyDoIt.call();
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
		return takeCurrent(pi).finish(result);
	}

	public int getAD_Client_ID() {
		return pi.getAD_Client_ID();
	}

	public int getTable_ID() {
		return pi.getTable_ID();
	}

	public String getTitle() {
		return pi.getTitle();
	}

	public ProcessInfo getProcessInfo() {
		return pi;
	}

	public int getAD_Process_ID() {
		return pi.getAD_Process_ID();
	}

	/** header id in Tab View and Consolidated View, see headerId */
	public int getRecord_ID() {
		return headerId(pi);
	}

	/** button tab table, its link column to the header tab (the id Compiere passed to the process) */
	private static final String[][] BUTTON_TABS = { { "MR_CP_TAB3", "MR_CP_TAB1_ID" }, { "DT_CP_TAB3", "MR_CP_TAB1_ID" },
			{ "MR_K_TAB3", "MR_K_TAB1_ID" }, { "DT_MR_K_TAB3", "MR_K_TAB1_ID" }, { "MR_VD_TAB3", "MR_VD_TAB1_ID" }, { "MR_PE_TAB3", "MR_PE_ID" },
			{ "MR_LF_TAB2", "MR_LF_TAB0_ID" } };

	/**
	 * Record_ID as Compiere passed it = the header id. In Consolidated View iDempiere finds the header tab as owner of the button (header id); in
	 * Tab View it finds the button tab and passes that tab's own key (e.g. MR_K_TAB3_ID), which would be read as the id of another record.
	 */
	public static int headerId(ProcessInfo pi) {
		String table = org.compiere.model.MTable.getTableName(Env.getCtx(), pi.getTable_ID());
		if (table != null) {
			for (String[] t : BUTTON_TABS) {
				if (!t[0].equalsIgnoreCase(table))
					continue;
				int id = DB.getSQLValueEx(null, "SELECT " + t[1] + " FROM " + t[0] + " WHERE " + t[0] + "_ID = ?", pi.getRecord_ID());
				if (id <= 0) // never run a button on a guessed record
					throw new AdempiereException("Header record of " + t[0] + " " + pi.getRecord_ID() + " not found.");
				return id;
			}
		}
		return pi.getRecord_ID();
	}

	public int getAD_User_ID() {
		Integer u = pi.getAD_User_ID();
		return u == null ? Env.getAD_User_ID(Env.getCtx()) : u.intValue();
	}

	/** Compiere: login org; the MR code replaces it by the user's TBL_USERS office right away */
	public int getAD_Org_ID() {
		return Env.getAD_Org_ID(Env.getCtx());
	}

	public void refreshWindow(int tabIndex) {
		refresh = true;
	}

	public void setCloseWindow() {
		close = true;
	}

	public void setWindowRecID(int id) {
		windowRecID = id;
	}

	public int getWindowRecID() {
		return windowRecID;
	}

	/**
	 * Compiere result -> iDempiere: "RtnError: x" is thrown, "StartWindowFromProcess: id" opens the window, otherwise the message is shown
	 * (closing / refreshing the calling window as Compiere asked).
	 * @param emptyTables tabs known to be empty for the opened record (no scan of their table), may be null
	 */
	public String finish(String result, String... emptyTables) {
		if (result == null)
			result = "";
		String r = result.trim();
		if (r.startsWith(RTN_ERROR))
			throw new AdempiereException(r.substring(RTN_ERROR.length()).trim());
		if (r.startsWith(START_WINDOW)) {
			int windowId = 0;
			try {
				windowId = Integer.parseInt(r.substring(START_WINDOW.length()).trim());
			} catch (NumberFormatException e) {
				// Compiere: pbl_str_showWindow returned "" for an unknown window name
			}
			if (windowId <= 0)
				throw new AdempiereException("Window not found");
			String[] first = firstTab(windowId);
			if (first == null)
				throw new AdempiereException("Window " + windowId + " has no tab");
			BillInstalmentWindow.open(pi, windowId, first[0], first[1], windowRecID, emptyTables == null ? new String[0] : emptyTables);
			if (refresh)
				ProcessWindowRefresh.refreshAllTabsAndDisplay(pi);
			return "";
		}
		if (close)
			BillInstalmentWindow.closeAfterSubmit(pi, r);
		else if (refresh)
			ProcessWindowRefresh.refreshAllTabsAndDisplay(pi);
		return r;
	}

	/** { table name, key column } of the first tab of the window */
	static String[] firstTab(int windowId) {
		try {
			Object[] row = DB.getSQLValueObjectsEx(null, "SELECT * FROM (SELECT tb.TableName, c.ColumnName FROM AD_Tab t "
					+ "JOIN AD_Table tb ON tb.AD_Table_ID = t.AD_Table_ID JOIN AD_Column c ON c.AD_Table_ID = t.AD_Table_ID AND c.IsKey = 'Y' "
					+ "WHERE t.AD_Window_ID = ? AND t.IsActive = 'Y' ORDER BY t.SeqNo) WHERE ROWNUM = 1", windowId).toArray();
			return row.length < 2 ? null : new String[] { row[0].toString(), row[1].toString() };
		} catch (Exception e) {
			log.log(Level.WARNING, "firstTab " + windowId, e);
			return null;
		}
	}
}
