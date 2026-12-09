package com.lesco.process.util.cu.tariff;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;
import com.lesco.process.util.cu.pbl_cls_NameContactsDocument;
import com.lesco.process.util.cu.pbl_cls_TariffLoadDocument;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_TariffLoadDocument.pbl_bln_CopyTariffLoadFromCustID</code> (E:\lesco, line 2953) and
 * <code>showHistory</code> (line 3896): the panel button "Change of Tariff/Load" (AD_Process 1000412) fills window 1000383 for a customer.
 * All statements are added to the transaction of the given document (pbl_cls_TariffLoadDocument), in Compiere's order:
 * CU_CONNECTIONINFO, CU_TARIFF_OTHERCHARGES, CU_CAPITALCOST, CU_TARIFF_METERCHANGED, CU_TARIFF_NOOFMETERS, CU_NAMECONTACTS_APPROVAL,
 * CU_TARIFF_BUTTONS, CU_TRF_BG, customer details + meters (CU_NAMECONTACTS_DETAIL / _METERS), CU_TARIFF_OTHERCHARGES_DETAIL,
 * CU_TARIFF_CATEGORY / CU_TARIFF_STREETLIGHT, MU_GENERALMETERS_R or MU_INDUSTRIALMETERS_R (removed meters), history (empty).
 * <p>
 * Kept as in Compiere:
 * <ul>
 * <li>a customer with an empty connection date or an empty application no cannot be copied (Compiere: rs.getDate(..).toString() /
 * str_APPNO.charAt(0) threw, return false); no customer row: every value stays empty</li>
 * <li>APPNO of CU_CONNECTIONINFO / CU_TRF_BG is only the first letter of the application no</li>
 * <li>connection type 3 is copied as 2; TOTALOTHERCHARGES is written unquoted</li>
 * <li>a customer with CUST_IS_BG = 1 and an active guarantee (MBG_STATUS = 1) gets one CU_TRF_BG row per guarantee of TBL_MD_BANKGURANTEE
 * (all statuses, ids from Oracle sequence IND_CU_BG_ID, BG_EXIST = MBG_ID); otherwise one empty CU_TRF_BG row</li>
 * <li>a street light customer without a TBL_MD_CUSTOMERSTREETLIGHTINFO row cannot be copied</li>
 * <li>the history tab stays empty: cls_UpdateHistory.pbl_al_CreateHistory returns nothing in Compiere (switched off unless cust id = -123)</li>
 * </ul>
 * Intended differences: ids come from Oracle sequences &lt;TABLE&gt;_SEQ through CsSequence (Compiere DB.getNextID); Compiere numbered the
 * street light rows id, id+1, ... from one getNextID (collides with the next user of the sequence): here each row gets its own
 * sequence value; ids Compiere fetched and never used (before the meter loops, for matched other charges, history) are not fetched;
 * ' in a text value is doubled.
 */
public final class TariffLoadCopy {

	private static final CLogger log = CLogger.getCLogger(TariffLoadCopy.class);

	/** was DB.getNextID(ctx, "&lt;TABLE&gt;") */
	public static final String SEQ_CONNECTIONINFO = "CU_CONNECTIONINFO_SEQ";
	public static final String SEQ_OTHERCHARGES = "CU_TARIFF_OTHERCHARGES_SEQ";
	/** CU_TARIFF_OTHERCHARGES_DETAIL has no Oracle sequence: the name is longer than 26 characters, so Compiere used AD_Sequence
	 * "CU_Tariff_OtherCharges_Detail" (see TariffLoadViewDetails.otherChargesDetailId) */
	public static final String SEQ_CAPITALCOST = "CU_CAPITALCOST_SEQ";
	public static final String SEQ_TRF_BG = "CU_TRF_BG_SEQ";
	public static final String SEQ_METERCHANGED = "CU_TARIFF_METERCHANGED_SEQ";
	public static final String SEQ_GENERALMETERS_R = "MU_GENERALMETERS_R_SEQ";
	public static final String SEQ_INDUSTRIALMETERS_R = "MU_INDUSTRIALMETERS_R_SEQ";
	public static final String SEQ_NOOFMETERS = "CU_TARIFF_NOOFMETERS_SEQ";
	public static final String SEQ_CATEGORY = "CU_TARIFF_CATEGORY_SEQ";
	public static final String SEQ_STREETLIGHT = "CU_TARIFF_STREETLIGHT_SEQ";
	public static final String SEQ_BUTTONS = "CU_TARIFF_BUTTONS_SEQ";

