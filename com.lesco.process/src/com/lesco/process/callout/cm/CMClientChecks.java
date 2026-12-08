package com.lesco.process.callout.cm;

import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.util.CsQueueButtons;

/**
 * Port of Compiere <code>org.compiere.apps.cm.CMClientChecks</code> (E:\cm\CMClientChecks.java), window 1000208 "MR Control Panel".
 * Only buttonManager (line 800, column MR_CP_TAB2.IsSelected) is used by the MR Control Panel; the other methods of the class belong to
 * other windows and are ported with them.
 */
public class CMClientChecks extends CalloutEngine {

	private static final CLogger LOG = CLogger.getCLogger(CMClientChecks.class);

	/**
	 * Ticked documents of the filter -> buttons of MR_CP_TAB3. Compiere saved the row first (saveAtDataChange) and then counted in the DB:
	 * no row / several statuses = all buttons off; one row of status 3 = View / Finalize / Allow Edit; 1 = Generate Pre-enter; 4 = Import
	 * Softcopy + View; 17 = Keypunch + View + Prov. Reconcile; 2, 5, 7, 58 = Keypunch + View; any one row not of status 1 = View on.
	 */
	public String buttonManager(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		return manage(WindowNo, mTab, value, "ISSELECTED", "MR_CP_TAB3");
	}

	/** shared by CMClientChecks / DTCMClientChecks.buttonManager (DT: ISSELECTED_DT, DT_CP_TAB3) */
	static String manage(int windowNo, GridTab mTab, Object value, String selectedColumn, String buttonTable) {
		return manage(windowNo, mTab, value, "mr_cp_tab2", selectedColumn, buttonTable);
	}

	/** same with another row table (Domestic Relief Control Panel: CD_CP_TAB2 / CD_CP_TAB3) */
	static String manage(int windowNo, GridTab mTab, Object value, String rowsTable, String selectedColumn, String buttonTable) {
		if (value == null)
			return "";
		try {
			Object rec = mTab.getValue("MR_CP_TAB1_ID");
			if (rec == null)
				return "";
			int recID = Integer.parseInt(rec.toString());
			// Compiere mTable.saveAtDataChange(): the counts below are read from the DB
			if (!mTab.dataSave(false)) {
				LOG.warning(mTab.getTableName() + " row not saved, buttons not updated");
				return "";
			}
			int selected = Math.max(0, DB.getSQLValueEx(null, "SELECT COUNT(" + selectedColumn + ") FROM " + rowsTable + " WHERE " + selectedColumn
					+ "='Y' AND MR_CP_TAB1_ID = ?", recID));
			int distinct = Math.max(0, DB.getSQLValueEx(null, "SELECT COUNT(DISTINCT MR_DOCS_ID_REF) FROM " + rowsTable + " WHERE " + selectedColumn
					+ "='Y' AND MR_CP_TAB1_ID = ?", recID));
			int status = Math.max(0, DB.getSQLValueEx(null, "SELECT MIN(MR_DOCS_ID_REF) FROM " + rowsTable + " WHERE " + selectedColumn
					+ "='Y' AND MR_CP_TAB1_ID = ?", recID)); // Compiere: first row of "select distinct"; one value when distinct = 1

			// GENERATE_PRE_ENTER, KEYPUNCH_MR, IMPORT_SOFTCOPY, VIEW_DETAILS, FINALIZE_MR, ALLOW_EDIT, PROV_RECONCILE
			String b;
			if (selected == 0 || distinct > 1)
				b = "NNNNNNN";
			else if (selected == 1 && status == 3)
				b = "NNNYYYN";
			else if (selected == 1 && status == 1)
				b = "YNNNNNN";
			else if (selected == 1 && status == 4)
				b = "NNYYNNN";
			else if (selected == 1 && status == 17)
				b = "NYNYNNY";
			else if (selected == 1 && (status == 2 || status == 5 || status == 7 || status == 58))
				b = "NYNYNNN";
			else
				b = "NNNNNNN";
			if (selected == 1 && status != 1)
				b = b.substring(0, 3) + "Y" + b.substring(4); // VIEW_DETAILS on
			DB.executeUpdateEx("UPDATE " + buttonTable + " SET GENERATE_PRE_ENTER = ?, KEYPUNCH_MR = ?, IMPORT_SOFTCOPY = ?, VIEW_DETAILS = ?, "
					+ "FINALIZE_MR = ?, ALLOW_EDIT = ?, PROV_RECONCILE = ? WHERE MR_CP_TAB1_ID = ?",
					new Object[] { s(b, 0), s(b, 1), s(b, 2), s(b, 3), s(b, 4), s(b, 5), s(b, 6), recID }, null);
		} catch (Exception e) {
			LOG.log(Level.SEVERE, "buttonManager", e); // Compiere: printStackTrace
		}
		// Compiere: mField.refreshWindow(mTab, 2) and (3) - reload the button tab so its read-only logic is evaluated again
		CsQueueButtons.refreshTabs(windowNo, buttonTable);
		return "";
	}

	/**
	 * Compiere hideTab (E:\cm\CMClientChecks.java line 85), MR_VD_TAB1.BILLING_CYCLE of window 1000211 "MR View Details": showed the General
	 * meter tab or the MDI tab with Compiere's own GridTab.dynamicDisplayTab. iDempiere has no such call: UI removed - both tabs stay, the one
	 * of the other type is simply empty (only one of them gets rows).
	 */
	public String hideTab(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		return "";
	}

	/**
	 * Compiere showExcpOnlyMgr (line 1047), MR_VD_TAB3.SHOW_EXCEPTIONS_ONLY: save the tick and reload the meter tabs, whose WhereClause shows
	 * only the rows with exceptions while it is ticked.
	 */
	public String showExcpOnlyMgr(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		try {
			if (!mTab.dataSave(false)) {
				LOG.warning(mTab.getTableName() + " row not saved");
				return "";
			}
		} catch (Exception e) {
			LOG.log(Level.WARNING, "showExcpOnlyMgr", e);
			return "";
		}
		// MR View Details (MR_VD_TAB3) and MR Keypunch (MR_K_TAB3): only the tables of the current window exist there
		CsQueueButtons.refreshTabs(WindowNo, "MR_VD_TAB2");
		CsQueueButtons.refreshTabs(WindowNo, "MR_MDI_VD_TAB4");
		CsQueueButtons.refreshTabs(WindowNo, "MR_K_TAB2");
		CsQueueButtons.refreshTabs(WindowNo, "MR_MDI_K_TAB4");
		return "";
	}

	private static String s(String b, int i) {
		return String.valueOf(b.charAt(i));
	}
}
