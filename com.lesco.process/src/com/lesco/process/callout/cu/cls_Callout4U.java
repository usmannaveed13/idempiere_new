package com.lesco.process.callout.cu;

import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.CLogger;

import com.lesco.process.util.CsQueueButtons;
import com.lesco.process.util.cu.CuQueueButtons;

/**
 * Port of Compiere <code>org.compiere.model.cls_Callout4U</code> (only in Compiere.jar; decompiled). Only
 * pbl_str_callout4CUQUEUE_Select is ported: column CUQUEUE.SELECTED of the Customer Updates Queue (window 1000304). The other methods
 * of the class belong to other windows and are ported with them.
 */
public class cls_Callout4U extends CalloutEngine {

	private static final CLogger LOG = CLogger.getCLogger(cls_Callout4U.class);

	/**
	 * Ticked queue rows -&gt; SELECTEDRECORDS / SELECTION_CODE of the Buttons tab (see {@link CuQueueButtons#update(int)}), then the
	 * Buttons tab is reloaded so the read-only logic of the buttons is evaluated again (Compiere: mField.refreshWindow(mTab, 3)).
	 * iDempiere: the row is saved first, because the selection is counted in the DB (as in the MR Control Panel callout).
	 */
	public String pbl_str_callout4CUQUEUE_Select(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		int filterId = 0;
		try {
			filterId = Integer.parseInt(String.valueOf(mTab.getValue("CUQUEUE_FILTER_ID")));
		} catch (Exception e) {
			LOG.log(Level.WARNING, "CUQUEUE_FILTER_ID", e); // Compiere: printStackTrace
		}
		if (filterId <= 0)
			return "";
		try {
			if (!mTab.dataSave(false)) {
				LOG.warning("CUQUEUE row not saved, buttons not updated");
				return "";
			}
			CuQueueButtons.update(filterId);
		} catch (Exception e) {
			LOG.log(Level.SEVERE, "pbl_str_callout4CUQUEUE_Select", e); // Compiere: printStackTrace
		}
		CsQueueButtons.refreshTabs(WindowNo, CuQueueButtons.TABLE_BUTTONS);
		return "";
	}
}