	private static final String CMD = "tbl_md_customermeterdetails";

	private TariffLoadCopy() {
	}

	/** was pbl_bln_CopyTariffLoadFromCustID(custId); self.m_int_recID = the new CU_NAMECONTACTS_DETAIL_ID */
	public static boolean pbl_bln_CopyTariffLoadFromCustID(pbl_cls_TariffLoadDocument self, int p_int_CustID) {
		if (!self.pbl_bln_addNewTable("tbl_md_customerothercharges", "select * from tbl_md_customerothercharges where COC_CUST_ID_REF=" + p_int_CustID)) {
			log.warning("CopyTariffLoadFromCustID: could not add OC table");
			return false;
		}
		if (!self.pbl_bln_addNewTable(CMD, "select * from tbl_md_customermeterdetails where CMD_CUST_ID_REF=" + p_int_CustID + " and cmd_meterstatus>=0")) {
			log.warning("CopyTariffLoadFromCustID: could not add Tbl_MD_CustomerMeterDetails");
			return false;
		}

		int int_CNo = 0, int_B_ID = 0, int_OU_ID = 0;
		String str_CONNECTIONTYPE = "", str_TARIFF = "", str_LOAD = "", str_ELECTRICITYDUTY = "", str_SEASONALCODE = "", str_SCCODE = "",
				str_INCOMETAXCODE = "", str_METERRENT = "", str_SERVICERENT = "", str_SUPPLYPOINTS = "", str_TOTALOTHERCHARGES = "",
				str_APPNO_LETTER = "";
		int int_IsStreetLight = 0, int_ISBG = 0;
		try {
			Map<String, Object> c = firstRow("select * from tbl_md_customers where cust_id=" + p_int_CustID);
			if (c != null) {
				int_CNo = i(c, "CUST_CONSUMERNO");
				int_B_ID = i(c, "CUST_B_ID_REF");
				int_OU_ID = i(c, "CUST_OU_ID_REF");
				if (c.get("CUST_DATEOFCONNECTION") == null)
					throw new IllegalStateException("CUST_DATEOFCONNECTION is empty"); // Compiere: getDate(..).toString() threw
				str_CONNECTIONTYPE = s(c, "CUST_CONNECTIONTYPE");
				str_TARIFF = s(c, "CUST_TRF_ID_REF");
				str_LOAD = s(c, "CUST_LOAD");
				str_ELECTRICITYDUTY = s(c, "CUST_ELECTRICITYDUTY");
				str_SEASONALCODE = s(c, "CUST_SEASONALCODE");
				str_SCCODE = s(c, "CUST_SCC_ID_REF");
				str_INCOMETAXCODE = s(c, "CUST_INCOMETAXCODE");
				str_METERRENT = s(c, "CUST_METERRENT");
				str_SERVICERENT = s(c, "CUST_SERVICERENT");
				str_SUPPLYPOINTS = s(c, "CUST_SUPPLYPOINTS");
				str_TOTALOTHERCHARGES = s(c, "CUST_TOTALOTHERCHARGES");
				int_IsStreetLight = i(c, "CUST_ISSTREETLIGHT");
				String str_APPNO = s(c, "CUST_APPLICATIONNO");
				str_APPNO_LETTER = str_APPNO.charAt(0) + ""; // kept as in Compiere: empty application no -> exception -> false
				int_ISBG = i(c, "CUST_IS_BG");
			} else {
				log.info("CopyTariffLoadFromCustID: customer " + p_int_CustID + " not found (No Rows)");
			}
		} catch (Exception ex) {
			log.log(Level.WARNING, "CopyTariffLoadFromCustID: customer " + p_int_CustID, ex);
			return false;
		}

		int detailId = self.m_int_recID = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!self.pbl_bln_DelFromTariffLoad(detailId))
			return false;

		String str_RefNo = "" + int_B_ID + "-" + int_OU_ID + "-" + (int_CNo);

