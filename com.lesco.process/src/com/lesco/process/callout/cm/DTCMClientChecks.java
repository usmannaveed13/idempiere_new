package com.lesco.process.callout.cm;

import java.util.Properties;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;

/**
 * Port of Compiere <code>org.compiere.apps.cm.DTCMClientChecks</code> (E:\cm\DTCMClientChecks.java), window 1001179 "DT MR Control Panel":
 * buttonManager on MR_CP_TAB2.ISSELECTED_DT, same rule as {@link CMClientChecks#buttonManager} with button row DT_CP_TAB3.
 */
public class DTCMClientChecks extends CalloutEngine {

	public String buttonManager(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		return CMClientChecks.manage(WindowNo, mTab, value, "ISSELECTED_DT", "DT_CP_TAB3");
	}
}
