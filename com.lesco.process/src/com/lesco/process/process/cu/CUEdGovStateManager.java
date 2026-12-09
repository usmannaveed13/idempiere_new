package com.lesco.process.process.cu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.pbl_cls_CustomerUpdatesDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_EdGovDocument;

/**
 * Port of Compiere <code>org.compiere.lesco.CUEdGovStateManager</code> (E:\lesco, 871 lines), buttons of window 1000825 "Change of ED
 * &amp; Gov" (Customer Updates type 129):
 * <ul>
 * <li>1001637 Submit (line 97): checks, then the document Submitted (new electricity duty / government department code); window rows
 * deleted, window closed</li>
 * <li>1001641 Approve (line 253): status Approved, not posted (TBL_MD_CUSTOMERS changes at month end)</li>
 * <li>1001643 Reject (line 218), 1001645 Allow Edit (line 174)</li>
 * </ul>
 * The document is found by the customer of the window (Submitted / Editing Allowed type 129 document of the customer), not by a
 * buttons row (as in Compiere).
 * <p>
 * Record_ID: Compiere used it as the CU_NAMECONTACTS_DETAIL_ID (all tabs level 0). A record of the Buttons tab CU_CHNGED_BUTTONS is
 * mapped to its CU_NAMECONTACTS_DETAIL_ID by CU_CHNGED_BUTTONS_ID; the mapped id is also the window id that is deleted after the action.
 * <p>
 * Kept as in Compiere: the validation pbl_bln_ValidateEdGov literally (order of the rules, "0" department code = empty, the account
 * balance is read for the customer of the Editing Allowed document only, so the credit-balance rule does not apply to a fresh
 * document); its null handling can throw (e.g. no new electricity duty while the old one is 5 or 6), which crashed the Compiere
 * process: here the Submit is rolled back and the reason is shown. pbl_stc_str_getIntFromSelectQuery of org.compiere.ca.pbl_cls_DBChecks
 * (-1 when there is no row) is {@link #caIntFromSelectQuery(String)}.
 * <p>
 * Intended differences: every failure throws (Compiere showed Approve / Reject failures as a normal message because flag stayed true);
 * messages without text in Compiere (transaction not started) get one. pi.refreshWindow / setCloseWindow:
 * {@link BillInstalmentWindow#closeAfterSubmit}.
 */
public class CUEdGovStateManager extends SvrProcess {

	public static final int PROCESS_SUBMIT = 1001637;
	public static final int PROCESS_APPROVE = 1001641;
	public static final int PROCESS_REJECT = 1001643;
	public static final int PROCESS_ALLOW_EDIT = 1001645;

