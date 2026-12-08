package com.lesco.process.callout.cm;

import java.util.Properties;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;

/**
 * Port of Compiere <code>org.compiere.apps.cm.CDClientChecks</code> (E:\cm\CDClientChecks.java), "Domestic Relief Control Panel".
 * Only buttonManager (line 716, column CD_CP_TAB2.IsSelected) is registered in the AD; it has the same rules as
 * {@link CMClientChecks#buttonManager} on CD_CP_TAB2 / CD_CP_TAB3. iDempiere: the row is saved first (the counts are read from the DB).
 */
public class CDClientChecks extends CalloutEngine {

	public String buttonManager(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		return CMClientChecks.manage(WindowNo, mTab, value, "CD_CP_TAB2", "ISSELECTED", "CD_CP_TAB3");
	}
}
