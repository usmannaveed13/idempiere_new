package com.lesco.process.callout.cu;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.util.CsQueueButtons;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.CuQueueButtons;
import com.lesco.process.util.cu.FinalizedButtons;
import com.lesco.process.util.cu.SecurityQueueButtons;
import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Port of Compiere <code>org.compiere.model.cls_Callout4U</code> (only in Compiere.jar; decompiled to
 * D:\lesco_fixes\compiere_decompiled\cu_tabs\src\org\compiere\model\cls_Callout4U.java). Ported methods:
 * <ul>
 * <li>pbl_str_callout4CUQUEUE_Select: CUQUEUE.SELECTED of the Customer Updates Queue (window 1000304)</li>
 * <li>pbl_str_callout4SecurityUpdate: CSU_QUEUE.SELECTED of the Customer Security Update Queue (window 1001153)</li>
 * <li>pbl_str_Finalized_CU: FINALIZED_DETAIL.SELECTED of window 1000329 "Finalized Customer Updates"</li>
 * <li>pbl_str_callout4StrtLight, pbl_str_callout4StrtLightNR, pbl_str_Wattage: tab "Street Light Fixtures" (CU_Tariff_StreetLight) of
 * window 1000383 "Tariff Correction"</li>
 * <li>New Connection Application (window 1000110): pbl_str_callout4CusAttr_Application (newapplication.CUSTOMERTYPE)</li>
 * <li>New Connection Activation (window 1000287): pbl_str_callout4CusAttr, pbl_str_callout4SCCode (newactivation),
 * pbl_str_callout4cACapSec / pbl_str_callout4DwnPmt / pbl_str_callout4AmntPrIntalment (act_capitalcost; the cls_Callout4U versions use
 * TOTALCAPITALCOST / DOWNPAYMENT / INSTALLMENT / AMOUNTPERINSTALLMENT / TOTALSECURITY, not the _CC columns of
 * pbl_cls_SelectTabCallouts, so they are ported here and not delegated), pbl_str_calloutMerters_ctaM (act_noofmeters),
 * pbl_str_callout4tOCharges (act_othercharges), refreshTOC (othercharges), pbl_str_callout4StLightOR (act_streetlightcategory),
 * pbl_str_MeterRange4General (generalmeters), pbl_str_callout4MeterRange / pbl_str_callout4IndMtrFSMisCombo /
 * pbl_str_callout4IndMtrFSMkCombo (industrialmeters); the street light methods above are also used by streetlightfixtures.</li>
 * </ul>
 * Not ported (no active AD_Column of these windows): pbl_str_calloutMerters,
 * pbl_str_hideTab4StrtLight. System.out output is removed; values are written with the class the grid holds for the column
 * (BigDecimal / Integer). Compiere DB.getNextID(ctx, "&lt;table&gt;") -&gt; Oracle sequence &lt;TABLE&gt;_SEQ (CsSequence.nextId); refreshWindow(index)
 * -&gt; reload of the tab of the changed table (CuCalloutUtil.refresh); updates run in autocommit as in Compiere.
 */
public class cls_Callout4U extends CalloutEngine {

	private static final CLogger LOG = CLogger.getCLogger(cls_Callout4U.class);

	/**
	 * Ticked queue rows -&gt; SELECTEDRECORDS / SELECTION_CODE of the Buttons tab (see {@link CuQueueButtons#update(int)}), then the
	 * Buttons tab is reloaded so the read-only logic of the buttons is evaluated again (Compiere: mField.refreshWindow(mTab, 3)).
	 * iDempiere: the row is saved first, because the selection is counted in the DB (as in the MR Control Panel callout).
	 */
	public String pbl_str_callout4CUQUEUE_Select(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		int filterId = 0;
		try {
			filterId = Integer.parseInt(String.valueOf(mTab.getValue("CUQUEUE_FILTER_ID")));
		} catch (Exception e) {
			LOG.log(Level.WARNING, "CUQUEUE_FILTER_ID", e); // Compiere: printStackTrace
		}
		if (filterId <= 0)
			return "";
		try {
			if (!mTab.dataSave(false)) {
				LOG.warning("CUQUEUE row not saved, buttons not updated");
				return "";
			}
			CuQueueButtons.update(filterId);
		} catch (Exception e) {
			LOG.log(Level.SEVERE, "pbl_str_callout4CUQUEUE_Select", e); // Compiere: printStackTrace
		}
		CsQueueButtons.refreshTabs(WindowNo, CuQueueButtons.TABLE_BUTTONS);
		return "";
	}

	/**
	 * CSU_QUEUE.SELECTED of window 1001153 "Customer Security Update Queue": ticked rows -&gt; SELECTEDRECORDS / SELECTION_CODE of
	 * SUQ_QUEUE_BUTTONS (see {@link SecurityQueueButtons#update(int)}), then the Buttons tab is reloaded (Compiere: refreshWindow(mTab, 2)).
	 * iDempiere: the row is saved first, because the selection is counted in the DB.
	 */
	public String pbl_str_callout4SecurityUpdate(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		int filterId = 0;
		try {
			filterId = Integer.parseInt(String.valueOf(mTab.getValue("CUQUEUE_FILTER_ID")));
		} catch (Exception e) {
			LOG.log(Level.WARNING, "CUQUEUE_FILTER_ID", e); // Compiere: printStackTrace
		}
		if (filterId <= 0)
			return "";
		try {
			if (!mTab.dataSave(false)) {
				LOG.warning("CSU_QUEUE row not saved, buttons not updated");
				return "";
			}
			SecurityQueueButtons.update(filterId);
		} catch (Exception e) {
			LOG.log(Level.SEVERE, "pbl_str_callout4SecurityUpdate", e); // Compiere: printStackTrace
		}
		CsQueueButtons.refreshTabs(WindowNo, SecurityQueueButtons.TABLE_BUTTONS);
		return "";
	}

