package com.lesco.process.callout.cu;

import java.util.Map;
import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.DB;

import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Port of the methods of Compiere <code>org.compiere.model.NewApplicationCallout</code> (Compiere.jar; decompiled to
 * D:\lesco_fixes\compiere_decompiled\cu_tabs\src\org\compiere\model\NewApplicationCallout.java) used by the Customer Updates windows.
 * Same method names as in AD_Column.Callout:
 * <ul>
 * <li>SetArea, SetBlock, RelationType: window 1000341 "Correction of Name/Contacts" (cu_namecontacts_correction)</li>
 * <li>SetTarif (CONNECTIONTYPE), Clear_SCC_ITCode_forTrf_change (TARIFF): cu_connectioninfo of windows 1000372 "Misc Correction" and
 * 1000383 "Tariff Correction". In the AD the TARIFF callout value has a leading space (" org.compiere.model.NewApplicationCallout...");
 * iDempiere trims it (GridTab.processCallout), so no AD change is needed.</li>
 * </ul>
 * Differences (intended): mField.refreshWindow(mTab, index) reloads the tabs of the tables the callout changed
 * (CU_Tariff_MeterChanged, MU_GENERALMETERS_R, MU_INDUSTRIALMETERS_R ...) instead of fixed indexes: since the "Bank Guarantee" tab was
 * added at seq 80 of window 1000383, Compiere's indexes 7/8/9 of SetTarif point one tab too early (Bank Guarantee, Meter Changed,
 * Removed General - Removed Industrial was not reloaded). In window 1000372 none of these tables is a tab, so nothing is reloaded there
 * (Compiere reloaded unrelated tabs). The "hide tab" branches of Compiere only printed text and are not ported.
 * <p>
 * New Connection windows 1000110 "New Connection Application" / 1000287 "New Connection Activation":
 * <ul>
 * <li>Address, CustomerName, NICNo: Compiere showed ADialog.error; here the message is the callout return value (iDempiere shows it as
 * error, the value stays as in Compiere).</li>
 * <li>SetTarif (newapplication.CONNECTIONTYPE of 1000110): same method as above. Kept as in Compiere: newapplication has no
 * CU_NAMECONTACTS_DETAIL_ID, so the method stops in its try block before TARIFF is set (nothing happens).</li>
 * <li>SetTarifActivation (newactivation.CONNECTIONTYPE), Clear_SCC_ITCode (newactivation.TARIFF).</li>
 * <li>SetArea, SetBlock, RelationType: same methods as above.</li>
 * <li>AD_Column newapplication.OTHERCHARGES names "OtherCharges": this method does not exist in Compiere.jar (checked with javap), the
 * field is not displayed (AD_Field.IsDisplayed=N). Here it is an empty method: iDempiere runs all callouts on New and logged
 * "Method not found: OtherCharges" each time (the AD is not changed).</li>
 * <li>load, AppNo, Clear_SCC_ITCode_EVS: not used by an active AD_Column of these windows, not ported.</li>
 * </ul>
 */
public class NewApplicationCallout extends CalloutEngine {

	/** tables changed by SetTarif / Clear_SCC_ITCode_forTrf_change (tabs of window 1000383) */
	private static final String[] METER_TABLES = { "CU_Tariff_MeterChanged", "MU_GENERALMETERS_R", "MU_INDUSTRIALMETERS_R" };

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

