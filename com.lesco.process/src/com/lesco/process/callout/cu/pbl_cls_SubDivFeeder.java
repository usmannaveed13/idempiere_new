package com.lesco.process.callout.cu;

import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_SubDivFeeder.pbl_str_callout4COR</code> (E:\lesco), AD_Column ReferenceNo of
 * cu_refno_correction (window 1000833). pbl_str_callout4COT / pbl_str_callout4NewConn belong to other windows and are not ported.
 * <p>
 * Difference: Compiere compared the text part with the SUBDIV value object (never equal) and set a text into the numeric column; here
 * both are compared as text and SUBDIV gets the number. The record is saved as in Compiere (dataSave(false)).
 */
public class pbl_cls_SubDivFeeder extends CalloutEngine {

	/** Reference no (batch-OU-consumer) changed: SUBDIV = its OU part */
	public String pbl_str_callout4COR(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		String[] str = value.toString().split("-");
		Object subDiv = mTab.getValue("SUBDIV");
		if (str.length != 3 || str[1] == null || str[1].equals("") || (subDiv != null && str[1].equals(subDiv.toString())))
			return "";
		try {
			mTab.setValue("SUBDIV", Integer.valueOf(str[1].trim()));
			mTab.dataSave(false);
		} catch (Exception e) {
			log.log(Level.WARNING, "pbl_str_callout4COR " + value, e);
		}
		return "";
	}
}
