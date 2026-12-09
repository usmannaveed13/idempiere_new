package com.lesco.process.util.cu;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.model.MSysConfig;
import org.compiere.util.CLogger;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentApprove;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_ReferenceNoDocument</code> (E:\lesco, 3410 lines), window 1000349 "Correction of
 * Reference Number". Same SQL as Compiere; it extends the ported pbl_cls_Document, so values are read the same way (pbl_str_getData)
 * and all statements of one button run in one transaction.
 * <ul>
 * <li>pbl_bln_CopyReferenceNoFromCustID (line 1033): panel button, fills the window</li>
 * <li>pbl_bln_InsertReferenceNoData (line 37): Submit, fresh document (version 0 = master data + version 1) or re-submit of a
 * document with status Editing Allowed (next version)</li>
 * <li>pbl_bln_ApproveReferenceNo (line 1306) + pbl_bln_ApproveReferenceNo_Post (line 1632): Approve; posted at once when the old and
 * the new batch / sub-division are not in billing (TBL_BILLING_STATUS), else left Approved / not posted for the month end</li>
 * <li>pbl_bln_DelFromReferenceNo (line 1251): delete the window rows</li>
 * </ul>
 * Not ported (not called by any button): the RCO variants (pbl_bln_ApproveReferenceNo_RCO / _Post_RCO, used by Reconnection),
 * pbl_bln_ApproveReferenceNo_BillCyc, pbl_bln_CORtoBatch26 and the commented-out second pbl_bln_InsertReferenceNoData.
 * <p>
 * Intended differences (documented in CU_CHANGES.txt):
 * <ul>
 * <li>text values are quoted with ' doubled; an empty old reference no is stored as NULL (Compiere wrote the text 'null')</li>
 * <li>pbl_recordforCreativeAMR: Compiere wrote every approval into the external SMS database 192.168.0.157 with a login in the code.
 * The port never keeps that login in the code: the step runs only when AD_SysConfig LESCO_AMR_REFNO_DB_URL / _USER / _PASSWORD are set,
 * otherwise it is skipped (logged). They are not set in the local test DB, so a local test never writes to a LESCO system.</li>
 * <li>the History tab stays empty: cls_UpdateHistory.pbl_al_CreateHistory returns nothing in Compiere (switched off)</li>
 * <li>m_int_recID is set by the copy, so the panel opens the window on the new record</li>
 * </ul>
 * Record IDs: Compiere's DB.getNextID(ctx, "&lt;TABLE&gt;", null) = Oracle sequence &lt;TABLE&gt;_SEQ, used through CsSequence.
 */
