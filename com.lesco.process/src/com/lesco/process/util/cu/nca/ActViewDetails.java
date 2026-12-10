package com.lesco.process.util.cu.nca;

import java.util.ArrayList;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Port of the Connection Activation part of Compiere <code>org.compiere.lesco.pbl_cls_CU_ViewDetails</code> (E:\lesco): a saved
 * Connection Activation document (type 3) is loaded back into window 1000287 "New Connection Activation" for Edit (status Editing
 * Allowed, CANSUBMIT 1) or into the read-only copy 1000309 for View Details (CANSUBMIT 0) of the Customer Updates Queue
 * (Compiere pbl_cls_CustomerUpdatesFilter.pvt_int_editCUDocument / pvt_int_ViewDetailsCUDocument, return code 2).
 * <ul>
 * <li>pbl_bln_DelFromActWindow (line 7602): deletes the 12 window tables of one NEWACTIVATION_ID</li>
 * <li>pbl_bln_LoadNewActFromDoc (lines 6367-7569): newactivation, act_connectioninfo, act_othercharges (+ othercharges),
 * act_capitalcost, act_noofmeters, generalmeters / industrialmeters, act_streetlightcategory, streetlightfixtures, cable operator
 * header / detail, act_preapprovalinfo, act_bankgurantee, cus_attributes from the document's form tables (current version); commit /
 * rollback</li>
 * </ul>
 * Not ported: pbl_bln_DeleteFromActWindow(p_Doc) (line 7999): it is inside a comment block in Compiere (it deleted ALL rows of the window
 * tables).
 * <p>
 * LoadNewActFromDoc follows the NEWER deployed C:\Compiere2\lib\Compiere.jar where it differs from E:\lesco: newactivation also gets
 * the 8 tax codes (ETAX_CODE .. ADVANCEINCOMETAX) and, when the document has TBL_EVCS_DETAILS rows of the current version, the 7 EV
 * charging station columns; an empty application no gives APPNO '' (E:\lesco threw). DelFromActWindow is the same in the jar.
 * <p>
 * Same SQL as Compiere. Differences (intended): ids from the Oracle sequences &lt;TABLE&gt;_SEQ through CsSequence (Compiere
 * DB.getNextID); ' in text values is doubled; m_int_recid is the new NEWACTIVATION_ID so the window opens on the loaded record (Compiere
 * never set it, the window was started with record 0); a failed load returns false (Compiere rolled back but still returned true and
 * opened the window).
 * Kept as in Compiere: pbl_bln_DelFromActWindow is called with the queue filter id (CUQUEUE_FILTER_ID), not a NEWACTIVATION_ID;
 * ISGSTEXEMPTED is always 'N' (String.equals('1') with a char); the cable operator tables are not deleted by DelFromActWindow; one
 * othercharges id is taken also for master other charges that are not inserted; street light and cable rows are read without version.
 */
public class ActViewDetails {

	/** TBL_DOC_TYPES "Connection Activation" */
	public static final int DOCT_CONNECTION_ACTIVATION = 3;
	/** Edit: "New Connection Activation"; View Details: its read-only copy */
	public static final int WINDOW_EDIT = 1000287, WINDOW_VIEW = 1000309;
	public static final String T_ACTIVATION = "newactivation", KEY_ACTIVATION = "NEWACTIVATION_ID";

	/** Oracle sequences (Compiere DB.getNextID(ctx, "&lt;table&gt;", null)) */
	public static final String SEQ_NEWACTIVATION = "NEWACTIVATION_SEQ", SEQ_CUS_ATTRIBUTES = "CUS_ATTRIBUTES_SEQ",
			SEQ_ACT_CONNECTIONINFO = "ACT_CONNECTIONINFO_SEQ", SEQ_ACT_OTHERCHARGES = "ACT_OTHERCHARGES_SEQ", SEQ_OTHERCHARGES = "OTHERCHARGES_SEQ",
			SEQ_ACT_CAPITALCOST = "ACT_CAPITALCOST_SEQ", SEQ_GENERALMETERS = "GENERALMETERS_SEQ", SEQ_INDUSTRIALMETERS = "INDUSTRIALMETERS_SEQ",
			SEQ_ACT_NOOFMETERS = "ACT_NOOFMETERS_SEQ", SEQ_ACT_STREETLIGHTCATEGORY = "ACT_STREETLIGHTCATEGORY_SEQ",
			SEQ_STREETLIGHTFIXTURES = "STREETLIGHTFIXTURES_SEQ", SEQ_CABLE_HEADER = "CABLE_OPERATER_HEADER_SEQ",
			SEQ_CABLE_DETAIL = "CABLE_OPERATER_DETAIL_SEQ", SEQ_ACT_PREAPPROVALINFO = "ACT_PREAPPROVALINFO_SEQ",
			SEQ_ACT_BANKGURANTEE = "ACT_BANKGURANTEE_SEQ";

	private static final CLogger log = CLogger.getCLogger(ActViewDetails.class);
	private static final String WHO = "0,0,'Y',sysdate,sysdate,0,0)";

	/** the new NEWACTIVATION_ID (window record to open) */
	public int m_int_recid = 0;

	/**
	 * Queue Edit / View Details of a type-3 document in one call (Compiere: DelFromActWindow + LoadNewActFromDoc + StartWindowFromProcess
	 * 1000287 / 1000309). The caller has started the transaction of doc. Returns "" after the window is opened; throws when it cannot.
	 */
	public static String openFromQueue(pbl_cls_Document doc, int filterId, int docId, boolean edit) {
		ActViewDetails v = new ActViewDetails();
		boolean ok = v.pbl_bln_DelFromActWindow(doc, filterId) && v.pbl_bln_LoadNewActFromDoc(doc, docId, edit ? 1 : 0);
		if (!ok)
			throw new AdempiereException((edit ? "Edit CU Window cannot Be Opened" : "View Details Window Cannot Be Opened")
					+ ". Details are in the server log.");
		BillInstalmentWindow.open(edit ? WINDOW_EDIT : WINDOW_VIEW, T_ACTIVATION, KEY_ACTIVATION, v.m_int_recid);
		return "";
	}