	/**
	 * FINALIZED_DETAIL.SELECTED of window 1000329 "Finalized Customer Updates": exactly one ticked row -&gt; its UPDATETYPE / STATUS and
	 * NO_OF_REC = 1 on the Buttons tab, else '' / '' / 0 (see {@link FinalizedButtons#update(int)}); then the Buttons tab is reloaded so the
	 * read-only logic of Re-Open / View Details is evaluated again (Compiere: refreshWindow(mTab, 2)). iDempiere: the row is saved first,
	 * because the selection is counted in the DB.
	 */
	public String pbl_str_Finalized_CU(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		int filterId = 0;
		try {
			filterId = Integer.parseInt(String.valueOf(mTab.getValue("FINALIZED_FILTER_ID")));
		} catch (Exception e) {
			LOG.log(Level.WARNING, "FINALIZED_FILTER_ID", e); // Compiere: uncaught
		}
		if (filterId <= 0 || mTab.getValue("UPDATETYPE") == null || mTab.getValue("Status") == null)
			return "";
		try {
			if (!mTab.dataSave(false)) {
				LOG.warning("FINALIZED_DETAIL row not saved, buttons not updated");
				return "";
			}
			FinalizedButtons.update(filterId);
		} catch (Exception e) {
			LOG.log(Level.SEVERE, "pbl_str_Finalized_CU", e); // Compiere: printStackTrace
		}
		CsQueueButtons.refreshTabs(WindowNo, FinalizedButtons.TABLE_BUTTONS);
		return "";
	}

	/**
	 * CU_Tariff_StreetLight.WAPDABULB / LOCALBODYBULB / LOCALBODYTUBE / LOCALBODYLAMP / REMARKS: TOTALWATTAGE (kW) = watt of the WATTAGE
	 * category (tbl_md_wattagecategory) x (sum of the four counts) / 1000 (whole number division).
	 * <p>
	 * Kept as in Compiere: the new total in WATT is compared with the stored total in kW, so the value is (re)written almost always; that
	 * fires pbl_str_callout4StrtLightNR (callout of TOTALWATTAGE).
	 */
	public String pbl_str_callout4StrtLight(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		int int_CRID = mTab.getCurrentRow();
		Object obj = mTab.getValue(int_CRID, "WATTAGE");
		if (obj == null)
			return "";
		int int_tw = 0;
		int int_w = 0;
		int int_wb = 0;
		int int_lb = 0;
		int int_lt = 0;
		int int_ll = 0;
		int int_twn = 0;
		// Compiere: Integer.parseInt outside the try (a bad value ended the callout with an error)
		int_w = CuCalloutUtil.pint(obj);
		obj = mTab.getValue(int_CRID, "WAPDABULB");
		if (obj != null)
			int_wb = CuCalloutUtil.pint(obj);
		obj = mTab.getValue(int_CRID, "LOCALBODYBULB");
		if (obj != null)
			int_lb = CuCalloutUtil.pint(obj);
		obj = mTab.getValue(int_CRID, "LOCALBODYTUBE");
		if (obj != null)
			int_lt = CuCalloutUtil.pint(obj);
		obj = mTab.getValue(int_CRID, "LOCALBODYLAMP");
		if (obj != null)
			int_ll = CuCalloutUtil.pint(obj);
		// Compiere also read NEWACTIVATION_ID (not a column of this table, never used)
		obj = mTab.getValue(int_CRID, "TOTALWATTAGE");
		if (obj != null)
			int_tw = CuCalloutUtil.pint(obj);
		try {
			// while (rs.next()) int_w = WC_WATTAGE: no row keeps the category id as the watt value (as in Compiere)
			java.util.Map<String, Object> row = com.lesco.process.util.cu.pbl_cls_DBChecks
					.pbl_stc_map_firstRow("SELECT WC_WATTAGE FROM tbl_md_wattagecategory WHERE Wc_id=" + int_w);
			if (row != null)
				int_w = com.lesco.process.util.cu.pbl_cls_DBChecks.getInt(row, "WC_WATTAGE");
			if ((int_twn = int_w * int_wb + int_w * int_lb + int_w * int_lt + int_w * int_ll) != int_tw)
				CuCalloutUtil.setTyped(mTab, "TOTALWATTAGE", int_twn / 1000);
		} catch (Exception e) {
			LOG.log(Level.WARNING, "pbl_str_callout4StrtLight", e); // Compiere: println
		}
		return "";
	}

	/**
	 * CU_Tariff_StreetLight.TOTALWATTAGE: when the total of the LAST row is not 0 and there are fewer than 15 rows, the row is saved and a
	 * new row with WATTAGE 1 is added and saved (the next fixture line).
	 * <p>
	 * iDempiere: dataNew / dataSave run inside the callout as in Compiere; CU_NAMECONTACTS_DETAIL_ID of the new row comes from the column
	 * default / window context as in Compiere (needs a test in the real window).
	 */
	public String pbl_str_callout4StrtLightNR(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return ""; // Compiere printed value.toString() first: NullPointerException
		int int_tw = CuCalloutUtil.pint(value);
		int int_rc = mTab.getRowCount();
		int int_cr = mTab.getCurrentRow();
		try {
			if (int_cr == int_rc - 1 && int_rc < 15 && int_tw != 0) {
				mTab.dataSave(false);
				mTab.dataNew(false);
				CuCalloutUtil.setTyped(mTab, "WATTAGE", "1");
				mTab.dataSave(false);
				return "";
			}
		} catch (Exception e) {
			LOG.log(Level.WARNING, "pbl_str_callout4StrtLightNR", e); // Compiere: println
		}
		return "";
	}

	/**
	 * CU_Tariff_StreetLight.WATTAGE: nothing when all four counts are 0; otherwise the row is saved and the counts that do not fit the
	 * wattage category are cleared: WAPDABULB and LOCALBODYBULB for 5,6,7,9,10,12; LOCALBODYTUBE for 2-12; LOCALBODYLAMP for 1,2,3,4,8.
	 */
	public String pbl_str_Wattage(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		try {
			if (mTab.getValue("WAPDABULB").toString().equals("0") && mTab.getValue("LOCALBODYBULB").toString().equals("0")
					&& mTab.getValue("LOCALBODYTUBE").toString().equals("0") && mTab.getValue("LOCALBODYLAMP").toString().equals("0"))
				return "";
		} catch (Exception e) {
			LOG.log(Level.FINE, "pbl_str_Wattage", e); // Compiere: printStackTrace (an empty count) and go on
		}
		mTab.dataSave(false);
		String wattage = value.toString();
		if (wattage.trim().equals(""))
			return "";
		boolean bulb = wattage.equals("5") || wattage.equals("6") || wattage.equals("7") || wattage.equals("9") || wattage.equals("10")
				|| wattage.equals("12");
		if (bulb)
			clearCount(mTab, "WAPDABULB");
		if (bulb)
			clearCount(mTab, "LOCALBODYBULB");
		if (wattage.equals("2") || wattage.equals("3") || wattage.equals("4") || wattage.equals("5") || wattage.equals("6")
				|| wattage.equals("7") || wattage.equals("8") || wattage.equals("9") || wattage.equals("10") || wattage.equals("11")
				|| wattage.equals("12"))
			clearCount(mTab, "LOCALBODYTUBE");
		if (wattage.equals("1") || wattage.equals("2") || wattage.equals("3") || wattage.equals("4") || wattage.equals("8"))
			clearCount(mTab, "LOCALBODYLAMP");
		return "";
	}

