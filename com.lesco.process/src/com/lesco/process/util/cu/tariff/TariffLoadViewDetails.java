package com.lesco.process.util.cu.tariff;

import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_NameContactsDocument;

/**
 * Port of the Change of Tariff/Load part (document type 12) of Compiere <code>org.compiere.lesco.pbl_cls_CU_ViewDetails</code>
 * (E:\lesco): it loads a saved Change of Tariff/Load document back into window 1000383, for Edit (CANSUBMIT 1) and View Details
 * (CANSUBMIT 0) of the Customer Updates Queue (Compiere pbl_cls_CustomerUpdatesFilter: both open window 1000383).
 * <ul>
 * <li>pbl_bln_DelTariffLoadWindow (line 7912): delete the window rows of one id</li>
 * <li>pbl_bln_LoadTariffLoad (line 18-1543): customer details + meters, Tariff Correction (CU_CONNECTIONINFO), Other Charges (+ detail
 * rows, one per TBL_MD_OTHERCHARGE), Capital Cost &amp; Security (from TBL_BILLINSTALLMENT type 12 / 13), removed meters (from the MR
 * detail of the document), installed meters (TBL_METERDETAILS), No of Meters, Meter Changed, street light category / fixtures, approval,
 * buttons (DOCID / STATUS / CANSUBMIT) and bank guarantees (TBL_BANKGURANTEE); commit or rollback as Compiere</li>
 * </ul>
 * Not ported: pbl_bln_ClearTariffLoadWindow (line 8167) - every call of it in Compiere is commented out.
 * <p>
 * Same SQL as Compiere. Differences: ' in a text value is doubled; ids come from the same Oracle sequences through CsSequence, except
 * CU_TARIFF_OTHERCHARGES_DETAIL (29 characters: Compiere's MSequence takes AD_Sequence "CU_Tariff_OtherCharges_Detail" for names longer
 * than 26, so the same AD_Sequence row is used through DB.getNextID). An exception (e.g. a capital cost amount with decimals that
 * Integer.parseInt cannot read; Compiere let it escape and never ended the transaction) rolls back and returns false. Ids of the
 * TBL_MD_OTHERCHARGE detail rows are only taken for rows that are inserted (Compiere took one per charge, also for skipped ones), and the
 * unused ids of Compiere (ACT_BANKGURANTEE per bank guarantee, the CU_TARIFF_CATEGORY id of a non street light tariff) are not taken.
 * <p>
 * Kept as in Compiere: the load fails (false) when the customer row has no connection date or no / an empty application no
 * (rs.getDate(..).toString() / str_APPNO.charAt(0) threw); a capital cost / security row without payment date writes to_date('null',...)
 * and fails the load; BANKCODE_CC / _S, the street light values and BG_AMOUNT are put into the SQL unquoted; METERCODE of an installed
 * general meter is "manufacturer id" + "meter code" as one number; the delete removes CU_BG (not CU_TRF_BG).
 */
public class TariffLoadViewDetails {

	private static final CLogger log = CLogger.getCLogger(TariffLoadViewDetails.class);

	/** was DB.getNextID(ctx, "&lt;TABLE&gt;") = Oracle sequence &lt;TABLE&gt;_SEQ (table name up to 26 characters) */
	public static final String SEQ_CONNECTIONINFO = "CU_CONNECTIONINFO_SEQ", SEQ_OTHERCHARGES = "CU_TARIFF_OTHERCHARGES_SEQ",
			SEQ_CAPITALCOST = "CU_CAPITALCOST_SEQ", SEQ_GENERALMETERS_R = "MU_GENERALMETERS_R_SEQ",
			SEQ_INDUSTRIALMETERS_R = "MU_INDUSTRIALMETERS_R_SEQ", SEQ_GENERALMETERS = "MU_GENERALMETERS_SEQ",
			SEQ_INDUSTRIALMETERS = "MU_INDUSTRIALMETERS_SEQ", SEQ_NOOFMETERS = "CU_TARIFF_NOOFMETERS_SEQ",
			SEQ_METERCHANGED = "CU_TARIFF_METERCHANGED_SEQ", SEQ_CATEGORY = "CU_TARIFF_CATEGORY_SEQ", SEQ_STREETLIGHT = "CU_TARIFF_STREETLIGHT_SEQ",
			SEQ_BUTTONS = "CU_TARIFF_BUTTONS_SEQ", SEQ_TRF_BG = "CU_TRF_BG_SEQ";
	/** was DB.getNextID(ctx, "CU_TARIFF_OTHERCHARGES_DETAIL"): name longer than 26 -&gt; AD_Sequence row (exact name as in AD_Sequence) */
	public static final String ADSEQ_OTHERCHARGES_DETAIL = "CU_Tariff_OtherCharges_Detail";

	/** the new CU_NAMECONTACTS_DETAIL_ID (window record to open) */
	public int m_int_recid = 0;

	// ---------------------------------------------------------------- delete the window rows