	/**
	 * cu_connectioninfo.CONNECTIONTYPE. When the new connection type differs from the customer's (TBL_MD_CUSTOMERS.CUST_CONNECTIONTYPE) the
	 * meters are marked as changed (CU_TARIFF_METERCHANGED FLAG 1 / METERCHANGED 'Y', all removed meters selected), else unmarked. Then
	 * TARIFF = the tariff with the lowest code of the type (1: trf_type 1 or 3, 2: 2 or 3, else 3), which fires
	 * Clear_SCC_ITCode_forTrf_change.
	 */
	public String SetTarif(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		int conn_type = CuCalloutUtil.pint(value); // Compiere: outside the try
		String where_Query;
		if (conn_type == 1)
			where_Query = " where trf_type=1 OR trf_type=3";
		else if (conn_type == 2)
			where_Query = " where trf_type=2 OR trf_type=3";
		else
			where_Query = " where trf_type=3";
		try {
			int ParentId = CuCalloutUtil.pint(mTab.getValue("CU_NAMECONTACTS_DETAIL_ID"));
			int Customer_ID = pbl_cls_DBChecks
					.pbl_stc_str_getIntFromSelectQuery("SELECT CUSTOMERID FROM CU_NAMECONTACTS_DETAIL WHERE cu_namecontacts_detail_id=" + ParentId);
			int old_Conn_Type = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT CUST_CONNECTIONTYPE FROM TBL_MD_CUSTOMERS WHERE cust_id=" + Customer_ID);
			markMeters(ParentId, old_Conn_Type != conn_type);
			CuCalloutUtil.refresh(WindowNo, mTab, METER_TABLES); // Compiere: refreshWindow 7, 8, 9
			Map<String, Object> row = pbl_cls_DBChecks
					.pbl_stc_map_firstRow("select trf_id from TBL_MD_TARIFFS where trf_code=(select min(trf_code) from TBL_MD_TARIFFS" + where_Query + ")");
			if (row != null && row.get("TRF_ID") != null)
				CuCalloutUtil.setTyped(mTab, "TARIFF", row.get("TRF_ID").toString()); // Compiere: rs.getString(1)
		} catch (Exception e) {
			log.log(Level.WARNING, "SetTarif", e); // Compiere: printStackTrace
		}
		return "";
	}

	/**
	 * cu_connectioninfo.TARIFF. Windows 1000383 / 1000729: the meters are marked as changed when the number of time slices of the new
	 * tariff differs from the customer's current tariff or the connection type differs from the customer's, else unmarked (see
	 * SetTarif). Other windows: only the tabs are reloaded (the Compiere branches for windows 1000287 / 1000309 only printed text).
	 */
	public String Clear_SCC_ITCode_forTrf_change(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		// Compiere: refreshWindow 9, 10 first (Removed General / Removed Industrial of window 1000383)
		CuCalloutUtil.refresh(WindowNo, mTab, "MU_GENERALMETERS_R", "MU_INDUSTRIALMETERS_R");
		int Window_ID = mTab.getAD_Window_ID();
		try {
			int tariff_id = CuCalloutUtil.pint(mTab.getValue("TARIFF"));
			int tariff_code = DB.getSQLValueEx(null, "select trf_code from TBL_MD_TARIFFS where trf_id=" + tariff_id);
			if (tariff_code < 0)
				tariff_code = 0; // no row: stays 0 as in Compiere
			if (Window_ID == 1000383 || Window_ID == 1000729) {
				int ParentId = CuCalloutUtil.pint(mTab.getValue("CU_NAMECONTACTS_DETAIL_ID"));
				int Customer_ID = pbl_cls_DBChecks
						.pbl_stc_str_getIntFromSelectQuery("SELECT CUSTOMERID FROM CU_NAMECONTACTS_DETAIL WHERE cu_namecontacts_detail_id=" + ParentId);
				int old_Conn_Type = pbl_cls_DBChecks
						.pbl_stc_str_getIntFromSelectQuery("SELECT CUST_CONNECTIONTYPE FROM TBL_MD_CUSTOMERS WHERE cust_id=" + Customer_ID);
				int new_Conn_Type = CuCalloutUtil.pint(mTab.getValue("CONNECTIONTYPE"));
				int old_tariff_code = firstInt(
						"select trf_code from TBL_MD_CUSTOMERS  inner join tbl_md_tariffs on trf_id = cust_trf_id_ref where CUST_id=" + Customer_ID, 0);
				int new_trf_ts = firstInt("select TRF_NOOFTIMESLICES from tbl_md_tariffs where TRF_CODE=" + tariff_code, 0);
				int old_trf_ts = firstInt("select TRF_NOOFTIMESLICES from tbl_md_tariffs where TRF_CODE=" + old_tariff_code, 0);
				markMeters(ParentId, !(new_trf_ts == old_trf_ts && old_Conn_Type == new_Conn_Type));
				// Compiere: refreshWindow 7 - 12
				CuCalloutUtil.refresh(WindowNo, mTab, "CU_Tariff_MeterChanged", "MU_GENERALMETERS_R", "MU_INDUSTRIALMETERS_R",
						"CU_Tariff_NoOfMeters", "MU_GeneralMeters");
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "Clear_SCC_ITCode_forTrf_change", e); // Compiere: printStackTrace
		}
		return "";
	}

