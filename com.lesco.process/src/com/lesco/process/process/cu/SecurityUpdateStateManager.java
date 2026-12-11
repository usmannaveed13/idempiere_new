package com.lesco.process.process.cu;

import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.model.MTable;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.process.cm.CmWebFile;
import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cu.SecurityQueueButtons;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_SecurityUpdationDocuments;
import com.lesco.process.util.cu.misc.pbl_cls_SecurityAmount;

/**
 * Port of Compiere <code>org.compiere.lesco.Pbl_cls_SecurityUpdate_StateManager</code> (Compiere.jar, decompiled):
 * <ul>
 * <li>1002625 Submit (window 1001151 "Security Update", tab SECURITY_UPDATE_BUTTONS): security amount check for tariff / load / meter
 * type, Yes / No question when the new total differs from the calculated security, then DB function FNC_SUBMIT_SECURITY_UPDATE (creates the
 * Miscellaneous Updates document, type 13, DOC_PREAPPROVEDREFNO '123'); window closes</li>
 * <li>1002627 Filter (window 1001153 "Customer Security Update Queue", tab Filter SUQ): fills CSU_QUEUE</li>
 * <li>1002629 Approve, 1002631 Reject (tab SUQ_Buttons): the ticked CSU_QUEUE rows</li>
 * </ul>
 * Differences to Compiere (documented in new_cu\CU_CHANGES.txt):
 * <ul>
 * <li>Record_ID: Compiere (Consolidated View) passed the parent record; here the buttons are on child tabs, so SECURITY_UPDATE_BUTTONS_ID
 * -&gt; CU_NAMECONTACTS_DETAIL_ID and CUQUEUE_BUTTONS_ID -&gt; CUQUEUE_FILTER_ID</li>
 * <li>JOptionPane messages / Yes-No question -&gt; process message / web question (CmWebFile.confirm); errors are raised (nothing is
 * saved) instead of "RtnError: ..." text</li>
 * <li>Filter values are bind variables; after Filter / Approve / Reject the Buttons tab state (SELECTEDRECORDS / SELECTION_CODE) is
 * recalculated (Compiere left the old count, so Approve stayed enabled after the rows were gone)</li>
 * <li>Submit: Compiere collected the messages 2188 (customer in queue) and 5057 but never used them (the submit went on); kept like that,
 * they are written to the server log only. An error code returned by the function is shown with its description.</li>
 * </ul>
 */
public class SecurityUpdateStateManager extends SvrProcess {

	public static final int PROCESS_SUBMIT = 1002625;
	public static final int PROCESS_FILTER = 1002627;
	public static final int PROCESS_APPROVE = 1002629;
	public static final int PROCESS_REJECT = 1002631;

