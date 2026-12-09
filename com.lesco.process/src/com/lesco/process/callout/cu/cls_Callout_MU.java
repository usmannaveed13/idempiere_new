package com.lesco.process.callout.cu;

import static com.lesco.process.callout.cu.CuCalloutUtil.pint;
import static com.lesco.process.callout.cu.CuCalloutUtil.sqlVal;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.DB;

import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Port of the methods of Compiere <code>org.compiere.mu.cls_Callout_MU</code> (only in Compiere.jar; decompiled to
 * D:\lesco_fixes\compiere_decompiled\cu_tabs\src\org\compiere\mu\cls_Callout_MU.java) used by the Customer Updates windows 1000383
 * "Tariff Correction" and 1000722. Same method names as in AD_Column.Callout:
 * <ul>
 * <li>SelectedMeter: MU_GENERALMETERS_R.SELECTED (works only in window 1000383, as in Compiere)</li>
 * <li>SelectedSet: MU_INDUSTRIALMETERS_R.SELECTED (works only in window 1000449, as in Compiere: in 1000383 / 1000722 it does
 * nothing)</li>
 * <li>pbl_str_totalUnitsAdvanced: FINALMR of MU_GENERALMETERS_R / MU_INDUSTRIALMETERS_R</li>
 * <li>MeterCode_General: MU_GeneralMeters.METERCODE</li>
 * <li>MeterCode_Industrial, ComboMeter, ComboMeter_CopyValues: MU_IndustrialMeters</li>
 * </ul>
 * Differences (intended):
 * <ul>
 * <li>Values written into the SQL text are formatted with {@link CuCalloutUtil#sqlVal(Object)}: numbers as they are (same text as
 * Compiere), METERNO (text) quoted with ' doubled. Compiere put METERNO without quotes in MeterCode_Industrial (a meter number with
 * letters failed) and wrote the word 'null' for an empty METERNO in ComboMeter.</li>
 * <li>JOptionPane "No of Meters can only be 1 - 4" (SelectedMeter) is returned as the callout message.</li>
 * <li>mField.refreshWindow(mTab, index) reloads the tab of the table the callout changed (see method comments).</li>
 * <li>A null METERTYPE / ISCOMBO / SETNO (NullPointerException in Compiere = callout error, nothing done) ends the callout without a
 * change.</li>
 * </ul>
 * The other methods (ERO list, MCO list, MU queue, finalized MU, NoOfMeters_MCO / _Reconn, pbl_str_hideTab ...) belong to the Meter
 * Updates module and are not ported here.
 */
public class cls_Callout_MU extends CalloutEngine {

