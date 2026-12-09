package com.lesco.process.process.cu;

import java.util.ArrayList;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.model.MTable;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.pbl_cls_CCDocument;
import com.lesco.process.util.cu.pbl_cls_CustomerUpdatesDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_CUCorporationStateManager</code> (E:\lesco, 446 lines), buttons of window 1000838
 * "Change of Corporation Info" (document type 131), all on tab CORPORATE_CUST_ADDITION:
 * <ul>
 * <li>1001704 Submit: checks (pbl_bln_ValidateCC), then document type 131 Submitted; window closed</li>
 * <li>1001700 Approve, 1001702 Reject, 1001698 Allow Edit</li>
 * </ul>
 * Also the panel button 1001706 (Customer Updates Panel, Compiere pbl_cls_CUPanelFilter line 624 + pvt_bln_OpenCorrCorporation line
 * 2005): {@link #openCorrCorporation(int)}, called by CUPanelFilter.
 * <p>
 * Record_ID: in iDempiere the buttons give the COR_FILTER_ID (key of CORPORATE_CUST_ADDITION); Compiere used the record id as
 * CU_NAMECONTACTS_DETAIL_ID for Submit and as COR_FILTER_ID for Approve / Reject / Allow Edit. Both ids are worked out from the row
 * here, so every button uses the right row. The window row deleted after Approve / Reject / Allow Edit is the cu_namecontacts_detail of
 * that row (Compiere passed the record id).
 * <p>
 * Approve / Reject / Allow Edit are ported, but in Compiere they are never enabled: their read-only logic needs APPROVE / REJECT /
 * ALLOW_EDIT = 'Y', which only the Edit load of a Submitted document sets, and Edit is only allowed for Editing Allowed documents. The
 * Approve of this type normally runs from the Customer Updates Queue (pbl_cls_CCDocument.pbl_bln_ApproveCC).
 * <p>
 * Kept as in Compiere: the Submit check counts Submitted documents of type 131 of the customer in ALL billing cycles; a failed Reject
 * reports "Records Missing" (the real error goes to the log); the Approve does not check the status (that check is commented out in
 * Compiere). Intended differences: the "RtnError: " prefix of the messages is dropped (the error is shown as an error); the error text
 * is an instance field (Compiere: static, so an old text could be added to the next message).
 */
public class pbl_cls_CUCorporationStateManager extends SvrProcess {

	public static final int PROCESS_SUBMIT = 1001704;
	public static final int PROCESS_APPROVE = 1001700;
	public static final int PROCESS_REJECT = 1001702;
	public static final int PROCESS_ALLOW_EDIT = 1001698;
	/** panel button of the Customer Updates Panel */
	public static final int PROCESS_PANEL = 1001706;
	public static final int WINDOW = 1000838;

	/** was prt_vid_ErrorMsg_CU(2188) of pbl_cls_CUPanelFilter */
	static final String ERROR_2188 = "Error Code(2188): Another Transaction of Customer Updates is already in Queue for this Customer";

	private String m_pvt_str_Errors = "";
	private int m_User_ID = 0;
	/** CU_NAMECONTACTS_DETAIL_ID of the window record */
	private int m_int_detailID = 0;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		ErrorDescription.pbl_bln_PrepareErrors();
		int pid = getProcessInfo().getAD_Process_ID();
		m_User_ID = getAD_User_ID();
		m_int_detailID = CUNameContactsStateManager.detailId(getTable_ID(), getRecord_ID(), "CORPORATE_CUST_ADDITION", "COR_FILTER_ID");
		int corFilterId = corFilterId(getTable_ID(), getRecord_ID(), m_int_detailID);
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CU_NAMECONTACTS_DETAIL_ID=" + m_int_detailID + " COR_FILTER_ID="
					+ corFilterId + " user=" + m_User_ID);
		try {
			boolean ok;
			if (PROCESS_SUBMIT == pid)
				ok = submit(m_int_detailID);
			else if (PROCESS_ALLOW_EDIT == pid)
				ok = action(corFilterId, "Allow Edit");
			else if (PROCESS_APPROVE == pid)
				ok = action(corFilterId, "Approve");
			else if (PROCESS_REJECT == pid)
				ok = action(corFilterId, "Reject");
			else
				return CSPanelFilterButton.NOT_PORTED;
			if (!ok)
				throw new AdempiereException(m_pvt_str_Errors);
			BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), m_pvt_str_Errors); // Compiere: pi.setCloseWindow()
			return m_pvt_str_Errors;
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	/** COR_FILTER_ID of the window record: the Record_ID on tab CORPORATE_CUST_ADDITION, else looked up by the detail id */
	private int corFilterId(int tableId, int recId, int detailId) {
		String table = tableId > 0 ? MTable.getTableName(Env.getCtx(), tableId) : null;
		if (table != null && table.equalsIgnoreCase("CORPORATE_CUST_ADDITION"))
			return recId;
		int id = DB.getSQLValue(null, "SELECT MAX(COR_FILTER_ID) FROM CORPORATE_CUST_ADDITION WHERE CU_NAMECONTACTS_DETAIL_ID=?", detailId);
		return id > 0 ? id : recId;
	}

	// ---------------------------------------------------------------- Submit (1001704)

	private boolean submit(int detailId) {
		pbl_cls_CCDocument doc = new pbl_cls_CCDocument(m_User_ID);
		doc.pbl_bln_addNewTable(pbl_cls_CCDocument.T_CC, "Select * from CORPORATE_CUST_AddITION where CU_NAMECONTACTS_DETAIL_ID = " + detailId);
		String custId = pbl_cls_DBChecks
				.pbl_stc_str_getStringFromSelectQuery("Select COR_CUST_ID_REF from CORPORATE_CUST_AddITION where CU_NAMECONTACTS_DETAIL_ID =  " + detailId);
		if (custId == null || custId.trim().isEmpty()) {
			// Compiere: Integer.parseInt of the failed count query threw (no message)
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		// Check # 3: a Corporate Billing document of this customer is Submitted (all billing cycles, kept as in Compiere)
		int int_count = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT count(UCUST_ID) FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
				+ " doc_doct_id_ref = 131 and " + " doc_docs_id_ref in (18) " + " AND UCUST_ID = " + custId);
		if (int_count != 0) {
			m_pvt_str_Errors = "The Customer is already in Process For Customer Updates";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = pbl_bln_submitEdCC(doc);
		if (ok) {
			m_pvt_str_Errors = "Submitted successfully.";
			ok = doc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = "Submit could not be committed. Nothing was saved.";
		} else {
			m_pvt_str_Errors = (m_pvt_str_Errors + "\nSubmission unsuccessful").trim();
			doc.pbl_bln_RollbackTransaction();
		}
		return ok;
	}

	/** was pbl_bln_submitEdCC */
	public boolean pbl_bln_submitEdCC(pbl_cls_CCDocument d) {
		if (!d.pbl_bln_isNextRowAvailable(pbl_cls_CCDocument.T_CC)) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		String custId = d.pbl_str_getData(pbl_cls_CCDocument.T_CC, "COR_CUST_ID_REF");
		d.pbl_bln_addNewTable("tbl_md_customers", "Select * from tbl_md_customers where cust_id = " + custId);
		if (!d.pbl_bln_isNextRowAvailable("tbl_md_customers")) {
			m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID = " + custId;
			return false;
		}
		// Compiere read the DOC_ID of an Editing Allowed document here only to print it (Check # 4); pbl_bln_InsertCCData reads it again
		ArrayList<String> obj_ErrorList = pbl_bln_ValidateCC(d);
		if (0 == obj_ErrorList.size())
			return d.pbl_bln_InsertCCData();
		d.pbl_bln_DelFromCC(m_int_detailID); // rolled back by the caller, as in Compiere
		StringBuilder sb = new StringBuilder();
		for (String e : obj_ErrorList)
			sb.append("\n").append(e);
		m_pvt_str_Errors = sb.toString().trim();
		return false;
	}

	/** was pbl_bln_ValidateCC: the checks of the corporation code / change type */
	public ArrayList<String> pbl_bln_ValidateCC(pbl_cls_CCDocument d) {
		ArrayList<String> al_ErrorList = new ArrayList<>();
		try {
			String str_cor_code = d.pbl_str_getData(pbl_cls_CCDocument.T_CC, "COR_CODE");
			if (str_cor_code == null)
				str_cor_code = "0";
			String str_change = d.pbl_str_getData(pbl_cls_CCDocument.T_CC, "COR_EDIT");
			String str_MD_Cor_Code = d.pbl_str_getData("tbl_md_customers", "Cust_CorporateID");
			if (str_MD_Cor_Code == null)
				al_ErrorList.add("0 or other Should be selected.");
			// Compiere: a value that is not a number throws here; the errors found so far are returned (kept as in Compiere)
			int cor = Integer.parseInt(str_cor_code);
			int md = Integer.parseInt(str_MD_Cor_Code);
			if (cor == 0 && md == 0) // if both are the same
				al_ErrorList.add("Corporate must be changed");
			else if (cor == md)
				al_ErrorList.add("Corporate must be changed");
			if (str_change == null)
				al_ErrorList.add("Change Type must be selected");
			else if (md == 0 && (!str_change.equalsIgnoreCase("0")))
				al_ErrorList.add("Type of Add must be selected");
			else if (md != 0) {
				if (cor == 0 && (!str_change.equalsIgnoreCase("2")))
					al_ErrorList.add("Type of delete must be selected");
				else if (cor != 0 && (!str_change.equalsIgnoreCase("1")))
					al_ErrorList.add("Type of edit must be selected");
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "ValidateCC", e);
		}
		return al_ErrorList;
	}

	// ---------------------------------------------------------------- Approve (1001700) / Reject (1001702) / Allow Edit (1001698)

	private boolean action(int corFilterId, String actionName) {
		pbl_cls_CCDocument doc = new pbl_cls_CCDocument(m_User_ID);
		doc.pbl_bln_addNewTable(pbl_cls_CCDocument.T_CC, "Select * from CORPORATE_CUST_AddITION where COR_FILTER_ID = " + corFilterId);
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok;
		String success;
		if ("Approve".equals(actionName)) {
			ok = pbl_bln_ApproveCC(doc);
			success = "Approved Successfully.";
		} else if ("Reject".equals(actionName)) {
			ok = pbl_bln_rejectCC(doc);
			success = "Rejected successfully.";
		} else {
			ok = pbl_bln_AllowEditCC(doc);
			success = "Allow Edit done successfully.";
		}
		if (ok) {
			m_pvt_str_Errors = success;
			ok = doc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = actionName + " could not be committed. Nothing was changed.";
			return ok;
		}
		doc.pbl_bln_RollbackTransaction();
		if ("Approve".equals(actionName)) {
			if (!doc.AproveError.isEmpty())
				m_pvt_str_Errors += doc.AproveError;
			m_pvt_str_Errors += "\nApproval Unsuccessful";
		} else if ("Reject".equals(actionName)) {
			log.warning("Reject: " + m_pvt_str_Errors);
			m_pvt_str_Errors = "Records Missing"; // kept as in Compiere (overwrites the reason)
		} else {
			m_pvt_str_Errors += "\nAllow Edit unsuccessful";
		}
		m_pvt_str_Errors = m_pvt_str_Errors.trim();
		return false;
	}

	/** DOC_ID of the Submitted Corporate Billing document of the customer of the row; 0 = error text set */
	private int submittedDocId(pbl_cls_CCDocument d) {
		String selectQuery = " select doc_id from tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " where UCUST_ID = "
				+ d.pbl_str_getData(pbl_cls_CCDocument.T_CC, "COR_CUST_ID_REF") + " and DOC_DOCT_ID_REF = 131" + " and Doc_Docs_id_ref = 18";
		int docId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(selectQuery);
		if (docId <= 0) {
			m_pvt_str_Errors = "Document ID Not Found !";
			return 0;
		}
		return docId;
	}

	/** was pbl_bln_AllowEditCC */
	public boolean pbl_bln_AllowEditCC(pbl_cls_CCDocument d) {
		if (!d.pbl_bln_isNextRowAvailable(pbl_cls_CCDocument.T_CC)) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		int docId = submittedDocId(d);
		if (docId == 0)
			return false;
		// generic method of all Customer Updates documents: status Editing Allowed
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_AllowEditCUFromDOCID(d, docId);
		if (ok)
			ok = d.pbl_bln_DelFromCC(m_int_detailID);
		return ok;
	}

	/** was pbl_bln_ApproveCC(doc) */
	public boolean pbl_bln_ApproveCC(pbl_cls_CCDocument d) {
		if (!d.pbl_bln_isNextRowAvailable(pbl_cls_CCDocument.T_CC)) {
			m_pvt_str_Errors = "Corporate Customer Record Not Found in runtime array";
			return false;
		}
		int docId = submittedDocId(d);
		if (docId == 0)
			return false;
		if (pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id = " + docId) == null) {
			m_pvt_str_Errors = "Document Record Not Found !";
			return false;
		}
		// Compiere: the "Submitted only" check is commented out here
		boolean ok = d.pbl_bln_ApproveCC(docId);
		if (ok)
			ok = d.pbl_bln_DelFromCC(m_int_detailID);
		return ok;
	}

	/** was pbl_bln_rejectCC */
	public boolean pbl_bln_rejectCC(pbl_cls_CCDocument d) {
		if (!d.pbl_bln_isNextRowAvailable(pbl_cls_CCDocument.T_CC)) {
			m_pvt_str_Errors = "Record not found in compiere cu_namecontacts_detail table";
			return false;
		}
		int docId = submittedDocId(d);
		if (docId == 0)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_RejectCUFromDOCID(d, docId);
		if (ok)
			ok = d.pbl_bln_DelFromCC(m_int_detailID);
		return ok;
	}

	// ---------------------------------------------------------------- Panel button 1001706

	/**
	 * Customer Updates Panel button 1001706 "Change of Corporation" (Compiere pbl_cls_CUPanelFilter line 624 + pvt_bln_OpenCorrCorporation
	 * line 2005): checks, fill window 1000838 for the customer and open it. Returns "" (window opened); throws AdempiereException with
	 * Compiere's message otherwise.
	 *
	 * @param filterId CU_PANEL_FILTER_ID
	 */
	public static String openCorrCorporation(int filterId) {
		try {
			int custId = DB.getSQLValue(null, "Select CUSTOMERID from cu_panel_detail where CU_PANEL_FILTER_ID = ?", filterId);
			if (custId <= 0) // Compiere: Integer.parseInt failed -> "RtnError : Exception occured"
				throw new AdempiereException("Invalid Customer ID in Customer Details. Press Details first.");
			// Check # 1: a Corporate Billing document of this customer is submitted / editing allowed / pending in this cycle
			int inQueue = DB.getSQLValue(null, "SELECT COUNT(*) FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (131) " + " AND doc_docs_id_ref in (18,7,59) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND UCUST_ID = ?", custId);
			if (inQueue > 0)
				throw new AdempiereException(ERROR_2188);
			// pvt_bln_OpenCorrCorporation, Check # 2: same count; Compiere showed "The Customer is Already in Process" and then
			// returned "Record is already in process" (never reached after Check # 1, kept)
			int count = DB.getSQLValue(null, "SELECT count(UCUST_ID) FROM tbl_doc_index "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
					+ " doc_doct_id_ref = 131 and " + " DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
					+ " doc_docs_id_ref in (18,7,59) " + " AND UCUST_ID = ?", custId);
			if (count != 0)
				throw new AdempiereException("The Customer is Already in Process");

			pbl_cls_CCDocument doc = new pbl_cls_CCDocument();
			// Compiere started an (empty) transaction on doc around pbl_bln_Fill; Fill runs and commits its own transaction
			boolean ok = doc.pbl_bln_Fill(custId);
			if (!ok)
				throw new AdempiereException("Record is already in process"); // Compiere's message when the fill failed
			// Compiere: "StartWindowFromProcess: 1000838" + pi.setWindowRecID
			BillInstalmentWindow.open(WINDOW, pbl_cls_CCDocument.T_DETAIL, "CU_NAMECONTACTS_DETAIL_ID", doc.m_int_recID);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}
}
