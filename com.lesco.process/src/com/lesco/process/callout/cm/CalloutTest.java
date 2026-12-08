package com.lesco.process.callout.cm;

import java.util.Properties;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;

/**
 * Port of Compiere <code>org.compiere.apps.cm.CalloutTest</code> (not in E:\cm; read from the running Compiere.jar, decompiled):
 * refreshAfterFilter on MR_CP_TAB1.TEST (field not displayed). It only writes the value back into TEST.
 */
public class CalloutTest extends CalloutEngine {

	public String refreshAfterFilter(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		mTab.setValue("TEST", value);
		return "";
	}
}
