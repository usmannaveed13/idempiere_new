package com.lesco.process.util.cu.nca;

import java.util.ArrayList;
import java.util.Map;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cu.pbl_cls_ConnectionActivationDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_NewApplicationDocument;

/**
 * Port of two buttons of Compiere <code>org.compiere.lesco.CUQueueStateManager</code> (E:\lesco; the DEPLOYED class in
 * C:\Compiere2\lib\Compiere.jar is followed, decompiled to D:\lesco_fixes\compiere_decompiled\nca_app):
 * <ul>
 * <li>1000224 Connection Activation of window 1000304 "Customer Updates Queue" (pvt_bln_ConnectionActivation, lines 862-1357): the first
 * ticked queue row must be a New Connection Application with status Submitted Application / Re-opened; its document is copied into the
 * tables of window 1000287 "New Connection Activation" (new NEWACTIVATION_ID) and the window is opened on it</li>
 * <li>1000274 Re-Open Application of the Finalized Customer Updates window (pvt_bln_ReopenApplication, lines 665-767): a Rejected
 * Application gets status Re-opened + history row, its FINALIZED_DETAIL row is deleted (logic only; that window is not in the local DB)</li>
 * </ul>
 * The deployed Connection Activation also copies the tax codes of TBL_CONNECTIONINFO into NEWACTIVATION (ETAX_CODE, FTAX_CODE, ITS_CODE,
 * STAX_CODE, ADDITIONALSALESTAX = UCI_ASTAX_CODE, RETAILERSALESTAX, GST_CODE, ADVANCEINCOMETAX = UCI_ASTAX_CODE (sic)); not in E:\lesco.
 * <p>
 * Kept as in Compiere: the window rows are first deleted with the CUQUEUE_FILTER_ID as NEWACTIVATION_ID
 * (pbl_cls_ConnectionActivationDocument.pbl_bln_DeleteFromActWindow, same 13 tables); TBL_CUSTOMER / TBL_PERSONALINFO / ... are read
 * without version filter (first row); the history row of Re-Open has the document's last user / OU / version (DOC_USR_ID_REF).
 * <p>
 * Differences: errors are raised as AdempiereException with the reason (Compiere replaced every reason by "Could Not Open Connection
 * Activation Window !"); a failed copy is an error (Compiere rolled back and still opened the window on the id that was not saved); a
 * failed Re-Open is an error (Compiere returned no text); ids per row from CUS_ATTRIBUTES_SEQ etc. (CsSequence); Re-Open reads only the
 * ticked rows of the given FINALIZED_FILTER_ID (Compiere: "select * from finalized_detail where SELECTED='Y'" of ALL users).
 */
public final class NcaQueue {

	private static final CLogger log = CLogger.getCLogger(NcaQueue.class);

	public static final int PROCESS_CONNECTION_ACTIVATION = 1000224;
	public static final int PROCESS_REOPEN_APPLICATION = 1000274;
	private static final String CANNOT_OPEN = "Could Not Open Connection Activation Window !";

	private NcaQueue() {
	}

	// ---------------------------------------------------------------- 1000224 Connection Activation

