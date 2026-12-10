package com.lesco.process.callout.cu;

import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.DB;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_SubDivFeeder.pbl_str_callout4COR</code> (E:\lesco), AD_Column ReferenceNo of
 * cu_refno_correction (window 1000833), and of pbl_str_callout4NewConn, AD_Column newactivation.ReferenceNo (window 1000287 "New
 * Connection Activation"). pbl_str_callout4COT belongs to other windows and is not ported.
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

	/**
	 * newactivation.ReferenceNo (window 1000287): the general and industrial meters of the activation get the OU part of the reference no
	 * and lose their feeder / transformer (same SQL as Compiere, autocommit); then the meter tabs are reloaded (Compiere refreshWindow 8 / 9
	 * = generalmeters / industrialmeters).
	 * <p>
	 * Kept as in Compiere: the text part is compared with the SUBDIV value object (a number, so never equal): the update runs on every
	 * valid change. NEWACTIVATION_ID is read outside the try (an empty id ends the callout with an error, as in Compiere).
	 */
	public String pbl_str_callout4NewConn(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		String[] str = value.toString().split("-");
		int int_ParentId = CuCalloutUtil.pint(mTab.getValue("NEWACTIVATION_ID"));
		if (str.length != 3 || str[1] == null || str[1].equals("") || str[1].equals(mTab.getValue("SUBDIV")))
			return "";
		try {
			// a non-number OU made Compiere's SQL fail (caught); parsed here first so no text reaches the SQL
			int ou = Integer.parseInt(str[1].trim());
			DB.executeUpdateEx("update generalmeters set feeder = '',disttransformer='', ou_id =  " + ou + " WHERE newactivation_id="
					+ int_ParentId + "", null);
			DB.executeUpdateEx("update industrialmeters set feeder = '',disttransformer='', ou_id =  " + ou + " WHERE newactivation_id="
					+ int_ParentId + "", null);
		} catch (Exception e) {
			log.log(Level.WARNING, "pbl_str_callout4NewConn " + value, e); // Compiere: printStackTrace
		}
		CuCalloutUtil.refresh(WindowNo, mTab, "generalmeters", "industrialmeters");
		return "";
	}
}