	// =====================================================================================================================
	// New Connection Application (window 1000110) / New Connection Activation (window 1000287)
	// =====================================================================================================================

	/**
	 * newactivation.CUSTOMERTYPE (window 1000287): when the activation has no cus_attributes row of this customer type, its rows are
	 * deleted and one row per attribute of the type (TBL_MD_CUSTOMERTYPESATTRIBUTES) is inserted; then the tab "Customer Attributes"
	 * (cus_attributes, Compiere refreshWindow 1) is reloaded. Ids: Oracle sequence CUS_ATTRIBUTES_SEQ (Compiere DB.getNextID).
	 */
	public String pbl_str_callout4CusAttr(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		cusAttr(p_int_WindowNo, p_grdTab_mTab, p_obj_value, "cus_attributes", "NEWACTIVATION_ID", "CUS_ATTRIBUTES_SEQ");
		return "";
	}

	/**
	 * newapplication.CUSTOMERTYPE (window 1000110): same as {@link #pbl_str_callout4CusAttr} for new_cus_attributes / NEWAPPLICATION_ID
	 * (Oracle sequence NEW_CUS_ATTRIBUTES_SEQ).
	 */
	public String pbl_str_callout4CusAttr_Application(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		cusAttr(p_int_WindowNo, p_grdTab_mTab, p_obj_value, "new_cus_attributes", "NEWAPPLICATION_ID", "NEW_CUS_ATTRIBUTES_SEQ");
		return "";
	}

	/**
	 * The common body of the two CusAttr callouts (same SQL text as Compiere with the table / key column of each). Compiere also read
	 * TBL_MD_CUSTOMERATTRIBUTEVALUE.cav_id per attribute and never used it: that query is left out.
	 */
	private static void cusAttr(int windowNo, GridTab mTab, Object value, String table, String keyColumn, String seq) {
		try {
			String nAId = mTab.getValue(keyColumn).toString();
			String type = CuCalloutUtil.sqlVal(value);
			int count = DB.getSQLValueEx(null, "select count(*) from " + table + " where customerType=" + type + " and " + keyColumn + "=" + nAId);
			if (count > 0)
				return; // Compiere: return without refresh
			DB.executeUpdateEx("delete from " + table + " where " + keyColumn + "=" + nAId, null);
			List<Integer> attributes = new ArrayList<>();
			PreparedStatement ps = null;
			ResultSet rs = null;
			try {
				ps = DB.prepareStatement("select CTA_ID from TBL_MD_CUSTOMERTYPESATTRIBUTES where CTA_Parent_Ref=" + type, null);
				rs = ps.executeQuery();
				while (rs.next())
					attributes.add(rs.getInt(1));
			} finally {
				DB.close(rs, ps);
			}
			for (int aId : attributes) {
				int id = CsSequence.nextId(seq);
				DB.executeUpdateEx("insert into " + table + "(AD_Client_ID,AD_Org_ID,isActive,Created,CreatedBy,Updated,UpdatedBy," + table
						+ "_id,Attribute,CUSTOMERTYPE," + keyColumn + ") values(0,0,'Y',sysdate,100,sysdate,100," + id + "," + aId + "," + type + ","
						+ nAId + ")", null);
			}
		} catch (Exception e) {
			LOG.log(Level.WARNING, "CusAttr " + table, e); // Compiere: println
		}
		CuCalloutUtil.refresh(windowNo, mTab, table); // Compiere: refreshWindow 1
	}

	/**
	 * industrialmeters.LOCATION / METERNO / METERRANGE / MULTIPLYFACTOR / Manufacturer: on the KWH meter (METERTYPE 1) of a combo set the
	 * row is saved and METERNO, LOCATION, Manufacturer, METERCODE, MULTIPLYFACTOR are copied to the other meters of the set (METERTYPE &gt;
	 * '1'), METERRANGE to the KVARH meter (METERTYPE '2'); then the tab is reloaded (current row kept).
	 */
	public String pbl_str_callout4IndMtrFSMkCombo(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		Object meterType = p_grdTab_mTab.getValue("METERTYPE");
		Object isCombo = p_grdTab_mTab.getValue("ISCOMBO");
		if (meterType == null || isCombo == null)
			return ""; // Compiere: getValue(..).toString() NullPointerException
		if (meterType.toString().equals("1") && isCombo.toString().equals("true")) {
			p_grdTab_mTab.dataSave(false);
			int int_setno = CuCalloutUtil.pint(p_grdTab_mTab.getValue("SETNO")); // Compiere: outside the try
			try {
				int int_nAId = CuCalloutUtil.pint(p_grdTab_mTab.getValue("NEWACTIVATION_ID"));
				String where = " WHERE SETNO=" + int_setno + " AND newactivation_id=" + int_nAId + " AND METERTYPE>'1'";
				DB.executeUpdateEx("UPDATE industrialmeters SET METERNO=" + pvt_MakeQueryValue(p_grdTab_mTab.getValue("METERNO")) + where, null);
				DB.executeUpdateEx("UPDATE industrialmeters SET LOCATION=" + pvt_MakeQueryValue(p_grdTab_mTab.getValue("LOCATION")) + where, null);
				DB.executeUpdateEx("UPDATE industrialmeters SET Manufacturer=" + pvt_MakeQueryValue(p_grdTab_mTab.getValue("Manufacturer")) + where,
						null);
				DB.executeUpdateEx("UPDATE industrialmeters SET METERCODE=" + pvt_MakeQueryValue(p_grdTab_mTab.getValue("METERCODE")) + where, null);
				DB.executeUpdateEx("UPDATE industrialmeters SET MULTIPLYFACTOR=" + pvt_MakeQueryValue(p_grdTab_mTab.getValue("MULTIPLYFACTOR")) + where,
						null);
				DB.executeUpdateEx("UPDATE industrialmeters SET METERRANGE=" + pvt_MakeQueryValue(p_grdTab_mTab.getValue("METERRANGE")) + " WHERE SETNO="
						+ int_setno + " AND newactivation_id=" + int_nAId + " AND METERTYPE='2'", null);
				p_grdTab_mTab.dataRefreshAll(true, true);
			} catch (Exception e) {
				LOG.log(Level.WARNING, "pbl_str_callout4IndMtrFSMkCombo", e); // Compiere: printStackTrace
			}
		}
		return "";
	}

