package com.lesco.process.util.cu.cmf;

import java.util.Properties;

import org.adempiere.util.IProcessUI;
import org.adempiere.webui.apps.AbstractProcessDialog;
import org.compiere.model.MTable;
import org.compiere.process.ProcessInfo;
import org.compiere.util.DB;
import org.compiere.util.Env;

/**
 * Helper of the FBR Tax Exemption port (window 1001087): finds the CU_NAMECONTACTS_DETAIL_ID a button belongs to.
 * <p>
 * In Compiere the Record_ID of these buttons was used directly as CU_NAMECONTACTS_DETAIL_ID. In iDempiere the Record_ID is the key of
 * the tab the button is on: FBR_PANEL_BUTTONS (key FBR_PANEL_BUTTONS_ID) and FBR_ADD_NEWTXT (key FBR_ADD_NEWTXT_ID) are mapped through
 * their CU_NAMECONTACTS_DETAIL_ID column. FBR_SUBMIT_BUTTONS has two key columns in the Application Dictionary (FBR_SUBMIT_BUTTONS_ID and
 * CU_NAMECONTACTS_DETAIL_ID), so iDempiere may give no Record_ID at all: then the CU_NAMECONTACTS_DETAIL_ID of the window context (the
 * parent tab) is used.
 */
public final class CmfWindowContext {

	private CmfWindowContext() {
	}

	/**
	 * @param pi        process info of the button (window number of the web dialog)
	 * @param ctx       process context
	 * @param tableId   AD_Table_ID of the button's tab
	 * @param recId     Record_ID of the button
	 * @param tableKeys pairs of buttons table name and its key column, e.g. "FBR_PANEL_BUTTONS", "FBR_PANEL_BUTTONS_ID"
	 * @return CU_NAMECONTACTS_DETAIL_ID, or recId when nothing else is found
	 */
	public static int detailId(ProcessInfo pi, Properties ctx, int tableId, int recId, String... tableKeys) {
		String tableName = tableId > 0 ? MTable.getTableName(ctx, tableId) : null;
		if (tableName != null && recId > 0) {
			for (int i = 0; i + 1 < tableKeys.length; i += 2) {
				if (tableName.equalsIgnoreCase(tableKeys[i])) {
					int id = DB.getSQLValue(null,
							"SELECT CU_NAMECONTACTS_DETAIL_ID FROM " + tableKeys[i] + " WHERE " + tableKeys[i + 1] + "=?", recId);
					if (id > 0)
						return id;
				}
			}
		}
		if (recId <= 0) {
			int fromWindow = windowValue(pi, ctx, "CU_NAMECONTACTS_DETAIL_ID");
			if (fromWindow > 0)
				return fromWindow;
		}
		return recId;
	}

	/** integer value of the window context of the dialog that started the process; 0 when there is none */
	public static int windowValue(ProcessInfo pi, Properties ctx, String column) {
		IProcessUI ui = pi == null ? null : pi.getProcessUI();
		if (!(ui instanceof AbstractProcessDialog))
			return 0;
		int windowNo = ((AbstractProcessDialog) ui).getWindowNo();
		int v = Env.getContextAsInt(ctx, windowNo, column);
		if (v <= 0 && ctx != Env.getCtx())
			v = Env.getContextAsInt(Env.getCtx(), windowNo, column);
		return v;
	}
}
