package com.lesco.process.callout.cu;

import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;

/**
 * Port of the method of Compiere <code>org.compiere.model.cls_Callout4CUPanel</code> (Compiere.jar) used by window 1000833 "Change of
 * Feeder and Transformer" (table cu_refno_correction). Same method name as in AD_Column.Callout.
 */
public class cls_Callout4CUPanel extends CalloutEngine {

	/** Feeder changed: clear the transformer (its list depends on the feeder, validation rule DT_F_ID_REF=@FEEDER@) */
	public String Callout4Feeder(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		try {
			mTab.setValue("TRANSFORMER", null);
		} catch (Exception e) {
			log.log(Level.WARNING, "Callout4Feeder", e);
		}
		return "";
	}
}