public class pbl_cls_ReferenceNoDocument extends pbl_cls_Document {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_ReferenceNoDocument.class);

	public static final String T_DETAIL = "cu_namecontacts_detail";
	public static final String T_CORRECTION = "cu_refno_correction";
	public static final String T_BUTTONS = "cu_refno_buttons";
	/** was DB.getNextID(ctx, "CU_REFNO_BUTTONS") */
	public static final String SEQ_BUTTONS = "CU_REFNO_BUTTONS_SEQ";
	/** AD_SysConfig names of the external SMS database (pbl_recordforCreativeAMR); not set = step skipped */
	public static final String SYSCONFIG_AMR_URL = "LESCO_AMR_REFNO_DB_URL", SYSCONFIG_AMR_USER = "LESCO_AMR_REFNO_DB_USER",
			SYSCONFIG_AMR_PASSWORD = "LESCO_AMR_REFNO_DB_PASSWORD";
	private static final String MD = "tbl_md_customers";

	public int m_int_recID = 0;
	public int m_int_UserID = -1;
	public String AproveError = "";

	public pbl_cls_ReferenceNoDocument(int userId) {
		m_int_UserID = userId;
	}

	public pbl_cls_ReferenceNoDocument() {
	}

	private String md(String col) {
		return super.pbl_str_getData(MD, col);
	}

	private String cor(String col) {
		return super.pbl_str_getData(T_CORRECTION, col);
	}

	// ---------------------------------------------------------------- Submit

	/** was pbl_bln_InsertReferenceNoData (line 37) */
	public boolean pbl_bln_InsertReferenceNoData() {
		int int_DocID = super.pbl_int_getNextDocID();
		int int_Version = 1;
		int int_NC_DocT_ID = 10;
		int int_Submitted_DocS_ID = 18;
		int int_EA_DocS_ID = 7;
		int int_Submit_Action_ID = 11;

		int int_Curr_DOC_ID = 0;
		int int_Curr_DOCS_ID = 0;
		String str_DOCID = super.pbl_str_getData(T_BUTTONS, "DOCID");
		String str_DOC_STATUS = super.pbl_str_getData(T_BUTTONS, "STATUS");
		try {
			if (null != str_DOCID && !(str_DOCID.trim().equals("")))
				int_Curr_DOC_ID = Integer.parseInt(str_DOCID);
			if (null != str_DOC_STATUS && !(str_DOC_STATUS.trim().equals("")))
				int_Curr_DOCS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", str_DOC_STATUS);
		} catch (Exception exp) {
			log.log(Level.WARNING, "buttons", exp);
		}

		boolean edited = int_Curr_DOC_ID > 0 && int_Curr_DOCS_ID == int_EA_DocS_ID;
		if (!edited && !(int_Curr_DOC_ID == 0 && int_Curr_DOCS_ID == 0)) {
			log.warning("Error: Unknown Doc_ID / Status " + str_DOCID + " / " + str_DOC_STATUS);
			return false;
		}
		if (edited) {
			int_Version = 1 + pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CURRENTVERSION", "doc_id", int_Curr_DOC_ID);
			int_DocID = int_Curr_DOC_ID;
		}

		// old reference no: the codes shown in Customer Details (batch no - OU code - consumer no) -> batch / OU ids
		CuChecks.RefNo oldRef = new CuChecks.RefNo(super.pbl_str_getData("CU_NAMECONTACTS_DETAIL", "REFERENCENO"));
		if (0 != oldRef.pbl_int_ParseIDs(2)) {
			log.warning("Invalid Reference Number @ the Time of Submit_Reference_No (old)");
			return false;
		}
		int int_BID_old = 0, int_OUID_old = 0;
		int int_CNo_old = oldRef.m_int_ConsumerNo;
		Map<String, Object> ids = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT b_id,ou_id FROM tbl_md_batches,tbl_md_operationunits WHERE b_no= "
				+ oldRef.m_int_BID + " and ou_code = " + oldRef.m_int_OUID);
		if (ids != null) {
			int_BID_old = pbl_cls_DBChecks.getInt(ids, "B_ID");
			int_OUID_old = pbl_cls_DBChecks.getInt(ids, "OU_ID");
		}

		// new reference no (batch id - OU id - consumer no, as the Reference No editor stores it)
		CuChecks.RefNo newRef = new CuChecks.RefNo(cor("ReferenceNo"));
		if (0 != newRef.pbl_int_ParseIDs(2)) {
			log.warning("Invalid Reference Number @ the Time of Submit_Reference_No (new)");
			return false;
		}
		int int_BID = newRef.m_int_BID, int_OUID = newRef.m_int_OUID, int_CNo = newRef.m_int_ConsumerNo;

		// general (type 1) -> industrial (type 2) batch: connection type 2
		int int_BatchType = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_BATCHES", "B_TYPE", "B_ID", int_BID);
		int int_BatchType_old = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_BATCHES", "B_TYPE", "B_ID", int_BID_old);
		int int_connectionType = (int_BatchType_old == 1 && int_BatchType == 2) ? 2 : Integer.parseInt(md("CUST_CONNECTIONTYPE"));

		String feeder = cor("FEEDER"), transformer = cor("TRANSFORMER");
		String custId = md("cust_id");

		ArrayList<String> sql = new ArrayList<>();
		if (edited) {
			sql.add("Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + int_Submitted_DocS_ID + ",DOC_OU_ID_REF=" + int_OUID_old + ",doc_usr_id_ref= "
					+ m_int_UserID + ",DOC_LASTACTION_TIMESTAMP = systimestamp , DOC_CURRENTVERSION=" + int_Version + " WHERE DOC_ID=" + int_DocID);
			sql.add(customer(int_DocID, int_Version, "" + int_BID, "" + int_OUID, "" + int_CNo, int_connectionType));
			sql.add(connectionInfo(int_DocID, int_Version, feeder, transformer));
			sql.add(miscInfo(int_DocID, int_Version));
			sql.add(personalInfo(int_DocID, int_Version));
			sql.add("Update TBL_DOC_ENTITIES Set DOCE_B_ID_REF=" + int_BID_old + ",DOCE_OU_ID_REF=" + int_OUID_old + ",DOCE_CONSUMERNO="
					+ int_CNo_old + ",DOCE_F_ID_REF=" + feeder + " WHERE DOCE_DOC_ID_REF	=" + int_DocID);
		} else {
			sql.add("Insert into TBL_DOC_INDEX (DOC_ID,DOC_DOCT_ID_REF,DOC_DOCS_ID_REF,DOC_OU_ID_REF,DOC_EXECUTIONDATE,DOC_USR_ID_REF,"
					+ "DOC_BILLCYC_ID_REF,DOC_CURRENTVERSION,DOC_LASTACTION_TIMESTAMP, DOC_ISPOSTED) VALUES (" + int_DocID + "," + int_NC_DocT_ID
					+ "," + int_Submitted_DocS_ID + "," + int_OUID_old + ",sysdate," + m_int_UserID
					+ ",(SELECT BILLCYC_ID FROM tbl_md_billingcycles WHERE BILLCYC_ISCURRENT = 1)," + int_Version + ",systimestamp,0)");
			sql.add(customer(int_DocID, int_Version, "" + int_BID, "" + int_OUID, "" + int_CNo, int_connectionType));
			// version 0 = the master data as it is now
			sql.add(customer(int_DocID, 0, md("cust_b_id_ref"), md("cust_ou_id_ref"), md("cust_consumerno"),
					Integer.parseInt(md("CUST_CONNECTIONTYPE"))));
			sql.add(connectionInfo(int_DocID, int_Version, feeder, transformer));
			sql.add(connectionInfo(int_DocID, 0, md("cust_f_id_ref"), md("cust_dt_id_ref")));
			sql.add(miscInfo(int_DocID, int_Version));
			sql.add(miscInfo(int_DocID, 0));
			sql.add(personalInfo(int_DocID, int_Version));
			sql.add(personalInfo(int_DocID, 0));
			sql.add("Insert into TBL_DOC_ENTITIES (DOCE_DOC_ID_REF,DOCE_CUST_ID_REF,DOCE_DEF_ID_REF,DOCE_B_ID_REF,DOCE_OU_ID_REF,DOCE_CONSUMERNO,"
					+ "DOCE_F_ID_REF) VALUES (" + int_DocID + "," + custId + ",0," + int_BID_old + "," + int_OUID_old + "," + int_CNo_old + ","
					+ feeder + " )");
		}
		sql.add("Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,"
				+ "DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + int_DocID + ",sysdate," + m_int_UserID + "," + int_OUID_old + "," + int_Version
				+ ",'Correction of Reference Number Submitted'," + int_Submitted_DocS_ID + "," + int_Submit_Action_ID + ")");

		boolean ok = true;
		for (String s : sql) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(s);
		}
		return ok;
	}

	private String customer(int docId, int version, String bId, String ouId, String cNo, int connectionType) {
		return "Insert into tbl_customer (UCUST_DOC_ID_REF,UCUST_ID,UCUST_B_ID_REF,UCUST_OU_ID_REF,UCUST_CONSUMERNO,UCUST_VERSION,"
				+ "UCUST_CONNECTIONTYPE_REF,UCUST_ISCORPORATE,UCUST_ISGSTEXEMPTED,UCUST_CORPORATE_ID,UCUST_ISWAPDAEMPLOYEE,UCUST_RURALURBAN,"
				+ "UCUST_STATUS,UCUST_OLD_REFNO) Values(" + docId + "," + md("cust_id") + "," + bId + "," + ouId + "," + cNo + "," + version + ","
				+ connectionType + "," + md("CUST_ISCORPORATE") + "," + md("CUST_ISGSTEXEMPTED") + "," + md("CUST_CORPORATEID") + ","
				+ md("CUST_ISWAPDAEMPLOYEE") + "," + md("CUST_RURALURBAN") + "," + md("CUST_STATUS") + ", " + q(md("CUST_OLD_REFNO")) + " )";
	}

	/** UCI_CABLEOPERATOR is always 1: Compiere compared the quoted text with the char 'N' (never equal) */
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
	 * was pbl_bln_CopyReferenceNoFromCustID: new CU_NAMECONTACTS_DETAIL id, customer details + meters (PARENT_TAB loader), the correction
	 * row with the current reference no "batch id-OU id-consumer no", feeder, transformer and sub-division, approval and buttons rows.
	 */
	public boolean pbl_bln_CopyReferenceNoFromCustID(int custId) {
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from tbl_md_customers where cust_id=" + custId);
		if (c != null && c.get("CUST_DATEOFCONNECTION") == null)
			return false; // Compiere: rs.getDate(...).toString() threw -> return false
		int bId = pbl_cls_DBChecks.getInt(c, "CUST_B_ID_REF"), ouId = pbl_cls_DBChecks.getInt(c, "CUST_OU_ID_REF"),
				cNo = pbl_cls_DBChecks.getInt(c, "CUST_CONSUMERNO"), fId = pbl_cls_DBChecks.getInt(c, "CUST_F_ID_REF"),
				dtId = pbl_cls_DBChecks.getInt(c, "CUST_DT_ID_REF");

		int detailId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		m_int_recID = detailId;
		if (!pbl_bln_DelFromReferenceNo(detailId))
			return false;

		ArrayList<String> custDetails;
		try {
			custDetails = Cp52CustomerDetails.loadCustomerDetails(custId, detailId);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + custId, e);
			return false;
		}

		int correctionId = CsSequence.nextId(pbl_cls_FTDocument.SEQ_CORRECTION);
		String insCorrection = "insert into CU_REFNO_CORRECTION(CU_NAMECONTACTS_DETAIL_ID,CU_REFNO_CORRECTION_ID,REFERENCENO,FEEDER,TRANSFORMER,"
				+ "SUBDIV,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + correctionId + ","
				+ q(bId + "-" + ouId + "-" + cNo) + "," + fId + "," + dtId + "," + ouId + ",0,0,'Y',sysdate,sysdate,0,0)";
		int approvalId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_APPROVAL);
		String insApproval = "Insert into CU_NAMECONTACTS_APPROVAL (CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_APPROVAL_ID,AD_CLIENT_ID,"
				+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + approvalId + ",0,0,'Y',sysdate,sysdate,0,0)";
		int buttonsId = CsSequence.nextId(SEQ_BUTTONS);
		String insButtons = "Insert into CU_REFNO_BUTTONS (CU_NAMECONTACTS_DETAIL_ID,CU_REFNO_BUTTONS_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,"
				+ "CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + buttonsId + ",0,0,'Y',sysdate,sysdate,0,0)";

		// Compiere order: customer details, (history: empty), correction, approval, buttons
		boolean ok = true;
		for (String s : custDetails) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(s);
		}
		if (ok)
			ok = super.pbl_bln_AddToTransaction(insCorrection);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(insApproval);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(insButtons);
		return ok;
	}

	/** was pbl_bln_DelFromReferenceNo (window rows, after Submit / Approve / Reject / Allow Edit and before a copy) */
	public boolean pbl_bln_DelFromReferenceNo(int detailId) {
		String[] tables = { "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history", "cu_refno_correction",
				"cu_namecontacts_approval", "cu_refno_buttons" };
		boolean ok = true;
		for (String t : tables) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction("delete from " + t + " where cu_namecontacts_detail_id=" + detailId);
		}
		return ok;
	}

	// ---------------------------------------------------------------- Approve

	/** was pbl_bln_ApproveReferenceNo(docId) */
	public boolean pbl_bln_ApproveReferenceNo(int docId) {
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
		boolean ok = super.pbl_bln_AddToTransaction("Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + approved + ",doc_usr_id_ref= " + m_int_UserID
				+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , DOC_ISPOSTED=0 WHERE DOC_ID=" + docId);
		if (ok)
			ok = super.pbl_bln_AddToTransaction("insert into TBL_DOC_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,"
					+ "DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values(" + docId + ",sysdate," + m_int_UserID + "," + ouId + ","
					+ version + ",'Correction of Reference Number Approved'," + approved + "," + approveAction + ")");
		if (ok)
			ok = pbl_recordforCreativeAMR(docId, ok);
		if (!ok)
			return false;

		// post now only when neither the old nor the new batch / sub-division is in billing this cycle (else: month end)
		Map<String, Object> e = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF,DOCE_CUST_ID_REF,UCUST_B_ID_REF,"
				+ "UCUST_OU_ID_REF,UCUST_CONSUMERNO FROM TBL_DOC_ENTITIES INNER JOIN TBL_CUSTOMER ON UCUST_DOC_ID_REF = DOCE_DOC_ID_REF "
				+ " inner join tbl_doc_index on doc_id = UCUST_DOC_ID_REF WHERE DOCE_DOC_ID_REF = " + docId + " AND UCUST_VERSION = DOC_CURRENTVERSION ");
		int bOld = pbl_cls_DBChecks.getInt(e, "DOCE_B_ID_REF"), ouOld = pbl_cls_DBChecks.getInt(e, "DOCE_OU_ID_REF");
		int bNew = pbl_cls_DBChecks.getInt(e, "UCUST_B_ID_REF"), ouNew = pbl_cls_DBChecks.getInt(e, "UCUST_OU_ID_REF");
		int custId = pbl_cls_DBChecks.getInt(e, "DOCE_CUST_ID_REF");
		int oldStatus = billingStatus(bOld, ouOld, custId), newStatus = billingStatus(bNew, ouNew, custId);
		if ((oldStatus == 0 && newStatus == 0) || (bOld == 26 && newStatus == 0))
			ok = pbl_bln_ApproveReferenceNo_Post(this, docId);
		return ok;
	}

	private static int billingStatus(int bId, int ouId, int custId) {
		return pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT COUNT(*) counter FROM TBL_BILLING_STATUS "
				+ " WHERE BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ) AND B_ID_REF = " + bId
				+ " AND OU_ID_REF = " + ouId + " AND CONNECTIONTYPE = ( select CUST_CONNECTIONTYPE  from tbl_md_customers WHERE CUST_iD  = "
				+ custId + ")");
	}

	/** was pbl_bln_ApproveReferenceNo_Post: new reference no / connection type / feeder / transformer into the master, document posted */
	public boolean pbl_bln_ApproveReferenceNo_Post(pbl_cls_Document d, int docId) {
		if (0 == docId)
			return false;
		boolean ok = d.pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + docId
				+ " AND ucust_version=(select max(ucust_version) from tbl_customer where ucust_doc_id_ref=" + docId + ")");
		if (!ok)
			return false;
		ok = d.pbl_bln_addNewTable("tbl_connectioninfo", "select * from tbl_connectioninfo where uci_doc_id_ref=" + docId
				+ " AND uci_version=(select max(uci_version) from tbl_connectioninfo where uci_doc_id_ref=" + docId + ")");
		if (!ok)
			return false;
		if (!d.pbl_bln_isNextRowAvailable("tbl_customer") || !d.pbl_bln_isNextRowAvailable("tbl_connectioninfo"))
			return false; // Customer Record Not Available for given Document
		String ucustId = d.pbl_str_getData("tbl_customer", "ucust_id");
		if (!d.pbl_bln_addNewTable("tbl_md_customers",
				"select CUST_B_ID_REF,CUST_OU_ID_REF,lpad(CUST_CONSUMERNO,7,0) CUST_CONSUMERNO from TBL_MD_CUSTOMERS WHERE CUST_ID=" + ucustId))
			return false;
		d.pbl_bln_isNextRowAvailable("tbl_md_customers");

		String cNoOld = d.pbl_str_getData("tbl_md_customers", "CUST_CONSUMERNO");
		String bIdOld = d.pbl_str_getData("tbl_md_customers", "CUST_B_ID_REF");
		String ouIdOld = d.pbl_str_getData("tbl_md_customers", "CUST_OU_ID_REF");
		Map<String, Object> codes = pbl_cls_DBChecks.pbl_stc_map_firstRow("select lpad(b_no,2,0) b_no,ou_code from tbl_md_batches,"
				+ "tbl_md_operationunits where b_id='" + bIdOld + "' and ou_id='" + ouIdOld + "'");
		String bCode = codes == null || codes.get("B_NO") == null ? "" : codes.get("B_NO").toString();
		String ouCode = codes == null || codes.get("OU_CODE") == null ? "" : String.valueOf(codes.get("OU_CODE"));
		if (codes != null && codes.get("OU_CODE") instanceof java.math.BigDecimal)
			ouCode = ((java.math.BigDecimal) codes.get("OU_CODE")).toPlainString();
		String refNoOld = bCode + "-" + ouCode + "-" + cNoOld;

		int cNo, bId, ouIdNew;
		try {
			cNo = Integer.parseInt(d.pbl_str_getData("tbl_customer", "ucust_consumerno"));
			bId = Integer.parseInt(d.pbl_str_getData("tbl_customer", "ucust_b_id_ref"));
			ouIdNew = Integer.parseInt(d.pbl_str_getData("tbl_customer", "ucust_ou_id_ref"));
		} catch (Exception ex) {
			log.log(Level.WARNING, "ApproveReferenceNo_Post: new reference number", ex);
			return false;
		}
		// reference no not changed (only feeder / transformer): keep the old reference no of the master
		if (bId == Integer.parseInt(bIdOld) && ouIdNew == Integer.parseInt(ouIdOld) && cNo == Integer.parseInt(cNoOld)) {
			String old = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT CUST_OLD_REFNO FROM TBL_MD_CUSTOMERS WHERE CUST_ID =  " + ucustId);
			refNoOld = old == null ? "" : old;
		}
		int version = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", docId);
		String fId = d.pbl_str_getData("tbl_connectioninfo", "uci_f_id_ref"), dtId = d.pbl_str_getData("tbl_connectioninfo", "uci_dt_id_ref");

		String custUpdate = "update tbl_md_customers set CUST_B_ID_REF=" + d.pbl_str_getData("tbl_customer", "ucust_b_id_ref") + ",CUST_OU_ID_REF="
				+ d.pbl_str_getData("tbl_customer", "ucust_ou_id_ref") + ",CUST_CONNECTIONTYPE="
				+ d.pbl_str_getData("tbl_customer", "UCUST_CONNECTIONTYPE_REF") + ",CUST_CONSUMERNO=" + cNo
				+ ",CUST_CNG_REF_MONTH=(SELECT BILLCYC_MONTH FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1),CUST_OLD_REFNO="
				+ text(refNoOld) + ",CUST_F_ID_REF=" + fId + ",CUST_DT_ID_REF=" + dtId + " WHERE CUST_ID=" + ucustId;
		String docCustomer = "Update tbl_customer Set  UCUST_OLD_REFNO = " + text(refNoOld) + "  where UCUST_DOC_ID_rEF=" + docId
				+ " AND ucust_version=" + version;
		String docIndex = "Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=10,DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE "
				+ "BILLCYC_ISCURRENT = 1),DOC_LASTACTION_TIMESTAMP = systimestamp , DOC_ISPOSTED=1 WHERE DOC_ID=" + docId;
		String meters = "Update tbl_md_customermeterdetails Set CMD_F_ID_REF=" + fId + ", CMD_DT_ID_REF=" + dtId + " where CMD_CUST_ID_REF="
				+ ucustId + " AND CMD_METERSTATUS >=0";

		ok = d.pbl_bln_AddToTransaction(custUpdate);
		if (ok)
			ok = d.pbl_bln_AddToTransaction(docCustomer);
		if (ok)
			ok = d.pbl_bln_AddToTransaction(docIndex);
		if (ok)
			ok = d.pbl_bln_AddToTransaction(meters);
		return ok;
	}

	/**
	 * was pbl_recordforCreativeAMR: the old / new reference no of the approved document into UPDATE_CUSTOMER_REFERENCENO of the external
	 * SMS database (AMR customers). Runs only when AD_SysConfig LESCO_AMR_REFNO_DB_URL is set (Compiere: fixed URL and login in the
	 * code); otherwise skipped with a log line and the approval goes on.
	 */
	public boolean pbl_recordforCreativeAMR(int docId, boolean ok) {
		if (!ok)
			return ok;
		String url = MSysConfig.getValue(SYSCONFIG_AMR_URL, "");
		if (url == null || url.trim().isEmpty()) {
			log.info("AMR reference no update skipped for document " + docId + " (AD_SysConfig " + SYSCONFIG_AMR_URL + " not set)");
			return ok;
		}
		String sel = "SELECT UCUST_ID, CUST_NAME || ' ' || CUST_RELATIONNAME AS NAME, OLD_REFNO, NEW_REFNO FROM ( SELECT DOC_ID, UCUST_ID, "
				+ "MAX(CASE WHEN UCUST_VERSION = 0 THEN LPAD(UCUST_B_ID_REF, 2, 0) || OU_CODE || LPAD(UCUST_CONSUMERNO, 7, 0) END) OLD_REFNO, "
				+ "MAX(CASE WHEN UCUST_VERSION <> 0 THEN LPAD(UCUST_B_ID_REF, 2, 0) || OU_CODE || LPAD(UCUST_CONSUMERNO, 7, 0) END) NEW_REFNO "
				+ "FROM TBL_CUSTOMER INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = UCUST_OU_ID_REF INNER JOIN TBL_DOC_INDEX ON DOC_ID = UCUST_DOC_ID_REF "
				+ "AND (UCUST_VERSION = DOC_CURRENTVERSION OR UCUST_VERSION = 0) WHERE DOC_ID = " + docId + " GROUP BY UCUST_ID, DOC_ID) "
				+ "INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UCUST_ID WHERE NVL(CUST_ISAMR, 0) = 1 ";
		prt_vid_setQuery(sel);
		String custId = pbl_bln_executeQuery(1), name = pbl_bln_executeQuery(2), oldRef = pbl_bln_executeQuery(3), newRef = pbl_bln_executeQuery(4);
		try (Connection con = DriverManager.getConnection(url, MSysConfig.getValue(SYSCONFIG_AMR_USER, ""),
				MSysConfig.getValue(SYSCONFIG_AMR_PASSWORD, ""))) {
			con.setAutoCommit(false);
			try (PreparedStatement ps = con.prepareStatement("INSERT INTO UPDATE_CUSTOMER_REFERENCENO (ID, IMPORT_STATUS, CUSTOMER_ID, "
					+ "CUSTOMER_NAME, OLD_REF_NO, NEW_REF_NO, MODIFIED_BY, MODIFIED_ON) VALUES (?, ?, ?, ?, ?, ?, ?, SYSDATE)")) {
				ps.setInt(1, docId);
				ps.setInt(2, 0);
				ps.setString(3, custId);
				ps.setString(4, name);
				ps.setString(5, oldRef);
				ps.setString(6, newRef);
				ps.setString(7, "AMCS");
				if (ps.executeUpdate() > 0) {
					con.commit();
					return true;
				}
				con.rollback();
				return false;
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "AMR reference no update failed for document " + docId, e);
			return false;
		}
	}

	/** was pvt_MakeQueryValue: null / blank -&gt; null, else quoted (iDempiere: ' doubled) */
	static String q(String v) {
		return pbl_cls_NameContactsDocument.q(v);
	}

	/** Compiere's '" + value + "' (always quoted, "" stays ''), ' doubled */
	private static String text(String v) {
		return "'" + (v == null ? "" : v).replace("'", "''") + "'";
	}
}
