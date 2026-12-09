package com.lesco.process.callout.cu;

import java.util.Properties;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;

/**
 * Port of Compiere <code>org.compiere.lesco.EdGovCallouts</code> (E:\lesco\EdGovCallouts.java), AD_Column ELECTRICITYDUTY of
 * CU_CHNGED_CORRECT (window 1000825, tab ED_Changed_Correction). Same method name as in AD_Column.Callout.
 */
public class EdGovCallouts extends CalloutEngine {

	/**
	 * Electricity duty "0" / "1" or empty: clear GOVTDEPARTMENTCODE. Kept as in Compiere: a null value is not handled (Compiere called
	 * value.equals first and failed with a NullPointerException, so the code was not cleared); here the callout just ends.
	 */
	public String makeGovDeptCodeFieldEmpty(Properties envoirnment, int currentWindowNumber, GridTab currentTab, GridField currentField,
			Object valueOfField) {
		if (valueOfField == null)
			return "";
		if (valueOfField.equals("0") || valueOfField.equals("1") || valueOfField.toString().trim().equals("")) {
			CuCalloutUtil.setTyped(currentTab, "GOVTDEPARTMENTCODE", ""); // Compiere: setValue(.., "") = cleared
			return "";
		}
		return "";
	}
}
