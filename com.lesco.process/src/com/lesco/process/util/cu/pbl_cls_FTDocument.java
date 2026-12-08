package com.lesco.process.util.cu;

import java.util.ArrayList;
import java.util.Map;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentApprove;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_FTDocument</code> (E:\lesco), window 1000833 "Change of Feeder and Transformer"
 * (document type 130). Same SQL as Compiere, on the ported pbl_cls_Document (one transaction per button).
 * <p>
 * Intended differences: text values are quoted with ' doubled; m_int_recID is the new CU_NAMECONTACTS_DETAIL id (as in Compiere). The
 * History tab stays empty as in Compiere (the history call is commented out there).
 * <p>
 * Record IDs: Compiere's DB.getNextID(ctx, "&lt;TABLE&gt;", null) is the Oracle sequence &lt;TABLE&gt;_SEQ for these tables (see
 * D:\lesco_fixes\cp52_step2a_ids.md), so the same sequences are used here through CsSequence (iDempiere's DB.getNextID would read
 * AD_Sequence by the exact, case-sensitive name and return -1 for "CU_NAMECONTACTS_DETAIL").
 */
public class pbl_cls_FTDocument extends pbl_cls_Document {

	public static final String T_DETAIL = "cu_namecontacts_detail";
	public static final String T_CORRECTION = "cu_refno_correction";
	public static final String T_BUTTONS = "cu_ft_buttons";
	/** was DB.getNextID(ctx, "CU_REFNO_CORRECTION") */
	public static final String SEQ_CORRECTION = "CU_REFNO_CORRECTION_SEQ";
	/** was DB.getNextID(ctx, "CU_FT_BUTTONS") */
	public static final String SEQ_BUTTONS = "CU_FT_BUTTONS_SEQ";
	private static final String MD = "tbl_md_customers";

	public int m_int_recID = 0;
	public int m_int_UserID = -1;
	public String AproveError = "";

	public pbl_cls_FTDocument(int userId) {
		m_int_UserID = userId;
	}

	public pbl_cls_FTDocument() {
	}

	private String md(String col) {
		return super.pbl_str_getData(MD, col);
	}

	// ---------------------------------------------------------------- Submit

	/** was pbl_bln_InsertFTData */
	public boolean pbl_bln_InsertFTData() {
		int int_DocID = super.pbl_int_getNextDocID();
		int int_Version = 1;
		int int_NC_DocT_ID = 130;
		int int_Submitted_DocS_ID = 18;
		int int_EA_DocS_ID = 7;
		int int_Submit_Action_ID = 11;

		int int_Curr_DOC_ID = 0;
		int int_Curr_DOCS_ID = 0;
		String str_DOCID = super.pbl_str_getData("CU_FT_BUTTONS", "DOCID");
		String str_DOC_STATUS = super.pbl_str_getData("CU_FT_BUTTONS", "STATUS");
		try {
			if (null != str_DOCID && !(str_DOCID.trim().equals("")))
				int_Curr_DOC_ID = Integer.parseInt(str_DOCID);
			if (null != str_DOC_STATUS && !(str_DOC_STATUS.trim().equals("")))
				int_Curr_DOCS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", str_DOC_STATUS);
		} catch (Exception exp) {
			exp.printStackTrace();
		}

		boolean edited;
		if (int_Curr_DOC_ID > 0 && int_Curr_DOCS_ID == int_EA_DocS_ID) {
			edited = true; // re-submit of a document with status Editing Allowed
			int_Version = 1 + pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CURRENTVERSION", "doc_id", int_Curr_DOC_ID);
			int_DocID = int_Curr_DOC_ID;
		} else if (int_Curr_DOC_ID == 0 && int_Curr_DOCS_ID == 0) {
			edited = false; // fresh document
		} else {
			return false; // Error: Unknown Doc_ID / Status
		}

		// the customer's current reference no (batch no - OU code - consumer no) -> batch / OU ids
		CuChecks.RefNo oldRef = new CuChecks.RefNo(super.pbl_str_getData("CU_NAMECONTACTS_DETAIL", "REFERENCENO"));
		if (0 != oldRef.pbl_int_ParseIDs(2))
			return false; // Invalid Reference Number
		int int_CNo_old = oldRef.m_int_ConsumerNo;
		Map<String, Object> ids = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT b_id,ou_id FROM tbl_md_batches,tbl_md_operationunits WHERE b_no= "
				+ oldRef.m_int_BID + " and ou_code = " + oldRef.m_int_OUID + "");
		int int_BID_old = pbl_cls_DBChecks.getInt(ids, "B_ID");
		int int_OUID_old = pbl_cls_DBChecks.getInt(ids, "OU_ID");