	/** was pbl_bln_DelFromActWindow(p_Doc, p_int_recID) (line 7602) */
	public boolean pbl_bln_DelFromActWindow(pbl_cls_Document p_Doc, int p_int_recID) {
		String[] tables = { "newactivation", "act_connectioninfo", "act_othercharges", "othercharges", "act_capitalcost", "act_noofmeters",
				"generalmeters", "industrialmeters", "act_streetlightcategory", "streetlightfixtures", "act_preapprovalinfo", "cus_attributes" };
		boolean ok = true;
		for (String t : tables) {
			if (ok)
				ok = p_Doc.pbl_bln_AddToTransaction("delete from " + t + " where NEWACTIVATION_ID=" + p_int_recID);
		}
		return ok;
	}

	/** was pbl_bln_LoadNewActFromDoc(p_obj_UserData, p_int_CU_Doc_ID, p_int_CanSubmit) (line 6367) */
	public boolean pbl_bln_LoadNewActFromDoc(pbl_cls_Document d, int p_int_CU_Doc_ID, int p_int_CanSubmit) {
		String str_Doc_Status = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("select tbl_doc_status.docs_name from tbl_doc_status "
				+ "where docs_id=(Select doc_docs_id_ref from TBL_DOC_INDEX where doc_id=" + p_int_CU_Doc_ID + ")");
		int ver = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + p_int_CU_Doc_ID);
		int int_NewActivation_ID = CsSequence.nextId(SEQ_NEWACTIVATION);
		int docId = p_int_CU_Doc_ID;