	/** was pbl_bln_DelTariffLoadWindow (line 7912). Kept as in Compiere: CU_BG is deleted, not CU_TRF_BG. */
	public boolean pbl_bln_DelTariffLoadWindow(pbl_cls_Document p_Doc, int p_int_recID) {
		String[] tables = { "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history", "cu_connectioninfo",
				"cu_tariff_othercharges", "cu_tariff_othercharges_detail", "cu_capitalcost", "cu_tariff_meterchanged", "mu_generalmeters_r",
				"mu_industrialmeters_r", "mu_generalmeters", "mu_industrialmeters", "cu_tariff_noofmeters", "cu_tariff_category",
				"cu_tariff_streetlight", "cu_namecontacts_approval", "cu_tariff_buttons", "cu_bg" };
		boolean ok = true;
		for (String t : tables) {
			if (ok)
				ok = p_Doc.pbl_bln_AddToTransaction("delete from " + t + " where CU_NAMECONTACTS_DETAIL_ID=" + p_int_recID);
		}
		return ok;
	}

	// ---------------------------------------------------------------- load

	/** was pbl_bln_LoadTariffLoad(p_obj_UserData, p_int_CU_Doc_ID, p_int_CanSubmit) */
	public boolean pbl_bln_LoadTariffLoad(pbl_cls_Document d, int docId, int canSubmit) {
		try {
			return load(d, docId, canSubmit);
		} catch (Exception e) {
			// Compiere: the exception escaped and the transaction was never ended; here: rollback, load failed
			log.log(Level.WARNING, "LoadTariffLoad " + docId, e);
			d.pbl_bln_RollbackTransaction();
			return false;
		}
	}

	private boolean load(pbl_cls_Document d, int docId, int canSubmit) {
		int version = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + docId);
		String execDate = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("select doc_executiondate from tbl_doc_index where doc_id=" + docId);
		String status = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select docs_name from tbl_doc_status where docs_id=(select doc_docs_id_ref from tbl_doc_index where doc_id=" + docId + ")");
		int custId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref=" + docId);

