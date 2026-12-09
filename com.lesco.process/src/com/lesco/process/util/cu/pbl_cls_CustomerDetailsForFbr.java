package com.lesco.process.util.cu;

import java.util.ArrayList;
import java.util.logging.Level;

import org.compiere.util.CLogger;

import com.lesco.process.util.cs.Cp52CustomerDetails;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_CustomerDetailsForFbr</code> (E:\lesco, 499 lines): the INSERT of the customer
 * details row (CU_NAMECONTACTS_DETAIL) for the FBR Tax Exemption window 1001087 (document type 164). Unlike the general customer details
 * loader it returns no meter rows: in Compiere the meter loop is commented out (the meter query still ran, its rows were not used).
 * <p>
 * Only PARENT_TAB (window 1001087) is reachable: the FBR copy of the panel button 1002303 is the only caller. CHILD_TAB (CU_PANEL_DETAIL)
 * is not ported, it returns an empty list and a log line.
 * <p>
 * The customer values come from the ported loader {@link Cp52CustomerDetails#loadCustomerDetails(int, int)} (same query as Compiere's
 * pbl_cls_CustomerDetail.pbl_hmp_getCustomerDetail); only its first statement (the detail row) is used. Intended differences: that
 * statement also fills OCCUPANT_CNIC and writes RURAL_URBAN as 'R' / 'U' (this class wrote the raw 0 / 1 of CUST_RURALURBAN and left
 * OCCUPANT_CNIC empty); ' in a text value is doubled. The meter statements built by that loader are dropped (they only use meter ids of
 * the CU_NAMECONTACTS_METERS sequence, no row is written).
 */
public class pbl_cls_CustomerDetailsForFbr {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_CustomerDetailsForFbr.class);

	public static int PARENT_TAB = 1;
	public static int CHILD_TAB = 2;

	/**
	 * was pbl_bln_LoadCustomerDetails: the INSERT of the customer details row; null when the customer details cannot be read (Compiere: a
	 * NullPointerException / NumberFormatException ended the panel button).
	 */
	public ArrayList<String> pbl_bln_LoadCustomerDetails(int p_int_CustID, int p_int_RecID, int p_int_TabType) {
		ArrayList<String> al_CustDetails = new ArrayList<>();
		if (p_int_TabType != PARENT_TAB) {
			log.warning("pbl_cls_CustomerDetailsForFbr: tab type " + p_int_TabType + " (CHILD_TAB / CU_PANEL_DETAIL) is not ported");
			return al_CustDetails;
		}
		try {
			ArrayList<String> all = Cp52CustomerDetails.loadCustomerDetails(p_int_CustID, p_int_RecID);
			if (all != null && !all.isEmpty())
				al_CustDetails.add(all.get(0)); // the detail row only, no meters (as in Compiere)
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + p_int_CustID, e);
			return null;
		}
		return al_CustDetails;
	}
}