		ArrayList<String> al_CustDetails;
		try {
			al_CustDetails = Cp52CustomerDetails.loadCustomerDetails(p_int_CustID, detailId);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + p_int_CustID, e);
			return false; // as the Ref No / Name Contacts ports
		}
		ArrayList<String> al_HistoryQuery = showHistory(p_int_CustID, detailId);

		// ---- Tariff & Load
		int int_CU_CONNECTIONINFO_ID = CsSequence.nextId(SEQ_CONNECTIONINFO);
		if ("3".equals(str_CONNECTIONTYPE))
			str_CONNECTIONTYPE = "2";
		String str_InsertQuery2 = "insert into CU_CONNECTIONINFO(CU_NAMECONTACTS_DETAIL_ID,CU_CONNECTIONINFO_ID,CONNECTIONTYPE,REFERENCENO,TARIFF,"
				+ "LOAD,EXECUTIONDATE,ELECTRICITYDUTY,SEASONALCODE,STANDARDCLASSIFICATIONCODE,INCOMETAXCODE,METERRENT,SERVICERENT,SUPPLYPOINTS,"
				+ "APPNO ,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + int_CU_CONNECTIONINFO_ID
				+ "," + q(str_CONNECTIONTYPE) + "," + q(str_RefNo) + "," + q(str_TARIFF) + "," + q(str_LOAD) + ",sysdate," + q(str_ELECTRICITYDUTY)
				+ "," + q(str_SEASONALCODE) + "," + q(str_SCCODE) + "," + q(str_INCOMETAXCODE) + "," + q(str_METERRENT) + "," + q(str_SERVICERENT)
				+ "," + q(str_SUPPLYPOINTS) + "," + q(str_APPNO_LETTER) + ",0,0,'Y',sysdate,sysdate,0,0)";

		// ---- Other charges
		int int_CU_OTHERCHARGES_ID = CsSequence.nextId(SEQ_OTHERCHARGES);
		String str_OC = "'N'";
		try {
			if (Integer.parseInt(str_TOTALOTHERCHARGES) > 0)
				str_OC = "'Y'";
		} catch (Exception p_obj_ex) {
			// Compiere: not a number -> 'N'
		}
		String str_InsertQuery3 = "insert into CU_TARIFF_OTHERCHARGES(CU_NAMECONTACTS_DETAIL_ID,CU_OTHERCHARGES_ID,OTHERCHARGES,TOTALOTHERCHARGES,"
				+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + int_CU_OTHERCHARGES_ID + ","
				+ str_OC + "," + str_TOTALOTHERCHARGES + ",0,0,'Y',sysdate,sysdate,0,0)"; // TOTALOTHERCHARGES unquoted, as in Compiere

		ArrayList<String> al_OCD_Queries = new ArrayList<>();
		ArrayList<String> al_OC_IDs = new ArrayList<>();
		while (self.pbl_bln_isNextRowAvailable("tbl_md_customerothercharges")) {
			al_OC_IDs.add(self.pbl_str_getData("tbl_md_customerothercharges", "COC_OC_ID_REF"));
			int int_CU_OCD_ID = TariffLoadViewDetails.otherChargesDetailId();
			al_OCD_Queries.add("insert into CU_TARIFF_OTHERCHARGES_DETAIL(CU_NAMECONTACTS_DETAIL_ID,cu_othercharges_detail_ID,AMOUNT,TITLE,"
					+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + int_CU_OCD_ID + ","
					+ q(self.pbl_str_getData("tbl_md_customerothercharges", "COC_OTHERCHARGESAMOUNT")) + ","
					+ q(self.pbl_str_getData("tbl_md_customerothercharges", "COC_OC_ID_REF")) + ",0,0,'Y',sysdate,sysdate,0,0)");
		}
		// every other charge the customer does not have: amount 0
		if (self.pbl_bln_addNewTable("OtherCharges", "select OC_ID from tbl_md_othercharge")) {
			while (self.pbl_bln_isNextRowAvailable("OtherCharges")) {
				String str_OC_ID = self.pbl_str_getData("OtherCharges", "OC_ID");
				boolean bln_IsMatched = false;
				for (String id : al_OC_IDs) {
					if (String.valueOf(str_OC_ID).equals(String.valueOf(id)))
						bln_IsMatched = true;
				}
				if (!bln_IsMatched) {
					int int_CU_OCD_ID = TariffLoadViewDetails.otherChargesDetailId();
					al_OCD_Queries.add("Insert Into CU_TARIFF_OTHERCHARGES_DETAIL(CU_NAMECONTACTS_DETAIL_ID,cu_othercharges_detail_ID,AMOUNT,TITLE,"
							+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + int_CU_OCD_ID + ",0,"
							+ str_OC_ID + ",0,0,'Y',sysdate,sysdate,0,0)");
				}
			}
		}

		// ---- Capital cost & security
		int int_CU_CAPITALCOST_ID = CsSequence.nextId(SEQ_CAPITALCOST);
		String str_InsertQuery4 = "Insert into CU_CAPITALCOST (CU_NAMECONTACTS_DETAIL_ID,CU_CAPITALCOST_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,"
				+ "UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + int_CU_CAPITALCOST_ID + ",0,0,'Y',sysdate,sysdate,0,0)";

		// ---- Bank guarantee
		int int_cu_trf_bg_ID = CsSequence.nextId(SEQ_TRF_BG);
		int int_BG_FOUND = 0;
		if (int_ISBG == 1) {
			try {
				if (firstRow("select * from tbl_md_bankgurantee where MBG_STATUS = 1 AND mbg_cust_id_ref=" + p_int_CustID) != null)
					int_BG_FOUND = 1;
				else
					log.info("Bank Guarantee Master Record Not found");
			} catch (Exception p_obj_ex) {
				log.log(Level.WARNING, "CopyTariffLoadFromCustID: bank guarantee", p_obj_ex);
				return false;
			}
		}
		String str_BGQuery = "Insert into cu_trf_bg (cu_trf_bg_ID,CU_NAMECONTACTS_DETAIL_ID,APPNO,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,"
				+ "CREATEDBY,UPDATEDBY) values(" + int_cu_trf_bg_ID + "," + detailId + "," + text(str_APPNO_LETTER) + ",0,0,'Y',sysdate,sysdate,0,0)";
		if (int_ISBG == 1 && int_BG_FOUND == 1) {
			// Compiere built a VALUES insert of the active guarantee first and then replaced it by this one (all guarantees of the customer)
			str_BGQuery = "Insert into CU_TRF_BG (BG_EXIST,CU_TRF_BG_ID,CU_NAMECONTACTS_DETAIL_ID,APPNO,BG_INVOLVED,BANK_NAME,AMOUNT,START_DATE,"
					+ "EXPIRY_DATE,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) SELECT MBG_ID , IND_CU_BG_ID.NEXTVAL ,"
					+ detailId + "," + text(str_APPNO_LETTER) + ",'N',MBG_BANK_NAME,MBG_AMOUNT,REPLACE(MBG_START_DATE, ' 00:00:00.0', '' ),"
					+ "REPLACE(MBG_EXPIRY_DATE, ' 00:00:00.0', '' ),0,0,'Y',sysdate,sysdate,0,0 FROM TBL_MD_BANKGURANTEE  where MBG_CUST_ID_REF = "
					+ p_int_CustID;
		}

		// ---- Meter changed
		int int_CU_TARIFF_METERCHANGED_ID = CsSequence.nextId(SEQ_METERCHANGED);
		String str_InsertQuery5 = "Insert into CU_TARIFF_METERCHANGED (CU_TARIFF_METERCHANGED_ID,CU_NAMECONTACTS_DETAIL_ID,AD_CLIENT_ID,AD_ORG_ID,"
				+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_CU_TARIFF_METERCHANGED_ID + "," + detailId
				+ ",0,0,'Y',sysdate,sysdate,0,0)";

		// ---- Removed meters (the current meters of the customer)
		ArrayList<String> al_CMD_Queries = new ArrayList<>();
		if (null != str_CONNECTIONTYPE && str_CONNECTIONTYPE.equals("1")) {
			while (self.pbl_bln_isNextRowAvailable(CMD)) {
				int id = CsSequence.nextId(SEQ_GENERALMETERS_R);
				al_CMD_Queries.add("insert into MU_GENERALMETERS_R(CU_NAMECONTACTS_DETAIL_ID,MU_GENERALMETERS_R_ID,METER_SEQ_NO,FEEDER,"
						+ "DISTRIBUTIONTRANSFORMER,METERNUMBER,LOCATION,MANUFACTURER,METERCODE,MULTIPLYFACTOR,METERRANGE,PREVIOUSMR,FINALMR,"
						+ "UNITSADVANCED,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + id + ","
						+ cmd(self, "CMD_SETNO") + "," + q(cmd(self, "CMD_F_ID_REF")) + "," + q(cmd(self, "CMD_DT_ID_REF")) + ","
						+ q(cmd(self, "CMD_METERNUMBER")) + "," + q(cmd(self, "CMD_ML_ID_REF")) + "," + q(cmd(self, "CMD_MANUF_ID_REF")) + ","
						+ q(cmd(self, "CMD_MT_ID_REF")) + "," + q(cmd(self, "CMD_MULTIPLYINGFACTOR")) + "," + q(cmd(self, "CMD_METERRANGE")) + ","
						+ q(cmd(self, "CMD_PRESENTREADING")) + "," + q(cmd(self, "CMD_PRESENTREADING")) + ",0,0,0,'Y',sysdate,sysdate,0,0)");
			}
		} else if (null != str_CONNECTIONTYPE && (str_CONNECTIONTYPE.equals("2") || str_CONNECTIONTYPE.equals("3"))) {
			while (self.pbl_bln_isNextRowAvailable(CMD)) {
				String str_MeterType = cmd(self, "CMD_METERCATEGORY");
				String str_Feeder_Col = "", str_Feeder_Value = "", str_KVARH_Col = "", str_KVARH_Value = "", str_ResetNo_Col = "",
						str_ResetNo_Value = "", str_MRange_Col = "", str_MRange_Value = "";
				if ("1".equals(str_MeterType)) { // KWH
					str_Feeder_Col = "FEEDER,";
					str_Feeder_Value = q(cmd(self, "CMD_F_ID_REF")) + ",";
					str_MRange_Col = "METERRANGE,";
					str_MRange_Value = q(cmd(self, "CMD_METERRANGE")) + ",";
				} else if ("2".equals(str_MeterType)) { // KVARH
					str_KVARH_Col = "KVARH_Code,";
					str_KVARH_Value = q(cmd(self, "CMD_KVARHCODE")) + ",";
					str_MRange_Col = "METERRANGE,";
					str_MRange_Value = q(cmd(self, "CMD_METERRANGE")) + ",";
				} else if ("3".equals(str_MeterType)) { // MDI
					str_ResetNo_Col = "RESETNO,";
					str_ResetNo_Value = q(cmd(self, "CMD_RESETNO")) + ",";
				}
				al_CMD_Queries.add("insert into MU_INDUSTRIALMETERS_R(CU_NAMECONTACTS_DETAIL_ID,MU_INDUSTRIALMETERS_R_ID,SETNO,METERTYPE,"
						+ str_Feeder_Col + str_KVARH_Col + str_ResetNo_Col + "METERNO,DISTRIBUTIONTRANSFORMER,LOCATION,MANUFACTURER,METERCODE,"
						+ "MULTIPLYFACTOR," + str_MRange_Col + "PREVIOUSMR,FINALMR,UNITSADVANCED,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,"
						+ "CREATEDBY,UPDATEDBY) values(" + detailId + "," + CsSequence.nextId(SEQ_INDUSTRIALMETERS_R) + "," + cmd(self, "CMD_SETNO")
						+ "," + cmd(self, "CMD_METERCATEGORY") + "," + str_Feeder_Value + str_KVARH_Value + str_ResetNo_Value
						+ q(cmd(self, "CMD_METERNUMBER")) + "," + q(cmd(self, "CMD_DT_ID_REF")) + "," + q(cmd(self, "CMD_ML_ID_REF")) + ","
						+ q(cmd(self, "CMD_MANUF_ID_REF")) + "," + q(cmd(self, "CMD_MT_ID_REF")) + "," + q(cmd(self, "CMD_MULTIPLYINGFACTOR")) + ","
						+ str_MRange_Value + q(cmd(self, "CMD_PRESENTREADING")) + "," + q(cmd(self, "CMD_PRESENTREADING")) + ",0,"
						+ "0,0,'Y',sysdate,sysdate,0,0)");
			}
		}

		// ---- No of meters / sets
		int int_CU_TARIFF_NOOFMETERS_ID = CsSequence.nextId(SEQ_NOOFMETERS);
		String str_InsertQuery6 = "Insert into CU_TARIFF_NOOFMETERS (CU_TARIFF_NOOFMETERS_ID,CU_NAMECONTACTS_DETAIL_ID,AD_CLIENT_ID,AD_ORG_ID,"
				+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_CU_TARIFF_NOOFMETERS_ID + "," + detailId
				+ ",0,0,'Y',sysdate,sysdate,0,0)";

		// ---- Street light category / details
		ArrayList<String> al_StreetLight_Queries = new ArrayList<>();
		int int_CU_TARIFF_CATEGORY_ID = CsSequence.nextId(SEQ_CATEGORY);
		if (1 == int_IsStreetLight) {
			if (!self.pbl_bln_addNewTable("tbl_md_customerstreetlightinfo",
					"select * from tbl_md_customerstreetlightinfo where csli_cust_id_ref=" + p_int_CustID)) {
				log.warning("CopyTariffLoadFromCustID: could not add Tbl_MD_CustomerStreetLightInfo");
				return false;
			}
			if (!self.pbl_bln_isNextRowAvailable("tbl_md_customerstreetlightinfo")) {
				log.warning("CopyTariffLoadFromCustID: no Tbl_MD_CustomerStreetLightInfo record whereas IsStreetLight=1");
				return false;
			}
			al_StreetLight_Queries.add("Insert into CU_TARIFF_Category (CU_TARIFF_CATEGORY_ID,CU_NAMECONTACTS_DETAIL_ID,STREETLIGHTCATEGORY,"
					+ "LINELENGTH,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_CU_TARIFF_CATEGORY_ID + ","
					+ detailId + "," + q(self.pbl_str_getData("tbl_md_customerstreetlightinfo", "CSLI_SLC_ID_REF")) + ","
					+ q(self.pbl_str_getData("tbl_md_customerstreetlightinfo", "CSLI_LENGTH")) + ",0,0,'Y',sysdate,sysdate,0,0)");
			if (self.pbl_bln_addNewTable("tbl_md_customerstreetlightdeta",
					"select * from tbl_md_customerstreetlightdeta where CSLD_CUST_ID_REF=" + p_int_CustID)) {
				String t = "tbl_md_customerstreetlightdeta";
				int int_TotalRecords = 0;
				while (self.pbl_bln_isNextRowAvailable(t)) {
					int_TotalRecords++;
					al_StreetLight_Queries.add("Insert into CU_TARIFF_STREETLIGHT (CU_TARIFF_STREETLIGHT_ID,CU_NAMECONTACTS_DETAIL_ID,WATTAGE,"
							+ "WAPDABULB,LOCALBODYBULB,LOCALBODYTUBE,LOCALBODYLAMP,TOTALWATTAGE,REMARKS,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,"
							+ "UPDATED,CREATEDBY,UPDATEDBY) values(" + CsSequence.nextId(SEQ_STREETLIGHT) + "," + detailId + ","
							+ q(self.pbl_str_getData(t, "CSLD_WC_ID_REF")) + "," + q(self.pbl_str_getData(t, "CSLD_WAPDABULB")) + ","
							+ q(self.pbl_str_getData(t, "CSLD_LOCALBODYBULB")) + "," + q(self.pbl_str_getData(t, "CSLD_LOCALBODYTUBE")) + ","
							+ q(self.pbl_str_getData(t, "CSLD_LOCALBODYLAMP")) + "," + q(self.pbl_str_getData(t, "CSLD_TOTALWATTAGE")) + ","
							+ q(self.pbl_str_getData(t, "CSLD_REMARKS")) + ",0,0,'Y',sysdate,sysdate,0,0)");
				}
				if (int_TotalRecords < 15) { // one empty row to add more wattages
					al_StreetLight_Queries.add("Insert into CU_TARIFF_STREETLIGHT (CU_TARIFF_STREETLIGHT_ID,CU_NAMECONTACTS_DETAIL_ID,WATTAGE,"
							+ "WAPDABULB,LOCALBODYBULB,LOCALBODYTUBE,LOCALBODYLAMP,TOTALWATTAGE,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,"
							+ "CREATEDBY,UPDATEDBY) values(" + CsSequence.nextId(SEQ_STREETLIGHT) + "," + detailId + ",1,0,0,0,0,0,"
							+ "0,0,'Y',sysdate,sysdate,0,0)");
				}
			}
		} else {
			al_StreetLight_Queries.add("Insert into CU_TARIFF_Category (CU_TARIFF_CATEGORY_ID,CU_NAMECONTACTS_DETAIL_ID,AD_CLIENT_ID,AD_ORG_ID,"
					+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_CU_TARIFF_CATEGORY_ID + "," + detailId
					+ ",0,0,'Y',sysdate,sysdate,0,0)");
		}

		// ---- Approval / Buttons
		int int_CU_NAMECONTACTS_APPROVAL_ID = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_APPROVAL);
		String str_InsertQuery7 = "Insert into CU_NAMECONTACTS_APPROVAL (CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_APPROVAL_ID,AD_CLIENT_ID,AD_ORG_ID,"
				+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + int_CU_NAMECONTACTS_APPROVAL_ID
				+ ",0,0,'Y',sysdate,sysdate,0,0)";
		int int_CU_TARIFF_BUTTONS_ID = CsSequence.nextId(SEQ_BUTTONS);
		String str_InsertQuery8 = "Insert into CU_TARIFF_BUTTONS (CU_NAMECONTACTS_DETAIL_ID,CU_TARIFF_BUTTONS_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,"
				+ "CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + int_CU_TARIFF_BUTTONS_ID + ",0,0,'Y',sysdate,sysdate,0,0)";

		// ---- Compiere order
		boolean ok = true;
		for (String sql : new String[] { str_InsertQuery2, str_InsertQuery3, str_InsertQuery4, str_InsertQuery5, str_InsertQuery6,
				str_InsertQuery7, str_InsertQuery8, str_BGQuery }) {
			if (ok)
				ok = self.pbl_bln_AddToTransaction(sql);
		}
		for (ArrayList<String> list : java.util.Arrays.asList(al_CustDetails, al_OCD_Queries, al_StreetLight_Queries, al_CMD_Queries,
				al_HistoryQuery)) {
			if (list == null)
				continue;
			for (String sql : list) {
				if (ok)
					ok = self.pbl_bln_AddToTransaction(sql);
			}
		}
		return ok;
	}

	/**
	 * was showHistory(custId, detailId): CU_NAMECONTACTS_HISTORY rows of earlier approved Change of Tariff/Load documents (TBL_CUSTOMER,
	 * TBL_CONNECTIONINFO, TBL_MISCINFO, TBL_STREETLIGHTINFO, TBL_OTHERCHARGESDETAILS). cls_UpdateHistory.pbl_al_CreateHistory returns an
	 * empty list in Compiere for every real customer (switched off: only cust id -123 is processed), so this always returns an empty list.
	 */
	public static ArrayList<String> showHistory(int p_int_Cust_ID, int p_int_ParentLink_ID) {
		return new ArrayList<>();
	}

	// ---------------------------------------------------------------- helpers

	private static String cmd(pbl_cls_TariffLoadDocument self, String col) {
		return self.pbl_str_getData(CMD, col);
	}

	/** was pvt_MakeQueryValue */
	private static String q(String v) {
		return pbl_cls_TariffLoadDocument.q(v);
	}

	/** Compiere's '" + value + "' (always quoted), ' doubled */
	private static String text(String v) {
		return "'" + (v == null ? "" : v).replace("'", "''") + "'";
	}

	/** rs.getString semantics of a column of {@link #firstRow(String)} (numbers without ".0"; null stays null) */
	private static String s(Map<String, Object> row, String col) {
		Object o = row.get(col);
		if (o == null)
			return null;
		if (o instanceof BigDecimal)
			return ((BigDecimal) o).toPlainString();
		return o.toString();
	}

	/** rs.getInt semantics */
	private static int i(Map<String, Object> row, String col) {
		Object o = row.get(col);
		return o instanceof Number ? ((Number) o).intValue() : 0;
	}

	/** first row (COLUMN -&gt; value) or null when there is none; SQL errors are thrown (Compiere: exception -&gt; return false) */
	static Map<String, Object> firstRow(String sql) throws SQLException {
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(sql, null);
			rs = ps.executeQuery();
			if (!rs.next())
				return null;
			Map<String, Object> row = new HashMap<>();
			int n = rs.getMetaData().getColumnCount();
			for (int k = 1; k <= n; k++)
				row.put(rs.getMetaData().getColumnName(k).toUpperCase(), rs.getObject(k));
			return row;
		} finally {
			DB.close(rs, ps);
		}
	}
}