	/**
	 * was pvt_bln_ConnectionActivation(p_obj_UserData, m_int_recID) + doIt "StartWindowFromProcess: 1000287". Returns "" after opening
	 * window 1000287; AdempiereException on error. Calls pbl_cls_Document.pbl_stc_vid_closeOpen() itself.
	 */
	public static String connectionActivation(int filterId, int userId) {
		try {
			int actId = pvt_bln_ConnectionActivation(filterId, userId);
			// Compiere: m_obj_pi.setWindowRecID(int_NewActivation_ID); return "StartWindowFromProcess: 1000287"
			BillInstalmentWindow.open(NewApplicationButtons.WINDOW_ACTIVATION, NewApplicationButtons.T_ACTIVATION,
					NewApplicationButtons.KEY_ACTIVATION, actId);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	/** @return the new NEWACTIVATION_ID (committed) */
	public static int pvt_bln_ConnectionActivation(int p_int_recID, int userId) {
		Map<String, Object> qrow = pbl_cls_DBChecks
				.pbl_stc_map_firstRow("select DOC_ID from cuqueue where SELECTED='Y' and cuqueue_filter_id=" + p_int_recID);
		if (qrow == null)
			throw new AdempiereException(CANNOT_OPEN + "\nNo Record Selected !");
		int int_CU_Doc_ID = pbl_cls_DBChecks.getInt(qrow, "DOC_ID");
		Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + int_CU_Doc_ID);
		int submittedApp = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted Application");
		int reopened = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Re-opened");
		int appType = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_types", "doct_id", "doct_name", "New Connection Application");
		int int_doct_id = pbl_cls_DBChecks.getInt(idx, "DOC_DOCT_ID_REF");
		int int_docs_id = pbl_cls_DBChecks.getInt(idx, "DOC_DOCS_ID_REF");
		if (int_docs_id != submittedApp && int_docs_id != reopened)
			throw new AdempiereException(
					CANNOT_OPEN + "\nConnection Activation is Allowed only for Submitted/Re-opened (Connection Application)");
		if (int_doct_id != appType)
			throw new AdempiereException(CANNOT_OPEN + "\nConnection Activation is Allowed only for (Connection Application)");

		int int_NewActivation_ID = CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_NEWACTIVATION);
		pbl_cls_ConnectionActivationDocument d = new pbl_cls_ConnectionActivationDocument(userId);
		d.pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + int_CU_Doc_ID);
		d.pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + int_CU_Doc_ID);
		d.pbl_bln_addNewTable("tbl_connectioninfo", "select * from tbl_connectioninfo where uci_doc_id_ref=" + int_CU_Doc_ID);
		d.pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where umi_doc_id_ref=" + int_CU_Doc_ID);
		d.pbl_bln_addNewTable("tbl_customertypedetail", "select * from tbl_customertypedetail where uctd_doc_id_ref=" + int_CU_Doc_ID);
		for (String t : new String[] { "tbl_customer", "tbl_personalinfo", "tbl_connectioninfo", "tbl_miscinfo" }) {
			if (!d.pbl_bln_isNextRowAvailable(t))
				throw new AdempiereException(CANNOT_OPEN + "\nNo Document Record Available against Given Document(" + t + ")");
		}

		String str_Doc_Status = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select tbl_doc_status.docs_name from tbl_doc_status where docs_id=(Select doc_docs_id_ref from TBL_DOC_INDEX where doc_id="
						+ int_CU_Doc_ID + ")");
		String pi = "tbl_personalinfo", cu = "tbl_customer", ci = "tbl_connectioninfo", mi = "tbl_miscinfo";
		String cust_appno = s(d, pi, "UPI_APPLICATIONNO");
		if (cust_appno == null || cust_appno.isEmpty()) // Compiere: NullPointerException
			throw new AdempiereException(CANNOT_OPEN + "\nThe application no. of document " + int_CU_Doc_ID + " is empty.");
		String appno_letter = String.valueOf(cust_appno.charAt(0));

		String str_CopyQuery1 = "Insert into newactivation (NEWACTIVATION_ID,DOC_ID,DOCSTATUS,CANSUBMIT,APPLICATIONNO,APPLICATIONDATE,"
				+ "CONNECTIONTYPE,NEIGHBORREFERENCENO,CORPORATEID,CUSTOMERTYPE,TARIFF,LOAD,NOOFTVSETS,NOOFACS,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,"
				+ "CREATED,UPDATED,CREATEDBY,UPDATEDBY,ACR_DOC_ID_REF, ERP_TRACKING_NO ,ETAX_CODE , FTAX_CODE , ITS_CODE , STAX_CODE , "
				+ "ADDITIONALSALESTAX , RETAILERSALESTAX , GST_CODE , ADVANCEINCOMETAX ) values(" + int_NewActivation_ID + "," + int_CU_Doc_ID
				+ "," + q(str_Doc_Status) + "," + "1," + q(s(d, pi, "UPI_APPLICATIONNO")) + "," + "to_date('" + s(d, pi, "UPI_APPLICATIONDATE")
				+ "','YYYY-MM-DD')," + s(d, cu, "UCUST_CONNECTIONTYPE_REF") + "," + q(s(d, pi, "UPI_NEIGHBOURREFNO")) + ","
				+ s(d, cu, "UCUST_CORPORATE_ID") + "," + s(d, mi, "UMI_CTA_ID_REF") + "," + s(d, ci, "UCI_TRF_ID_REF") + ","
				+ s(d, ci, "UCI_LOAD") + "," + s(d, mi, "UMI_NOOFTVSETS") + "," + s(d, mi, "UMI_NOOFACS") + "," + "0,0,'Y',sysdate,sysdate,0,0,"
				+ int_CU_Doc_ID + "," + q(s(d, pi, "UPI_ERP_TRACKING_NO")) + "," + " NVL(" + s(d, ci, "UCI_ETAX_CODE") + " ,0)," + " NVL("
				+ s(d, ci, "UCI_FTAX_CODE") + ",0)," + " NVL(" + s(d, ci, "UCI_ITS_CODE") + ",0)," + " NVL(" + s(d, ci, "UCI_STAX_CODE") + ",0),"
				+ " NVL(" + s(d, ci, "UCI_ASTAX_CODE") + ",0)," + " NVL(" + s(d, ci, "UCI_RSTAX_CODE") + ",0)," + " NVL("
				+ s(d, ci, "UCI_GST_CODE") + ",0)," + " NVL(" + s(d, ci, "UCI_ASTAX_CODE") + ",0) " + ")"; // sic: ADVANCEINCOMETAX = ASTAX

		ArrayList<String> al_CTD_Quries = new ArrayList<>();
		while (d.pbl_bln_isNextRowAvailable("tbl_CustomerTypeDetail")) {
			int cus_attributes_id = CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_CUS_ATTRIBUTES);
			al_CTD_Quries.add("insert into cus_attributes(cus_attributes_id,NEWACTIVATION_ID,Attribute,Value,CUSTOMERTYPE,AD_CLIENT_ID,AD_ORG_ID,"
					+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + cus_attributes_id + "," + int_NewActivation_ID + ","
					+ s(d, "tbl_CustomerTypeDetail", "UCTD_CTA_ID_REF") + "," + s(d, "tbl_CustomerTypeDetail", "UCTD_CAV_ID_REF") + ","
					+ s(d, mi, "UMI_CTA_ID_REF") + "," + "0,0,'Y',sysdate,sysdate,0,0)");
		}

		String str_CopyQuery2 = "Insert into act_connectioninfo (ACT_CONNECTIONINFO_ID,NEWACTIVATION_ID,NAME,RELATIONTYPE,RELATIONNAME,"
				+ "PRESENTOCCUPANT,ADDRESSLINE1,ADDRESSLINE2,CITY,AREA,BLOCK,PHONE,CELL,FAX,EMAIL,NIC,GSTNO,NTN,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,"
				+ "CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_ACT_CONNECTIONINFO) + ","
				+ int_NewActivation_ID + "," + q(s(d, pi, "UPI_NAME")) + "," + s(d, pi, "UPI_RELATIONTYPE_REF") + ","
				+ q(s(d, pi, "UPI_RELATIONNAME")) + "," + q(s(d, mi, "UMI_PRESENTOCCUPANT")) + "," + q(s(d, pi, "UPI_ADDRESS1")) + ","
				+ q(s(d, pi, "UPI_ADDRESS2")) + "," + s(d, pi, "UPI_CTY_ID_REF") + "," + s(d, pi, "UPI_AREA_AB_ID_REF") + ","
				+ s(d, pi, "UPI_BLOCK_AB_ID_REF") + "," + q(s(d, pi, "UPI_PHONE")) + "," + q(s(d, pi, "UPI_CELL")) + "," + q(s(d, pi, "UPI_FAX"))
				+ "," + q(s(d, pi, "UPI_EMAIL")) + "," + q(s(d, pi, "UPI_NIC")) + "," + q(s(d, pi, "UPI_GST")) + "," + q(s(d, pi, "UPI_NTN")) + ","
				+ "0,0,'Y',sysdate,sysdate,0,0)";
		String tail = "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(";
		String str_CopyQuery3 = "Insert into act_othercharges (ACT_OTHERCHARGES_ID,NEWACTIVATION_ID," + tail
				+ CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_ACT_OTHERCHARGES) + "," + int_NewActivation_ID + ","
				+ "0,0,'Y',sysdate,sysdate,0,0)";
		String str_CopyQuery4 = "Insert into act_capitalcost (ACT_CAPITALCOST_ID,NEWACTIVATION_ID,Appno ," + tail
				+ CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_ACT_CAPITALCOST) + "," + int_NewActivation_ID + "," + q(appno_letter) + ","
				+ "0,0,'Y',sysdate,sysdate,0,0)";
		String str_CopyQuery5 = "Insert into ACT_NOOFMETERS (ACT_NOOFMETERS_ID,NEWACTIVATION_ID," + tail
				+ CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_ACT_NOOFMETERS) + "," + int_NewActivation_ID + ","
				+ "0,0,'Y',sysdate,sysdate,0,0)";
		String str_CopyQuery6 = "Insert into ACT_STREETLIGHTCATEGORY (ACT_STREETLIGHTCATEGORY_ID,NEWACTIVATION_ID," + tail
				+ CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_ACT_STREETLIGHTCATEGORY) + "," + int_NewActivation_ID + ","
				+ "0,0,'Y',sysdate,sysdate,0,0)";
		String str_CopyQuery7 = "Insert into act_preapprovalinfo (ACT_PREAPPROVAL_ID,NEWACTIVATION_ID," + tail
				+ CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_ACT_PREAPPROVALINFO) + "," + int_NewActivation_ID + ","
				+ "0,0,'Y',sysdate,sysdate,0,0)";
		String str_CopyQuery8 = "Insert into act_bankgurantee (ACT_BANKGURANTEE_ID,NEWACTIVATION_ID,APPNO," + tail
				+ CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_ACT_BANKGURANTEE) + "," + int_NewActivation_ID + "," + q(appno_letter)
				+ "," + "0,0,'Y',sysdate,sysdate,0,0)";

		boolean bln_IsExecuted = d.pbl_bln_StartTransaction();
		if (bln_IsExecuted) // Compiere: this.pbl_bln_DeleteFromActWindow(p_obj_UserData, p_int_recID) with the filter id (sic)
			bln_IsExecuted = d.pbl_bln_DeleteFromActWindow(p_int_recID);
		for (String sql : new String[] { str_CopyQuery1, str_CopyQuery2, str_CopyQuery3, str_CopyQuery4, str_CopyQuery5, str_CopyQuery6,
				str_CopyQuery7, str_CopyQuery8 }) {
			if (bln_IsExecuted)
				bln_IsExecuted = d.pbl_bln_AddToTransaction(sql);
		}
		for (String sql : al_CTD_Quries) {
			if (bln_IsExecuted)
				bln_IsExecuted = d.pbl_bln_AddToTransaction(sql);
		}
		if (bln_IsExecuted)
			bln_IsExecuted = d.pbl_bln_CommitTransaction();
		else
			d.pbl_bln_RollbackTransaction();
		if (!bln_IsExecuted)
			throw new AdempiereException(CANNOT_OPEN + "\nThe application could not be copied, nothing was saved. Details are in the server log.");
		log.info("Connection Activation: doc_id=" + int_CU_Doc_ID + " NEWACTIVATION_ID=" + int_NewActivation_ID);
		return int_NewActivation_ID;
	}

	// ---------------------------------------------------------------- 1000274 Re-Open Application

	/**
	 * was pvt_bln_ReopenApplication (Finalized Customer Updates, process 1000274). Returns "" (Compiere: no text); AdempiereException on
	 * error. Calls pbl_cls_Document.pbl_stc_vid_closeOpen() itself.
	 */
	public static String reopenApplication(int finalizedFilterId) {
		try {
			pvt_bln_ReopenApplication(finalizedFilterId);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	public static void pvt_bln_ReopenApplication(int finalizedFilterId) {
		// Compiere: "select * from finalized_detail where SELECTED='Y'" (all filters); here only the rows of this filter
		Map<String, Object> f = pbl_cls_DBChecks.pbl_stc_map_firstRow(
				"select DOCID from finalized_detail where SELECTED='Y' and FINALIZED_FILTER_ID=" + finalizedFilterId);
		if (f == null)
			throw new AdempiereException("No Record Selected !");
		int int_CU_Doc_ID = pbl_cls_DBChecks.getInt(f, "DOCID");
		Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + int_CU_Doc_ID);
		int rejectedApp = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Rejected Application");
		int reopened = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Re-opened");
		int reopenAction = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_actions", "doca_id", "doca_name", "Re-open");
		int appType = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_types", "doct_id", "doct_name", "New Connection Application");

		if (pbl_cls_DBChecks.getInt(idx, "DOC_DOCT_ID_REF") != appType)
			throw new AdempiereException("Re-open Action is Applicable on Connection Application Only");
		if (pbl_cls_DBChecks.getInt(idx, "DOC_DOCS_ID_REF") != rejectedApp)
			throw new AdempiereException("Re-open Action is Applicable on Rejected Application Only");

		String str_UpdateDoc_Query = "update tbl_doc_index set doc_docs_id_ref=" + reopened + ",DOC_LASTACTION_TIMESTAMP = sysdate where doc_id="
				+ int_CU_Doc_ID;
		String str_History_Query = "Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,"
				+ "DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + int_CU_Doc_ID + "," + "sysdate,"
				+ pbl_cls_DBChecks.getInt(idx, "DOC_USR_ID_REF") + "," + pbl_cls_DBChecks.getInt(idx, "DOC_OU_ID_REF") + ","
				+ pbl_cls_DBChecks.getInt(idx, "DOC_CURRENTVERSION") + "," + "'Re-opened'," + reopened + "," + reopenAction + ")";
		String str_Del_Queue_Query = "delete from finalized_detail where docid=" + int_CU_Doc_ID;

		pbl_cls_Document doc = new pbl_cls_Document();
		boolean ok = doc.pbl_bln_StartTransaction();
		if (ok)
			ok = doc.pbl_bln_AddToTransaction(str_UpdateDoc_Query);
		if (ok)
			ok = doc.pbl_bln_AddToTransaction(str_History_Query);
		if (ok)
			ok = doc.pbl_bln_AddToTransaction(str_Del_Queue_Query);
		if (ok)
			ok = doc.pbl_bln_CommitTransaction();
		else
			doc.pbl_bln_RollbackTransaction();
		if (!ok) // Compiere: returned true with no text
			throw new AdempiereException("Re-open failed, nothing was changed. Details are in the server log.");
	}

	// ---------------------------------------------------------------- helpers

	private static String s(pbl_cls_Document d, String table, String col) {
		return d.pbl_str_getData(table, col);
	}

	/** was pvt_MakeQueryValue (' doubled) */
	private static String q(String v) {
		return pbl_cls_NewApplicationDocument.q(v);
	}
}