		d.pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + docId + " and ucust_version=" + ver + "");
		d.pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + docId + " and UPI_VERSION=" + ver + "");
		d.pbl_bln_addNewTable("tbl_connectioninfo", "select TBL_CONNECTIONINFO.*,to_char(UCI_STRN_NO) UCI_STRN_NO_STR from tbl_connectioninfo "
				+ "where uci_doc_id_ref=" + docId + " and uci_version=" + ver + "");
		d.pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where umi_doc_id_ref=" + docId + " and umi_version=" + ver + "");
		d.pbl_bln_addNewTable("tbl_customertypedetail",
				"select * from tbl_customertypedetail where uctd_doc_id_ref=" + docId + " and UCTD_VERSION=" + ver + "");
		d.pbl_bln_addNewTable("capitalCost",
				"select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + docId + " and UBI_INSTALLMENTTYPE=12 and UBI_VERSION=" + ver + "");
		d.pbl_bln_addNewTable("securityAmount",
				"select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + docId + " and UBI_INSTALLMENTTYPE=13 and UBI_VERSION=" + ver + "");
		d.pbl_bln_addNewTable("TBL_CABLEINFO", "select * from TBL_CABLEINFO where UCABI_DOC_ID_REF=" + docId + " and UCABI_VERSION=" + ver + "");
		d.pbl_bln_addNewTable("TBL_CABLEDETAIL", "select * from TBL_CABLEDETAIL where UCABD_DOC_ID_REF=" + docId);
		d.pbl_bln_addNewTable("TBL_BANKGURANTEE", "select * from TBL_BANKGURANTEE where BG_DOC_ID_REF=" + docId + " and BG_VERSION=" + ver + "");
		// Compiere.jar: EV charging station of the current version
		String EV = "TBL_EVCS_DETAILS";
		int count = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery("select count(*) from TBL_EVCS_DETAILS where UEV_DOC_ID_REF=" + docId + " AND UEV_version = " + ver + " ");
		if (count > 0) {
			d.pbl_bln_addNewTable(EV, "select * from TBL_EVCS_DETAILS where UEV_version = " + ver + " AND UEV_DOC_ID_REF=" + docId);
			if (!d.pbl_bln_isNextRowAvailable(EV))
				log.warning("No Document Record Available against Given Document(TBL_EVCS_DETAILS): " + docId);
		}

		for (String t : new String[] { "tbl_customer", "tbl_personalinfo", "tbl_connectioninfo", "tbl_miscinfo" }) {
			if (!d.pbl_bln_isNextRowAvailable(t)) {
				log.warning("No Document Record Available against Given Document(" + t + "): " + docId);
				return false;
			}
		}
		String C = "tbl_customer", P = "tbl_personalinfo", CI = "tbl_connectioninfo", M = "tbl_miscinfo";

		// kept as in Compiere: String.equals('1') (a char) is never true, so always 'N'
		String str_Is_GST_Exempted = "'N'";

		int int_bno = 0, int_ou_code = 0, int_cno = 0;
		try {
			int_bno = Integer.parseInt(d.pbl_str_getData(C, "UCUST_B_ID_REF"));
			int_ou_code = Integer.parseInt(d.pbl_str_getData(C, "UCUST_OU_ID_REF"));
			int_cno = Integer.parseInt(d.pbl_str_getData(C, "UCUST_CONSUMERNO"));
		} catch (Exception ex) {
			log.warning("Ref No: " + ex);
		}
		String str_RefNo = "" + int_bno + "-" + int_ou_code + "-" + int_cno;

		String str_CONNECTIONTYPE = d.pbl_str_getData(C, "UCUST_CONNECTIONTYPE_REF");
		if ("3".equals(str_CONNECTIONTYPE))
			str_CONNECTIONTYPE = "2";

		String str_CopyQuery1 = "Insert into newactivation (" + "NEWACTIVATION_ID," + "DOC_ID," + "ERP_TRACKING_NO," + "DOCSTATUS," + "CANSUBMIT,"
				+ "APPLICATIONNO," + "APPLICATIONDATE," + "REFERENCENO," + "DATEOFCONNECTION," + "GOVTDEPARTMENTCODE," + "STANDARDCLASSIFICATIONCODE,"
				+ "RURALURBAN," + "ELECTRICITYDUTY," + "SEASONALCODE," + "INCOMETAXCODE," + "METERRENT," + "SERVICERENT," + "TRANSFORMERCODE,"
				+ "SUPPLYPOINTS," + "ISGSTEXEMPTED," + "CONNECTIONTYPE," + "NEIGHBORREFERENCENO," + "CORPORATEID," + "CUSTOMERTYPE," + "TARIFF,"
				+ "LOAD," + "NOOFTVSETS," + "NOOFACS," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY,"
				+ "UPDATEDBY,ACR_DOC_ID_REF,ISAMR,ETAX_CODE , FTAX_CODE , ITS_CODE , STAX_CODE , ADDITIONALSALESTAX , RETAILERSALESTAX , GST_CODE , "
				+ "ADVANCEINCOMETAX" + (count > 0 ? " , CHARGER_TYPE, CHARGER_LEVEL, CHARGER_CAPACITY, NO_OF_GUNS, NEECA_REFERENCE_NUMBER, "
						+ "AUTHORIZATION_DATE, VALIDITY_UPTO" : "") + " ) values(" + int_NewActivation_ID + "," + docId + ","
				+ q(d.pbl_str_getData(P, "UPI_ERP_TRACKING_NO")) + "," + q(str_Doc_Status) + "," + p_int_CanSubmit + ","
				+ q(d.pbl_str_getData(P, "UPI_APPLICATIONNO")) + "," + "to_date('" + d.pbl_str_getData(P, "UPI_APPLICATIONDATE") + "','YYYY-MM-DD'),"
				+ q(str_RefNo) + "," + "to_date('" + d.pbl_str_getData(CI, "UCI_DATEOFCONNECTION") + "','YYYY-MM-DD'),"
				+ "case when " + d.pbl_str_getData(M, "UMI_GDC_ID_REF") + " = 0 then '' else '" + d.pbl_str_getData(M, "UMI_GDC_ID_REF") + "' end,"
				+ d.pbl_str_getData(M, "UMI_SCC_ID_REF") + "," + d.pbl_str_getData(C, "UCUST_RURALURBAN") + "," + d.pbl_str_getData(CI, "UCI_ELECTRICITYDUTY")
				+ "," + d.pbl_str_getData(CI, "UCI_SEASONALCODE_REF") + "," + d.pbl_str_getData(CI, "UCI_INCOMETAXCODE_REF") + ","
				+ d.pbl_str_getData(M, "UMI_METERRENT") + "," + d.pbl_str_getData(M, "UMI_SERVICERENT") + "," + d.pbl_str_getData(CI, "UCI_DT_ID_REF")
				+ "," + d.pbl_str_getData(CI, "UCI_SUPPLYPOINTS") + "," + str_Is_GST_Exempted + "," + str_CONNECTIONTYPE + ","
				+ q(d.pbl_str_getData(P, "UPI_NEIGHBOURREFNO")) + "," + d.pbl_str_getData(C, "UCUST_CORPORATE_ID") + ","
				+ d.pbl_str_getData(M, "UMI_CTA_ID_REF") + "," + d.pbl_str_getData(CI, "UCI_TRF_ID_REF") + "," + d.pbl_str_getData(CI, "UCI_LOAD") + ","
				+ d.pbl_str_getData(M, "UMI_NOOFTVSETS") + "," + d.pbl_str_getData(M, "UMI_NOOFACS") + "," + "0,0,'Y',sysdate,sysdate,0,0," + docId
				+ ", " + d.pbl_str_getData(M, "UMI_ISAMR") + ","
				// Compiere.jar: tax codes (ADVANCEINCOMETAX takes UCI_ASTAX_CODE, as in the jar)
				+ " NVL(" + d.pbl_str_getData(CI, "UCI_ETAX_CODE") + " ,0)," + " NVL(" + d.pbl_str_getData(CI, "UCI_FTAX_CODE") + ",0),"
				+ " NVL(" + d.pbl_str_getData(CI, "UCI_ITS_CODE") + ",0)," + " NVL(" + d.pbl_str_getData(CI, "UCI_STAX_CODE") + ",0),"
				+ " NVL(" + d.pbl_str_getData(CI, "UCI_ASTAX_CODE") + ",0)," + " NVL(" + d.pbl_str_getData(CI, "UCI_RSTAX_CODE") + ",0),"
				+ " NVL(" + d.pbl_str_getData(CI, "UCI_GST_CODE") + ",0)," + " NVL(" + d.pbl_str_getData(CI, "UCI_ASTAX_CODE") + ",0) "
				+ (count > 0 ? "," + evText(d.pbl_str_getData(EV, "UEV_CHARGER_TYPE")) + "," + d.pbl_str_getData(EV, "UEV_CHARGER_LEVEL") + " ,"
						+ d.pbl_str_getData(EV, "UEV_CHARGER_CAPACITY") + " ," + d.pbl_str_getData(EV, "UEV_NO_OF_GUNS") + " ,"
						+ evText(d.pbl_str_getData(EV, "UEV_NEECA_REFERENCE_NUMBER")) + ","
						+ "to_date('" + d.pbl_str_getData(EV, "UEV_AUTHORIZATION_DATE") + "','YYYY-MM-DD') ,"
						+ "to_date('" + d.pbl_str_getData(EV, "UEV_VALIDITY_UPTO") + "' ,'YYYY-MM-DD') " : "")
				+ ")";

		// Customer Type Detail -> cus_attributes
		ArrayList<String> al_CTD_Quries = new ArrayList<>();
		ArrayList<String> al_CTD_IDs = new ArrayList<>();
		while (d.pbl_bln_isNextRowAvailable("tbl_CustomerTypeDetail")) {
			int cus_attributes_id = CsSequence.nextId(SEQ_CUS_ATTRIBUTES);
			al_CTD_IDs.add(d.pbl_str_getData("tbl_CustomerTypeDetail", "UCTD_CTA_ID_REF"));
			al_CTD_Quries.add("insert into cus_attributes(" + "cus_attributes_id," + "NEWACTIVATION_ID," + "Attribute," + "Value," + "CUSTOMERTYPE,"
					+ "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + cus_attributes_id
					+ "," + int_NewActivation_ID + "," + d.pbl_str_getData("tbl_CustomerTypeDetail", "UCTD_CTA_ID_REF") + ","
					+ d.pbl_str_getData("tbl_CustomerTypeDetail", "UCTD_CAV_ID_REF") + "," + d.pbl_str_getData(M, "UMI_CTA_ID_REF") + "," + WHO);
		}
		try {
			// Adding Customer Attributes With Null Value
			String str_cta_Query = "select * from TBL_MD_customertypesattributes where cta_parent_ref=" + d.pbl_str_getData(M, "UMI_CTA_ID_REF");
			if (d.pbl_bln_addNewTable("TBL_MD_customertypesattributes", str_cta_Query)) {
				while (d.pbl_bln_isNextRowAvailable("TBL_MD_customertypesattributes")) {
					int cus_attributes_id = CsSequence.nextId(SEQ_CUS_ATTRIBUTES);
					String str_CTA_ID = d.pbl_str_getData("TBL_MD_customertypesattributes", "CTA_ID");
					if (!al_CTD_IDs.contains(str_CTA_ID)) {
						al_CTD_Quries.add("insert into cus_attributes(" + "cus_attributes_id," + "NEWACTIVATION_ID," + "Attribute," + "CUSTOMERTYPE,"
								+ "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values("
								+ cus_attributes_id + "," + int_NewActivation_ID + "," + str_CTA_ID + "," + d.pbl_str_getData(M, "UMI_CTA_ID_REF") + ","
								+ WHO);
					}
				}
			}
		} catch (AdempiereException e) {
			throw e; // missing sequence
		} catch (Exception ee) {
			log.warning("customer type attributes: " + ee);
		}

		int int_ACT_CONNECTIONINFO_ID = CsSequence.nextId(SEQ_ACT_CONNECTIONINFO);
		String str_CopyQuery2 = "Insert into act_connectioninfo (" + "ACT_CONNECTIONINFO_ID," + "NEWACTIVATION_ID," + "NAME," + "RELATIONTYPE,"
				+ "RELATIONNAME," + "PRESENTOCCUPANT," + "ADDRESSLINE1," + "ADDRESSLINE2," + "CITY," + "AREA," + "BLOCK," + "PHONE," + "CELL," + "CELL1,"
				+ "CELL2," + "CELL3," + "CELL4," + "FAX," + "EMAIL," + "NIC," + "GSTNO," + "NTN," + "ISGSTEXEMPTED," + "STRNO," + "AD_CLIENT_ID,"
				+ "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + int_ACT_CONNECTIONINFO_ID + ","
				+ int_NewActivation_ID + "," + q(d.pbl_str_getData(P, "UPI_NAME")) + "," + d.pbl_str_getData(P, "UPI_RELATIONTYPE_REF") + ","
				+ q(d.pbl_str_getData(P, "UPI_RELATIONNAME")) + "," + q(d.pbl_str_getData(M, "UMI_PRESENTOCCUPANT")) + ","
				+ q(d.pbl_str_getData(P, "UPI_ADDRESS1")) + "," + q(d.pbl_str_getData(P, "UPI_ADDRESS2")) + "," + d.pbl_str_getData(P, "UPI_CTY_ID_REF")
				+ "," + d.pbl_str_getData(P, "UPI_AREA_AB_ID_REF") + "," + d.pbl_str_getData(P, "UPI_BLOCK_AB_ID_REF") + ","
				+ q(d.pbl_str_getData(P, "UPI_PHONE")) + "," + q(d.pbl_str_getData(P, "UPI_CELL")) + "," + q(d.pbl_str_getData(P, "UPI_CELL1")) + ","
				+ q(d.pbl_str_getData(P, "UPI_CELL2")) + "," + q(d.pbl_str_getData(P, "UPI_CELL3")) + "," + q(d.pbl_str_getData(P, "UPI_CELL4")) + ","
				+ q(d.pbl_str_getData(P, "UPI_FAX")) + "," + q(d.pbl_str_getData(P, "UPI_EMAIL")) + "," + q(d.pbl_str_getData(P, "UPI_NIC")) + ","
				+ q(d.pbl_str_getData(P, "UPI_GST")) + "," + q(d.pbl_str_getData(P, "UPI_NTN")) + ","
				+ " case when " + q(d.pbl_str_getData(CI, "UCI_IS_ETAX_EXMT")) + "=1 then 'Y' else 'N' end ,"
				+ q(d.pbl_str_getData(CI, "UCI_STRN_NO_STR")) + "," + WHO;

		int int_ACT_OTHERCHARGES_ID = CsSequence.nextId(SEQ_ACT_OTHERCHARGES);
		String str_OC = "'N'";
		int int_OC = 0;
		try {
			int_OC = Integer.parseInt(d.pbl_str_getData(M, "UMI_TotalOtherCharges"));
			if (int_OC > 0)
				str_OC = "'Y'";
		} catch (Exception ex) {
			log.warning("OtherCharges: " + ex);
		}
		String str_CopyQuery3 = "Insert into act_othercharges (" + "ACT_OTHERCHARGES_ID," + "NEWACTIVATION_ID," + "OTHERCHARGES," + "TOTALOTHERCHARGES,"
				+ "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + int_ACT_OTHERCHARGES_ID
				+ "," + int_NewActivation_ID + "," + str_OC + "," + int_OC + "," + WHO;

		ArrayList<String> al_OC_Quries = new ArrayList<>();
		ArrayList<String> al_OC_IDs = new ArrayList<>();
		if (str_OC.equals("'Y'")) {
			d.pbl_bln_addNewTable("tbl_OtherChargesDetails", "select * from tbl_OtherChargesDetails where ucocd_doc_id_ref=" + docId);
			while (d.pbl_bln_isNextRowAvailable("tbl_OtherChargesDetails")) {
				int id = CsSequence.nextId(SEQ_OTHERCHARGES);
				al_OC_IDs.add(d.pbl_str_getData("tbl_OtherChargesDetails", "UCOCD_OC_ID_REF"));
				al_OC_Quries.add(otherCharges(id, int_NewActivation_ID, d.pbl_str_getData("tbl_OtherChargesDetails", "UCOCD_OC_ID_REF"),
						d.pbl_str_getData("tbl_OtherChargesDetails", "UCOCD_OTHERCHARGESAMOUNT")));
			}
			// Adding Other Charges With Zero Amount
			if (d.pbl_bln_addNewTable("tbl_md_othercharge", "select OC_ID from tbl_md_othercharge")) {
				while (d.pbl_bln_isNextRowAvailable("tbl_md_othercharge")) {
					int id = CsSequence.nextId(SEQ_OTHERCHARGES); // kept as in Compiere: taken also when not inserted
					String str_OC_ID = d.pbl_str_getData("tbl_md_othercharge", "OC_ID");
					if (!al_OC_IDs.contains(str_OC_ID))
						al_OC_Quries.add(otherCharges(id, int_NewActivation_ID, str_OC_ID, "0"));
				}
			}
		}

		int int_ACT_CAPITALCOST_ID = CsSequence.nextId(SEQ_ACT_CAPITALCOST);
		String cust_appno = d.pbl_str_getData(P, "UPI_APPLICATIONNO");
		String appno_letter = ""; // Compiere.jar: empty application no gives "" (E:\lesco failed here)
		if (cust_appno != null && cust_appno.trim().length() > 0)
			appno_letter = cust_appno.trim().substring(0, 1);
		String UBI_DOWNPAYMENT = "''", UBI_NOOFINSTALLMENT = "''", UBI_AMOUNTPERINSTALLMENTS = "''", UBI_bankCode = "''";
		String UBI_DOWNPAYMENT_S = "''", UBI_NOOFINSTALLMENT_S = "''", UBI_AMOUNTPERINSTALLMENTS_S = "''", UBI_bankCode_S = "''";
		String CAPITALCOSTINVOLVED = "'N'", SECURITYINVOLVED = "'N'";
		int total_capital_cost = 0, total_security = 0;
		String UBI_Paymentdate = "", UBI_Paymentdate_S = "";
		if (d.pbl_bln_isNextRowAvailable("capitalCost")) {
			UBI_DOWNPAYMENT = d.pbl_str_getData("capitalCost", "UBI_DOWNPAYMENT");
			UBI_NOOFINSTALLMENT = d.pbl_str_getData("capitalCost", "UBI_NOOFINSTALLMENT");
			UBI_AMOUNTPERINSTALLMENTS = d.pbl_str_getData("capitalCost", "UBI_AMOUNTPERINSTALLMENTS");
			UBI_bankCode = d.pbl_str_getData("capitalCost", "UBI_BB_ID_REF");
			UBI_Paymentdate = d.pbl_str_getData("capitalCost", "UBI_PAYMENTDATE");
			total_capital_cost = total(d, "capitalCost");
			if (total_capital_cost > 0)
				CAPITALCOSTINVOLVED = "'Y'";
		}
		if (d.pbl_bln_isNextRowAvailable("securityAmount")) {
			UBI_DOWNPAYMENT_S = d.pbl_str_getData("securityAmount", "UBI_DOWNPAYMENT");
			UBI_NOOFINSTALLMENT_S = d.pbl_str_getData("securityAmount", "UBI_NOOFINSTALLMENT");
			UBI_AMOUNTPERINSTALLMENTS_S = d.pbl_str_getData("securityAmount", "UBI_AMOUNTPERINSTALLMENTS");
			UBI_bankCode_S = d.pbl_str_getData("securityAmount", "UBI_BB_ID_REF");
			UBI_Paymentdate_S = d.pbl_str_getData("securityAmount", "UBI_PAYMENTDATE");
			total_security = total(d, "securityAmount");
			if (total_security > 0)
				SECURITYINVOLVED = "'Y'";
		}
		String str_CopyQuery4 = "Insert into act_capitalcost (" + "ACT_CAPITALCOST_ID," + "NEWACTIVATION_ID," + "TOTALCAPITALCOST," + "DOWNPAYMENT,"
				+ "INSTALLMENT," + "AMOUNTPERINSTALLMENT," + "DOWNPAYMENTDATE," + "BANKCODE," + "APPNO," + "TOTALSECURITY," + "DOWNPAYMENT_S,"
				+ "INSTALLMENT_S," + "AMOUNTPERINSTALLMENT_S," + "DOWNPAYMENTDATE_S," + "BANKCODE_S," + "CAPITALCOSTINVOLVED," + "SECURITYINVOLVED,"
				+ "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + int_ACT_CAPITALCOST_ID
				+ "," + int_NewActivation_ID + "," + total_capital_cost + "," + UBI_DOWNPAYMENT + "," + UBI_NOOFINSTALLMENT + ","
				+ UBI_AMOUNTPERINSTALLMENTS + "," + "to_date('" + UBI_Paymentdate + "','YYYY-MM-DD')," + UBI_bankCode + "," + "'" + esc(appno_letter)
				+ "'," + total_security + "," + UBI_DOWNPAYMENT_S + "," + UBI_NOOFINSTALLMENT_S + "," + UBI_AMOUNTPERINSTALLMENTS_S + ","
				+ "to_date('" + UBI_Paymentdate_S + "','YYYY-MM-DD')," + UBI_bankCode_S + "," + CAPITALCOSTINVOLVED + "," + SECURITYINVOLVED + ","
				+ WHO;

		// meters: General (connection type 1) / Industrial (2, 3)
		ArrayList<String> al_MD_Quries = new ArrayList<>();
		int int_NoOfMeters = 0;
		String str_ConnType = d.pbl_str_getData(C, "UCUST_CONNECTIONTYPE_REF");
		String MD = "tbl_MeterDetails";
		if (null != str_ConnType && str_ConnType.equals("1")) {
			d.pbl_bln_addNewTable(MD, "select * from tbl_MeterDetails where ucmd_doc_id_ref=" + docId + " and UCMD_VERSION = " + ver + "");
			while (d.pbl_bln_isNextRowAvailable(MD)) {
				int id = CsSequence.nextId(SEQ_GENERALMETERS);
				// Bug fix vs Compiere (which wrote LPAD(MT_METERCODE,6,0), e.g. 000003 -> 3): METERCODE is the AVU_METERCODE_LIST key
				// MT_VIEW_ID = manufacturer || 6-digit code (e.g. 11000003); with 3 the Meter Code (and so Range / MF) came back empty
				String Meter_Code = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
						"SELECT to_number(MT_MANUF_ID_REF||LPAD(MT_METERCODE,6,0)) FROM TBL_MD_METERTYPES WHERE MT_ID= "
								+ q(d.pbl_str_getData(MD, "ucmd_mt_id_ref")) + "");
				al_MD_Quries.add("Insert into GENERALMETERS (" + "GENERALMETERS_ID," + "NEWACTIVATION_ID," + "METER_SEQ_NO," + "FEEDER,"
						+ "DISTTRANSFORMER," + "METERNUMBER," + "LOCATION," + "MANUFACTURER," + "METERCODE," + "MULTIPLYFACTOR," + "METERRANGE,"
						+ "INITIALMR," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + id
						+ "," + int_NewActivation_ID + "," + d.pbl_str_getData(MD, "UCMD_SETNO") + "," + d.pbl_str_getData(MD, "UCMD_F_ID_REF") + ","
						+ d.pbl_str_getData(MD, "UCMD_DT_ID_REF") + "," + q(d.pbl_str_getData(MD, "UCMD_METERNUMBER")) + ","
						+ d.pbl_str_getData(MD, "UCMD_ML_ID_REF") + "," + d.pbl_str_getData(MD, "UCMD_MANUF_ID_REF") + "," + Meter_Code + ","
						+ d.pbl_str_getData(MD, "UCMD_MultiplyingFactor") + "," + d.pbl_str_getData(MD, "UCMD_MeterRange") + ","
						+ d.pbl_str_getData(MD, "UCMD_PresentReading") + "," + WHO);
				int_NoOfMeters++;
			}
		}
		if (null != str_ConnType && (str_ConnType.equals("2") || str_ConnType.equals("3"))) {
			int_NoOfMeters = 0;
			d.pbl_bln_addNewTable(MD, "select * from tbl_MeterDetails where ucmd_doc_id_ref=" + docId + " and UCMD_VERSION = " + ver
					+ " order by ucmd_setno,ucmd_metercategory");
			while (d.pbl_bln_isNextRowAvailable(MD)) {
				int id = CsSequence.nextId(SEQ_INDUSTRIALMETERS);
				String str_IsCombo = "'N'";
				try {
					if (Integer.parseInt(d.pbl_str_getData(MD, "UCMD_ISCOMBO")) == 1)
						str_IsCombo = "'Y'";
				} catch (Exception ex) {
					log.warning("IndustrialMeters: " + ex);
				}
				String str_KVCode = d.pbl_str_getData(MD, "UCMD_KVARHCODE");
				if (null == str_KVCode || str_KVCode.equals("") || str_KVCode.equals("0"))
					str_KVCode = "null";
				String str_Reset_No = d.pbl_str_getData(MD, "UCMD_RESETNO");
				if (null == str_Reset_No || str_Reset_No.equals("") || str_Reset_No.equals("0"))
					str_Reset_No = "null";
				// Bug fix vs Compiere (MT_METERCODE alone): METERCODE is the AVU_METERCODE_LIST key MT_VIEW_ID (see general meters)
				int Meter_Code = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(
						"SELECT to_number(MT_MANUF_ID_REF||LPAD(MT_METERCODE,6,0)) FROM TBL_MD_METERTYPES WHERE MT_ID = "
								+ q(d.pbl_str_getData(MD, "ucmd_mt_id_ref")) + "");
				al_MD_Quries.add("Insert into INDUSTRIALMETERS (" + "INDUSTRIALMETERS_ID," + "NEWACTIVATION_ID," + "SETNO," + "ISCOMBO," + "METERTYPE,"
						+ "KVARH_CODE," + "RESETNO," + "METERNO," + "FEEDER," + "DISTTRANSFORMER," + "LOCATION," + "MANUFACTURER," + "METERCODE,"
						+ "MULTIPLYFACTOR," + "METERRANGE," + "INITIALMR," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED,"
						+ "CREATEDBY," + "UPDATEDBY) values(" + id + "," + int_NewActivation_ID + "," + d.pbl_str_getData(MD, "UCMD_SETNO") + ","
						+ str_IsCombo + "," + d.pbl_str_getData(MD, "UCMD_METERCATEGORY") + "," + str_KVCode + "," + str_Reset_No + ","
						+ q(d.pbl_str_getData(MD, "UCMD_METERNUMBER")) + "," + d.pbl_str_getData(MD, "UCMD_F_ID_REF") + ","
						+ d.pbl_str_getData(MD, "UCMD_DT_ID_REF") + "," + d.pbl_str_getData(MD, "UCMD_ML_ID_REF") + ","
						+ d.pbl_str_getData(MD, "UCMD_MANUF_ID_REF") + "," + Meter_Code + "," + d.pbl_str_getData(MD, "UCMD_MultiplyingFactor") + ","
						+ d.pbl_str_getData(MD, "UCMD_MeterRange") + "," + d.pbl_str_getData(MD, "UCMD_PresentReading") + "," + WHO);
				int_NoOfMeters++;
			}
			int_NoOfMeters = int_NoOfMeters / 3;
		}

		int int_ACT_NOOFMETERS_ID = CsSequence.nextId(SEQ_ACT_NOOFMETERS);
		String str_CopyQuery5 = "Insert into ACT_NOOFMETERS (" + "ACT_NOOFMETERS_ID," + "NEWACTIVATION_ID," + "NOOFMETERS," + "AD_CLIENT_ID,"
				+ "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + int_ACT_NOOFMETERS_ID + ","
				+ int_NewActivation_ID + "," + int_NoOfMeters + "," + WHO;

		// Street Light Info
		int int_ACT_STREETLIGHTCATEGORY_ID = CsSequence.nextId(SEQ_ACT_STREETLIGHTCATEGORY);
		String str_CopyQuery6;
		d.pbl_bln_addNewTable("tbl_StreetLightInfo", "select * from tbl_StreetLightInfo where ucsli_doc_id_ref=" + docId);
		if (d.pbl_bln_isNextRowAvailable("tbl_StreetLightInfo")) {
			str_CopyQuery6 = "Insert into ACT_STREETLIGHTCATEGORY (" + "ACT_STREETLIGHTCATEGORY_ID," + "NEWACTIVATION_ID," + "STREETLIGHTCATEGORY,"
					+ "LINELENGTH," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values("
					+ int_ACT_STREETLIGHTCATEGORY_ID + "," + int_NewActivation_ID + "," + d.pbl_str_getData("tbl_StreetLightInfo", "UCSLI_SLC_ID_REF")
					+ "," + d.pbl_str_getData("tbl_StreetLightInfo", "UCSLI_Length") + "," + WHO;
		} else {
			str_CopyQuery6 = "Insert into ACT_STREETLIGHTCATEGORY (" + "ACT_STREETLIGHTCATEGORY_ID," + "NEWACTIVATION_ID," + "AD_CLIENT_ID,"
					+ "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + int_ACT_STREETLIGHTCATEGORY_ID + ","
					+ int_NewActivation_ID + "," + WHO;
		}

		// Street Light Detail
		ArrayList<String> al_SLD_Quries = new ArrayList<>();
		String SLD = "tbl_StreetLightDetail";
		d.pbl_bln_addNewTable(SLD, "select * from tbl_StreetLightDetail where ucsld_doc_id_ref=" + docId);
		while (d.pbl_bln_isNextRowAvailable(SLD)) {
			int id = CsSequence.nextId(SEQ_STREETLIGHTFIXTURES);
			al_SLD_Quries.add("Insert into STREETLIGHTFIXTURES (" + "STREETLIGHTFIXTURES_ID," + "NEWACTIVATION_ID," + "WATTAGE," + "WAPDABULB,"
					+ "LOCALBODYBULB," + "LOCALBODYTUBE," + "LOCALBODYLAMP," + "TOTALWATTAGE," + "REMARKS," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE,"
					+ "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + id + "," + int_NewActivation_ID + ","
					+ d.pbl_str_getData(SLD, "UCSLD_WC_ID_REF") + "," + d.pbl_str_getData(SLD, "UCSLD_WAPDABULB") + ","
					+ d.pbl_str_getData(SLD, "UCSLD_LOCALBODYBULB") + "," + d.pbl_str_getData(SLD, "UCSLD_LOCALBODYTUBE") + ","
					+ d.pbl_str_getData(SLD, "UCSLD_LOCALBODYLAMP") + "," + d.pbl_str_getData(SLD, "UCSLD_TOTALWATTAGE") + ","
					+ q(d.pbl_str_getData(SLD, "UCSLD_REMARKS")) + "," + WHO);
		}

		// Cable operator header / detail
		int int_New_cableoperatorID = CsSequence.nextId(SEQ_CABLE_HEADER);
		String str_CopyQuery7 = null, str_updateQuery7_1 = null;
		if (d.pbl_bln_isNextRowAvailable("TBL_CABLEINFO")) {
			str_CopyQuery7 = "Insert into CABLE_OPERATER_HEADER (" + "CABLEOPERATORTYPE," + "NOOFPOLES," + "CABLE_OPERATER_HEADER_ID,"
					+ "NEWACTIVATION_ID," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values("
					+ d.pbl_str_getData("TBL_CABLEINFO", "UCABI_CABOPTYP_ID_REF") + "," + d.pbl_str_getData("TBL_CABLEINFO", "UCABI_NUMBEROFPOLES") + ","
					+ int_New_cableoperatorID + "," + int_NewActivation_ID + "," + WHO;
			str_updateQuery7_1 = "update NEWACTIVATION set CABLEOPERATOR='Y' where NEWACTIVATION_ID=" + int_NewActivation_ID;
		}
		ArrayList<String> al_CableDetail = new ArrayList<>();
		while (d.pbl_bln_isNextRowAvailable("TBL_CABLEDETAIL")) {
			int id = CsSequence.nextId(SEQ_CABLE_DETAIL);
			al_CableDetail.add("Insert into CABLE_OPERATER_DETAIL (" + "FIXTURES," + "QUALITY," + "CABLE_OPERATER_DETAIL_ID," + "NEWACTIVATION_ID,"
					+ "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values("
					+ d.pbl_str_getData("TBL_CABLEDETAIL", "UCABD_CABFIXR_ID_REF") + "," + d.pbl_str_getData("TBL_CABLEDETAIL", "UCABD_FIXTUREQTY") + ","
					+ id + "," + int_NewActivation_ID + "," + WHO);
		}

		int int_ACT_PREAPPROVAL_ID = CsSequence.nextId(SEQ_ACT_PREAPPROVALINFO);
		String str_CopyQuery9 = "Insert into act_preapprovalinfo (" + "ACT_PREAPPROVAL_ID," + "NEWACTIVATION_ID," + "AD_CLIENT_ID," + "AD_ORG_ID,"
				+ "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + int_ACT_PREAPPROVAL_ID + "," + int_NewActivation_ID + ","
				+ WHO;

		// Bank guarantee
		String str_CopyQuery10;
		int int_ACT_BANKGUARANTEE_ID = CsSequence.nextId(SEQ_ACT_BANKGURANTEE);
		if (d.pbl_bln_isNextRowAvailable("TBL_BANKGURANTEE")) {
			String str_StartDate = d.pbl_str_getData("TBL_BANKGURANTEE", "BG_START_DATE");
			String str_ExpiryDate = d.pbl_str_getData("TBL_BANKGURANTEE", "BG_EXPIRY_DATE");
			str_CopyQuery10 = "insert into ACT_BANKGURANTEE(" + "ACT_BANKGURANTEE_ID," + "NEWACTIVATION_ID," + "BG_INVOLVED," + "BANK_NAME," + "AMOUNT,"
					+ "START_DATE," + "EXPIRY_DATE," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY,"
					+ "UPDATEDBY) values(" + int_ACT_BANKGUARANTEE_ID + "," + int_NewActivation_ID + "," + "'Y',"
					+ q(d.pbl_str_getData("TBL_BANKGURANTEE", "BG_BANK_NAME")) + "," + d.pbl_str_getData("TBL_BANKGURANTEE", "BG_AMOUNT") + ","
					+ " case when  " + str_StartDate + " is null then null else to_date('" + str_StartDate + "','YYYY-MM-DD') end ,"
					+ " case when  " + str_ExpiryDate + " is null then null else to_date('" + str_ExpiryDate + "','YYYY-MM-DD') end ," + WHO;
		} else {
			str_CopyQuery10 = "Insert into act_bankgurantee (" + "ACT_BANKGURANTEE_ID," + "NEWACTIVATION_ID," + "APPNO," + "AD_CLIENT_ID,"
					+ "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + int_ACT_BANKGUARANTEE_ID + ","
					+ int_NewActivation_ID + ",'" + esc(appno_letter) + "'," + WHO;
		}

		// the transaction was started by the caller (Compiere: "Started from Finalized_Filter Class")
		boolean ok = true;
		for (String s : new String[] { str_CopyQuery1, str_CopyQuery2, str_CopyQuery3, str_CopyQuery4, str_CopyQuery5, str_CopyQuery6,
				str_CopyQuery7, str_updateQuery7_1, str_CopyQuery9, str_CopyQuery10 }) {
			if (ok && s != null)
				ok = d.pbl_bln_AddToTransaction(s);
		}
		for (ArrayList<String> list : java.util.Arrays.asList(al_CTD_Quries, al_OC_Quries, al_MD_Quries, al_SLD_Quries, al_CableDetail)) {
			for (String s : list) {
				if (ok)
					ok = d.pbl_bln_AddToTransaction(s);
			}
		}
		if (ok)
			ok = d.pbl_bln_CommitTransaction();
		else
			d.pbl_bln_RollbackTransaction();
		if (ok)
			m_int_recid = int_NewActivation_ID;
		return ok;
	}

	private static String otherCharges(int id, int actId, String title, String amount) {
		return "Insert into othercharges (" + "OTHERCHARGES_ID," + "NEWACTIVATION_ID," + "TITLE," + "AMOUNT," + "AD_CLIENT_ID," + "AD_ORG_ID,"
				+ "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + id + "," + actId + "," + title + "," + amount + "," + WHO;
	}

	/** down payment + instalments * amount (Compiere: Integer.parseInt, null = 0; a decimal value throws as in Compiere) */
	private static int total(pbl_cls_Document d, String t) {
		return Integer.parseInt(nz(d.pbl_str_getData(t, "UBI_DOWNPAYMENT")))
				+ Integer.parseInt(nz(d.pbl_str_getData(t, "UBI_NOOFINSTALLMENT"))) * Integer.parseInt(nz(d.pbl_str_getData(t, "UBI_AMOUNTPERINSTALLMENTS")));
	}

	/**
	 * EVCS text value as in Compiere.jar: 'value ' (with the trailing space the jar adds). Intended difference: null gives null (the jar
	 * wrote a lone quote = invalid SQL, the load failed).
	 */
	private static String evText(String v) {
		return v == null ? "null" : "'" + esc(v) + " '";
	}

	private static String nz(String v) {
		return v == null ? "0" : v;
	}

	/** was pvt_MakeQueryValue: empty -&gt; null, else quoted (iDempiere: ' doubled) */
	private static String q(String v) {
		if (null == v || v.trim().equals(""))
			return "null";
		return "'" + esc(v) + "'";
	}

	private static String esc(String v) {
		return v == null ? null : v.replace("'", "''");
	}
}