	/**
	 * industrialmeters.ISCOMBO: ticked on the KWH meter (METERTYPE 1) the row is saved and its values are copied to the other meters of the
	 * set (as pbl_str_callout4IndMtrFSMkCombo, but Compiere concatenated the raw values here); then ISCOMBO of the other meters of the set
	 * is set to 'Y' (ticked) / 'N' (un-ticked) and the tab is reloaded (current row kept).
	 * <p>
	 * Difference: the values are written with {@link CuCalloutUtil#sqlVal(Object)} (text quoted) - Compiere's raw text failed for a meter
	 * no. that is not a number and dropped leading zeros.
	 */
	public String pbl_str_callout4IndMtrFSMisCombo(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object isCombo = p_grdTab_mTab.getValue("ISCOMBO");
		if (isCombo == null)
			return ""; // Compiere: getValue(..).toString() NullPointerException
		if (isCombo.toString().equals("true")) {
			Object meterType = p_grdTab_mTab.getValue("METERTYPE");
			if (meterType == null)
				return ""; // Compiere: NullPointerException
			if (meterType.toString().equals("1")) {
				p_grdTab_mTab.dataSave(false);
				int int_setno = CuCalloutUtil.pint(p_grdTab_mTab.getValue("SETNO")); // Compiere: outside the try
				int int_nAId = CuCalloutUtil.pint(p_grdTab_mTab.getValue("NEWACTIVATION_ID"));
				try {
					String where = " WHERE SETNO=" + int_setno + " AND newactivation_id=" + int_nAId + " AND METERTYPE>'1'";
					DB.executeUpdateEx("UPDATE industrialmeters SET METERNO=" + CuCalloutUtil.sqlVal(p_grdTab_mTab.getValue("METERNO")) + where, null);
					DB.executeUpdateEx("UPDATE industrialmeters SET LOCATION=" + CuCalloutUtil.sqlVal(p_grdTab_mTab.getValue("LOCATION")) + where, null);
					DB.executeUpdateEx("UPDATE industrialmeters SET Manufacturer=" + CuCalloutUtil.sqlVal(p_grdTab_mTab.getValue("Manufacturer")) + where,
							null);
					DB.executeUpdateEx("UPDATE industrialmeters SET METERCODE=" + CuCalloutUtil.sqlVal(p_grdTab_mTab.getValue("METERCODE")) + where, null);
					DB.executeUpdateEx(
							"UPDATE industrialmeters SET MULTIPLYFACTOR=" + CuCalloutUtil.sqlVal(p_grdTab_mTab.getValue("MULTIPLYFACTOR")) + where, null);
					DB.executeUpdateEx("UPDATE industrialmeters SET METERRANGE=" + CuCalloutUtil.sqlVal(p_grdTab_mTab.getValue("METERRANGE"))
							+ " WHERE SETNO=" + int_setno + " AND newactivation_id=" + int_nAId + " AND METERTYPE='2'", null);
					p_grdTab_mTab.dataRefreshAll(true, true);
				} catch (Exception e) {
					LOG.log(Level.WARNING, "pbl_str_callout4IndMtrFSMisCombo copy", e); // Compiere: printStackTrace
				}
			}
			setCombo(p_grdTab_mTab, "Y");
		} else {
			setCombo(p_grdTab_mTab, "N");
		}
		return "";
	}

	/** ISCOMBO of the other meters of the set (Compiere: SETNO / NEWACTIVATION_ID parsed outside the try) */
	private static void setCombo(GridTab mTab, String yn) {
		mTab.dataSave(false);
		int int_setno = CuCalloutUtil.pint(mTab.getValue("SETNO"));
		int int_nAId = CuCalloutUtil.pint(mTab.getValue("NEWACTIVATION_ID"));
		try {
			DB.executeUpdateEx("UPDATE industrialmeters SET Iscombo='" + yn + "' WHERE SETNO=" + int_setno + " AND newactivation_id=" + int_nAId
					+ " AND METERTYPE>'1'", null);
			mTab.dataRefreshAll(true, true);
		} catch (Exception e) {
			LOG.log(Level.WARNING, "pbl_str_callout4IndMtrFSMisCombo", e); // Compiere: println
		}
	}

	/** newactivation.ELECTRICITYDUTY: GOVTDEPARTMENTCODE is cleared (Compiere set "") */
	public String pbl_str_callout4SCCode(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		CuCalloutUtil.setTyped(p_grdTab_mTab, "GOVTDEPARTMENTCODE", "");
		return "";
	}