	public String m_pvt_str_Errors = "";
	private int m_int_recID;
	private boolean flag = true;
	private int m_User_ID = 0;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		ErrorDescription.pbl_bln_PrepareErrors();
		int pid = getProcessInfo().getAD_Process_ID();
		m_User_ID = getAD_User_ID();
		int int_Ref_ID = m_int_recID = CUNameContactsStateManager.detailId(getTable_ID(), getRecord_ID(), pbl_cls_EdGovDocument.T_BUTTONS,
				"CU_CHNGED_BUTTONS_ID");
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CU_NAMECONTACTS_DETAIL_ID=" + int_Ref_ID + " user=" + m_User_ID);
		try {
			boolean ok;
			if (PROCESS_SUBMIT == pid)
				ok = submit(int_Ref_ID);
			else if (PROCESS_ALLOW_EDIT == pid)
				ok = allowEdit(int_Ref_ID);
			else if (PROCESS_REJECT == pid)
				ok = reject(int_Ref_ID);
			else if (PROCESS_APPROVE == pid)
				ok = approve(int_Ref_ID);
			else
				return CSPanelFilterButton.NOT_PORTED;
			if (!ok)
				throw new AdempiereException(m_pvt_str_Errors == null || m_pvt_str_Errors.trim().isEmpty() ? "Nothing was changed."
						: m_pvt_str_Errors.trim());
			BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), m_pvt_str_Errors); // Compiere: pi.setCloseWindow()
			return m_pvt_str_Errors;
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	// ---------------------------------------------------------------- Submit (1001637)

	private boolean submit(int int_Ref_ID) {
		pbl_cls_EdGovDocument obj_UserDoc = new pbl_cls_EdGovDocument(m_User_ID);
		obj_UserDoc.pbl_bln_addNewTable("CU_NAMECONTACTS_DETAIL", "Select * from CU_NAMECONTACTS_DETAIL where CU_NAMECONTACTS_DETAIL_id=" + int_Ref_ID);
		obj_UserDoc.pbl_bln_addNewTable("CU_CHNGED_CORRECT", "Select * from CU_CHNGED_CORRECT where CU_NAMECONTACTS_DETAIL_id=" + int_Ref_ID);
		obj_UserDoc.pbl_bln_addNewTable("CU_CHNGED_BUTTONS", "Select * from CU_CHNGED_BUTTONS where CU_NAMECONTACTS_DETAIL_id=" + int_Ref_ID);

		String str_CustomerID = pbl_cls_DBChecks
				.pbl_stc_str_getStringFromSelectQuery("Select CUSTOMERID from CU_NAMECONTACTS_DETAIL where CU_NAMECONTACTS_DETAIL_id = " + int_Ref_ID);
		String str_DOCID = pbl_cls_DBChecks
				.pbl_stc_str_getStringFromSelectQuery("Select DOC_ID_REF from CU_CHNGED_CORRECT where CU_NAMECONTACTS_DETAIL_id = " + int_Ref_ID);
		// Compiere: an empty value made the next query fail and Integer.parseInt("") end the process
		if (str_CustomerID == null || str_CustomerID.trim().isEmpty()) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		if (str_DOCID == null || str_DOCID.trim().isEmpty()) {
			m_pvt_str_Errors = "Correction Information Record Not Found !";
			return false;
		}
		// Check # 4: the customer has another Submitted / Approved (not posted) / Editing Allowed update of type 10, 12, 13, 129
		int int_count = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(" SELECT count(UCUST_ID) FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
				+ " doc_doct_id_ref IN (10,12,13, 129) and " + "  DOC_BILLCYC_ID_REF = ( SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) AND "
				+ " doc_docs_id_ref in (18,10,7) " + " AND DOC_ISPOSTED = 0 AND DOC_ID <> " + str_DOCID + " " + " AND UCUST_ID = " + str_CustomerID);
		if (int_count != 0) {
			flag = false;
			m_pvt_str_Errors = "The Customer is already in Process For Customer Updates";
			return false;
		}
		if (!obj_UserDoc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok;
		try {
			ok = pbl_bln_submitEdGov(obj_UserDoc);
		} catch (RuntimeException e) {
			log.log(Level.WARNING, "Submit ED & Gov", e);
			obj_UserDoc.pbl_bln_RollbackTransaction();
			m_pvt_str_Errors = "Submit failed, nothing was saved: " + e;
			return false;
		}
		if (ok) {
			m_pvt_str_Errors = "Submitted successfully.";
			ok = obj_UserDoc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = "Submit could not be committed. Nothing was saved.";
		} else {
			flag = false;
			m_pvt_str_Errors += "\nSubmission unsuccessful";
			obj_UserDoc.pbl_bln_RollbackTransaction();
		}
		return ok;
	}

	/** was pbl_bln_submitEdGov (line 507) */
	public boolean pbl_bln_submitEdGov(pbl_cls_EdGovDocument p_obj_UserData) {
		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("CU_NAMECONTACTS_DETAIL"))) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("CU_CHNGED_CORRECT"))) {
			m_pvt_str_Errors = "Correction Information Record Not Found !";
			return false;
		}
		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("CU_CHNGED_BUTTONS"))) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return false;
		}
		String custId = p_obj_UserData.pbl_str_getData("CU_NAMECONTACTS_DETAIL", "CUSTOMERID");
		p_obj_UserData.pbl_bln_addNewTable("tbl_md_customers", "Select * from tbl_md_customers where cust_id = " + custId);
		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("tbl_md_customers"))) {
			m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID = " + custId;
			return false;
		}
		int docId = caIntFromSelectQuery(" select doc_id from tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " where UCUST_ID = " + custId
				+ " and " + " doc_doct_id_ref = 129 and doc_docs_id_ref = 7 ");
		ArrayList<String> obj_ErrorList = pbl_bln_ValidateEdGov(p_obj_UserData, docId,
				p_obj_UserData.pbl_str_getData("tbl_md_customers", "CUST_ELECTRICITYDUTY"),
				p_obj_UserData.pbl_str_getData("tbl_md_customers", "CUST_GDC_ID_REF"));
		if (0 == obj_ErrorList.size()) {
			boolean bln_InsertResult = p_obj_UserData.pbl_bln_InsertEdGovData();
			if (bln_InsertResult)
				bln_InsertResult = p_obj_UserData.pbl_bln_DelFromEdGov(m_int_recID);
			return bln_InsertResult;
		}
		p_obj_UserData.pbl_bln_DelFromEdGov(m_int_recID); // rolled back by the caller, as in Compiere
		for (String err : obj_ErrorList)
			m_pvt_str_Errors += "\n" + err;
		return false;
	}

	/**
	 * was pbl_bln_ValidateEdGov (line 573), literally: elecDuty / depCode are the master values, the new values come from
	 * CU_CHNGED_CORRECT. Can throw a NullPointerException as in Compiere (the caller turns it into a message).
	 */
	public ArrayList<String> pbl_bln_ValidateEdGov(pbl_cls_EdGovDocument p_obj_UserData, int docId, String elecDuty, String depCode) {
		ArrayList<String> al_ErrorList = new ArrayList<>();
		String electricityDuty = p_obj_UserData.pbl_str_getData("CU_CHNGED_CORRECT", "ELECTRICITYDUTY");
		String govtDepCode = p_obj_UserData.pbl_str_getData("CU_CHNGED_CORRECT", "GOVTDEPARTMENTCODE");

		Map<String, Object> ci = pbl_cls_DBChecks
				.pbl_stc_map_firstRow(" SELECT UCI_CUST_ID_REF FROM TBL_CONNECTIONINFO WHERE UCI_DOC_ID_REF = " + docId + " AND UCI_VERSION = 0");
		int cust_ID = pbl_cls_DBChecks.getInt(ci, "UCI_CUST_ID_REF");
		int isWapda = Integer.parseInt(p_obj_UserData.pbl_str_getData("TBL_MD_CUSTOMERS", "CUST_ISWAPDAEMPLOYEE"));
		Map<String, Object> ca = pbl_cls_DBChecks
				.pbl_stc_map_firstRow(" SELECT CA_TOTALACCOUNTBALANCE FROM TBL_MD_CUSTOMERACCOUNT WHERE CA_CUST_ID_REF = " + cust_ID + " ");
		int TotalAccountBalance = pbl_cls_DBChecks.getInt(ca, "CA_TOTALACCOUNTBALANCE");
		if (log.isLoggable(Level.FINE))
			log.fine("ED new=" + electricityDuty + " old=" + elecDuty + " GDC new=" + govtDepCode + " old=" + depCode + " cust=" + cust_ID
					+ " balance=" + TotalAccountBalance + " wapda=" + isWapda);

		if ((elecDuty.equals("5") || elecDuty.equals("6")) && (electricityDuty.equals("0") || electricityDuty.equals("1")) && TotalAccountBalance < 0) {
			al_ErrorList.add("Closing Balance can not be in Credit if ED changed from Govt. to Private");
			return al_ErrorList;
		}
		if (isWapda == 1 && (electricityDuty.equals("5") || electricityDuty.equals("6"))) {
			al_ErrorList.add("This Customer is Wapda Employee So You can't Change ED..");
			return al_ErrorList;
		}
		if (depCode.equals("0"))
			depCode = null;
		if ((electricityDuty == null || electricityDuty.trim().equals("")) && (govtDepCode == null || govtDepCode.trim().equals(""))) {
			al_ErrorList.add("Both ED or Gov Code can't be null");
			return al_ErrorList;
		} else if ((electricityDuty.equals("5") || electricityDuty.equals("6")) && govtDepCode == null) {
			al_ErrorList.add("Government Department Code must have some value if ED is 5 or 6");
			return al_ErrorList;
		} else if ((electricityDuty.equals("0") || electricityDuty.equals("1")) && govtDepCode != null) {
			al_ErrorList.add("Government Department must be Null if ED is 0 or 1");
			return al_ErrorList;
		} else if ((govtDepCode == null && depCode != null) || (govtDepCode != null && depCode == null)) {
			return al_ErrorList;
		} else if ((electricityDuty == null && elecDuty != null) || (electricityDuty != null && elecDuty == null)) {
			return al_ErrorList;
		} else if (govtDepCode == null && depCode == null) {
			if (electricityDuty.equals(elecDuty)) {
				al_ErrorList.add("At least one of ED or Gov must be changed");
				return al_ErrorList;
			}
		} else if (electricityDuty == null && elecDuty == null) {
			if (govtDepCode.equals(depCode)) {
				al_ErrorList.add("At least one of ED or Gov must be changed");
				return al_ErrorList;
			}
		} else if (electricityDuty.equals(elecDuty) && govtDepCode.equals(depCode)) {
			al_ErrorList.add("At least one of ED or Gov must be changed");
			return al_ErrorList;
		}
		return al_ErrorList;
	}

	// ---------------------------------------------------------------- Allow Edit (1001645) / Reject (1001643) / Approve (1001641)

	private boolean allowEdit(int int_Ref_ID) {
		pbl_cls_EdGovDocument obj_UserDoc = new pbl_cls_EdGovDocument(m_User_ID);
		obj_UserDoc.pbl_bln_addNewTable("CU_NAMECONTACTS_DETAIL", "Select * from CU_NAMECONTACTS_DETAIL where " + "CU_NAMECONTACTS_DETAIL_id = "
				+ int_Ref_ID);
		if (!obj_UserDoc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = pbl_bln_AllowEditEdGov(obj_UserDoc);
		if (ok) {
			m_pvt_str_Errors = "Allow Edit done successfully.";
			ok = obj_UserDoc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = "Allow Edit could not be committed. Nothing was changed.";
		} else {
			flag = false;
			obj_UserDoc.pbl_bln_RollbackTransaction();
			m_pvt_str_Errors += "\nAllow Edit unsuccessful";
		}
		return ok;
	}

	private boolean reject(int int_Ref_ID) {
		pbl_cls_EdGovDocument obj_UserDoc = new pbl_cls_EdGovDocument(m_User_ID);
		obj_UserDoc.pbl_bln_addNewTable("CU_NAMECONTACTS_DETAIL", "Select * from CU_NAMECONTACTS_DETAIL where " + "CU_NAMECONTACTS_DETAIL_id = "
				+ int_Ref_ID);
		if (!obj_UserDoc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = pbl_bln_rejectEdGov(obj_UserDoc);
		if (ok) {
			m_pvt_str_Errors = "Rejected successfully.";
			ok = obj_UserDoc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = "Reject could not be committed. Nothing was changed.";
		} else {
			m_pvt_str_Errors += "Rejection Unsuccessful";
			obj_UserDoc.pbl_bln_RollbackTransaction();
		}
		return ok;
	}

	private boolean approve(int int_Ref_ID) {
		pbl_cls_EdGovDocument obj_UserDoc = new pbl_cls_EdGovDocument(m_User_ID);
		String tableName = "CU_NAMECONTACTS_DETAIL";
		boolean bln_IsAdded = obj_UserDoc.pbl_bln_addNewTable("CU_NAMECONTACTS_DETAIL", "Select * from CU_NAMECONTACTS_DETAIL where "
				+ "CU_NAMECONTACTS_DETAIL_id = " + int_Ref_ID);
		if (bln_IsAdded) {
			tableName = "CU_CHNGED_CORRECT";
			bln_IsAdded = obj_UserDoc.pbl_bln_addNewTable("CU_CHNGED_CORRECT", "Select * from CU_CHNGED_CORRECT where "
					+ "CU_NAMECONTACTS_DETAIL_id = " + int_Ref_ID);
		}
		if (!bln_IsAdded) {
			m_pvt_str_Errors = "Record not Loaded from compiere table : " + tableName;
			return false;
		}
		if (!obj_UserDoc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = pbl_bln_ApproveEdGov(obj_UserDoc);
		if (ok) {
			m_pvt_str_Errors = "Approved Successfully.";
			ok = obj_UserDoc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = "Approve could not be committed. Nothing was changed.";
		} else {
			if (!obj_UserDoc.AproveError.isEmpty())
				m_pvt_str_Errors += obj_UserDoc.AproveError;
			m_pvt_str_Errors += "\nApproval Unsuccessful";
			obj_UserDoc.pbl_bln_RollbackTransaction();
		}
		return ok;
	}

	/** the Submitted type 129 document of the customer of the window; 0 = none (Compiere: Integer.parseInt(null) failed) */
	private static int submittedDocId(pbl_cls_EdGovDocument d) {
		Map<String, Object> r = pbl_cls_DBChecks.pbl_stc_map_firstRow("select doc_id from tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " where UCUST_ID = "
				+ d.pbl_str_getData("CU_NAMECONTACTS_DETAIL", "CUSTOMERID") + " and DOC_DOCT_ID_REF = 129 " + " and Doc_Docs_id_ref = 18 ");
		return pbl_cls_DBChecks.getInt(r, "DOC_ID");
	}

	/** was pbl_bln_ApproveEdGov (line 332) */
	public boolean pbl_bln_ApproveEdGov(pbl_cls_EdGovDocument p_obj_UserData) {
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("CU_NAMECONTACTS_DETAIL")) {
			m_pvt_str_Errors = "Customer Details Record Not Found in runtime array";
			return false;
		}
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("CU_CHNGED_CORRECT")) {
			m_pvt_str_Errors = "ED & GOV correction Record Not Found in runtime array";
			return false;
		}
		int int_NO_Doc_ID = submittedDocId(p_obj_UserData);
		int int_Parent_ID = m_int_recID;
		if (0 == int_NO_Doc_ID) {
			m_pvt_str_Errors = "Document ID Not Found !";
			return false;
		}
		Map<String, Object> row = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id = " + int_NO_Doc_ID);
		if (row == null) {
			m_pvt_str_Errors = "Document Record Not Found !";
			return false;
		}
		int int_Submitted_DocS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		if (pbl_cls_DBChecks.getInt(row, "DOC_DOCS_ID_REF") != int_Submitted_DocS_ID) {
			m_pvt_str_Errors = "Approve Action is Allowed only for Submitted Updates Only";
			return false;
		}
		boolean bln_IsExecuted = p_obj_UserData.pbl_bln_ApproveEdGov(int_NO_Doc_ID);
		if (bln_IsExecuted)
			bln_IsExecuted = p_obj_UserData.pbl_bln_DelFromEdGov(int_Parent_ID);
		return bln_IsExecuted;
	}

	/** was pbl_bln_rejectEdGov (line 431) */
	public boolean pbl_bln_rejectEdGov(pbl_cls_EdGovDocument p_obj_UserData) {
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("CU_NAMECONTACTS_DETAIL")) {
			m_pvt_str_Errors = "Record not found in compiere cu_namecontacts_detail table";
			return false;
		}
		int int_NC_Doc_ID = submittedDocId(p_obj_UserData);
		int int_Parent_ID = m_int_recID;
		if (0 == int_NC_Doc_ID) {
			m_pvt_str_Errors = "Document ID Not Found !";
			return false;
		}
		boolean bln_IsExecuted = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_RejectCUFromDOCID(p_obj_UserData, int_NC_Doc_ID);
		if (bln_IsExecuted)
			bln_IsExecuted = p_obj_UserData.pbl_bln_DelFromEdGov(int_Parent_ID);
		return bln_IsExecuted;
	}

	/** was pbl_bln_AllowEditEdGov (line 733) */
	public boolean pbl_bln_AllowEditEdGov(pbl_cls_EdGovDocument p_obj_UserData) {
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("CU_NAMECONTACTS_DETAIL")) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		int int_NC_Doc_ID = submittedDocId(p_obj_UserData);
		int int_Parent_ID = m_int_recID;
		if (0 == int_NC_Doc_ID) {
			m_pvt_str_Errors = "Document ID Not Found !";
			return false;
		}
		boolean bln_IsExecuted = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_AllowEditCUFromDOCID(p_obj_UserData, int_NC_Doc_ID);
		if (bln_IsExecuted)
			bln_IsExecuted = p_obj_UserData.pbl_bln_DelFromEdGov(int_Parent_ID);
		return bln_IsExecuted;
	}

	/** org.compiere.ca.pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery: -1 when there is no row, -2 on error, empty number = 0 */
	static int caIntFromSelectQuery(String sql) {
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(sql, null);
			rs = ps.executeQuery();
			if (!rs.next())
				return -1;
			return rs.getInt(1);
		} catch (Exception e) {
			return -2;
		} finally {
			DB.close(rs, ps);
		}
	}
}