		String feeder = super.pbl_str_getData(T_CORRECTION, "FEEDER");
		String transformer = super.pbl_str_getData(T_CORRECTION, "TRANSFORMER");
		String history = "Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,"
				+ "DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + int_DocID + ",sysdate," + m_int_UserID + "," + int_OUID_old + ","
				+ int_Version + ",'Change of Feeder & Transformer Submitted'," + int_Submitted_DocS_ID + "," + int_Submit_Action_ID + ")";

		ArrayList<String> sqls = new ArrayList<>();
		if (edited) {
			sqls.add("Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + int_Submitted_DocS_ID + ",DOC_OU_ID_REF=" + int_OUID_old
					+ ",doc_usr_id_ref= " + m_int_UserID + ",DOC_LASTACTION_TIMESTAMP = systimestamp , DOC_CURRENTVERSION=" + int_Version
					+ " WHERE DOC_ID=" + int_DocID);
			sqls.add(customer(int_DocID, int_Version, "" + int_BID_old, "" + int_OUID_old, "" + int_CNo_old));
			sqls.add(connectionInfo(int_DocID, int_Version, feeder, transformer));
			sqls.add(miscInfo(int_DocID, int_Version));
			sqls.add(personalInfo(int_DocID, int_Version));
			sqls.add("Update TBL_DOC_ENTITIES Set DOCE_B_ID_REF=" + int_BID_old + ",DOCE_OU_ID_REF=" + int_OUID_old + ",DOCE_CONSUMERNO="
					+ int_CNo_old + ",DOCE_F_ID_REF=" + feeder + " WHERE DOCE_DOC_ID_REF	=" + int_DocID);
			sqls.add(history);
		} else {
			// Compiere also parses the reference no of the correction tab (B_ID-OU_ID-consumer); only its validity is used
			CuChecks.RefNo newRef = new CuChecks.RefNo(super.pbl_str_getData(T_CORRECTION, "ReferenceNo"));
			if (0 != newRef.pbl_int_ParseIDs(2))
				return false; // Invalid Reference Number
			sqls.add("Insert into TBL_DOC_INDEX (DOC_ID,DOC_DOCT_ID_REF,DOC_DOCS_ID_REF,DOC_OU_ID_REF,DOC_EXECUTIONDATE,DOC_USR_ID_REF,"
					+ "DOC_BILLCYC_ID_REF,DOC_CURRENTVERSION,DOC_LASTACTION_TIMESTAMP, DOC_ISPOSTED) VALUES (" + int_DocID + ","
					+ int_NC_DocT_ID + "," + int_Submitted_DocS_ID + "," + int_OUID_old + ",sysdate," + m_int_UserID + ","
					+ "(SELECT BILLCYC_ID FROM tbl_md_billingcycles WHERE BILLCYC_ISCURRENT = 1)," + int_Version + ",systimestamp,0)");
			sqls.add(customer(int_DocID, int_Version, "" + int_BID_old, "" + int_OUID_old, "" + int_CNo_old));
			sqls.add(customer(int_DocID, 0, md("cust_b_id_ref"), md("cust_ou_id_ref"), md("cust_consumerno"))); // version 0 = master data
			sqls.add(connectionInfo(int_DocID, int_Version, feeder, transformer));
			sqls.add(connectionInfo(int_DocID, 0, md("cust_f_id_ref"), md("cust_dt_id_ref")));
			sqls.add(miscInfo(int_DocID, int_Version));
			sqls.add(miscInfo(int_DocID, 0));
			sqls.add(personalInfo(int_DocID, int_Version));
			sqls.add(personalInfo(int_DocID, 0));
			sqls.add("Insert into TBL_DOC_ENTITIES (DOCE_DOC_ID_REF,DOCE_CUST_ID_REF,DOCE_DEF_ID_REF,DOCE_B_ID_REF,DOCE_OU_ID_REF,"
					+ "DOCE_CONSUMERNO,DOCE_F_ID_REF) VALUES (" + int_DocID + "," + md("cust_id") + ",0," + int_BID_old + "," + int_OUID_old
					+ "," + int_CNo_old + "," + feeder + " )");
			sqls.add(history);
		}
		boolean ok = true;
		for (String sql : sqls) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(sql);
		}
		return ok;
	}

	private String customer(int docId, int version, String bId, String ouId, String cNo) {
		return "Insert into tbl_customer (UCUST_DOC_ID_REF,UCUST_ID,UCUST_B_ID_REF,UCUST_OU_ID_REF,UCUST_CONSUMERNO,UCUST_VERSION,"
				+ "UCUST_CONNECTIONTYPE_REF,UCUST_ISCORPORATE,UCUST_ISGSTEXEMPTED,UCUST_CORPORATE_ID,UCUST_ISWAPDAEMPLOYEE,UCUST_RURALURBAN,"
				+ "UCUST_STATUS,UCUST_OLD_REFNO) Values(" + docId + "," + md("cust_id") + "," + bId + "," + ouId + "," + cNo + "," + version
				+ "," + md("CUST_CONNECTIONTYPE") + "," + md("CUST_ISCORPORATE") + "," + md("CUST_ISGSTEXEMPTED") + "," + md("CUST_CORPORATEID")
				+ "," + md("CUST_ISWAPDAEMPLOYEE") + "," + md("CUST_RURALURBAN") + "," + md("CUST_STATUS") + ", '"
				+ String.valueOf(md("CUST_OLD_REFNO")).replace("'", "''") + "' )";
	}

	/** UCI_CABLEOPERATOR is always 1, as in Compiere (cu_connectioninfo is never read, the text compare with 'N' is never true) */
	private String connectionInfo(int docId, int version, String feeder, String transformer) {
		return "Insert into tbl_ConnectionInfo (UCI_DOC_ID_REF,UCI_CUST_ID_REF,UCI_F_ID_REF,UCI_DT_ID_REF,UCI_VERSION,UCI_TRF_ID_REF,UCI_LOAD,"
				+ "UCI_SUPPLYPOINTS,UCI_SEASONALCODE_REF,UCI_INCOMETAXCODE_REF,UCI_ELECTRICITYDUTY,UCI_ISSTREETLIGHT,UCI_DATEOFCONNECTION,"
				+ "UCI_SEASONALAGE,UCI_CABLEOPERATOR) Values(" + docId + "," + md("cust_id") + "," + feeder + "," + transformer + "," + version
				+ "," + md("CUST_TRF_ID_REF") + "," + md("CUST_LOAD") + "," + md("CUST_SUPPLYPOINTS") + "," + md("CUST_SEASONALCODE") + ","
				+ md("CUST_INCOMETAXCODE") + "," + md("CUST_ELECTRICITYDUTY") + "," + md("CUST_ISSTREETLIGHT") + ",to_Date('"
				+ md("CUST_DATEOFCONNECTION") + "','YYYY-MM-DD')," + md("CUST_SEASONANAGE") + ",1)";
	}

	private String miscInfo(int docId, int version) {
		return "Insert into tbl_miscinfo (UMI_DOC_ID_REF,UMI_CUST_ID_REF,UMI_METERRENT,UMI_SERVICERENT,UMI_TOTALOTHERCHARGES,"
				+ "UMI_TOTALSECURITY,UMI_TOTALCAPITALCOST,UMI_VERSION,UMI_PRESENTOCCUPANT,UMI_SCC_ID_REF,UMI_GDC_ID_REF,UMI_CTA_ID_REF,"
				+ "UMI_NOOFTVSETS,UMI_NOOFACS,UMI_FATAPATACODE) Values(" + docId + "," + md("cust_id") + "," + q(md("CUST_METERRENT")) + ","
				+ q(md("CUST_SERVICERENT")) + "," + q(md("CUST_TOTALOTHERCHARGES")) + "," + q(md("CUST_TOTALSECURITY")) + ","
				+ q(md("CUST_TOTALCAPITALCOST")) + "," + version + "," + q(md("CUST_PRESENTOCCUPANT")) + "," + md("CUST_SCC_ID_REF") + ","
				+ md("CUST_GDC_ID_REF") + "," + md("CUST_CTA_ID_REF") + "," + md("CUST_NOOFTVSETS") + "," + md("CUST_NOOFACS") + ","
				+ md("CUST_FATAPATACODE") + ")";
	}

	private String personalInfo(int docId, int version) {
		return "Insert into tbl_personalinfo (UPI_DOC_ID_REF,UPI_CUST_ID_REF,UPI_NAME,UPI_RELATIONTYPE_REF,UPI_RELATIONNAME,UPI_PHONE,UPI_FAX,"
				+ "UPI_CELL,UPI_EMAIL,UPI_NIC,UPI_GST,UPI_NTN,UPI_VERSION,UPI_ADDRESS1,UPI_ADDRESS2,UPI_CTY_ID_REF,UPI_AREA_AB_ID_REF,"
				+ "UPI_BLOCK_AB_ID_REF,UPI_NEIGHBOURREFNO,UPI_APPLICATIONDATE,UPI_APPLICATIONNO) Values(" + docId + "," + md("cust_id") + ","
				+ q(md("CUST_NAME")) + "," + md("CUST_RELATIONTYPE") + "," + q(md("CUST_RELATIONNAME")) + "," + q(md("CUST_PHONE")) + ","
				+ q(md("CUST_FAX")) + "," + q(md("CUST_CELL")) + "," + q(md("CUST_EMAIL")) + "," + q(md("CUST_NIC")) + "," + q(md("CUST_GST"))
				+ "," + q(md("CUST_NTN")) + "," + version + "," + q(md("CUST_ADDRESS1")) + "," + q(md("CUST_ADDRESS2")) + ","
				+ q(md("CUST_CTY_ID_REF")) + "," + q(md("CUST_AREA_REF")) + "," + q(md("CUST_BLOCK_REF")) + ","
				+ q(md("CUST_NEIGHBOURREFERENCENO")) + ",to_Date(" + q(md("CUST_APPLICATIONDATE")) + ",'YYYY-MM-DD'),"
				+ q(md("CUST_APPLICATIONNO")) + ")";
	}

	// ---------------------------------------------------------------- Panel button: fill the window

	/**
	 * was pbl_bln_CopyFTFromCustID: new CU_NAMECONTACTS_DETAIL id, customer details + meters, the correction row (reference no
	 * B_ID-OU_ID-consumer, current feeder / transformer, sub-division = OU id), the approval row and the buttons row.
	 */
	public boolean pbl_bln_CopyFTFromCustID(int custId) {
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from tbl_md_customers where cust_id=" + custId);
		int cNo = pbl_cls_DBChecks.getInt(c, "CUST_CONSUMERNO");
		int bId = pbl_cls_DBChecks.getInt(c, "CUST_B_ID_REF");
		int ouId = pbl_cls_DBChecks.getInt(c, "CUST_OU_ID_REF");
		int fId = pbl_cls_DBChecks.getInt(c, "CUST_F_ID_REF");
		int dtId = pbl_cls_DBChecks.getInt(c, "CUST_DT_ID_REF");

		int detailId = m_int_recID = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!pbl_bln_DelFromFT(detailId))
			return false;

		ArrayList<String> custDetails;
		try {
			custDetails = Cp52CustomerDetails.loadCustomerDetails(custId, detailId);
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}

		int correctionId = CsSequence.nextId(SEQ_CORRECTION);
		String insCorrection = "insert into CU_REFNO_CORRECTION(CU_NAMECONTACTS_DETAIL_ID,CU_REFNO_CORRECTION_ID,REFERENCENO,FEEDER,TRANSFORMER,"
				+ "SUBDIV,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + correctionId + ","
				+ q(bId + "-" + ouId + "-" + cNo) + "," + fId + "," + dtId + "," + ouId + ",0,0,'Y',sysdate,sysdate,0,0)";
		int approvalId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_APPROVAL);
		String insApproval = "Insert into CU_NAMECONTACTS_APPROVAL (CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_APPROVAL_ID,AD_CLIENT_ID,"
				+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + approvalId + ",0,0,'Y',sysdate,sysdate,0,0)";
		int buttonsId = CsSequence.nextId(SEQ_BUTTONS);
		String insButtons = "Insert into CU_FT_BUTTONS (CU_NAMECONTACTS_DETAIL_ID,CU_FT_BUTTONS_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,"
				+ "UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + buttonsId + ",0,0,'Y',sysdate,sysdate,0,0)";

		boolean ok = true;
		for (String sql : custDetails) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(sql);
		}
		if (ok)
			ok = super.pbl_bln_AddToTransaction(insCorrection);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(insApproval);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(insButtons);
		return ok;
	}

	/** was pbl_bln_DelFromFT: delete the window rows of one CU_NAMECONTACTS_DETAIL id */
	public boolean pbl_bln_DelFromFT(int detailId) {
		String[] tables = { "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history", "cu_refno_correction",
				"cu_namecontacts_approval", "cu_ft_buttons" };
		boolean ok = true;
		for (String t : tables) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction("delete from " + t + " where cu_namecontacts_detail_id=" + detailId);
		}
		return ok;
	}

	// ---------------------------------------------------------------- Approve

	/**
	 * was pbl_bln_ApproveFT(docId): document Approved (not yet posted) + history, then the new feeder / transformer of the latest
	 * version into TBL_MD_CUSTOMERS and the customer's meters (status &gt;= 0), document posted in the current billing cycle.
	 */
	public boolean pbl_bln_ApproveFT(int docId) {
		if (0 == docId)
			return false;
		if (BillInstalmentApprove.isLocked(docId)) {
			AproveError = "The transaction(s) cannot be approved at this time because Billing and Updation is under process for customer(s) "
					+ "involved in the transaction(s). Please try after some time.";
			return false;
		}
		int approved = 10, approveAction = 10;
		int ouId = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", docId);
		int version = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", docId);
		String update1 = "Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + approved + ",doc_usr_id_ref= " + m_int_UserID
				+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , DOC_ISPOSTED=0 WHERE DOC_ID=" + docId;
		String history = "insert into TBL_DOC_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,"
				+ "DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values(" + docId + ",sysdate," + m_int_UserID + "," + ouId + "," + version
				+ ",'Change of Feeder & Transformer Approved'," + approved + "," + approveAction + ")";
		boolean ok = super.pbl_bln_AddToTransaction(update1);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(history);
		try {
			pbl_bln_ApproveFT(this, docId); // Compiere ignores its result (only an exception fails the Approve)
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}
		return ok;
	}

	/** was pbl_bln_ApproveFT(obj_Doc, docId): post the latest feeder / transformer to the master data */
	public boolean pbl_bln_ApproveFT(pbl_cls_Document doc, int docId) {
		if (pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT doc_id FROM tbl_doc_index WHERE DOC_ID= " + docId + "") == null)
			return true; // Compiere: the while loop has no row, nothing is done
		boolean ok = doc.pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + docId
				+ " AND ucust_version=(select max(ucust_version) from tbl_customer where ucust_doc_id_ref=" + docId + ")");
		if (!ok)
			return false;
		ok = doc.pbl_bln_addNewTable("tbl_connectioninfo", "select * from tbl_connectioninfo where uci_doc_id_ref=" + docId
				+ " AND uci_version=(select max(uci_version) from tbl_connectioninfo where uci_doc_id_ref=" + docId + ")");
		if (!ok)
			return false;
		ok = doc.pbl_bln_isNextRowAvailable("tbl_customer") && doc.pbl_bln_isNextRowAvailable("tbl_connectioninfo");
		if (!ok)
			return false;

		String f = doc.pbl_str_getData("tbl_connectioninfo", "uci_f_id_ref");
		String dt = doc.pbl_str_getData("tbl_connectioninfo", "uci_dt_id_ref");
		String cust = doc.pbl_str_getData("tbl_customer", "ucust_id");
		String custUpdate = "update tbl_md_customers set CUST_F_ID_REF=" + f + ",CUST_DT_ID_REF=" + dt + " WHERE CUST_ID=" + cust;
		String docUpdate = "Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=10,DOC_BILLCYC_ID_REF= (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES "
				+ "WHERE BILLCYC_ISCURRENT = 1),DOC_LASTACTION_TIMESTAMP = systimestamp , DOC_ISPOSTED=1 WHERE DOC_ID=" + docId;
		String meters = "Update tbl_md_customermeterdetails Set CMD_F_ID_REF=" + f + ", CMD_DT_ID_REF=" + dt + " where CMD_CUST_ID_REF=" + cust
				+ " AND CMD_METERSTATUS >=0";
		ok = doc.pbl_bln_AddToTransaction(custUpdate);
		if (ok)
			ok = doc.pbl_bln_AddToTransaction(docUpdate);
		if (ok)
			ok = doc.pbl_bln_AddToTransaction(meters);
		return ok;
	}

	/** was pvt_MakeQueryValue (iDempiere: ' doubled) */
	static String q(String v) {
		return pbl_cls_NameContactsDocument.q(v);
	}
}