	/**
	 * act_noofmeters.NOOFMETERS (window 1000287): the header tab and the row are saved; the number is checked against the tariff (net
	 * metering: exactly 4; tariff code 1 / 4: 1; 51: at most 2; else MIN_SET .. MAX_SET of the tariff) - an error is returned as in
	 * Compiere. Connection type 1: generalmeters rows above the number are deleted or missing rows (up to 4) inserted, all industrial
	 * meters deleted; else industrialmeters sets are deleted / inserted (one row per meter of INDUSTRIALMETER_CATEGORY: KWH '1', KVARH
	 * '2', MDI '3'), all general meters deleted. Then the changed meter tabs are reloaded (Compiere refreshWindow 8 / 9).
	 * <p>
	 * Kept as in Compiere: the industrial delete compares SETNO with number x meters per set; a category without meters (meterSet 0)
	 * divides by zero and ends the work (logged); at most 4 meters / sets are inserted; OU_ID of new meters = OU of the reference no
	 * (0 when it cannot be parsed).
	 * <p>
	 * Differences: ids from the Oracle sequences GENERALMETERS_SEQ / INDUSTRIALMETERS_SEQ, one per row (Compiere took one id per set and
	 * added 1 for the next meter of the set, which collides with the next id of the sequence); the unused SELECT MAX(INDUSTRIALMETERS_ID)
	 * and TRF_NOOFTIMESLICES reads are left out.
	 */
	public String pbl_str_calloutMerters_ctaM(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		Object obj_ConnType = CuCalloutUtil.tabValue(p_grdTab_mTab, 0, "CONNECTIONTYPE");
		GridTab obj_gridTab = CuCalloutUtil.tab(p_grdTab_mTab, 0);
		if (obj_gridTab != null && obj_gridTab != p_grdTab_mTab)
			obj_gridTab.dataSave(false);
		if (obj_ConnType == null)
			return "";
		if (p_obj_value == null)
			return "";
		int int_nOM = CuCalloutUtil.pint(p_obj_value); // Compiere: outside the try
		if (p_grdTab_mTab.getValue("NEWACTIVATION_ID") == null)
			return "";
		int int_nAId = CuCalloutUtil.pint(p_grdTab_mTab.getValue("NEWACTIVATION_ID"));
		int refreshTab = 0;
		int int_count = 0;
		try {
			int int_cT = CuCalloutUtil.pint(obj_ConnType);
			p_grdTab_mTab.dataSave(false);
			int tariff_id = 0;
			Map<String, Object> row = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT TARIFF FROM newactivation WHERE newactivation_id=" + int_nAId);
			if (row != null)
				tariff_id = Integer.parseInt(String.valueOf(row.get("TARIFF"))); // Compiere: parseInt(rs.getString(1)), NULL fails
			String str_ISNETMETERING = "";
			String Neighbour_Ref_No = "";
			row = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT ReferenceNo FROM newactivation WHERE newactivation_id=" + int_nAId);
			if (row != null)
				Neighbour_Ref_No = (String) row.get("REFERENCENO");
			CuChecks.RefNo obj_parser_new = new CuChecks.RefNo(Neighbour_Ref_No);
			int int_OUID = 0;
			if (obj_parser_new.pbl_int_ParseIDs(2) == 0)
				int_OUID = obj_parser_new.m_int_OUID;
			int tariff_code = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT TRF_CODE FROM TBL_MD_TARIFFS WHERE TRF_ID=" + tariff_id);
			int min_NoofMeters = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT MIN_SET FROM TBL_MD_TARIFFS WHERE TRF_ID=" + tariff_id);
			int max_NoofMeters = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT MAX_SET FROM TBL_MD_TARIFFS WHERE TRF_ID=" + tariff_id);
			String Gen_Meter_Category = pbl_cls_DBChecks
					.pbl_stc_str_getStringFromSelectQuery("SELECT GENERALMETER_CATEGORY FROM TBL_MD_TARIFFS WHERE TRF_ID=" + tariff_id);
			String Ind_Meter_Category = pbl_cls_DBChecks
					.pbl_stc_str_getStringFromSelectQuery("SELECT INDUSTRIALMETER_CATEGORY FROM TBL_MD_TARIFFS WHERE TRF_ID=" + tariff_id);
			row = pbl_cls_DBChecks.pbl_stc_map_firstRow("select NVL(ISNETMETERING,'N')   from ACT_NOOFMETERS where NEWACTIVATION_ID =" + int_nAId);
			if (row != null && !row.isEmpty())
				str_ISNETMETERING = String.valueOf(row.values().iterator().next());
			if (str_ISNETMETERING.equals("Y")) {
				min_NoofMeters = 4;
				max_NoofMeters = 4;
			}
			if (str_ISNETMETERING.equals("N") && (tariff_code == 1 || tariff_code == 4) && int_nOM != 1)
				return "The minimum number of installed meters must be equal to 1 for this tariff..";
			if (str_ISNETMETERING.equals("N") && tariff_code != 47 && tariff_code == 51 && int_nOM > 2)
				return "The minimum number of installed meters must be equal to 2 for this tariff..";
			// Compiere parsed the three digits of both categories (an empty / short category ends here with an exception)
			Integer.parseInt(String.valueOf(Gen_Meter_Category.charAt(0)));
			Integer.parseInt(String.valueOf(Gen_Meter_Category.charAt(1)));
			Integer.parseInt(String.valueOf(Gen_Meter_Category.charAt(2)));
			int Ind_KWH = Integer.parseInt(String.valueOf(Ind_Meter_Category.charAt(0)));
			int Ind_KVARH = Integer.parseInt(String.valueOf(Ind_Meter_Category.charAt(1)));
			int Ind_MDI = Integer.parseInt(String.valueOf(Ind_Meter_Category.charAt(2)));
			int meterSet = 0;
			if (Ind_Meter_Category.equals("100") || Ind_Meter_Category.equals("010") || Ind_Meter_Category.equals("001"))
				meterSet = 1;
			else if (Ind_Meter_Category.equals("110") || Ind_Meter_Category.equals("101") || Ind_Meter_Category.equals("011"))
				meterSet = 2;
			else if (Ind_Meter_Category.equals("111"))
				meterSet = 3;
			if (int_nOM < min_NoofMeters)
				return "Minimum No. of Installed Meters must be equal to " + min_NoofMeters + " for this Tariff";
			if (int_nOM > max_NoofMeters)
				return "Maximum No. of Installed Meters must be equal to " + max_NoofMeters + " for this Tariff";
			if (int_cT == 1) {
				int_count = DB.getSQLValueEx(null, "select COUNT(*) from generalmeters where newactivation_id=" + int_nAId);
				if (int_count > int_nOM) {
					DB.executeUpdateEx("delete from generalmeters where METER_SEQ_NO>" + int_nOM + " and newactivation_id=" + int_nAId, null);
					refreshTab = 7;
				} else {
					for (int i = int_count; i < int_nOM && i < 4; ++i) {
						refreshTab = 7;
						int int_gMId = CsSequence.nextId("GENERALMETERS_SEQ");
						DB.executeUpdateEx("insert into generalmeters(AD_Client_ID,AD_Org_ID,Created,CreatedBy,GENERALMETERS_ID,INITIALMR,OU_ID,IsActive,"
								+ "METER_SEQ_NO,NEWACTIVATION_ID,Updated,UpdatedBy) values(0,0,sysdate,0," + int_gMId + ",0," + int_OUID + ",'Y'," + (i + 1)
								+ "," + int_nAId + ",sysDate,0)", null);
					}
				}
				int del_a = DB.executeUpdateEx("delete from industrialmeters where newactivation_id=" + int_nAId, null);
				if (del_a > 0)
					refreshTab = 11;
			} else {
				int_count = DB.getSQLValueEx(null, "select COUNT(*) from industrialmeters where newactivation_id=" + int_nAId) / meterSet;
				if (int_count > int_nOM) {
					DB.executeUpdateEx("delete from industrialmeters where SETNO>" + int_nOM * meterSet + " and newactivation_id=" + int_nAId, null);
					refreshTab = 8;
				} else {
					for (int i = int_count; i < int_nOM && i < 4; ++i) {
						if (Ind_KWH == 1)
							insertIndustrialMeter(int_OUID, i + 1, int_nAId, "1");
						if (Ind_KVARH == 1)
							insertIndustrialMeter(int_OUID, i + 1, int_nAId, "2");
						if (Ind_MDI == 1)
							insertIndustrialMeter(int_OUID, i + 1, int_nAId, "3");
						refreshTab = 8;
					}
				}
				int del = DB.executeUpdateEx("delete from generalmeters where newactivation_id=" + int_nAId, null);
				if (del > 0)
					refreshTab = 11;
			}
		} catch (Exception e) {
			LOG.log(Level.WARNING, "pbl_str_calloutMerters_ctaM", e); // Compiere: println
		}
		if (refreshTab == 8)
			CuCalloutUtil.refresh(p_int_WindowNo, p_grdTab_mTab, "industrialmeters"); // Compiere: refreshWindow 9
		else if (refreshTab == 7)
			CuCalloutUtil.refresh(p_int_WindowNo, p_grdTab_mTab, "generalmeters"); // Compiere: refreshWindow 8
		else if (refreshTab == 11)
			CuCalloutUtil.refresh(p_int_WindowNo, p_grdTab_mTab, "generalmeters", "industrialmeters"); // Compiere: refreshWindow 8, 9
		return "";
	}

