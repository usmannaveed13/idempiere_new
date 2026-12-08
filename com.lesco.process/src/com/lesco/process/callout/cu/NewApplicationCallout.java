package com.lesco.process.callout.cu;

import java.util.Properties;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;

/**
 * Port of the methods of Compiere <code>org.compiere.model.NewApplicationCallout</code> (Compiere.jar) used by window 1000341
 * "Correction of Name/Contacts" (table cu_namecontacts_correction). Same method names as in AD_Column.Callout.
 */
public class NewApplicationCallout extends CalloutEngine {

	/** City changed: clear Area (AD_Column City) */
	public String SetArea(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		mTab.setValue("AREA", null);
		return "";
	}

	/** Area changed: clear Block (AD_Column AREA) */
	public String SetBlock(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		mTab.setValue("BLOCK", null);
		return "";
	}

	/** Relation type cleared: clear the relation name (AD_Column RELATIONTYPE) */
	public String RelationType(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null || value.toString().trim().equals(""))
			mTab.setValue("RELATIONNAME", "");
		return "";
	}
}