	/**
	 * newactivation.CONNECTIONTYPE (window 1000287): TARIFF = the tariff with the lowest code of the connection type (1: trf_type 1 or 3,
	 * 2: 2 or 3, else 3), which fires Clear_SCC_ITCode. The Compiere "hide tab General / MDI" branches only printed text.
	 */
	public String SetTarifActivation(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		int conn_type = CuCalloutUtil.pint(value); // Compiere: outside the try
		String where_Query;
		if (conn_type == 1)
			where_Query = " where trf_type=1 OR trf_type=3";
		else if (conn_type == 2)
			where_Query = " where trf_type=2 OR trf_type=3";
		else
			where_Query = " where trf_type=3";
		try {
			Map<String, Object> row = pbl_cls_DBChecks
					.pbl_stc_map_firstRow("select trf_id from TBL_MD_TARIFFS where trf_code=(select min(trf_code) from TBL_MD_TARIFFS" + where_Query + ")");
			if (row != null && row.get("TRF_ID") != null)
				CuCalloutUtil.setTyped(mTab, "TARIFF", row.get("TRF_ID").toString()); // Compiere: rs.getString(1)
		} catch (Exception e) {
			log.log(Level.WARNING, "SetTarifActivation", e); // Compiere: printStackTrace
		}
		return "";
	}

	/**
	 * newactivation.TARIFF (window 1000287; AD also on the read-only window 1000309): SEASONALCODE and INCOMETAXCODE are cleared. Windows
	 * 1000383 / 1000729 (not configured there in the AD, kept as in Compiere): the meters are marked as changed when the number of time
	 * slices or the connection type differs from the customer's, always when the customer's old tariff code is 66, and unmarked again
	 * (plus CU_Tariff_NoOfMeters.FLAG 0) when it changed and the new tariff code is 66. The "hide tab" branches only printed text.
	 * Compiere refreshWindow 9 / 10 and 7 - 12: the tabs of the changed tables are reloaded (none of them is a tab of 1000287).
	 */
	public String Clear_SCC_ITCode(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		mTab.setValue("SEASONALCODE", null);
		mTab.setValue("INCOMETAXCODE", null);
		CuCalloutUtil.refresh(WindowNo, mTab, "MU_GENERALMETERS_R", "MU_INDUSTRIALMETERS_R");
		int Window_ID = mTab.getAD_Window_ID();
		try {
			int tariff_id = CuCalloutUtil.pint(mTab.getValue("TARIFF"));
			int tariff_code = firstInt("select trf_code from TBL_MD_TARIFFS where trf_id=" + tariff_id, 0);
			if (Window_ID == 1000383 || Window_ID == 1000729) {
				int ParentId = CuCalloutUtil.pint(mTab.getValue("CU_NAMECONTACTS_DETAIL_ID"));
				int Customer_ID = pbl_cls_DBChecks
						.pbl_stc_str_getIntFromSelectQuery("SELECT CUSTOMERID FROM CU_NAMECONTACTS_DETAIL WHERE cu_namecontacts_detail_id=" + ParentId);
				int old_Conn_Type = pbl_cls_DBChecks
						.pbl_stc_str_getIntFromSelectQuery("SELECT CUST_CONNECTIONTYPE FROM TBL_MD_CUSTOMERS WHERE cust_id=" + Customer_ID);
				int new_Conn_Type = CuCalloutUtil.pint(mTab.getValue("CONNECTIONTYPE"));
				int old_tariff_code = firstInt(
						"select trf_code from TBL_MD_CUSTOMERS  inner join tbl_md_tariffs on trf_id = cust_trf_id_ref where CUST_id=" + Customer_ID, 0);
				int new_trf_ts = firstInt("select TRF_NOOFTIMESLICES from tbl_md_tariffs where TRF_CODE=" + tariff_code, 0);
				int old_trf_ts = firstInt("select TRF_NOOFTIMESLICES from tbl_md_tariffs where TRF_CODE=" + old_tariff_code, 0);
				markMeters(ParentId, !(new_trf_ts == old_trf_ts && old_Conn_Type == new_Conn_Type));
				if (old_tariff_code == 66)
					markMeters(ParentId, true);
				if ((new_trf_ts != old_trf_ts || old_Conn_Type != new_Conn_Type) && tariff_code == 66) {
					DB.executeUpdateEx("update CU_Tariff_NoOfMeters set FLAG = 0 where CU_NAMECONTACTS_DETAIL_ID = " + ParentId + " ", null);
					markMeters(ParentId, false);
				}
				CuCalloutUtil.refresh(WindowNo, mTab, "CU_Tariff_MeterChanged", "MU_GENERALMETERS_R", "MU_INDUSTRIALMETERS_R",
						"CU_Tariff_NoOfMeters", "MU_GeneralMeters");
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "Clear_SCC_ITCode", e); // Compiere: printStackTrace
		}
		return "";
	}