	/** one INDUSTRIALMETERS row of a set (same SQL text as Compiere, id from INDUSTRIALMETERS_SEQ) */
	private static void insertIndustrialMeter(int ouId, int setNo, int nAId, String meterType) {
		int j = CsSequence.nextId("INDUSTRIALMETERS_SEQ");
		DB.executeUpdateEx("insert into INDUSTRIALMETERS(AD_Client_ID,AD_Org_ID,Created,CreatedBy,INDUSTRIALMETERS_ID,INITIALMR,OU_ID,IsActive,SETNO,"
				+ "NEWACTIVATION_ID,Updated,UpdatedBy,ISCOMBO,METERTYPE) values(0,0,sysdate,0," + j + ",0," + ouId + ",'Y'," + setNo + "," + nAId
				+ ",sysDate,0,'N','" + meterType + "')", null);
	}

	/**
	 * act_capitalcost.DOWNPAYMENT / DOWNPAYMENT_S (window 1000287): a down payment that covers the whole total sets the number of
	 * instalments to 0 (capital cost when CAPITALCOSTINVOLVED, security when SECURITYINVOLVED). Same logic as
	 * pbl_cls_SelectTabCallouts.pbl_str_callout4DwnPmt but with the act_capitalcost columns (TOTALCAPITALCOST, DOWNPAYMENT, INSTALLMENT,
	 * TOTALSECURITY), so it is a separate port, not a delegation.
	 */
	public String pbl_str_callout4DwnPmt(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object obj = p_grdTab_mTab.getValue("CAPITALCOSTINVOLVED");
		String str_cCI = obj == null ? "" : obj.toString();
		if (str_cCI.equals("true")) {
			int int_vTotal = 0, int_vDwnPmt = 0;
			obj = p_grdTab_mTab.getValue("TOTALCAPITALCOST");
			if (obj != null)
				int_vTotal = CuCalloutUtil.pint(obj);
			obj = p_grdTab_mTab.getValue("DOWNPAYMENT");
			if (obj != null)
				int_vDwnPmt = CuCalloutUtil.pint(obj);
			if (int_vDwnPmt >= int_vTotal)
				CuCalloutUtil.setTyped(p_grdTab_mTab, "INSTALLMENT", 0);
		}
		obj = p_grdTab_mTab.getValue("SECURITYINVOLVED");
		if (obj == null)
			return ""; // Compiere: getValue(..).toString() NullPointerException
		if (obj.toString().equals("true")) {
			int int_vTotal = 0, int_vDwnPmt = 0;
			obj = p_grdTab_mTab.getValue("TOTALSECURITY");
			if (obj != null)
				int_vTotal = CuCalloutUtil.pint(obj);
			obj = p_grdTab_mTab.getValue("DOWNPAYMENT_S");
			if (obj != null)
				int_vDwnPmt = CuCalloutUtil.pint(obj);
			if (int_vDwnPmt >= int_vTotal)
				CuCalloutUtil.setTyped(p_grdTab_mTab, "INSTALLMENT_S", 0);
		}
		return "";
	}

	/**
	 * act_capitalcost.INSTALLMENT / INSTALLMENT_S / TOTALCAPITALCOST / TOTALSECURITY: AMOUNTPERINSTALLMENT(_S) = (total - down payment) /
	 * instalments (down payment capped at the total; 0 instalments -&gt; 0). Kept as in Compiere: a capital cost total of 0 ends the
	 * callout before the security part. Written as BigDecimal (UnsignedIntNew column).
	 */
	public String pbl_str_callout4AmntPrIntalment(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object obj = p_grdTab_mTab.getValue("CAPITALCOSTINVOLVED");
		String str_cCI = obj == null ? "" : obj.toString();
		if (str_cCI.equals("true")) {
			if (!amountPerInstalment(p_grdTab_mTab, "INSTALLMENT", "TOTALCAPITALCOST", "DOWNPAYMENT", "AMOUNTPERINSTALLMENT"))
				return "";
		}
		obj = p_grdTab_mTab.getValue("SECURITYINVOLVED");
		if (obj == null)
			return ""; // Compiere: getValue(..).toString() NullPointerException
		if (obj.toString().equals("true"))
			amountPerInstalment(p_grdTab_mTab, "INSTALLMENT_S", "TOTALSECURITY", "DOWNPAYMENT_S", "AMOUNTPERINSTALLMENT_S");
		return "";
	}

	/** one block of pbl_str_callout4AmntPrIntalment; false = total 0 (Compiere: return "") */
	private static boolean amountPerInstalment(GridTab mTab, String instCol, String totalCol, String dwnCol, String apiCol) {
		int int_vInst = 0, int_vTotal = 0, int_vDwnPmt = 0;
		Object obj = mTab.getValue(instCol);
		if (obj != null)
			int_vInst = CuCalloutUtil.pint(obj);
		obj = mTab.getValue(totalCol);
		if (obj != null)
			int_vTotal = CuCalloutUtil.pint(obj);
		obj = mTab.getValue(dwnCol);
		if (obj != null)
			int_vDwnPmt = CuCalloutUtil.pint(obj);
		if (int_vTotal == 0)
			return false;
		if (int_vTotal < int_vDwnPmt) {
			CuCalloutUtil.setTyped(mTab, dwnCol, int_vTotal);
			int_vDwnPmt = int_vTotal;
		}
		if (int_vInst > 0)
			CuCalloutUtil.setTyped(mTab, apiCol, BigDecimal.valueOf((double) (int_vTotal - int_vDwnPmt) / (double) int_vInst));
		else
			CuCalloutUtil.setTyped(mTab, apiCol, 0);
		return true;
	}

