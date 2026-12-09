package com.lesco.process.callout.cu;

import static com.lesco.process.callout.cu.CuCalloutUtil.pint;

import java.util.Properties;
import java.util.logging.Level;

import org.compiere.model.CalloutEngine;
import org.compiere.model.GridField;
import org.compiere.model.GridTab;
import org.compiere.util.DB;

import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Port of Compiere <code>org.compiere.model.cls_Callout4CUPanel</code> (only in Compiere.jar; decompiled to
 * D:\lesco_fixes\compiere_decompiled\cu_tabs\src\org\compiere\model\cls_Callout4CUPanel.java). Same method names as in AD_Column.Callout.
 * <ul>
 * <li>Callout4Feeder: window 1000833 "Change of Feeder and Transformer" (cu_refno_correction)</li>
 * <li>trf_OtherCharges, refreshTOC_Trf, NoOfMeters_Trf_Enable, NoOfMeters_Trf, StreetLightCategory: window 1000383 "Tariff Correction"</li>
 * <li>str_OtherCharges, refreshTOC_Misc, Callout4CustomerType: window 1000372 "Misc Correction"</li>
 * <li>Callout4ElectricityDuty: cu_connectioninfo.ELECTRICITYDUTY of windows 1000372 / 1000383</li>
 * </ul>
 * Differences (intended):
 * <ul>
 * <li>mField.refreshWindow(mTab, index) reloads the tab of the TABLE at that index in window 1000383 / 1000372 (same tab today, see
 * {@link CuCalloutUtil#refresh(int, GridTab, String...)}).</li>
 * <li>getGWindow().getOtherTabValue(3, col) reads tab "Tariff Correction" (cu_connectioninfo) of the window (DB value as fallback).</li>
 * <li>DB.getNextID(ctx, table) -&gt; Oracle sequence &lt;TABLE&gt;_SEQ (CsSequence); one new id per inserted row (Compiere used the id,
 * id+1, id+2 for the meter types of one industrial set, which collided with the next set's id).</li>
 * <li>Unused queries (MIN_SET / MAX_SET, MAX(id) of NoOfMeters_Trf, the debug pbl_cls_Document query of trf_OtherCharges) and
 * System.out output are removed. Exceptions are logged where Compiere printed them; the flow after them is the same.</li>
 * <li>trf_OtherCharges also reloads the Other Charges Detail tab after the rows are generated (Compiere loaded it only when the user
 * opened it; in Consolidated View the tab is already shown).</li>
 * </ul>
 * NoOfMeters_Trf_old20231130 is dead code in Compiere (no AD_Column uses it) and is not ported.
 */
public class cls_Callout4CUPanel extends CalloutEngine {

	/** tab 3 of window 1000383 / tab 5 of 1000372 ("Tariff Correction" / "Misc Correction") */
	private static final String T_CONNINFO = "cu_connectioninfo";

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

	/**
	 * CU_Tariff_Category.STREETLIGHTCATEGORY (window 1000383): first time a category is chosen, one empty fixture row is created in
	 * CU_TARIFF_STREETLIGHT (WATTAGE 1, all counts 0), then the Street Light Fixtures tab (Compiere index 15) is reloaded.
	 */
	public String StreetLightCategory(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		int int_nAId = CuCalloutUtil.detailId(mTab);
		if (int_nAId <= 0)
			return ""; // Compiere: NullPointerException before anything was done
		try {
			int int_count = DB.getSQLValueEx(null, "select count(*) from cu_tariff_streetlight where CU_NAMECONTACTS_DETAIL_ID=" + int_nAId);
			if (int_count > 0)
				return "";
			int int_id = CsSequence.nextId("CU_TARIFF_STREETLIGHT_SEQ");
			DB.executeUpdateEx("insert into cu_tariff_streetlight (cu_tariff_streetlight_id,cu_namecontacts_detail_id,AD_Client_ID,AD_Org_ID,"
					+ "Created,CreatedBy,IsActive,Updated,UpdatedBy,LOCALBODYBULB,LOCALBODYLAMP,LOCALBODYTUBE,WAPDABULB,WATTAGE) values(" + int_id
					+ "," + int_nAId + ",0,0,sysdate,0,'Y',sysdate,0,0,0,0,0,1)", null);
		} catch (Exception e) {
			log.log(Level.WARNING, "StreetLightCategory", e); // Compiere: printStackTrace
		}
		CuCalloutUtil.refresh(WindowNo, mTab, "CU_Tariff_StreetLight");
		return "";
	}

	/**
	 * CU_Tariff_MeterChanged.METERCHANGED (window 1000383): CU_TARIFF_NOOFMETERS.FLAG = 1 when the saved METERCHANGED is 'Y', else 0; then
	 * the No of Meters tab (Compiere index 11) is reloaded. The row is saved first as in Compiere.
	 */
	public String NoOfMeters_Trf_Enable(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		mTab.dataSave(false);
		if (value == null)
			return "";
		if (mTab.getValue("CU_NAMECONTACTS_DETAIL_ID") == null)
			return "";
		int ParentId = pint(mTab.getValue("CU_NAMECONTACTS_DETAIL_ID"));
		String Meter_Changed = pbl_cls_DBChecks
				.pbl_stc_str_getStringFromSelectQuery("SELECT METERCHANGED FROM CU_TARIFF_METERCHANGED WHERE cu_namecontacts_detail_id=" + ParentId);
		try {
			if (Meter_Changed == null) // Compiere: NullPointerException inside the try, no update
				log.warning("NoOfMeters_Trf_Enable: METERCHANGED is empty for " + ParentId);
			else if (Meter_Changed.equals("Y"))
				DB.executeUpdateEx("UPDATE CU_TARIFF_NOOFMETERS SET FLAG = 1 WHERE CU_NAMECONTACTS_DETAIL_ID = " + ParentId, null);
			else
				DB.executeUpdateEx("UPDATE CU_TARIFF_NOOFMETERS SET FLAG = 0 WHERE CU_NAMECONTACTS_DETAIL_ID = " + ParentId, null);
		} catch (Exception e) {
			log.log(Level.WARNING, "NoOfMeters_Trf_Enable", e);
		}
		CuCalloutUtil.refresh(WindowNo, mTab, "CU_Tariff_NoOfMeters");
		return "";
	}

	/**
	 * CU_Tariff_NoOfMeters.NOOFMETERS (window 1000383). Checks the number against the tariff of the Tariff Correction tab (time slices; tariff
	 * code 66 max 2; net metering customers (CUST_CTA_ID_REF=1) exactly 4), then regenerates the installed meters: connection type 1 =
	 * MU_GENERALMETERS rows (and removes the industrial ones), else MU_INDUSTRIALMETERS sets (one row per meter type of the tariff's
	 * INDUSTRIALMETER_CATEGORY, and removes the general ones). Feeder / transformer come from the customer's last set-1 meter.
	 * <p>
	 * Kept as in Compiere: GENERALMETER_/INDUSTRIALMETER_CATEGORY are read as numbers, so a category with a leading 0 (e.g. "010") loses
	 * a digit and charAt(2) fails: the callout then stops without changes (logged). The OU id is the middle part of the Reference No
	 * written without quotes (an invalid Reference No makes the insert fail, logged). Max 4 meters.
	 */
	public String NoOfMeters_Trf(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		int int_cta_id_Ref = 0;
		int int_TRF_NOOFTIMESLICES = 0;
		mTab.dataSave(false);
		int detail = CuCalloutUtil.detailId(mTab);
		Object obj_ConnType = CuCalloutUtil.otherTabValue(mTab, T_CONNINFO, "CONNECTIONTYPE", detail);
		Object obj_Tariff = CuCalloutUtil.otherTabValue(mTab, T_CONNINFO, "TARIFF", detail);
		if (obj_ConnType == null)
			return "";
		if (value == null)
			return "";
		if (mTab.getValue("CU_NAMECONTACTS_DETAIL_ID") == null)
			return "";
		int int_nOM = 0;
		int int_ConnType = 0;
		int int_ParentId = pint(mTab.getValue("CU_NAMECONTACTS_DETAIL_ID"));
		int refreshTab = 0;
		int int_count = 0;
		try {
			int_ConnType = pint(obj_ConnType);
			int tariff_id = pint(obj_Tariff); // no tariff: NullPointerException, nothing done (as in Compiere)
			int_nOM = pint(value);
			int cust_id = pbl_cls_DBChecks
					.pbl_stc_str_getIntFromSelectQuery("SELECT CUSTOMERID FROM cu_namecontacts_detail WHERE cu_namecontacts_detail_id=" + int_ParentId);
			int tariff_code = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT TRF_CODE FROM TBL_MD_TARIFFS WHERE TRF_ID=" + tariff_id);
			int_cta_id_Ref = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT CUST_CTA_ID_rEF FROM TBL_MD_CUSTOMERS where CUST_ID =" + cust_id);
			int_TRF_NOOFTIMESLICES = pbl_cls_DBChecks
					.pbl_stc_str_getIntFromSelectQuery("SELECT TRF_NOOFTIMESLICES fROM TBL_MD_TARIFFS WHERE TRF_ID =" + tariff_id);
			Object refNo = CuCalloutUtil.otherTabValue(mTab, T_CONNINFO, "ReferenceNo", int_ParentId);
			String[] ref_No = refNo.toString().split("-"); // no Reference No: NullPointerException, nothing done (as in Compiere)
			String str_OUID = "";
			if (ref_No.length == 3 && ref_No[1] != null)
				str_OUID = ref_No[1];
			String Gen_Meter_Category = String.valueOf(
					pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT GENERALMETER_CATEGORY FROM TBL_MD_TARIFFS WHERE TRF_ID=" + tariff_id));
			String Ind_Meter_Category = String.valueOf(pbl_cls_DBChecks
					.pbl_stc_str_getIntFromSelectQuery("SELECT INDUSTRIALMETER_CATEGORY FROM TBL_MD_TARIFFS WHERE TRF_ID=" + tariff_id));
			if (Gen_Meter_Category.equals("0"))
				Gen_Meter_Category = Gen_Meter_Category + "00";
			// the general digits are not used, but parsed as in Compiere (a 1/2-digit category ends the callout here)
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

			if (int_cta_id_Ref != 1) {
				if (tariff_code != 66 && int_TRF_NOOFTIMESLICES != int_nOM)
					return " No. of Installed Meters must be equal to " + int_TRF_NOOFTIMESLICES + " for this Tariff";
				if (tariff_code == 66 && int_nOM > 2)
					return " No. of Installed Meters not be greater than 2.";
			}
			if (int_cta_id_Ref == 1 && int_nOM != 4)
				return "Maximum No. of Installed Meters must be equal to 4 for Net Metering case";

			int int_nAId = int_ParentId;
			if (int_ConnType == 1) {
				int int_count1 = 0;
				int int_doc_id = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(
						"SELECT NVL(ACR_DOC_ID_rEF,0) AS ACR_DOC_ID_rEF  FROM cu_namecontacts_detail WHERE CU_NAMECONTACTS_DETAIL_ID  = " + int_ParentId);
				int int_docs_id = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select DOC_DOCS_ID_rEF  From tbl_doc_Index  where doc_id  =" + int_doc_id);
				if (int_doc_id == 0 && int_docs_id != 7) {
					DB.executeUpdateEx("delete from mu_generalmeters where  CU_NAMECONTACTS_DETAIL_ID=" + int_ParentId, null);
					refreshTab = 5;
					for (int i = int_count1; i < int_nOM && i < 4; ++i) {
						refreshTab = 5;
						int int_gMId = CsSequence.nextId("MU_GENERALMETERS_SEQ");
						DB.executeUpdateEx("insert into mu_generalmeters(AD_Client_ID,AD_Org_ID,Created,CreatedBy,mu_generalmeters_id,FEEDER,"
								+ "DISTRIBUTIONTRANSFORMER,INITIALMR,ou_id,IsActive,METER_SEQ_NO,CU_NAMECONTACTS_DETAIL_ID,Updated,UpdatedBy) values(0,0,sysdate,0,"
								+ int_gMId + ",(select distinct(CMD_F_ID_REF) from TBL_MD_CUSTOMERMETERDETAILS where CMD_CUST_ID_REF=" + cust_id
								+ " AND CMD_SETNO = 1 AND CMD_METER_ID = (select max(CMD_METER_ID) from TBL_MD_CUSTOMERMETERDETAILS where CMD_CUST_ID_REF="
								+ cust_id + " and CMD_SETNO = 1 )),(select distinct(CMD_DT_ID_REF) from TBL_MD_CUSTOMERMETERDETAILS where CMD_CUST_ID_REF="
								+ cust_id + " AND CMD_SETNO = 1 AND CMD_METER_ID = (select max(CMD_METER_ID) from TBL_MD_CUSTOMERMETERDETAILS where CMD_CUST_ID_REF="
								+ cust_id + " and CMD_SETNO = 1)),0," + str_OUID + ",'Y'," + (i + 1) + "," + int_nAId + ",sysDate,0)", null);
					}
				}
				if (int_doc_id > 0 && int_docs_id == 7) {
					DB.executeUpdateEx("delete from mu_generalmeters where  CU_NAMECONTACTS_DETAIL_ID=" + int_nAId, null);
					refreshTab = 5;
					for (int i = int_count1; i < int_nOM && i < 4; ++i) {
						refreshTab = 5;
						int int_gMId = CsSequence.nextId("MU_GENERALMETERS_SEQ");
						// "...=<cust_id>AND CMD_SETNO" without a space is the Compiere text (Oracle accepts it)
						DB.executeUpdateEx("insert into mu_generalmeters(AD_Client_ID,AD_Org_ID,Created,CreatedBy,mu_generalmeters_id,FEEDER,"
								+ "DISTRIBUTIONTRANSFORMER,INITIALMR,ou_id,IsActive,METER_SEQ_NO,CU_NAMECONTACTS_DETAIL_ID,Updated,UpdatedBy) values(0,0,sysdate,0,"
								+ int_gMId + ",(select distinct(CMD_F_ID_REF) from TBL_MD_CUSTOMERMETERDETAILS where CMD_CUST_ID_REF=" + cust_id
								+ " AND CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 AND CMD_METER_ID = (select max(CMD_METER_ID) from TBL_MD_CUSTOMERMETERDETAILS where CMD_CUST_ID_REF="
								+ cust_id + "AND CMD_SETNO = 1 AND CMD_METERCATEGORY = 1)),(select distinct(CMD_DT_ID_REF) from TBL_MD_CUSTOMERMETERDETAILS where CMD_CUST_ID_REF="
								+ cust_id + " AND CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 AND CMD_METER_ID = (select max(CMD_METER_ID) from TBL_MD_CUSTOMERMETERDETAILS where CMD_CUST_ID_REF="
								+ cust_id + " AND CMD_SETNO = 1 AND CMD_METERCATEGORY = 1)),0," + str_OUID + ",'Y'," + (i + 1) + "," + int_nAId + ",sysDate,0)", null);
					}
				}
				int del_a = DB.executeUpdateEx("delete from mu_industrialmeters where CU_NAMECONTACTS_DETAIL_ID=" + int_nAId, null);
				if (del_a > 0)
					refreshTab = 11;
			} else {
				try {
					int_count = DB.getSQLValueEx(null, "select COUNT(*) from mu_industrialmeters where CU_NAMECONTACTS_DETAIL_ID=" + int_nAId) / meterSet;
					if (int_count > int_nOM) {
						DB.executeUpdateEx("delete from mu_industrialmeters where SETNO>" + int_nOM + " and CU_NAMECONTACTS_DETAIL_ID=" + int_nAId, null);
						refreshTab = 6;
					} else {
						for (int i = int_count; i < int_nOM && i < 4; ++i) {
							if (Ind_KWH == 1)
								insertIndustrial(cust_id, str_OUID, i + 1, int_nAId, "1");
							if (Ind_KVARH == 1)
								insertIndustrial(cust_id, str_OUID, i + 1, int_nAId, "2");
							if (Ind_MDI == 1)
								insertIndustrial(cust_id, str_OUID, i + 1, int_nAId, "3");
							refreshTab = 6;
						}
					}
				} catch (Exception e) {
					log.log(Level.WARNING, "NoOfMeters_Trf industrial", e); // Compiere: println, then the general meters are still deleted
				}
				int del = DB.executeUpdateEx("delete from mu_generalmeters where CU_NAMECONTACTS_DETAIL_ID=" + int_nAId, null);
				if (del > 0)
					refreshTab = 11;
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "NoOfMeters_Trf", e); // Compiere: println
		}
		// Compiere: 6 -> refreshWindow 13, 5 -> 12, 11 -> 12 and 13
		if (refreshTab == 6)
			CuCalloutUtil.refresh(WindowNo, mTab, "MU_IndustrialMeters");
		else if (refreshTab == 5)
			CuCalloutUtil.refresh(WindowNo, mTab, "MU_GeneralMeters");
		else if (refreshTab == 11)
			CuCalloutUtil.refresh(WindowNo, mTab, "MU_GeneralMeters", "MU_IndustrialMeters");
		return "";
	}

	/** one MU_INDUSTRIALMETERS row of NoOfMeters_Trf (same SQL text as Compiere, own id per row) */
	private static void insertIndustrial(int cust_id, String str_OUID, int setNo, int int_nAId, String meterType) {
		int j = CsSequence.nextId("MU_INDUSTRIALMETERS_SEQ");
		DB.executeUpdateEx("insert into mu_industrialmeters(AD_Client_ID,AD_Org_ID,Created,CreatedBy,mu_industrialmeters_id,FEEDER,"
				+ "DISTRIBUTIONTRANSFORMER,INITIALMR,ou_id,IsActive,SETNO,CU_NAMECONTACTS_DETAIL_ID,Updated,UpdatedBy,ISCOMBO,METERTYPE) values(0,0,sysdate,0,"
				+ j + ",(select distinct(CMD_F_ID_REF) from TBL_MD_CUSTOMERMETERDETAILS where CMD_CUST_ID_REF=" + cust_id
				+ " AND CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 AND CMD_METER_ID = (select max(CMD_METER_ID) from TBL_MD_CUSTOMERMETERDETAILS where  "
				+ "CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 AND CMD_CUST_ID_REF=" + cust_id + ")),(select distinct CMD_DT_ID_REF from TBL_MD_CUSTOMERMETERDETAILS "
				+ "where CMD_CUST_ID_REF=" + cust_id + " AND CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 AND CMD_METER_ID = (select max(CMD_METER_ID) from "
				+ "TBL_MD_CUSTOMERMETERDETAILS where  CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 AND CMD_CUST_ID_REF=" + cust_id + ")),0," + str_OUID + ",'Y',"
				+ setNo + "," + int_nAId + ",sysDate,0,'N','" + meterType + "')", null);
	}

	/**
	 * CU_Tariff_OtherCharges.OTHERCHARGES (window 1000383). Ticked: TOTALOTHERCHARGES = sum of the detail rows; when there are none, one
	 * detail row per TBL_MD_OTHERCHARGE (amount 0) is created. Unticked: TOTALOTHERCHARGES = 0 and the detail rows are deleted, then the
	 * Other Charges Detail tab (Compiere index 5) is reloaded.
	 */
	public String trf_OtherCharges(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		int int_nAId = CuCalloutUtil.detailId(mTab);
		if (value.toString().equals("true")) {
			if (int_nAId <= 0)
				return "";
			try {
				int sum = DB.getSQLValueEx(null, "select sum(amount) from cu_tariff_othercharges_detail where CU_NAMECONTACTS_DETAIL_ID=" + int_nAId);
				CuCalloutUtil.setTyped(mTab, "TOTALOTHERCHARGES", sum); // rs.getInt of the sum: no detail rows -> 0
				int cnt = DB.getSQLValueEx(null, "select count(*) from cu_tariff_othercharges_detail where CU_NAMECONTACTS_DETAIL_ID=" + int_nAId);
				if (cnt > 0)
					return "";
				for (int ocId : DB.getIDsEx(null, "select OC_ID from tbl_md_othercharge")) {
					int int_id = com.lesco.process.util.cu.tariff.TariffLoadViewDetails.otherChargesDetailId(); // AD_Sequence, as Compiere DB.getNextID (no Oracle sequence on LESCO)
					DB.executeUpdateEx("insert into cu_tariff_othercharges_detail(cu_othercharges_detail_id,CU_NAMECONTACTS_DETAIL_ID,Title,Amount,"
							+ "AD_Client_ID,AD_Org_ID,Created,CreatedBy,IsActive,Updated,UpdatedBy) values(" + int_id + "," + int_nAId + "," + ocId
							+ ",0,0,0,sysdate,0,'Y',sysdate,0)", null);
				}
			} catch (Exception e) {
				log.log(Level.WARNING, "trf_OtherCharges", e);
			}
			CuCalloutUtil.refresh(WindowNo, mTab, "CU_Tariff_OtherCharges_Detail"); // not in Compiere, see class comment
		} else {
			CuCalloutUtil.setTyped(mTab, "TOTALOTHERCHARGES", 0);
			if (int_nAId <= 0)
				return "";
			try {
				int int_count = DB.getSQLValueEx(null, "select count(*) from cu_tariff_othercharges_detail where CU_NAMECONTACTS_DETAIL_ID=" + int_nAId);
				if (int_count == 0)
					return "";
				DB.executeUpdateEx("delete from cu_tariff_othercharges_detail where CU_NAMECONTACTS_DETAIL_ID=" + int_nAId, null);
				CuCalloutUtil.refresh(WindowNo, mTab, "CU_Tariff_OtherCharges_Detail");
			} catch (Exception e) {
				log.log(Level.WARNING, "trf_OtherCharges", e);
			}
		}
		return "";
	}

	/**
	 * cu_othercharges.OTHERCHARGES (window 1000372 Misc Correction): as trf_OtherCharges on cu_othercharges_detail. Kept as in Compiere:
	 * the new ids are MAX(cu_othercharges_detail_id)+1, +2 ... (no sequence). Afterwards the Other Charges Detail tab (Compiere index 7) is
	 * reloaded (not when the rows already existed).
	 */
	public String str_OtherCharges(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		if (value.toString().equals("true")) {
			if (mTab.getValue("CU_NAMECONTACTS_DETAIL_ID") == null)
				return "";
			int int_nAId = CuCalloutUtil.detailId(mTab);
			try {
				int sum = DB.getSQLValueEx(null, "select sum(amount) from cu_othercharges_detail where CU_NAMECONTACTS_DETAIL_ID=" + int_nAId);
				CuCalloutUtil.setTyped(mTab, "TOTALOTHERCHARGES", sum);
				int cnt = DB.getSQLValueEx(null, "select count(*) from cu_othercharges_detail where CU_NAMECONTACTS_DETAIL_ID=" + int_nAId);
				if (cnt > 0)
					return "";
				// Compiere: int_id = 1000001, then overwritten by getInt of the MAX (always one row; 0 for an empty table)
				int int_id = DB.getSQLValueEx(null, "select Max(cu_othercharges_detail_id) from cu_othercharges_detail");
				for (int ocId : DB.getIDsEx(null, "select OC_ID from tbl_md_othercharge")) {
					++int_id;
					DB.executeUpdateEx("insert into cu_othercharges_detail(cu_othercharges_detail_id,CU_NAMECONTACTS_DETAIL_ID,Title,Amount,AD_Client_ID,"
							+ "AD_Org_ID,Created,CreatedBy,IsActive,Updated,UpdatedBy) values(" + int_id + "," + int_nAId + "," + ocId
							+ ",0,0,0,sysdate,0,'Y',sysdate,0)", null);
				}
			} catch (Exception e) {
				log.log(Level.WARNING, "str_OtherCharges", e);
			}
		} else {
			CuCalloutUtil.setTyped(mTab, "TOTALOTHERCHARGES", 0);
			if (mTab.getValue("CU_NAMECONTACTS_DETAIL_ID") == null)
				return "";
			try {
				DB.executeUpdateEx("delete from cu_othercharges_detail where CU_NAMECONTACTS_DETAIL_ID=" + CuCalloutUtil.detailId(mTab), null);
			} catch (Exception e) {
				log.log(Level.WARNING, "str_OtherCharges", e);
			}
		}
		CuCalloutUtil.refresh(WindowNo, mTab, "cu_othercharges_detail");
		return "";
	}

	/** cu_othercharges_detail.Amount (window 1000372): save the row, reload the Other Charges tab (Compiere index 6) */
	public String refreshTOC_Misc(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		mTab.dataSave(false);
		CuCalloutUtil.refresh(WindowNo, mTab, "cu_othercharges");
		return "";
	}

	/** CU_Tariff_OtherCharges_Detail.Amount (window 1000383): save the row, reload the Other Charges tab (Compiere index 4) */
	public String refreshTOC_Trf(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		mTab.dataSave(false);
		CuCalloutUtil.refresh(WindowNo, mTab, "CU_Tariff_OtherCharges");
		return "";
	}

	/**
	 * cu_misc_execdate.CUSTOMERTYPE (window 1000372): when the customer type changes, the attribute rows (cu_misc_cus_attributes) are
	 * recreated from TBL_MD_CUSTOMERTYPESATTRIBUTES of the new type, then the Customer Attributes tab (Compiere index 4) is reloaded.
	 */
	public String Callout4CustomerType(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		pint(value); // Compiere: Integer.parseInt of the value (not used further)
		try {
			if (mTab.getValue("CU_NAMECONTACTS_DETAIL_ID") == null)
				throw new IllegalStateException("no CU_NAMECONTACTS_DETAIL_ID"); // Compiere: NullPointerException in the try
			String nAId = String.valueOf(CuCalloutUtil.detailId(mTab));
			int cnt = DB.getSQLValueEx(null,
					"select count(*) from cu_misc_cus_attributes where CUSTOMERTYPE=" + value.toString() + " and CU_NAMECONTACTS_DETAIL_ID=" + nAId);
			if (cnt > 0)
				return "";
			DB.executeUpdateEx("delete from cu_misc_cus_attributes where CU_NAMECONTACTS_DETAIL_ID=" + nAId, null);
			for (int aId : DB.getIDsEx(null, "select CTA_ID from TBL_MD_CUSTOMERTYPESATTRIBUTES where CTA_Parent_Ref=" + value.toString())) {
				int id = CsSequence.nextId("CU_MISC_CUS_ATTRIBUTES_SEQ");
				DB.executeUpdateEx("insert into cu_misc_cus_attributes(AD_Client_ID,AD_Org_ID,isActive,Created,CreatedBy,Updated,UpdatedBy,"
						+ "cu_misc_cus_attributes_id,Attribute,CUSTOMERTYPE,CU_NAMECONTACTS_DETAIL_ID) values(0,0,'Y',sysdate,100,sysdate,100," + id + ","
						+ aId + "," + value.toString() + "," + nAId + ")", null);
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "Callout4CustomerType", e);
		}
		CuCalloutUtil.refresh(WindowNo, mTab, "cu_misc_cus_attributes");
		return "";
	}

	/** cu_connectioninfo.ELECTRICITYDUTY (windows 1000372 / 1000383): clear the government department code */
	public String Callout4ElectricityDuty(Properties ctx, int WindowNo, GridTab mTab, GridField mField, Object value) {
		if (value == null)
			return "";
		try {
			mTab.setValue("GOVTDEPARTMENTCODE", null);
		} catch (Exception e) {
			log.log(Level.WARNING, "Callout4ElectricityDuty", e);
		}
		return "";
	}
}