	/**
	 * MU_GENERALMETERS_R.SELECTED (window 1000383 only). A removed general meter un-ticked: its set number is given back to the installed
	 * meter that uses it (moved to the first free set number); ticked: the installed meter with the highest set number takes this set
	 * number. Only when CU_TARIFF_NOOFMETERS.NOOFMETERS is 1 - 4.
	 * <p>
	 * Kept as in Compiere: the counts are read from the DB before the new SELECTED value is saved.
	 */
	public String SelectedMeter(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		int int_WindowID = mTab.getAD_Window_ID();
		if (1000383 != int_WindowID)
			return "";
		if (value == null)
			return "";
		Object obj_SetNo = mTab.getValue("METER_SEQ_NO");
		if (obj_SetNo == null)
			return "";
		Object obj_ParentID = mTab.getValue("CU_NAMECONTACTS_DETAIL_ID");
		if (obj_ParentID == null)
			return "";
		boolean int_selected = value.toString().equalsIgnoreCase("true") || value.toString().equalsIgnoreCase("Y");
		String msg = "";
		try {
			int int_NOM = pbl_cls_DBChecks
					.pbl_stc_str_getIntFromSelectQuery("SELECT noofmeters FROM cu_tariff_noofmeters WHERE cu_namecontacts_detail_id=" + obj_ParentID);
			if (int_NOM > 0 && int_NOM <= 4) {
				int int_NoOfOldSets = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(
						"SELECT count(meter_seq_no) FROM mu_generalmeters_r WHERE cu_namecontacts_detail_id=" + obj_ParentID + " AND selected='N'");
				int int_MaxSetNo = pbl_cls_DBChecks
						.pbl_stc_str_getIntFromSelectQuery("SELECT max(meter_seq_no) FROM mu_generalmeters_r WHERE cu_namecontacts_detail_id=" + obj_ParentID);
				List<Integer> al_InstallSets = new ArrayList<>();
				for (int s : DB.getIDsEx(null, "SELECT meter_seq_no FROM mu_generalmeters WHERE cu_namecontacts_detail_id=" + obj_ParentID))
					al_InstallSets.add(s);
				List<Integer> al_AvailableSets = new ArrayList<>();
				for (int int_CurrSetNo : DB.getIDsEx(null, "SELECT meter_seq_no FROM mu_generalmeters_r WHERE cu_namecontacts_detail_id="
						+ obj_ParentID + " AND selected='Y' order by meter_seq_no")) {
					if (!al_InstallSets.contains(int_CurrSetNo))
						al_AvailableSets.add(int_CurrSetNo);
				}
				for (int loopv = 4; loopv > 0 && loopv > int_MaxSetNo; --loopv) {
					if (!al_InstallSets.contains(loopv))
						al_AvailableSets.add(loopv);
				}
				int int_FirstSlot = 100;
				for (int cur : al_AvailableSets)
					if (cur < int_FirstSlot)
						int_FirstSlot = cur;
				if (!int_selected) {
					if (int_NOM + int_NoOfOldSets > 4) {
						msg = "No of Meters can only be 1 - 4"; // Compiere: JOptionPane error dialog
					} else {
						int update_result = DB.executeUpdateEx("update mu_generalmeters set meter_seq_no=" + int_FirstSlot + " where CU_NAMECONTACTS_DETAIL_ID="
								+ obj_ParentID + " and meter_seq_no=" + obj_SetNo.toString(), null);
						if (update_result > 0)
							CuCalloutUtil.refresh(WindowNo, mTab, "MU_GeneralMeters"); // Compiere: refreshWindow 11, see class comment
					}
				} else {
					int int_NoCurrentSets = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT count(*) FROM mu_generalmeters WHERE cu_namecontacts_detail_id="
							+ obj_ParentID + " and meter_seq_no=" + obj_SetNo.toString());
					if (int_NoCurrentSets <= 0) {
						int int_MaxSetNo_I = pbl_cls_DBChecks
								.pbl_stc_str_getIntFromSelectQuery("SELECT max(meter_seq_no) FROM mu_generalmeters WHERE cu_namecontacts_detail_id=" + obj_ParentID);
						int update_result = DB.executeUpdateEx("update mu_generalmeters set meter_seq_no=" + obj_SetNo.toString()
								+ " where CU_NAMECONTACTS_DETAIL_ID=" + obj_ParentID + " and meter_seq_no=" + int_MaxSetNo_I, null);
						if (update_result > 0)
							CuCalloutUtil.refresh(WindowNo, mTab, "MU_GeneralMeters");
					}
				}
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "SelectedMeter", e); // Compiere: printStackTrace
		}
		return msg;
	}

	/**
	 * MU_INDUSTRIALMETERS_R.SELECTED. Compiere runs it only in window 1000449 (kept: in the CU windows 1000383 / 1000722 it does nothing).
	 * Combo KWH meter: all meters of the set follow its SELECTED, else the installed meter rows of the set get CANCOMBO (all three
	 * removed meters selected) / ISCOMBO 'N' and the meter of this type IsActive / DOENABLE.
	 */
	public String SelectedSet(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		int int_WindowID = mTab.getAD_Window_ID();
		if (1000449 != int_WindowID)
			return "";
		if (value == null)
			return "";
		Object obj_SetNo = mTab.getValue("SETNO");
		if (obj_SetNo == null)
			return "";
		Object obj_IsCombo = mTab.getValue("ISCOMBO");
		if (obj_IsCombo == null)
			return "";
		Object obj_MT = mTab.getValue("METERTYPE");
		if (obj_MT == null)
			return "";
		if (obj_MT.toString().equals(""))
			return "";
		Object obj_ParentID = mTab.getValue("CU_NAMECONTACTS_DETAIL_ID");
		if (obj_ParentID == null)
			return "";
		String str_YesNo;
		int int_selected;
		if (!value.toString().equalsIgnoreCase("true") && !value.toString().equalsIgnoreCase("Y")) {
			str_YesNo = "N";
			int_selected = 0;
		} else {
			str_YesNo = "Y";
			int_selected = 1;
		}
		try {
			if (obj_MT.toString().equals("1") && obj_IsCombo.toString().equals("1")) {
				mTab.dataSave(false);
				int res = DB.executeUpdateEx("UPDATE mu_industrialmeters_r SET selected='" + str_YesNo + "' WHERE SETNO=" + obj_SetNo.toString()
						+ " AND CU_NAMECONTACTS_DETAIL_ID=" + obj_ParentID + " AND METERTYPE > '1' AND ( selected <> '" + str_YesNo + "' OR selected is null )",
						null);
				if (res > 0)
					mTab.dataSave(false);
				int res1 = DB.executeUpdateEx("UPDATE mu_industrialmeters SET isactive='" + str_YesNo + "',doenable=" + int_selected + " WHERE SETNO="
						+ obj_SetNo.toString() + " AND CU_NAMECONTACTS_DETAIL_ID=" + obj_ParentID, null);
				if (res1 > 0)
					mTab.dataSave(false);
			} else {
				String str_Selected1 = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT selected FROM mu_industrialmeters_r WHERE cu_namecontacts_detail_id="
						+ obj_ParentID + " AND setno=" + obj_SetNo.toString() + " AND metertype=1");
				String str_Selected2 = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT selected FROM mu_industrialmeters_r WHERE cu_namecontacts_detail_id="
						+ obj_ParentID + " AND setno=" + obj_SetNo.toString() + " AND metertype=2");
				String str_Selected3 = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT selected FROM mu_industrialmeters_r WHERE cu_namecontacts_detail_id="
						+ obj_ParentID + " AND setno=" + obj_SetNo.toString() + " AND metertype=3");
				boolean bln_CanCombo = "Y".equalsIgnoreCase(str_Selected1) && "Y".equalsIgnoreCase(str_Selected2) && "Y".equalsIgnoreCase(str_Selected3);
				int int_CanCombo = bln_CanCombo ? 1 : 0;
				int res1 = DB.executeUpdateEx("UPDATE mu_industrialmeters SET cancombo=" + int_CanCombo + ",ISCOMBO='N' WHERE SETNO=" + obj_SetNo.toString()
						+ " AND CU_NAMECONTACTS_DETAIL_ID=" + obj_ParentID, null);
				DB.executeUpdateEx("UPDATE mu_industrialmeters SET isactive='" + str_YesNo + "',doenable=" + int_selected + " WHERE SETNO="
						+ obj_SetNo.toString() + " AND CU_NAMECONTACTS_DETAIL_ID=" + obj_ParentID + " AND METERTYPE=" + obj_MT.toString(), null);
				if (res1 > 0)
					mTab.dataSave(false);
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "SelectedSet", e); // Compiere: printStackTrace
		}
		return "";
	}

	/** the copy of ComboMeter / ComboMeter_CopyValues: values of the KWH meter to the other meters of the set (same SQL text) */
	private static void copyComboValues(GridTab mTab, int int_setno, int int_ParentId) {
		String where = " WHERE SETNO=" + int_setno + " AND CU_NAMECONTACTS_DETAIL_ID=" + int_ParentId;
		DB.executeUpdateEx("UPDATE mu_industrialmeters SET METERNO=" + sqlVal(mTab.getValue("METERNO")) + where + " AND METERTYPE>'1'", null);
		DB.executeUpdateEx("UPDATE mu_industrialmeters SET LOCATION=" + sqlVal(mTab.getValue("LOCATION")) + where + " AND METERTYPE>'1'", null);
		DB.executeUpdateEx("UPDATE mu_industrialmeters SET Manufacturer=" + sqlVal(mTab.getValue("Manufacturer")) + where + " AND METERTYPE>'1'", null);
		DB.executeUpdateEx("UPDATE mu_industrialmeters SET METERCODE=" + sqlVal(mTab.getValue("METERCODE")) + where + " AND METERTYPE>'1'", null);
		DB.executeUpdateEx("UPDATE mu_industrialmeters SET MULTIPLYFACTOR=" + sqlVal(mTab.getValue("MULTIPLYFACTOR")) + where + " AND METERTYPE>'1'", null);
		DB.executeUpdateEx("UPDATE mu_industrialmeters SET METERRANGE=" + sqlVal(mTab.getValue("METERRANGE")) + where + " AND METERTYPE='2'", null);
	}

	/**
	 * MU_IndustrialMeters LOCATION / METERNO / METERRANGE / MULTIPLYFACTOR / Manufacturer: on the KWH meter (METERTYPE 1) of a combo set
	 * the row is saved and the values are copied to the other meters of the set, then the tab is reloaded.
	 */
	public String ComboMeter_CopyValues(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		Object mt = mTab.getValue("METERTYPE");
		Object combo = mTab.getValue("ISCOMBO");
		if (mt == null || combo == null)
			return ""; // Compiere: NullPointerException
		if (mt.toString().equals("1") && combo.toString().equals("true")) {
			mTab.dataSave(false);
			int int_setno = pint(mTab.getValue("SETNO")); // Compiere: outside the try
			try {
				int int_ParentId = pint(mTab.getValue("CU_NAMECONTACTS_DETAIL_ID"));
				copyComboValues(mTab, int_setno, int_ParentId);
				mTab.dataSave(false);
				mTab.dataRefreshAll();
			} catch (Exception e) {
				log.log(Level.WARNING, "ComboMeter_CopyValues", e); // Compiere: printStackTrace
			}
		}
		return "";
	}

	/**
	 * MU_IndustrialMeters.ISCOMBO. Ticked on the KWH meter: its values are copied to the other meters of the set (as
	 * ComboMeter_CopyValues); ticked: the other meters of the set get ISCOMBO 'Y', un-ticked: 'N'. The row is saved and the tab reloaded.
	 */
	public String ComboMeter(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		if (value.toString().equals("true")) {
			Object mt = mTab.getValue("METERTYPE");
			if (mt == null)
				return ""; // Compiere: NullPointerException
			if (mt.toString().equals("1")) {
				mTab.dataSave(false);
				int int_setno = pint(mTab.getValue("SETNO"));
				int int_ParentId = pint(mTab.getValue("CU_NAMECONTACTS_DETAIL_ID"));
				try {
					copyComboValues(mTab, int_setno, int_ParentId);
					mTab.dataRefreshAll();
				} catch (Exception e) {
					log.log(Level.WARNING, "ComboMeter copy", e); // Compiere: printStackTrace
				}
			}
			mTab.dataSave(false);
			int int_setno = pint(mTab.getValue("SETNO"));
			int int_ParentId = pint(mTab.getValue("CU_NAMECONTACTS_DETAIL_ID"));
			try {
				DB.executeUpdateEx("UPDATE mu_industrialmeters SET Iscombo='Y' WHERE SETNO=" + int_setno + " AND CU_NAMECONTACTS_DETAIL_ID=" + int_ParentId
						+ " AND METERTYPE > '1'", null);
				mTab.dataRefreshAll();
			} catch (Exception e) {
				log.log(Level.WARNING, "ComboMeter", e);
			}
		} else {
			mTab.dataSave(false);
			int int_setno = pint(mTab.getValue("SETNO"));
			int int_ParentId = pint(mTab.getValue("CU_NAMECONTACTS_DETAIL_ID"));
			try {
				DB.executeUpdateEx("UPDATE mu_industrialmeters SET Iscombo='N' WHERE SETNO=" + int_setno + " AND CU_NAMECONTACTS_DETAIL_ID=" + int_ParentId
						+ " AND METERTYPE>'1'", null);
				mTab.dataRefreshAll();
			} catch (Exception e) {
				log.log(Level.WARNING, "ComboMeter", e);
			}
		}
		return "";
	}

	/** MU_GeneralMeters.METERCODE: METERRANGE = tbl_md_metertypes.mt_meterrange of the meter type (0 when not found) */
	public String MeterCode_General(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		int int_range = 0;
		try {
			int int_MeterTypeID = pint(value);
			int r = DB.getSQLValueEx(null, "select mt_meterrange from tbl_md_metertypes where mt_id=" + int_MeterTypeID);
			if (r >= 0)
				int_range = r; // no row: 0
		} catch (Exception e) {
			log.log(Level.WARNING, "MeterCode_General", e); // Compiere: printStackTrace
		}
		CuCalloutUtil.setTyped(mTab, "METERRANGE", int_range);
		return "";
	}

	/**
	 * MU_IndustrialMeters.METERCODE: on the KWH meter of a combo set the row is saved and METERNO, LOCATION, Manufacturer, METERCODE,
	 * MULTIPLYFACTOR (those with a value) are copied to the other meters of the set. Compiere also parsed METERTYPE /
	 * CU_NAMECONTACTS_DETAIL_ID into unused variables (removed).
	 */
	public String MeterCode_Industrial(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		Object mt = mTab.getValue("METERTYPE");
		Object combo = mTab.getValue("ISCOMBO");
		if (mt == null || combo == null)
			return ""; // Compiere: NullPointerException
		if (mt.toString().equals("1") && combo.toString().equals("true")) {
			mTab.dataSave(false);
			int int_setno = pint(mTab.getValue("SETNO"));
			int int_ParentId = pint(mTab.getValue("CU_NAMECONTACTS_DETAIL_ID"));
			String where = " WHERE SETNO=" + int_setno + " AND CU_NAMECONTACTS_DETAIL_ID=" + int_ParentId + " AND METERTYPE>'1'";
			try {
				if (mTab.getValue("METERNO") != null)
					DB.executeUpdateEx("UPDATE mu_industrialmeters SET METERNO=" + sqlVal(mTab.getValue("METERNO").toString()) + where, null);
				if (mTab.getValue("LOCATION") != null)
					DB.executeUpdateEx("UPDATE mu_industrialmeters SET LOCATION=" + sqlVal(mTab.getValue("LOCATION")) + where, null);
				if (mTab.getValue("Manufacturer") != null)
					DB.executeUpdateEx("UPDATE mu_industrialmeters SET Manufacturer=" + sqlVal(mTab.getValue("Manufacturer")) + where, null);
				if (mTab.getValue("METERCODE") != null)
					DB.executeUpdateEx("UPDATE mu_industrialmeters SET METERCODE=" + sqlVal(mTab.getValue("METERCODE")) + where, null);
				if (mTab.getValue("MULTIPLYFACTOR") != null)
					DB.executeUpdateEx("UPDATE mu_industrialmeters SET MULTIPLYFACTOR=" + sqlVal(mTab.getValue("MULTIPLYFACTOR")) + where, null);
				mTab.dataSave(false);
			} catch (Exception e) {
				log.log(Level.WARNING, "MeterCode_Industrial", e); // Compiere: printStackTrace
			}
		}
		return "";
	}

	/**
	 * FINALMR of MU_GENERALMETERS_R / MU_INDUSTRIALMETERS_R: UNITSADVANCED = (FINALMR - PREVIOUSMR) x MULTIPLYFACTOR; a final reading
	 * below the previous one clears FINALMR / UNITSADVANCED and returns the error. The row is saved. Compiere then refreshed tab index 5
	 * (window 1000722: Removed General; window 1000383: Other Charges Detail, unrelated): the Removed General tab is reloaded here
	 * (skipped when it is the tab of the callout).
	 */
	public String pbl_str_totalUnitsAdvanced(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		try {
			pint(mTab.getValue("CU_NAMECONTACTS_DETAIL_ID")); // Compiere: parsed (not used); empty -> exception, nothing done
			double PreviousReading = CuCalloutUtil.pdouble(mTab.getValue("PREVIOUSMR"));
			double FinalReading = CuCalloutUtil.pdouble(mTab.getValue("FINALMR"));
			double mf = CuCalloutUtil.pdouble(mTab.getValue("MULTIPLYFACTOR"));
			if (FinalReading < PreviousReading) {
				mTab.setValue("FINALMR", null);
				mTab.setValue("UNITSADVANCED", null);
				return "Final Reading Should be Greater Than Previous Reading";
			}
			double UnitsAdvanced = (FinalReading - PreviousReading) * mf;
			CuCalloutUtil.setTyped(mTab, "UNITSADVANCED", UnitsAdvanced);
		} catch (Exception e) {
			log.log(Level.WARNING, "pbl_str_totalUnitsAdvanced", e); // Compiere: printStackTrace
			return "";
		}
		mTab.dataSave(false);
		CuCalloutUtil.refresh(WindowNo, mTab, "MU_GENERALMETERS_R");
		return "";
	}
}