	/**
	 * act_capitalcost.CAPITALCOSTINVOLVED / SECURITYINVOLVED: not ticked ('true' / 'Y') clears the capital cost (INSTALLMENT,
	 * TOTALCAPITALCOST, DOWNPAYMENT, DOWNPAYMENTDATE, BANKCODE, AMOUNTPERINSTALLMENT) resp. the security fields (_S, TOTALSECURITY)
	 * when one of them has a value.
	 */
	public String pbl_str_callout4cACapSec(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object obj = p_grdTab_mTab.getValue("CAPITALCOSTINVOLVED");
		String str_cCI = obj == null ? "" : obj.toString();
		if (!str_cCI.equalsIgnoreCase("true") && !str_cCI.equalsIgnoreCase("Y"))
			clearCapSec(p_grdTab_mTab, "INSTALLMENT", "TOTALCAPITALCOST", "DOWNPAYMENT", "AMOUNTPERINSTALLMENT", "DOWNPAYMENTDATE", "BANKCODE");
		obj = p_grdTab_mTab.getValue("SECURITYINVOLVED");
		if (obj == null)
			return ""; // Compiere: getValue(..).toString() NullPointerException
		str_cCI = obj.toString();
		if (!str_cCI.equalsIgnoreCase("true") && !str_cCI.equalsIgnoreCase("Y"))
			clearCapSec(p_grdTab_mTab, "INSTALLMENT_S", "TOTALSECURITY", "DOWNPAYMENT_S", "AMOUNTPERINSTALLMENT_S", "DOWNPAYMENTDATE_S",
					"BANKCODE_S");
		return "";
	}

	/** one block of pbl_str_callout4cACapSec */
	private static void clearCapSec(GridTab mTab, String instCol, String totalCol, String dwnCol, String apiCol, String dateCol, String bankCol) {
		int int_vInst = 0, int_vTotal = 0, int_vDwnPmt = 0;
		double dbl_vAPI = 0;
		Object obj = mTab.getValue(instCol);
		if (obj != null)
			int_vInst = CuCalloutUtil.pint(obj);
		obj = mTab.getValue(totalCol);
		if (obj != null)
			int_vTotal = CuCalloutUtil.pint(obj);
		obj = mTab.getValue(dwnCol);
		if (obj != null)
			int_vDwnPmt = CuCalloutUtil.pint(obj);
		obj = mTab.getValue(apiCol);
		if (obj != null)
			dbl_vAPI = CuCalloutUtil.pdouble(obj);
		if (dbl_vAPI != 0 || int_vInst != 0 || int_vTotal != 0 || int_vDwnPmt != 0 || mTab.getValue(dateCol) != null || mTab.getValue(bankCol) != null) {
			CuCalloutUtil.setTyped(mTab, instCol, 0);
			CuCalloutUtil.setTyped(mTab, totalCol, 0);
			CuCalloutUtil.setTyped(mTab, dwnCol, 0);
			mTab.setValue(dateCol, null);
			mTab.setValue(bankCol, null);
			CuCalloutUtil.setTyped(mTab, apiCol, 0);
		}
	}

	/**
	 * act_streetlightcategory.STREETLIGHTCATEGORY: when the activation has no streetlightfixtures row, one empty row (counts 0) is
	 * inserted; then the tab "Street Light Fixtures" is reloaded (Compiere refreshWindow 10 and refresWindow 1, 10 - 13 + dataRefreshAll of
	 * the own tab; only the changed table is reloaded here, the own row is not saved by Compiere and is not reloaded).
	 * <p>
	 * Difference: the id is the value of the Oracle sequence STREETLIGHTFIXTURES_SEQ (Compiere inserted getNextID + 1, which is the next id
	 * the sequence hands out: a later insert collides).
	 */
	public String pbl_str_callout4StLightOR(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		int int_nAId = CuCalloutUtil.pint(p_grdTab_mTab.getValue("NEWACTIVATION_ID")); // Compiere: outside the try
		try {
			int int_count = DB.getSQLValueEx(null, "select count(*) from streetlightfixtures where newactivation_id=" + int_nAId);
			if (int_count > 0)
				return ""; // Compiere: return without refresh
			int int_id = CsSequence.nextId("STREETLIGHTFIXTURES_SEQ");
			DB.executeUpdateEx("insert into streetlightfixtures (streetlightfixtures_id,newactivation_id,AD_Client_ID,AD_Org_ID,Created,CreatedBy,"
					+ "IsActive,Updated,UpdatedBy,LOCALBODYBULB,LOCALBODYLAMP,LOCALBODYTUBE,WAPDABULB) values(" + int_id + "," + int_nAId
					+ ",0,0,sysdate,0,'Y',sysdate,0,0,0,0,0)", null);
		} catch (Exception e) {
			LOG.log(Level.WARNING, "pbl_str_callout4StLightOR", e); // Compiere: printStackTrace
		}
		CuCalloutUtil.refresh(p_int_WindowNo, p_grdTab_mTab, "streetlightfixtures");
		return "";
	}

	/**
	 * industrialmeters.METERCODE: METERRANGE = mt_meterrange of the meter type (TBL_MD_METERTYPES; 0 when not found) for KWH / KVARH
	 * meters, empty for MDI (METERTYPE 3). On the KWH meter of a combo set the row is saved and METERNO, LOCATION, Manufacturer,
	 * METERCODE, MULTIPLYFACTOR (when set) are copied to the other meters of the set; then the tab is reloaded (current row kept).
	 * Difference: values written with {@link CuCalloutUtil#sqlVal(Object)} (Compiere: raw text, see pbl_str_callout4IndMtrFSMisCombo).
	 */
	public String pbl_str_callout4MeterRange(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		Object obj = p_grdTab_mTab.getValue("METERTYPE");
		int int_MeterType = 0;
		if (obj != null)
			int_MeterType = CuCalloutUtil.pint(obj);
		if (int_MeterType != 3)
			CuCalloutUtil.setTyped(p_grdTab_mTab, "METERRANGE", meterRange(p_obj_value));
		else
			p_grdTab_mTab.setValue("METERRANGE", null);
		Object meterType = p_grdTab_mTab.getValue("METERTYPE");
		Object isCombo = p_grdTab_mTab.getValue("ISCOMBO");
		if (meterType == null || isCombo == null)
			return ""; // Compiere: NullPointerException
		if (meterType.toString().equals("1") && isCombo.toString().equals("true")) {
			p_grdTab_mTab.dataSave(false);
			int int_setno = CuCalloutUtil.pint(p_grdTab_mTab.getValue("SETNO")); // Compiere: outside the try
			int int_nAId = CuCalloutUtil.pint(p_grdTab_mTab.getValue("NEWACTIVATION_ID"));
			try {
				String where = " WHERE SETNO=" + int_setno + " AND newactivation_id=" + int_nAId + " AND METERTYPE>'1'";
				for (String col : new String[] { "METERNO", "LOCATION", "Manufacturer", "METERCODE", "MULTIPLYFACTOR" }) {
					Object v = p_grdTab_mTab.getValue(col);
					if (v != null)
						DB.executeUpdateEx("UPDATE industrialmeters SET " + col + "=" + CuCalloutUtil.sqlVal(v) + where, null);
				}
				p_grdTab_mTab.dataRefreshAll(true, true);
			} catch (Exception e) {
				LOG.log(Level.WARNING, "pbl_str_callout4MeterRange", e); // Compiere: printStackTrace
			}
		}
		return "";
	}