	/** Name (newapplication / new_personalinfo): an empty name gives the error "Consumer Name must be given" (Compiere: ADialog.error) */
	public String CustomerName(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		if (value.toString().trim().equals(""))
			return "Consumer Name must be given";
		return "";
	}

	/** ADDRESSLINE1: an empty address gives the error "Address Line 1 must be given" (Compiere: ADialog.error) */
	public String Address(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		if (value.toString().trim().equals(""))
			return "Address Line 1 must be given";
		return "";
	}

	/** act_connectioninfo.NIC: fewer than 15 characters gives the error "INVALID LENGTH of NIC Number...." (Compiere: ADialog.error) */
	public String NICNo(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		if (value.toString().trim().length() < 15)
			return "INVALID LENGTH of NIC Number....";
		return "";
	}

	/** newapplication.OTHERCHARGES (field not displayed): no such method in Compiere, does nothing; only stops the error in the log on New */
	public String OtherCharges(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		return "";
	}

	/** Compiere: if (rs.next()) v = rs.getInt(1) - first row, NULL = 0; no row keeps the default */
	private static int firstInt(String sql, int noRow) {
		Map<String, Object> row = pbl_cls_DBChecks.pbl_stc_map_firstRow(sql);
		if (row == null || row.isEmpty())
			return noRow;
		Object o = row.values().iterator().next();
		return o instanceof Number ? ((Number) o).intValue() : 0;
	}

	/** the three updates of SetTarif / Clear_SCC_ITCode_forTrf_change (same SQL text, autocommit as in Compiere) */
	private static void markMeters(int ParentId, boolean changed) {
		if (changed) {
			DB.executeUpdateEx("update cu_tariff_meterchanged set FLAG = 1, METERCHANGED = 'Y' where CU_NAMECONTACTS_DETAIL_ID = " + ParentId + " ", null);
			DB.executeUpdateEx("update mu_generalmeters_r set selected = 'Y' where CU_NAMECONTACTS_DETAIL_ID = " + ParentId + " ", null);
			DB.executeUpdateEx("update mu_industrialmeters_r set selected = 'Y' where CU_NAMECONTACTS_DETAIL_ID = " + ParentId + " ", null);
		} else {
			DB.executeUpdateEx("update cu_tariff_meterchanged set FLAG = 0, METERCHANGED = 'N' where CU_NAMECONTACTS_DETAIL_ID = " + ParentId + " ", null);
			DB.executeUpdateEx("update mu_generalmeters_r set selected = 'N' where CU_NAMECONTACTS_DETAIL_ID = " + ParentId + " ", null);
			DB.executeUpdateEx("update mu_industrialmeters_r set selected = 'N' where CU_NAMECONTACTS_DETAIL_ID = " + ParentId + " ", null);
		}
	}
}