	private String m_pvt_str_Errors = "";
	private int m_int_recID;
	private int m_User_ID = 0;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		ErrorDescription.pbl_bln_PrepareErrors();
		int pid = getProcessInfo().getAD_Process_ID();
		m_User_ID = getAD_User_ID();
		String table = getTable_ID() > 0 ? MTable.getTableName(getCtx(), getTable_ID()) : null;
		// TBL_USERS: the OU of the user (0 when the user is not there, as in Compiere)
		int ouId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(" SELECT UUSR_OU_ID_REF FROM TBL_USERS  WHERE UUSR_ID = " + m_User_ID
				+ " AND uusr_doc_id_ref = (select max(uusr_doc_id_ref) FROM TBL_USERS WHERE UUSR_ID = " + m_User_ID + ")");
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " table=" + table + " Record_ID=" + getRecord_ID() + " user=" + m_User_ID + " ou=" + ouId);

		try {
			if (pid == PROCESS_FILTER) {
				m_int_recID = SecurityQueueButtons.filterId(table, getRecord_ID());
				try {
					pvt_bln_FilterCSUQueue(m_int_recID);
					SecurityQueueButtons.ensureRow(m_int_recID, getAD_Client_ID(), Env.getAD_Org_ID(getCtx()), m_User_ID);
					SecurityQueueButtons.update(m_int_recID);
				} finally {
					ProcessWindowRefresh.refreshAllTabs(getProcessInfo());
				}
				return "";
			}
			if (pid == PROCESS_SUBMIT) {
				m_int_recID = CUNameContactsStateManager.detailId(getTable_ID(), getRecord_ID(), pbl_cls_SecurityUpdationDocuments.T_BUTTONS,
						"SECURITY_UPDATE_BUTTONS_ID");
				pbl_cls_SecurityUpdationDocuments userData = new pbl_cls_SecurityUpdationDocuments(m_User_ID);
				if (!userData.pbl_bln_StartTransaction())
					throw new AdempiereException("Transaction Could Not be Started");
				boolean ok;
				CmWebFile.begin(getProcessInfo());
				try {
					ok = pbl_bln_submitSecurityUpdation(userData, ouId, m_int_recID);
				} catch (AdempiereException e) {
					userData.pbl_bln_RollbackTransaction();
					throw e;
				} catch (Exception e) {
					log.log(Level.SEVERE, "Submit security update", e);
					m_pvt_str_Errors = "Submission failure: " + e;
					ok = false;
				} finally {
					CmWebFile.end();
				}
				if (ok)
					ok = userData.pbl_bln_CommitTransaction();
				else
					userData.pbl_bln_RollbackTransaction();
				if (!ok)
					throw new AdempiereException(m_pvt_str_Errors.isEmpty() ? "Submission failure" : m_pvt_str_Errors);
				m_pvt_str_Errors = "Submitted successfully..";
				BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), m_pvt_str_Errors); // Compiere: pi.setCloseWindow()
				return m_pvt_str_Errors;
			}
			if (pid == PROCESS_APPROVE) {
				m_int_recID = SecurityQueueButtons.filterId(table, getRecord_ID());
				boolean ok;
				try {
					ok = pvt_bln_ApproveCUDocument(new pbl_cls_SecurityUpdationDocuments(m_User_ID));
					SecurityQueueButtons.update(m_int_recID);
				} finally {
					ProcessWindowRefresh.refreshAllTabs(getProcessInfo());
				}
				if (!ok)
					throw new AdempiereException((m_pvt_str_Errors + "\nNot Approved successfully.").trim());
				return "Approved successfully.";
			}
			if (pid == PROCESS_REJECT) {
				m_int_recID = SecurityQueueButtons.filterId(table, getRecord_ID());
				boolean ok;
				try {
					ok = pvt_bln_rejectCUDocument(new pbl_cls_SecurityUpdationDocuments(m_User_ID));
					SecurityQueueButtons.update(m_int_recID);
				} finally {
					ProcessWindowRefresh.refreshAllTabs(getProcessInfo());
				}
				if (!ok) // Compiere returned "" (no message)
					throw new AdempiereException("Not Rejected. Only Submitted updates can be rejected; nothing was changed.");
				return " Reject successfully ";
			}
			return CSPanelFilterButton.NOT_PORTED;
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	// ---------------------------------------------------------------- Approve (1002629)

	/** was pvt_bln_ApproveCUDocument: each ticked Submitted "Miscellaneous Updates" row in its own transaction; result = the last row */
	private boolean pvt_bln_ApproveCUDocument(pbl_cls_Document p_obj_UserData) {
		String str_CU_Doc_Query = "select * from CSU_QUEUE where  SELECTED='Y' and cuqueue_filter_id=" + m_int_recID;
		if (p_obj_UserData.pbl_bln_canIAddMoreTable())
			p_obj_UserData.pbl_bln_addNewTable("cuqueue", str_CU_Doc_Query);
		int int_Submitted_DocS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		int int_MU_DocT_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_types", "doct_id", "doct_name", "Miscellaneous Updates");
		boolean bln_IsExecuted = false;
		while (p_obj_UserData.pbl_bln_isNextRowAvailable("cuqueue")) {
			String str_CU_Doc_ID = p_obj_UserData.pbl_str_getData("cuqueue", "DOC_ID");
			pbl_cls_Document obj_ThisDocument = null;
			int int_CU_Doc_ID = 0;
			try {
				int_CU_Doc_ID = Integer.parseInt(str_CU_Doc_ID);
			} catch (Exception p_obj_ex) {
				log.log(Level.WARNING, "DOC_ID " + str_CU_Doc_ID, p_obj_ex);
			}
			// Compiere also read DOCE_B_ID_REF / DOCE_CONSUMERNO from TBL_DOC_Entities here but did not use them
			Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + int_CU_Doc_ID);
			int int_doct_id = pbl_cls_DBChecks.getInt(idx, "DOC_DOCT_ID_REF");
			int int_docs_id = pbl_cls_DBChecks.getInt(idx, "DOC_DOCS_ID_REF");
			if (int_docs_id != int_Submitted_DocS_ID) {
				m_pvt_str_Errors = "Approve Action is Allowed for Submitted Updates Only";
				log.info(m_pvt_str_Errors + " doc_id=" + int_CU_Doc_ID);
			} else if (int_doct_id == int_MU_DocT_ID) {
				pbl_cls_SecurityUpdationDocuments obj_MiscDoc = new pbl_cls_SecurityUpdationDocuments(m_User_ID);
				bln_IsExecuted = obj_MiscDoc.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = obj_MiscDoc.pbl_bln_ApproveMiscUpdates_forSecurityUPdation(int_CU_Doc_ID);
				obj_ThisDocument = obj_MiscDoc;
			} else {
				log.info("Unknown Type of Document " + int_CU_Doc_ID);
			}
			if (obj_ThisDocument != null) {
				// Compiere: "...doc_id=" + id + "and cuqueue_filter_id=..." (no space, Oracle accepts it)
				String str_Del_Queue_Query = "delete from CSU_QUEUE where doc_id=" + int_CU_Doc_ID + " and cuqueue_filter_id=" + m_int_recID;
				if (bln_IsExecuted)
					bln_IsExecuted = obj_ThisDocument.pbl_bln_AddToTransaction(str_Del_Queue_Query);
				if (bln_IsExecuted) {
					bln_IsExecuted = obj_ThisDocument.pbl_bln_CommitTransaction();
				} else {
					obj_ThisDocument.pbl_bln_RollbackTransaction();
					log.warning("DOC Not Approved " + int_CU_Doc_ID);
				}
			}
		}
		return bln_IsExecuted;
	}

	// ---------------------------------------------------------------- Reject (1002631)

	/** was pvt_bln_rejectCUDocument: all ticked rows in one transaction; a row that is not Submitted rolls back everything */
	private boolean pvt_bln_rejectCUDocument(pbl_cls_Document p_obj_UserData) {
		int int_count = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery("select count(*) from CSU_QUEUE where SELECTED='Y' and cuqueue_filter_id=" + m_int_recID);
		if (int_count == 0)
			return false;
		String str_CU_Doc_Query = "select * from CSU_QUEUE where SELECTED='Y' and cuqueue_filter_id=" + m_int_recID;
		boolean bln_IsExecuted = p_obj_UserData.pbl_bln_StartTransaction();
		if (p_obj_UserData.pbl_bln_canIAddMoreTable())
			p_obj_UserData.pbl_bln_addNewTable("cuqueue", str_CU_Doc_Query);
		int int_Rejected_DocS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Rejected");
		int int_RejectedApp_DocS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Rejected Application");
		int int_Submitted_DocS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		int int_SubmittedApp_DocS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted Application");
		int int_Reject_DocA_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_actions", "doca_id", "doca_name", "Reject");
		int int_App_DocT_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_types", "doct_id", "doct_name", "New Connection Application");
		while (p_obj_UserData.pbl_bln_isNextRowAvailable("cuqueue")) {
			String str_CU_Doc_ID = p_obj_UserData.pbl_str_getData("cuqueue", "DOC_ID");
			int int_CU_Doc_ID;
			try {
				int_CU_Doc_ID = Integer.parseInt(str_CU_Doc_ID);
			} catch (Exception p_obj_ex) {
				log.log(Level.WARNING, "DOC_ID " + str_CU_Doc_ID, p_obj_ex);
				p_obj_UserData.pbl_bln_RollbackTransaction(); // Compiere returned false and left the transaction open
				return false;
			}
			Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + int_CU_Doc_ID);
			int int_doct_id = pbl_cls_DBChecks.getInt(idx, "DOC_DOCT_ID_REF");
			int int_docs_id = pbl_cls_DBChecks.getInt(idx, "DOC_DOCS_ID_REF");
			int int_ou_id = pbl_cls_DBChecks.getInt(idx, "DOC_OU_ID_REF");
			int int_version = pbl_cls_DBChecks.getInt(idx, "DOC_CURRENTVERSION");
			int int_usr_id = pbl_cls_DBChecks.getInt(idx, "DOC_USR_ID_REF");
			if (int_docs_id != int_Submitted_DocS_ID && int_docs_id != int_SubmittedApp_DocS_ID) {
				log.info("Reject Action is Applicable on Submitted Updates Only, doc_id=" + int_CU_Doc_ID);
				p_obj_UserData.pbl_bln_RollbackTransaction();
				return false;
			}
			int int_Document_Status = int_doct_id == int_App_DocT_ID ? int_RejectedApp_DocS_ID : int_Rejected_DocS_ID;
			String str_UpdateDoc_Query = "update TBL_DOC_INDEX set doc_docs_id_ref=" + int_Document_Status
					+ ",DOC_LASTACTION_TIMESTAMP = sysdate where doc_id=" + int_CU_Doc_ID;
			String str_History_Query = "Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,"
					+ "DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + int_CU_Doc_ID + ",sysdate," + int_usr_id + "," + int_ou_id + ","
					+ int_version + ",'Rejected'," + int_Document_Status + "," + int_Reject_DocA_ID + ")";
			String str_Del_Queue_Query = "delete from CSU_QUEUE where doc_id=" + int_CU_Doc_ID + " and cuqueue_filter_id=" + m_int_recID;
			if (bln_IsExecuted)
				bln_IsExecuted = p_obj_UserData.pbl_bln_AddToTransaction(str_UpdateDoc_Query);
			if (bln_IsExecuted)
				bln_IsExecuted = p_obj_UserData.pbl_bln_AddToTransaction(str_History_Query);
			if (bln_IsExecuted)
				bln_IsExecuted = p_obj_UserData.pbl_bln_AddToTransaction(str_Del_Queue_Query);
		}
		if (bln_IsExecuted)
			return p_obj_UserData.pbl_bln_CommitTransaction();
		p_obj_UserData.pbl_bln_RollbackTransaction();
		return false;
	}

	// ---------------------------------------------------------------- Filter (1002627)

	/** was pvt_bln_FilterCSUQueue: with no filter value nothing is changed (as in Compiere) */
	private void pvt_bln_FilterCSUQueue(int p_recID) {
		Map<String, Object> f = pbl_cls_DBChecks.pbl_stc_map_firstRow("Select updatetype,status,batch from SECURITY_UQUEUE_FILTER where cuqueue_filter_id = " + p_recID);
		String col1 = f == null || f.get("UPDATETYPE") == null ? "" : f.get("UPDATETYPE").toString();
		String col2 = f == null || f.get("STATUS") == null ? "" : f.get("STATUS").toString();
		String col3 = f == null || f.get("BATCH") == null ? "" : f.get("BATCH").toString();
		int billcyc_id = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select billcyc_id from TBL_MD_BILLINGCYCLES where BILLCYC_ISCURRENT = 1");
		ArrayList<Object> params = new ArrayList<>();
		params.add(p_recID);
		StringBuilder wh = new StringBuilder();
		if (!col1.trim().isEmpty()) {
			wh.append(wh.length() == 0 ? " where " : " and ").append(" doct_name=?");
			params.add(col1);
		}
		if (!col2.trim().isEmpty()) {
			wh.append(wh.length() == 0 ? " where " : " and ").append(" docs_name LIKE ?");
			params.add(col2 + "%");
		}
		if (!col3.trim().isEmpty() && !col3.trim().equals("0")) {
			wh.append(wh.length() == 0 ? " where " : " and ").append(" DOCE_B_ID_REF=? ");
			params.add(col3);
		}
		if (wh.length() == 0)
			return; // Compiere: bln_ApplyFilter false -> the queue stays as it is
		int org = Env.getAD_Org_ID(getCtx()); // Compiere: pi.getAD_Org_ID() = ou_code of the login
		params.add(billcyc_id);
		params.add(org);
		params.add(org);
		DB.executeUpdateEx("delete from CSU_QUEUE where cuqueue_filter_id=?", new Object[] { p_recID }, null);
		String sub11or18 = "CASE WHEN doct_name = 'New Connection Application' THEN 11 ELSE 18 END";
		String sub11or59 = "CASE WHEN doct_name = 'New Connection Application' THEN 11 ELSE 59 END";
		String sql = "insert into CSU_QUEUE ( CUQUEUE_ID, CUQUEUE_FILTER_ID, SELECTED, CUSTOMERID, REFERENCENO, DATETIME, UPDATETYPE, STATUS, "
				+ "SUBMITTED_BY, SUPERVISED_BY , DOC_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY,CA_CONSUBDIV ) "
				+ " SELECT /*+ INDEX (TBL_DOC_INDEX TBL_DOCINDEX_INDEX) */ CUQUEUE_ID.nextval , ?, 'N' , DOCE_CUST_ID_REF, "
				+ " lpad(doce_b_id_ref,2,0)||'-'||(Select ou_code from tbl_md_operationUnits where ou_id = doce_ou_id_ref)||'-'||lpad(doce_consumerno,7,0) , "
				+ " (select max(doch_timestamp) from tbl_doc_history where doch_doc_id_ref=doc_id) , DOCT_NAME, DOCS_NAME, "
				+ " (SELECT TO_CHAR(DOCH_TIMESTAMP,'DD-MM-YYYY HH:MI AM')||'  BY  ' FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = "
				+ sub11or18 + ")||NVL((SELECT UPPER(NAME) FROM AD_USER WHERE AD_USER_ID = (SELECT DOCH_USR_ID_REF FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = "
				+ sub11or18 + ")),'') , "
				+ " (SELECT TO_CHAR(DOCH_TIMESTAMP,'DD-MM-YYYY HH:MI AM')||'  BY  ' FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = "
				+ sub11or59 + ")||NVL((SELECT UPPER(NAME) FROM AD_USER WHERE AD_USER_ID = (SELECT DOCH_USR_ID_REF FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = "
				+ sub11or59 + ")),'') , "
				+ " DOC_ID, 0,0,'Y',sysdate,sysdate,0,0,0 "
				+ " from tbl_doc_index inner join tbl_doc_entities on doc_id = doce_doc_id_ref "
				+ " inner join tbl_doc_types on doc_doct_id_ref = doct_id INNER JOIN TBL_DOC_STATUS ON DOC_DOCS_ID_REF = DOCS_ID " + wh
				+ " AND DOC_BILLCYC_ID_REF= ? and DOC_DOCT_ID_REF IN (13) AND DOC_DOCS_ID_REF IN (18,7,59) AND nvl(DOC_PREAPPROVEDREFNO,0) = '123' "
				+ " and ( doc_ou_id_ref in (SELECT ou_id FROM tbl_md_operationunits ou WHERE ''||ou_code like "
				+ " (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code=?) ) "
				+ " OR (doc_ou_id_ref in (SELECT ou_id FROM tbl_md_operationunits ou WHERE ''||ou_code in (SELECT REPLACE(''||OUS_SUBSET,'0','_') "
				+ " FROM TBL_MD_OU_SUBSET WHERE OUS_OU_ID_REF in (Select ou_id FROM tbl_md_operationunits WHERE ou_code = ?))) ))";
		DB.executeUpdateEx(sql, params.toArray(), null);
	}

	// ---------------------------------------------------------------- Submit (1002625)

	/** was pbl_bln_submitSecurityUpdation */
	public boolean pbl_bln_submitSecurityUpdation(pbl_cls_SecurityUpdationDocuments p_obj_UserData, int Ou_id, int int_Rec_id) {
		int int_Meter_Type = 0;
		int int_AppNo_Alpha = 2;
		double dbl_CalculatedSec = 0.0;
		p_obj_UserData.prt_vid_setQuery("SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ");
		int BillCyc_ID = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
		p_obj_UserData.prt_vid_setQuery(" Select CUSTOMERID from cu_namecontacts_detail where cu_namecontacts_detail_id=" + int_Rec_id);
		String str_CustomerID = p_obj_UserData.pbl_bln_executeQuery(1);
		if (str_CustomerID == null || str_CustomerID.trim().isEmpty()) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !"; // Compiere: SQL error in the next query, then exception
			return false;
		}
		String str_CheckQueueTr = "SELECT count(*) FROM TBL_DOC_INDEX  inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
				+ " WHERE doc_doct_id_ref in (9,10,11,13,78,129)  AND doc_docs_id_ref in (18,7,59) "
				+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)  AND UCUST_ID = " + str_CustomerID;
		p_obj_UserData.prt_vid_setQuery(str_CheckQueueTr);
		if (Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1)) != 0) // Compiere: collected, never used
			log.info("Security submit, not blocking (as in Compiere): " + ErrorDescription.pbl_stc_getCompleteErrorDesc(2188));

		p_obj_UserData.prt_vid_setQuery(" select  CUSTID , TO_CHAR(SECURITY_TDATE_S,'YYYYMMDD') SECURITY_TDATE_S  , TOTAL_S ,  TO_CHAR(SYSDATE,'YYYYMMDD') CURRENTDATE  \n"
				+ "  From SECURITY_UPDATE_BUTTONS where cu_namecontacts_detail_id = " + int_Rec_id + " ");
		int int_SecurityDate = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(2));
		int int_enter_Security = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(3));
		int int_Currentdate = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(4));
		if (int_enter_Security >= int_Currentdate) // Compiere: amount compared with today's date, collected, never used
			log.info("Security submit, not blocking (as in Compiere): " + ErrorDescription.pbl_stc_getCompleteErrorDesc(5057));
		if (int_SecurityDate >= 20211208)
			BillCyc_ID = 168;
		if (int_SecurityDate < 20211208 && int_SecurityDate >= 20110301)
			BillCyc_ID = 38;
		if (int_SecurityDate < 20110301 && int_SecurityDate >= 20080929)
			BillCyc_ID = 32;
		if (int_SecurityDate < 20080929)
			BillCyc_ID = 10;

		String str_q = " SELECT  trf_code ,CUST_LOAD,CMD_MT_ID_REF,CUST_SEASONALCODE,CUST_RURALURBAN, cust_totalsecurity ,CUST_APPLICATIONNO  \n"
				+ "  FROM tbl_md_customers   inner join tbl_md_tariffs on trf_id  = cust_trf_id_Ref  \n"
				+ "  inner join TBL_MD_CUSTOMERMETERDETAILS on CMD_CUST_ID_REF = CUST_ID  and CMD_METER_ID  in (  \n   select max(CMD_METER_ID)  \n"
				+ "  From TBL_MD_CUSTOMERMETERDETAILS where cmd_cust_id_ref = " + str_CustomerID + "   \n   and cmd_setno  = 1 and cmd_metercategory = 1 )  \n"
				+ "   WHERE CUST_ID = " + str_CustomerID + "   \n ";
		p_obj_UserData.prt_vid_setQuery(str_q);
		int int_TrfCode = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
		double dbl_Load = Double.parseDouble(p_obj_UserData.pbl_bln_executeQuery(2));
		int int_MT_ID = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(3));
		int int_SeasonCode = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(4));
		int int_RUCode = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(5));
		int int_cust_security = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(6));
		p_obj_UserData.prt_vid_setQuery("SELECT max(MT_VOLTSPHASEWIRES) from TBL_MD_METERTYPES WHERE MT_ID = " + int_MT_ID + " ");
		int Meter_phase = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));
		if (Meter_phase == 1 || Meter_phase == 2)
			int_Meter_Type = 1; // (GeneralConnection) MeterType = 3 Phase

		pbl_cls_SecurityAmount obj_SecCheck = new pbl_cls_SecurityAmount();
		String str_Output_BL = obj_SecCheck.pbl_str_GetSecurityBL(int_TrfCode, dbl_Load, int_Meter_Type, int_SeasonCode, int_RUCode, int_AppNo_Alpha);
		if (str_Output_BL.equals("NP")) {
			log.info("Invalid Entries for Security Amount.....");
		} else {
			dbl_CalculatedSec = Math.round(obj_SecCheck.pbl_str_GetSecurityAmount(str_Output_BL, dbl_Load, BillCyc_ID));
			if (dbl_CalculatedSec == -1.0)
				log.info("No Business Logic Found for  BL-Code=" + str_Output_BL);
			else if (dbl_CalculatedSec == -2.0)
				log.info("Not Possible Entries for Security Amount.....BL-Code=" + str_Output_BL);
			else if (dbl_CalculatedSec == -3.0)
				log.info("No Check for Security Amount (Wapda Employee)...BL-Code=" + str_Output_BL);
		}
		double db_security_total = int_enter_Security + int_cust_security;
		double db_newSecurity = dbl_CalculatedSec - int_cust_security;
		if (db_security_total > dbl_CalculatedSec) { // Compiere: JOptionPane error dialog
			m_pvt_str_Errors = "Security Not be greater than " + (int) db_newSecurity + " ";
			return false;
		}
		if (db_security_total != dbl_CalculatedSec) {
			int command = CmWebFile.confirm("Accoding to the load (" + (int) dbl_Load + ")  and tariff    (" + int_TrfCode + ") New Sceurity should equal "
					+ (int) db_newSecurity + "  \n ,  Do you want to continue with security " + db_security_total + " ?");
			if (command != 0) {
				m_pvt_str_Errors = "Submission failure (not confirmed)";
				return false;
			}
		}
		String call = "{ ? = call FNC_SUBMIT_SECURITY_UPDATE(" + int_Rec_id + "," + m_User_ID + "," + Ou_id + ") }";
		String str_return = p_obj_UserData.pbl_str_StartTransaction_Fnc_ReturnString(call);
		if (log.isLoggable(Level.INFO))
			log.info(call + " -> " + str_return);
		if ("1".equals(str_return))
			return true;
		if (str_return == null || "0".equals(str_return)) {
			m_pvt_str_Errors = "Submission failure";
			return false;
		}
		try { // Compiere: the error code was kept in a list that was never shown
			m_pvt_str_Errors = "Submission failure\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(Integer.parseInt(str_return.trim()));
		} catch (Exception e) {
			m_pvt_str_Errors = "Submission failure (" + str_return + ")";
		}
		return false;
	}
}