	/** generalmeters.METERCODE: METERRANGE = mt_meterrange of the meter type (0 when not found) */
	public String pbl_str_MeterRange4General(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		CuCalloutUtil.setTyped(p_grdTab_mTab, "METERRANGE", meterRange(p_obj_value));
		return "";
	}

	/** select mt_meterrange from TBL_MD_METERTYPES where mt_id=..; 0 when not found or on error (as in Compiere) */
	private static int meterRange(Object meterTypeId) {
		try {
			int int_MeterTypeID = CuCalloutUtil.pint(meterTypeId);
			Map<String, Object> row = pbl_cls_DBChecks.pbl_stc_map_firstRow("select mt_meterrange from TBL_MD_METERTYPES where mt_id=" + int_MeterTypeID);
			return pbl_cls_DBChecks.getInt(row, "MT_METERRANGE");
		} catch (Exception e) {
			LOG.log(Level.WARNING, "MeterRange", e); // Compiere: printStackTrace
			return 0;
		}
	}

	/**
	 * act_othercharges.OTHERCHARGES (window 1000287): the row is saved. Ticked: TOTALOTHERCHARGES = sum of the activation's othercharges;
	 * when there are none yet one othercharges row (amount 0) per charge of tbl_md_othercharge is inserted and the tab "Other Charges
	 * Detail" (othercharges, Compiere refreshWindow 4) is reloaded. Un-ticked: TOTALOTHERCHARGES = 0 and the othercharges rows are
	 * deleted. Ids: Oracle sequence OTHERCHARGES_SEQ (Compiere DB.getNextID).
	 */
	public String pbl_str_callout4tOCharges(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField,
			Object p_obj_value) {
		if (p_obj_value == null)
			return "";
		p_grdTab_mTab.dataSave(false);
		if (p_obj_value.toString().equals("true")) {
			if (p_grdTab_mTab.getValue("NEWACTIVATION_ID") == null)
				return "";
			int int_nAId = CuCalloutUtil.pint(p_grdTab_mTab.getValue("NEWACTIVATION_ID")); // Compiere: outside the try
			try {
				Map<String, Object> row = pbl_cls_DBChecks.pbl_stc_map_firstRow("select sum(amount) from othercharges where newactivation_id=" + int_nAId);
				if (row != null && !row.isEmpty()) {
					Object sum = row.values().iterator().next();
					CuCalloutUtil.setTyped(p_grdTab_mTab, "TOTALOTHERCHARGES", sum instanceof Number ? ((Number) sum).intValue() : 0);
				}
				if (DB.getSQLValueEx(null, "select count(*) from othercharges where newactivation_id=" + int_nAId) > 0)
					return "";
				List<Integer> charges = new ArrayList<>();
				PreparedStatement ps = null;
				ResultSet rs = null;
				try {
					ps = DB.prepareStatement("select OC_ID from tbl_md_othercharge", null);
					rs = ps.executeQuery();
					while (rs.next())
						charges.add(rs.getInt(1));
				} finally {
					DB.close(rs, ps);
				}
				for (int oc : charges) {
					int int_id = CsSequence.nextId("OTHERCHARGES_SEQ");
					DB.executeUpdateEx("insert into othercharges(othercharges_id,newactivation_id,Title,Amount,AD_Client_ID,AD_Org_ID,Created,CreatedBy,"
							+ "IsActive,Updated,UpdatedBy) values(" + int_id + "," + int_nAId + "," + oc + ",0,0,0,sysdate,0,'Y',sysdate,0)", null);
				}
				CuCalloutUtil.refresh(p_int_WindowNo, p_grdTab_mTab, "othercharges");
			} catch (Exception e) {
				LOG.log(Level.WARNING, "pbl_str_callout4tOCharges", e); // Compiere: println
			}
		} else {
			CuCalloutUtil.setTyped(p_grdTab_mTab, "TOTALOTHERCHARGES", 0);
			if (p_grdTab_mTab.getValue("NEWACTIVATION_ID") == null)
				return "";
			try {
				int int_nAId = CuCalloutUtil.pint(p_grdTab_mTab.getValue("NEWACTIVATION_ID"));
				if (DB.getSQLValueEx(null, "select count(*) from othercharges where newactivation_id=" + int_nAId) == 0)
					return "";
				DB.executeUpdateEx("delete from othercharges where newactivation_id=" + int_nAId, null);
				CuCalloutUtil.refresh(p_int_WindowNo, p_grdTab_mTab, "othercharges");
			} catch (Exception e) {
				LOG.log(Level.WARNING, "pbl_str_callout4tOCharges", e); // Compiere: println
			}
		}
		return "";
	}

	/** othercharges.Amount: the row is saved and the tab "Other Charges" (act_othercharges, Compiere refreshWindow 3) is reloaded */
	public String refreshTOC(Properties p_ctx, int p_int_WindowNo, GridTab p_grdTab_mTab, GridField p_grdFld_mField, Object p_obj_value) {
		p_grdTab_mTab.dataSave(false);
		CuCalloutUtil.refresh(p_int_WindowNo, p_grdTab_mTab, "act_othercharges");
		return "";
	}

	/** Compiere pvt_MakeQueryValue: null / empty -&gt; null, else the value in quotes (here with ' doubled; numbers as plain text) */
	private static String pvt_MakeQueryValue(Object p_obj_Val) {
		if (p_obj_Val == null || p_obj_Val.toString().trim().equals(""))
			return "null";
		String s = p_obj_Val instanceof BigDecimal ? ((BigDecimal) p_obj_Val).toPlainString() : p_obj_Val.toString();
		return "'" + s.replace("'", "''") + "'";
	}

	/** count != 0 (an unreadable count counts as 0) -&gt; 0 */
	private static void clearCount(GridTab mTab, String column) {
		int int_Count = 0;
		try {
			int_Count = CuCalloutUtil.pint(mTab.getValue(column));
		} catch (Exception e) {
			// Compiere: catch (Exception) {}
		}
		if (int_Count != 0)
			CuCalloutUtil.setTyped(mTab, column, 0);
	}
}
