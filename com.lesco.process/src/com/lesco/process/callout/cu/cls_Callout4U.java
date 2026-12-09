package com.lesco.process.callout.cu;

import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.CLogger;

import com.lesco.process.util.CsQueueButtons;
import com.lesco.process.util.cu.CuQueueButtons;

/**
 * Port of Compiere <code>org.compiere.model.cls_Callout4U</code> (only in Compiere.jar; decompiled to
 * D:\lesco_fixes\compiere_decompiled\cu_tabs\src\org\compiere\model\cls_Callout4U.java). Ported methods:
 * <ul>
 * <li>pbl_str_callout4CUQUEUE_Select: CUQUEUE.SELECTED of the Customer Updates Queue (window 1000304)</li>
 * <li>pbl_str_callout4StrtLight, pbl_str_callout4StrtLightNR, pbl_str_Wattage: tab "Street Light Fixtures" (CU_Tariff_StreetLight) of
 * window 1000383 "Tariff Correction"</li>
 * </ul>
 * The other methods of the class belong to other windows (New Activation / New Application) and are not ported here. System.out output
 * is removed; values are written with the class the grid holds for the column (BigDecimal / Integer).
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