		if (!d.pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + docId + " and ucust_version=" + version))
			return false;
		if (!d.pbl_bln_isNextRowAvailable("tbl_customer"))
			return false; // TBL_Customer record Not Found
		if (!d.pbl_bln_addNewTable("tbl_connectioninfo",
				"select * from tbl_connectioninfo where uci_doc_id_ref=" + docId + " and uci_version=" + version))
			return false;
		if (!d.pbl_bln_isNextRowAvailable("tbl_connectioninfo"))
			return false; // Tbl_ConnectionInfo record Not Found
		if (!d.pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where umi_doc_id_ref=" + docId + " and umi_version=" + version))
			return false;
		if (!d.pbl_bln_isNextRowAvailable("tbl_miscinfo"))
			return false; // Tbl_MiscInfo record Not Found
		if (!d.pbl_bln_addNewTable("tbl_streetlightinfo",
				"select * from tbl_streetlightinfo where ucsli_doc_id_ref=" + docId + " and ucsli_version=" + version))
			return false;
		if (!d.pbl_bln_addNewTable("tbl_streetlightdetail",
				"select * from tbl_streetlightdetail where ucsld_doc_id_ref=" + docId + " and ucsld_version=" + version))
			return false;
		if (!d.pbl_bln_addNewTable("tbl_otherchargesdetails",
				"select * from tbl_otherchargesdetails where ucocd_doc_id_ref=" + docId + " and ucocd_version=" + version))
			return false;
		if (!d.pbl_bln_addNewTable("tbl_meterdetails",
				"select * from tbl_meterdetails where ucmd_doc_id_ref=" + docId + " and ucmd_version=" + version))
			return false;
		if (!d.pbl_bln_addNewTable("tbl_mrdetail", "select * from tbl_mrdetail where umrd_doc_id_ref=" + docId + " and umrd_version=" + version))
			return false;
		if (!d.pbl_bln_addNewTable("tbl_bankgurantee",
				"select * from tbl_bankgurantee where bg_doc_id_ref=" + docId + " and bg_version=" + version))
			return false;
		d.pbl_bln_addNewTable("capitalCost", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + docId
				+ " and UBI_INSTALLMENTTYPE=12 and UBI_VERSION=" + version + "");
		d.pbl_bln_addNewTable("securityAmount", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + docId
				+ " and UBI_INSTALLMENTTYPE=13 and UBI_VERSION=" + version + "");

		// customer master row (Compiere: an open ResultSet; only the OU and the first letter of the application no are used)
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from tbl_md_customers where cust_id=" + custId);
		int ouId = 0;
		String appNoLetter = "";
		if (c != null) {
			ouId = pbl_cls_DBChecks.getInt(c, "CUST_OU_ID_REF");
			String appNo = s(c, "CUST_APPLICATIONNO");
			// kept as in Compiere: rs.getDate(CUST_DATEOFCONNECTION).toString() / str_APPNO.charAt(0) threw -> return false
			if (c.get("CUST_DATEOFCONNECTION") == null || appNo == null || appNo.isEmpty())
				return false;
			appNoLetter = appNo.charAt(0) + "";
		}
		Map<String, Object> v0 = pbl_cls_DBChecks.pbl_stc_map_firstRow(
				"select ucust_connectiontype_ref from tbl_customer where ucust_doc_id_ref=" + docId + " and ucust_version = 0");
		int connTypeOld = pbl_cls_DBChecks.getInt(v0, "UCUST_CONNECTIONTYPE_REF");
		String connTypeStr = d.pbl_str_getData("tbl_customer", "ucust_connectiontype_ref");

		int detailId = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		// (Compiere also built the reference no from the ids here with cls_ReferenceNo_Parser; the value was never used)

		ArrayList<String> custDetails;
		try {
			custDetails = Cp52CustomerDetails.loadCustomerDetails(custId, detailId);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + custId, e);
			return false;
		}
		if (custDetails == null)
			return false;
		custDetails.add("UPDATE CU_NAMECONTACTS_DETAIL  SET  ACR_DOC_ID_REF =" + docId + " WHERE CU_NAMECONTACTS_DETAIL_ID = " + detailId);

		// ---------- Tariff Correction (CU_CONNECTIONINFO)
		int connectionInfoId = CsSequence.nextId(SEQ_CONNECTIONINFO);
		String connType = d.pbl_str_getData("tbl_customer", "ucust_connectiontype_ref");
		if ("3".equals(connType))
			connType = "2";
		String ci = "tbl_connectioninfo", mi = "tbl_miscinfo";
		String insConnectionInfo = "insert into CU_CONNECTIONINFO(CU_NAMECONTACTS_DETAIL_ID,CU_CONNECTIONINFO_ID,CONNECTIONTYPE,REFERENCENO,TARIFF,"
				+ "LOAD,EXECUTIONDATE,ELECTRICITYDUTY,APPNO,SEASONALCODE,STANDARDCLASSIFICATIONCODE,INCOMETAXCODE,METERRENT,SERVICERENT,"
				+ "TRANSFORMERCODE,SUPPLYPOINTS, CUST_ISZRIC_CODE , ISAMR ,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values("
				+ detailId + "," + connectionInfoId + "," + q(connType) + ","
				+ q(d.pbl_str_getData("tbl_customer", "ucust_b_id_ref") + "-" + d.pbl_str_getData("tbl_customer", "ucust_ou_id_ref") + "-"
						+ d.pbl_str_getData("tbl_customer", "ucust_consumerno"))
				+ "," + q(d.pbl_str_getData(ci, "uci_trf_id_ref")) + "," + q(d.pbl_str_getData(ci, "uci_load")) + ",to_date('"
				+ execDate.substring(0, 10) + "','YYYY-MM-DD')," + q(d.pbl_str_getData(ci, "uci_electricityduty")) + ","
				+ q(d.pbl_str_getData(ci, "UCI_APPNO")) + "," + q(d.pbl_str_getData(ci, "uci_seasonalcode_ref")) + ","
				+ q(d.pbl_str_getData(mi, "UMI_SCC_ID_REF")) + "," + q(d.pbl_str_getData(ci, "uci_incometaxcode_ref")) + ","
				+ q(d.pbl_str_getData(mi, "umi_meterrent")) + "," + q(d.pbl_str_getData(mi, "umi_servicerent")) + ","
				+ q(d.pbl_str_getData(ci, "uci_dt_id_ref")) + "," + q(d.pbl_str_getData(ci, "uci_supplypoints")) + ", case when "
				+ q(d.pbl_str_getData(ci, "UCI_ZRIC_CODE")) + " = 1  THEN 'Y' ELSE 'N' END ," + q(d.pbl_str_getData(ci, "UCI_ISAMR")) + ","
				+ "0,0,'Y',sysdate,sysdate,0,0)";

		// ---------- Other Charges
		int otherChargesId = CsSequence.nextId(SEQ_OTHERCHARGES);
		String totalOC = d.pbl_str_getData(mi, "umi_totalothercharges");
		String oc = "'N'";
		try {
			if (Integer.parseInt(totalOC) > 0)
				oc = "'Y'";
		} catch (Exception ex) {
			// Compiere: printStackTrace, stays 'N'
		}
		String insOtherCharges = "insert into CU_TARIFF_OTHERCHARGES(CU_NAMECONTACTS_DETAIL_ID,CU_OTHERCHARGES_ID,OTHERCHARGES,TOTALOTHERCHARGES,"
				+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + otherChargesId + "," + oc + ","
				+ totalOC + ",0,0,'Y',sysdate,sysdate,0,0)";

		ArrayList<String> ocdQueries = new ArrayList<>();
		ArrayList<String> ocIds = new ArrayList<>();
		while (d.pbl_bln_isNextRowAvailable("tbl_otherchargesdetails")) {
			int ocdId = otherChargesDetailId();
			ocIds.add(d.pbl_str_getData("tbl_otherchargesdetails", "UCOCD_OC_ID_REF"));
			ocdQueries.add("insert into CU_TARIFF_OTHERCHARGES_DETAIL(CU_NAMECONTACTS_DETAIL_ID,cu_othercharges_detail_ID,AMOUNT,TITLE,AD_CLIENT_ID,"
					+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + ocdId + ","
					+ q(d.pbl_str_getData("tbl_otherchargesdetails", "UCOCD_OTHERCHARGESAMOUNT")) + ","
					+ q(d.pbl_str_getData("tbl_otherchargesdetails", "UCOCD_OC_ID_REF")) + ",0,0,'Y',sysdate,sysdate,0,0)");
		}
		// every other charge of TBL_MD_OTHERCHARGE that the document does not have: a row with amount 0
		if (d.pbl_bln_addNewTable("OtherCharges", "select OC_ID from tbl_md_othercharge")) {
			while (d.pbl_bln_isNextRowAvailable("OtherCharges")) {
				String ocId = d.pbl_str_getData("OtherCharges", "OC_ID");
				boolean matched = false;
				for (String id : ocIds) {
					if (ocId != null && ocId.equals(String.valueOf(id)))
						matched = true;
				}
				if (!matched) {
					ocdQueries.add("Insert Into CU_TARIFF_OTHERCHARGES_DETAIL(CU_NAMECONTACTS_DETAIL_ID,cu_othercharges_detail_ID,AMOUNT,TITLE,"
							+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + otherChargesDetailId()
							+ ",0," + ocId + ",0,0,'Y',sysdate,sysdate,0,0)");
				}
			}
		}

		// ---------- Capital Cost and Security (from the bill installments of the document)
		int capitalCostId = CsSequence.nextId(SEQ_CAPITALCOST);
		String dpCC = "''", instCC = "''", amountCC = "''", bankCC = "''";
		String dpS = "''", instS = "''", amountS = "''", bankS = "''";
		String ccInvolved = "'N'", sInvolved = "'N'";
		int totalCC = 0, totalS = 0;
		String payDateCC = "", payDateS = "";
		if (d.pbl_bln_isNextRowAvailable("capitalCost")) {
			dpCC = d.pbl_str_getData("capitalCost", "UBI_DOWNPAYMENT");
			instCC = d.pbl_str_getData("capitalCost", "UBI_NOOFINSTALLMENT");
			amountCC = d.pbl_str_getData("capitalCost", "UBI_AMOUNTPERINSTALLMENTS");
			bankCC = d.pbl_str_getData("capitalCost", "UBI_BB_ID_REF");
			payDateCC = d.pbl_str_getData("capitalCost", "UBI_PAYMENTDATE");
			totalCC = Integer.parseInt(nz(dpCC)) + Integer.parseInt(nz(instCC)) * Integer.parseInt(nz(amountCC));
			if (totalCC > 0)
				ccInvolved = "'Y'";
		}
		if (d.pbl_bln_isNextRowAvailable("securityAmount")) {
			dpS = d.pbl_str_getData("securityAmount", "UBI_DOWNPAYMENT");
			instS = d.pbl_str_getData("securityAmount", "UBI_NOOFINSTALLMENT");
			amountS = d.pbl_str_getData("securityAmount", "UBI_AMOUNTPERINSTALLMENTS");
			bankS = d.pbl_str_getData("securityAmount", "UBI_BB_ID_REF");
			payDateS = d.pbl_str_getData("securityAmount", "UBI_PAYMENTDATE");
			totalS = Integer.parseInt(nz(dpS)) + Integer.parseInt(nz(instS)) * Integer.parseInt(nz(amountS));
			if (totalS > 0)
				sInvolved = "'Y'";
		}
		String insCapitalCost = "Insert into CU_CAPITALCOST (CU_NAMECONTACTS_DETAIL_ID,CU_CAPITALCOST_ID,TOTAL_CC,DOWNPAYMENT_CC,INSTALLMENT_CC,"
				+ "AMOUNTPERINSTALLMENT_CC,DOWNPAYMENTDATE_CC,BANKCODE_CC,TOTAL_S,DOWNPAYMENT_S,INSTALLMENT_S,AMOUNTPERINSTALLMENT_S,"
				+ "DOWNPAYMENTDATE_S,BANKCODE_S,CAPITALCOSTINVOLVED,SECURITYINVOLVED,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,"
				+ "UPDATEDBY , ADD_BANDKGRUANTEE) values(" + detailId + "," + capitalCostId + "," + totalCC + "," + dpCC + "," + instCC + ","
				+ amountCC + ",to_date('" + payDateCC + "','YYYY-MM-DD')," + bankCC + "," + totalS + "," + dpS + "," + instS + "," + amountS
				+ ",to_date('" + payDateS + "','YYYY-MM-DD')," + bankS + "," + ccInvolved + "," + sInvolved + ",0,0,'Y',sysdate,sysdate,0,0,'N')";

		// ---------- removed meters (meter reading detail of the document), by the connection type of version 0
		ArrayList<String> cmdQueries = new ArrayList<>();
		boolean meterChanged = false;
		if (connTypeOld == 1) {
			String umrdId = d.pbl_bln_isNextRowAvailable("tbl_mrdetail") ? d.pbl_str_getData_str("tbl_mrdetail", "umrd_id") : null;
			if (umrdId != null) {
				if (!d.pbl_bln_addNewTable("tbl_mrmeterdetail", "select * from tbl_mrmeterdetail where umrmd_umrd_id_ref=" + umrdId))
					return false;
				while (d.pbl_bln_isNextRowAvailable("tbl_mrmeterdetail")) {
					int id = CsSequence.nextId(SEQ_GENERALMETERS_R);
					meterChanged = true;
					String m = d.pbl_str_getData("tbl_mrmeterdetail", "UMRMD_CMD_METER_ID_REF");
					cmdQueries.add("insert into MU_GENERALMETERS_R(CU_NAMECONTACTS_DETAIL_ID,MU_GENERALMETERS_R_ID,SELECTED,METER_SEQ_NO,FEEDER,"
							+ "DISTRIBUTIONTRANSFORMER,METERNUMBER,LOCATION,MANUFACTURER,METERCODE,MULTIPLYFACTOR,METERRANGE,PREVIOUSMR,FINALMR,"
							+ "UNITSADVANCED,METERSTATUS,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + ","
							+ id + ",'Y'," + cmd("cmd_setno", m) + "," + cmd("cmd_f_id_ref", m) + "," + cmd("cmd_dt_id_ref", m) + ","
							+ q(cmdText("cmd_meternumber", m)) + "," + cmd("cmd_ml_id_ref", m) + "," + cmd("cmd_manuf_id_ref", m) + ","
							+ cmd("cmd_mt_id_ref", m) + "," + cmd("cmd_multiplyingfactor", m) + "," + cmd("cmd_meterrange", m) + ","
							+ q(d.pbl_str_getData("tbl_mrmeterdetail", "UMRMD_PREVIOUSREADING")) + ","
							+ q(d.pbl_str_getData("tbl_mrmeterdetail", "UMRMD_PRESENTREADING")) + ","
							+ q(d.pbl_str_getData("tbl_mrmeterdetail", "UMRMD_UNITSADVANCED")) + ","
							+ q(d.pbl_str_getData("tbl_mrmeterdetail", "UMRMD_METERSTATUS")) + ",0,0,'Y',sysdate,sysdate,0,0)");
				}
			}
		} else if (connTypeOld == 2 || connTypeOld == 3) {
			String umrdId = d.pbl_bln_isNextRowAvailable("tbl_mrdetail") ? d.pbl_str_getData_str("tbl_mrdetail", "umrd_id") : null;
			if (umrdId != null) {
				if (!d.pbl_bln_addNewTable("tbl_mrmeterdetail", "select * from tbl_mrmeterdetail where umrmd_umrd_id_ref=" + umrdId))
					return false;
				while (d.pbl_bln_isNextRowAvailable("tbl_mrmeterdetail")) {
					int id = CsSequence.nextId(SEQ_INDUSTRIALMETERS_R);
					meterChanged = true;
					String m = d.pbl_str_getData("tbl_mrmeterdetail", "UMRMD_CMD_METER_ID_REF");
					int meterType = cmd("cmd_metercategory", m);
					String feederCol = "", feederVal = "", kvarhCol = "", kvarhVal = "", resetCol = "", resetVal = "", rangeCol = "", rangeVal = "";
					if (1 == meterType) {
						feederCol = "FEEDER,";
						feederVal = cmd("cmd_f_id_ref", m) + ",";
						rangeCol = "METERRANGE,";
						rangeVal = cmd("cmd_meterrange", m) + ",";
					} else if (2 == meterType) {
						kvarhCol = "KVARH_Code,";
						kvarhVal = cmd("cmd_kvarhcode", m) + ",";
						rangeCol = "METERRANGE,";
						rangeVal = cmd("cmd_meterrange", m) + ",";
					} else if (3 == meterType) {
						resetCol = "RESETNO,";
						resetVal = cmd("cmd_resetno", m) + ",";
					}
					cmdQueries.add("insert into MU_INDUSTRIALMETERS_R(CU_NAMECONTACTS_DETAIL_ID,MU_INDUSTRIALMETERS_R_ID,SELECTED,SETNO,METERTYPE,"
							+ feederCol + kvarhCol + resetCol + "METERNO,DISTRIBUTIONTRANSFORMER,LOCATION,MANUFACTURER,METERCODE,MULTIPLYFACTOR,"
							+ rangeCol + "PREVIOUSMR,FINALMR,UNITSADVANCED,METERSTATUS,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,"
							+ "UPDATEDBY) values(" + detailId + "," + id + ",'Y'," + cmd("cmd_setno", m) + "," + meterType + "," + feederVal
							+ kvarhVal + resetVal + q(cmdText("cmd_meternumber", m)) + "," + cmd("cmd_dt_id_ref", m) + "," + cmd("cmd_ml_id_ref", m)
							+ "," + cmd("cmd_manuf_id_ref", m) + "," + cmd("cmd_mt_id_ref", m) + "," + cmd("cmd_multiplyingfactor", m) + ","
							+ rangeVal + q(d.pbl_str_getData("tbl_mrmeterdetail", "UMRMD_PREVIOUSREADING")) + ","
							+ q(d.pbl_str_getData("tbl_mrmeterdetail", "UMRMD_PRESENTREADING")) + ","
							+ q(d.pbl_str_getData("tbl_mrmeterdetail", "UMRMD_UNITSADVANCED")) + ","
							+ q(d.pbl_str_getData("tbl_mrmeterdetail", "UMRMD_METERSTATUS")) + ",0,0,'Y',sysdate,sysdate,0,0)");
				}
			}
		}

		// ---------- installed meters (meter details of the document), by the connection type of the current version
		int connTypeNew = 0;
		try {
			connTypeNew = Integer.parseInt(connTypeStr);
		} catch (Exception ex) {
			// Compiere: printStackTrace, stays 0
		}
		String md = "tbl_meterdetails";
		if (connTypeNew == 1) {
			cmdQueries.add("DELETE FROM MU_GENERALMETERS WHERE CU_NAMECONTACTS_DETAIL_ID = " + detailId);
			while (d.pbl_bln_isNextRowAvailable(md)) {
				int id = CsSequence.nextId(SEQ_GENERALMETERS);
				String meterCode = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
						"SELECT MT_METERCODE FROM tbl_md_metertypes WHERE MT_ID = " + q(d.pbl_str_getData(md, "ucmd_mt_id_ref")) + "");
				cmdQueries.add("insert into MU_GENERALMETERS( \n CU_NAMECONTACTS_DETAIL_ID,  \n  MU_GENERALMETERS_ID,  \n METER_SEQ_NO, \n FEEDER,"
						+ "DISTRIBUTIONTRANSFORMER,  \n METERNUMBER,  \n LOCATION,  \n MANUFACTURER, \n METERCODE,MULTIPLYFACTOR, \n METERRANGE,  \n "
						+ "INITIALMR, \n AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY, \n OU_ID) values(" + detailId
						+ ",  \n " + id + ", \n " + q(d.pbl_str_getData(md, "ucmd_setno")) + ", \n " + q(d.pbl_str_getData(md, "ucmd_f_id_ref"))
						+ ", \n " + q(d.pbl_str_getData(md, "ucmd_dt_id_ref")) + ", \n " + q(d.pbl_str_getData(md, "ucmd_meternumber")) + ", \n "
						+ q(d.pbl_str_getData(md, "ucmd_ml_id_ref")) + ", \n " + q(d.pbl_str_getData(md, "ucmd_manuf_id_ref")) + ", \n "
						// kept as in Compiere: METERCODE = manufacturer id followed by the meter code, unquoted
						+ d.pbl_str_getData(md, "ucmd_manuf_id_ref") + "" + meterCode + ","
						+ q(d.pbl_str_getData(md, "ucmd_multiplyingfactor")) + ", \n " + q(d.pbl_str_getData(md, "ucmd_meterrange")) + ", \n "
						+ q(d.pbl_str_getData(md, "ucmd_presentreading")) + ", \n 0,0,'Y',sysdate,sysdate,0,0, \n " + ouId + ")");
			}
		} else if (connTypeNew == 2 || connTypeNew == 3) {
			while (d.pbl_bln_isNextRowAvailable(md)) {
				int id = CsSequence.nextId(SEQ_INDUSTRIALMETERS);
				String isCombo = d.pbl_str_getData(md, "ucmd_iscombo");
				String meterType = d.pbl_str_getData(md, "ucmd_metercategory");
				String meterRange = d.pbl_str_getData(md, "ucmd_meterrange");
				String feederCol = "", feederVal = "", kvarhCol = "", kvarhVal = "", resetCol = "", resetVal = "", rangeCol = "", rangeVal = "";
				isCombo = (null != isCombo && isCombo.equals("1")) ? "Y" : "N";
				if (meterType != null && meterType.equals("1")) {
					feederCol = "FEEDER,";
					feederVal = d.pbl_str_getData(md, "ucmd_f_id_ref") + ",";
					rangeCol = "METERRANGE,";
					rangeVal = meterRange + ",";
				} else if (meterType != null && meterType.equals("2")) {
					kvarhCol = "KVARH_Code,";
					kvarhVal = d.pbl_str_getData(md, "ucmd_kvarhcode") + ",";
					rangeCol = "METERRANGE,";
					rangeVal = meterRange + ",";
				} else if (meterType != null && meterType.equals("3")) {
					resetCol = "RESETNO,";
					resetVal = d.pbl_str_getData(md, "ucmd_resetno") + ",";
				}
				int meterCode = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(
						"SELECT MT_METERCODE FROM tbl_md_metertypes WHERE MT_ID = " + q(d.pbl_str_getData(md, "ucmd_mt_id_ref")) + "");
				cmdQueries.add("insert into MU_INDUSTRIALMETERS(CU_NAMECONTACTS_DETAIL_ID,MU_INDUSTRIALMETERS_ID,SETNO,ISCOMBO,METERTYPE," + feederCol
						+ kvarhCol + resetCol + "METERNO,DISTRIBUTIONTRANSFORMER,LOCATION,MANUFACTURER,METERCODE,MULTIPLYFACTOR," + rangeCol
						+ "INITIALMR,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + id + ","
						+ q(d.pbl_str_getData(md, "ucmd_setno")) + "," + q(isCombo) + "," + q(meterType) + "," + feederVal + kvarhVal + resetVal
						+ q(d.pbl_str_getData(md, "ucmd_meternumber")) + "," + q(d.pbl_str_getData(md, "ucmd_dt_id_ref")) + ","
						+ q(d.pbl_str_getData(md, "ucmd_ml_id_ref")) + "," + q(d.pbl_str_getData(md, "ucmd_manuf_id_ref")) + "," + meterCode + ","
						+ q(d.pbl_str_getData(md, "ucmd_multiplyingfactor")) + "," + rangeVal + q(d.pbl_str_getData(md, "ucmd_presentreading"))
						+ ",0,0,'Y',sysdate,sysdate,0,0)");
			}
		}

		// ---------- No of Meters / Meter Changed
		int noOfMetersId = CsSequence.nextId(SEQ_NOOFMETERS);
		int noOfMeters = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT count(unique(UCMD_SETNO)) FROM TBL_METERDETAILS WHERE  UCMD_DOC_ID_REF="
				+ docId + " and UCMD_VERSION=(select DOC_CURRENTVERSION FROM TBL_DOC_INDEX where doc_id = " + docId + ")");
		if (noOfMeters > 0)
			meterChanged = true;
		if (meterChanged)
			cmdQueries.add("Insert into CU_TARIFF_NOOFMETERS(CU_NAMECONTACTS_DETAIL_ID,CU_TARIFF_NOOFMETERS_ID,NOOFMETERS,CONN_TYPE,AD_CLIENT_ID,"
					+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + noOfMetersId + "," + noOfMeters + ","
					+ connTypeNew + ",0,0,'Y',sysdate,sysdate,0,0)");
		else
			cmdQueries.add("Insert into CU_TARIFF_NOOFMETERS(CU_NAMECONTACTS_DETAIL_ID,CU_TARIFF_NOOFMETERS_ID,CONN_TYPE,AD_CLIENT_ID,AD_ORG_ID,"
					+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + noOfMetersId + "," + connTypeNew
					+ ",0,0,'Y',sysdate,sysdate,0,0)");
		cmdQueries.add("Insert into CU_TARIFF_METERCHANGED (CU_TARIFF_METERCHANGED_ID,CU_NAMECONTACTS_DETAIL_ID,METERCHANGED,AD_CLIENT_ID,AD_ORG_ID,"
				+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + CsSequence.nextId(SEQ_METERCHANGED) + "," + detailId + ","
				+ (meterChanged ? "'Y'," : "'N',") + "0,0,'Y',sysdate,sysdate,0,0)");

		// ---------- street light category / fixtures
		ArrayList<String> sldQueries = new ArrayList<>();
		int trfCode = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery("select trf_code from tbl_md_tariffs where trf_id=" + d.pbl_str_getData(ci, "uci_trf_id_ref"));
		if (72 == trfCode || 73 == trfCode) {
			if (d.pbl_bln_isNextRowAvailable("tbl_streetlightinfo")) {
				sldQueries.add("insert into CU_TARIFF_CATEGORY(CU_NAMECONTACTS_DETAIL_ID,CU_TARIFF_CATEGORY_ID,STREETLIGHTCATEGORY,LINELENGTH,"
						+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + ","
						+ CsSequence.nextId(SEQ_CATEGORY) + "," + q(d.pbl_str_getData("tbl_streetlightinfo", "ucsli_slc_id_ref")) + ","
						+ q(d.pbl_str_getData("tbl_streetlightinfo", "ucsli_length")) + ",0,0,'Y',sysdate,sysdate,0,0)");
			}
			String sl = "tbl_StreetLightDetail";
			while (d.pbl_bln_isNextRowAvailable(sl)) {
				// kept as in Compiere: the numbers are put into the SQL unquoted
				sldQueries.add("Insert into CU_TARIFF_STREETLIGHT (CU_TARIFF_STREETLIGHT_ID,CU_NAMECONTACTS_DETAIL_ID,WATTAGE,WAPDABULB,LOCALBODYBULB,"
						+ "LOCALBODYTUBE,LOCALBODYLAMP,TOTALWATTAGE,REMARKS,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values("
						+ CsSequence.nextId(SEQ_STREETLIGHT) + "," + detailId + "," + d.pbl_str_getData(sl, "UCSLD_WC_ID_REF") + ","
						+ d.pbl_str_getData(sl, "UCSLD_WAPDABULB") + "," + d.pbl_str_getData(sl, "UCSLD_LOCALBODYBULB") + ","
						+ d.pbl_str_getData(sl, "UCSLD_LOCALBODYTUBE") + "," + d.pbl_str_getData(sl, "UCSLD_LOCALBODYLAMP") + ","
						+ d.pbl_str_getData(sl, "UCSLD_TOTALWATTAGE") + "," + q(d.pbl_str_getData(sl, "UCSLD_REMARKS")) + ","
						+ "0,0,'Y',sysdate,sysdate,0,0)");
			}
		} else {
			sldQueries.add("Insert into CU_TARIFF_STREETLIGHT (CU_TARIFF_STREETLIGHT_ID,CU_NAMECONTACTS_DETAIL_ID,WATTAGE,WAPDABULB,LOCALBODYBULB,"
					+ "LOCALBODYTUBE,LOCALBODYLAMP,TOTALWATTAGE,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values("
					+ CsSequence.nextId(SEQ_STREETLIGHT) + "," + detailId + ",1,0,0,0,0,0,0,0,'Y',sysdate,sysdate,0,0)");
			sldQueries.add("insert into CU_TARIFF_CATEGORY(CU_NAMECONTACTS_DETAIL_ID,CU_TARIFF_CATEGORY_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,"
					+ "UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + CsSequence.nextId(SEQ_CATEGORY) + ",0,0,'Y',sysdate,sysdate,0,0)");
		}

		// ---------- approval / buttons
		String insApproval = "Insert into CU_NAMECONTACTS_APPROVAL (CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_APPROVAL_ID,AD_CLIENT_ID,AD_ORG_ID,"
				+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_APPROVAL)
				+ ",0,0,'Y',sysdate,sysdate,0,0)";
		String insButtons = "Insert into CU_TARIFF_BUTTONS (CU_NAMECONTACTS_DETAIL_ID,CU_TARIFF_BUTTONS_ID,DOCID,STATUS,CANSUBMIT,AD_CLIENT_ID,"
				+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + CsSequence.nextId(SEQ_BUTTONS) + "," + docId
				+ "," + q(status) + "," + canSubmit + ",0,0,'Y',sysdate,sysdate,0,0)";

		// ---------- bank guarantees
		String isPartial = d.pbl_str_getData(mi, "umi_isPartailBG");
		String partialActive = "1".equals(isPartial) ? "Y" : "N"; // Compiere: isPartial.equals("1") (NUMBER column: never null)
		String originalBG = partialActive.equals("Y") ? "N" : "Y";
		ArrayList<String> bgQueries = new ArrayList<>();
		boolean noBG = true;
		String bg = "TBL_BANKGURANTEE";
		while (d.pbl_bln_isNextRowAvailable(bg)) {
			noBG = false;
			String start = d.pbl_str_getData(bg, "BG_START_DATE");
			String expiry = d.pbl_str_getData(bg, "BG_EXPIRY_DATE");
			bgQueries.add("insert into CU_TRF_BG(CU_TRF_BG_ID,CU_NAMECONTACTS_DETAIL_ID,BG_INVOLVED,PARTIAL_BG_INVOLVED,APPNO,BANK_NAME,AMOUNT,"
					+ "START_DATE,EXPIRY_DATE,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values("
					+ CsSequence.nextId(SEQ_TRF_BG) + "," + detailId + ",'" + originalBG + "','" + partialActive + "'," + text(appNoLetter) + ","
					+ q(d.pbl_str_getData(bg, "BG_BANK_NAME")) + "," + d.pbl_str_getData(bg, "BG_AMOUNT") + ", case when  " + start
					+ " is null then null else to_date('" + start + "','YYYY-MM-DD') end , case when  " + expiry
					+ " is null then null else to_date('" + expiry + "','YYYY-MM-DD') end ,0,0,'Y',sysdate,sysdate,0,0)");
		}
		if (noBG) {
			bgQueries.add("Insert into cu_trf_bg (cu_trf_bg_ID,CU_NAMECONTACTS_DETAIL_ID,APPNO,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,"
					+ "CREATEDBY,UPDATEDBY) values(" + CsSequence.nextId(SEQ_TRF_BG) + "," + detailId + "," + text(appNoLetter) + ","
					+ "0,0,'Y',sysdate,sysdate,0,0)");
		}

		// Compiere order: connection info, other charges, capital cost, approval, buttons, bank guarantees, customer details,
		// other charges details, street light, meters
		ArrayList<String> all = new ArrayList<>();
		all.add(insConnectionInfo);
		all.add(insOtherCharges);
		all.add(insCapitalCost);
		all.add(insApproval);
		all.add(insButtons);
		all.addAll(bgQueries);
		all.addAll(custDetails);
		all.addAll(ocdQueries);
		all.addAll(sldQueries);
		all.addAll(cmdQueries);
		boolean ok = true;
		for (String sql : all) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction(sql);
		}
		if (ok)
			return d.pbl_bln_CommitTransaction();
		d.pbl_bln_RollbackTransaction();
		return false;
	}

	// ---------------------------------------------------------------- helpers

	/** was DB.getNextID(ctx, "CU_TARIFF_OTHERCHARGES_DETAIL"): AD_Sequence (name longer than 26 characters) */
	public static int otherChargesDetailId() {
		int id = DB.getNextID(Env.getCtx(), ADSEQ_OTHERCHARGES_DETAIL, null);
		if (id <= 0)
			throw new AdempiereException("No ID for CU_TARIFF_OTHERCHARGES_DETAIL (AD_Sequence " + ADSEQ_OTHERCHARGES_DETAIL + ")");
		return id;
	}

	/** an int column of the customer meter (Compiere pbl_stc_str_getIntFromSelectQuery: 0 when no row / not an int) */
	private static int cmd(String col, String meterId) {
		return pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select " + col + " from tbl_md_customermeterdetails where cmd_meter_id=" + meterId);
	}

	/** a text column of the customer meter (Compiere pbl_cls_DBChecks.getDescription) */
	private static String cmdText(String col, String meterId) {
		return pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("select " + col + " from tbl_md_customermeterdetails where cmd_meter_id=" + meterId);
	}

	/** Compiere: value == null ? "0" : value */
	private static String nz(String v) {
		return v == null ? "0" : v;
	}

	/** a column of a row as rs.getString (numbers without ".0") */
	private static String s(Map<String, Object> row, String col) {
		Object o = row.get(col);
		if (o == null)
			return null;
		if (o instanceof java.math.BigDecimal)
			return ((java.math.BigDecimal) o).toPlainString();
		return o.toString();
	}

	/** was pvt_MakeQueryValue: null / blank -&gt; null, else quoted (iDempiere: ' doubled) */
	static String q(String v) {
		if (null == v || v.trim().equals(""))
			return "null";
		return "'" + v.replace("'", "''") + "'";
	}

	/** Compiere's "'" + value + "'" (always quoted), ' doubled */
	private static String text(String v) {
		return "'" + (v == null ? "" : v).replace("'", "''") + "'";
	}
}
