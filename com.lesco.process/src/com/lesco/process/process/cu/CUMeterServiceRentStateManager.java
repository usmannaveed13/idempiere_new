package com.lesco.process.process.cu;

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
import com.lesco.process.util.cu.pbl_cls_MeterServiceDocument;

/**
 * Port of Compiere <code>org.compiere.lesco.CUMeterServiceRentStateManager</code> (E:\lesco, 485 lines), buttons of window 1000893
 * "Change of Meter/Service Rent" (document type 139), tab CU_METERSERVICERENT_BUTTONS:
 * <ul>
 * <li>1001821 Submit: document type 139 Submitted; window rows deleted, window closed</li>
 * <li>1001823 Approve (only a Submitted document), 1001825 Reject, 1001827 Allow Edit</li>
 * </ul>
 * Also the panel button 1001829 (Customer Updates Panel, Compiere pbl_cls_CUPanelFilter line 231 + pvt_bln_OpenChangeMeterServiceRent
 * line 1632): {@link #openChangeMeterServiceRent(int)}, called by CUPanelFilter.
 * <p>
 * Record_ID: the CU_METERSERVICERENT_BUTTONS_ID of the Buttons tab is mapped to its CU_NAMECONTACTS_DETAIL_ID.
 * <p>
 * Kept as in Compiere: the Submit runs pbl_bln_ValidateMeterServiceRent (2188 another Customer Updates transaction in the queue, 2336 /
 * 2335 service / meter rent empty) but does NOT use its result - the document is submitted anyway. In Compiere the user then got
 * "RtnError: Submitted successfully." (an error box although the data was saved); here the success message is shown and the validation
 * texts are added below it. Intended differences: the error text is an instance field (Compiere: static, so the text of an earlier run
 * could be added to the next message); a failing button without a reason gets "... failed. Nothing was changed."
 */
public class CUMeterServiceRentStateManager extends SvrProcess {

	public static final int PROCESS_SUBMIT = 1001821;
	public static final int PROCESS_APPROVE = 1001823;
	public static final int PROCESS_REJECT = 1001825;
	public static final int PROCESS_ALLOW_EDIT = 1001827;
	/** panel button of the Customer Updates Panel */
	public static final int PROCESS_PANEL = 1001829;
	public static final int WINDOW = 1000893;

	private String m_pvt_str_Errors = "";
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
		int refId = CUNameContactsStateManager.detailId(getTable_ID(), getRecord_ID(), pbl_cls_MeterServiceDocument.T_BUTTONS,
				"CU_METERSERVICERENT_BUTTONS_ID");
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CU_NAMECONTACTS_DETAIL_ID=" + refId + " user=" + m_User_ID);
		try {
			boolean ok;
			if (PROCESS_SUBMIT == pid)
				ok = submit(refId);
			else if (PROCESS_REJECT == pid)
				ok = action(refId, "Reject successfully.", "Reject");
			else if (PROCESS_ALLOW_EDIT == pid)
				ok = action(refId, "Allow Edit successfully.", "Allow Edit");
			else if (PROCESS_APPROVE == pid)
				ok = action(refId, "Approved successfully.", "Approve");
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

	// ---------------------------------------------------------------- Submit (1001821)

	private boolean submit(int refId) {
		pbl_cls_MeterServiceDocument doc = new pbl_cls_MeterServiceDocument(m_User_ID);
		doc.pbl_bln_addNewTable("cu_namecontacts_detail", "Select * from cu_namecontacts_detail where cu_namecontacts_detail_id=" + refId);
		doc.pbl_bln_addNewTable("cu_meterservicerent_change", "Select * from cu_meterservicerent_change where cu_namecontacts_detail_id=" + refId);
		doc.pbl_bln_addNewTable("cu_meterservicerent_buttons", "Select * from cu_meterservicerent_buttons where cu_namecontacts_detail_id=" + refId);

		String custId = pbl_cls_DBChecks
				.pbl_stc_str_getStringFromSelectQuery("Select CUSTOMERID from cu_namecontacts_detail where cu_namecontacts_detail_id=" + refId);
		if (custId == null || custId.trim().isEmpty()) {
			// Compiere: Integer.parseInt of the failed count query threw (no message)
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		// Check # 3: a Change of Meter/Service Rent of this customer is Submitted in this billing cycle
		int int_count = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT count(UCUST_ID) FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
				+ " doc_doct_id_ref = 139 and " + "  DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
				+ " doc_docs_id_ref in (18) " + " AND UCUST_ID = " + custId);
		if (int_count != 0) {
			m_pvt_str_Errors = "The Customer is already in Process";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = pbl_bln_submitMeterServiceRent(doc);
		if (ok) {
			String validation = flag ? "" : m_pvt_str_Errors; // kept as in Compiere: validation errors do not stop the Submit
			m_pvt_str_Errors = "Submitted successfully.";
			ok = doc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = "Submit could not be committed. Nothing was saved.";
			else if (!validation.isEmpty())
				m_pvt_str_Errors += "\n" + validation;
		} else {
			doc.pbl_bln_RollbackTransaction();
			if (m_pvt_str_Errors == null || m_pvt_str_Errors.trim().isEmpty() || "Valid User Information".equals(m_pvt_str_Errors)
					|| !flag)
				m_pvt_str_Errors = "Submit failed, nothing was saved. Details are in the server log."
						+ (flag ? "" : "\n" + m_pvt_str_Errors);
		}
		return ok;
	}

	/** was pbl_bln_submitMeterServiceRent */
	public boolean pbl_bln_submitMeterServiceRent(pbl_cls_MeterServiceDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_namecontacts_detail")) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_meterservicerent_change")) {
			m_pvt_str_Errors = "Correction Information Record Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_meterservicerent_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return false;
		}
		String custId = d.pbl_str_getData("cu_namecontacts_detail", "CUSTOMERID");
		d.pbl_bln_addNewTable("tbl_md_customers", "Select * from tbl_md_customers where cust_id=" + custId);
		if (!d.pbl_bln_isNextRowAvailable("tbl_md_customers")) {
			m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID=" + custId;
			return false;
		}
		pbl_bln_ValidateMeterServiceRent(d); // kept as in Compiere: the result is not used
		boolean ok = d.pbl_bln_InsertMeterServiceRentData();
		if (ok) {
			int id = 0;
			try {
				id = Integer.parseInt(d.pbl_str_getData("cu_namecontacts_detail", "cu_namecontacts_detail_id"));
			} catch (Exception ex) {
				log.log(Level.WARNING, "detail id", ex);
			}
			ok = d.pbl_bln_DelFromMeterServiceRent(id);
		}
		return ok;
	}

	/** was pbl_bln_ValidateMeterServiceRent: error codes; the texts go to m_pvt_str_Errors (flag = false when there are errors) */
	public ArrayList<Integer> pbl_bln_ValidateMeterServiceRent(pbl_cls_MeterServiceDocument d) {
		ArrayList<Integer> al_ErrorList = new ArrayList<>();
		StringBuilder str_ErrorList = new StringBuilder();
		try {
			String str_ServiceRent = d.pbl_str_getData("cu_meterservicerent_change", "SERVICERENT");
			String str_MeterRent = d.pbl_str_getData("cu_meterservicerent_change", "METERRENT");
			// Check # 4: another Customer Updates transaction of this customer is Submitted / Editing Allowed in this billing cycle
			String str_value = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (10,11,12,13,78,130,135,9) " + " AND doc_docs_id_ref in (18,7) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND UCUST_ID = '" + d.pbl_str_getData("tbl_md_customers", "CUST_ID") + "'");
			if (str_value != null && !str_value.equals(""))
				add(al_ErrorList, str_ErrorList, 2188);
			if (null == str_ServiceRent || str_ServiceRent.trim().equals(""))
				add(al_ErrorList, str_ErrorList, 2336);
			if (null == str_MeterRent || str_MeterRent.trim().equals(""))
				add(al_ErrorList, str_ErrorList, 2335);
		} catch (Exception p_obj_ex) {
			log.log(Level.WARNING, "ValidateMeterServiceRent", p_obj_ex);
			add(al_ErrorList, str_ErrorList, 2556);
		}
		if (str_ErrorList.toString().trim().isEmpty()) {
			m_pvt_str_Errors = "Valid User Information";
		} else {
			flag = false;
			m_pvt_str_Errors = str_ErrorList.toString().trim();
		}
		return al_ErrorList;
	}

	private static void add(ArrayList<Integer> errors, StringBuilder text, int code) {
		text.append("\n").append(ErrorDescription.pbl_stc_getCompleteErrorDesc(code));
		errors.add(code);
	}

	// ---------------------------------------------------------------- Approve (1001823) / Reject (1001825) / Allow Edit (1001827)

	private boolean action(int refId, String success, String actionName) {
		pbl_cls_MeterServiceDocument doc = new pbl_cls_MeterServiceDocument(m_User_ID);
		if (!doc.pbl_bln_addNewTable("cu_meterservicerent_buttons", "Select * from cu_meterservicerent_buttons where cu_namecontacts_detail_id=" + refId)) {
			m_pvt_str_Errors = "Records Missing";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok;
		if ("Approve".equals(actionName))
			ok = pbl_bln_ApproveMeterServiceRent(doc);
		else if ("Reject".equals(actionName))
			ok = RejectMeterServiceRent(doc);
		else
			ok = AllowEditMeterServiceRent(doc);
		if (ok) {
			m_pvt_str_Errors = success;
			ok = doc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = actionName + " could not be committed. Nothing was changed.";
		} else {
			if (!doc.AproveError.isEmpty())
				m_pvt_str_Errors += doc.AproveError;
			doc.pbl_bln_RollbackTransaction();
			if (m_pvt_str_Errors == null || m_pvt_str_Errors.trim().isEmpty())
				m_pvt_str_Errors = actionName + " failed. Nothing was changed.";
		}
		return ok;
	}

	/** DOCID and parent id of the buttons row; null = error text set */
	private int[] buttons(pbl_cls_MeterServiceDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_meterservicerent_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return null;
		}
		int docId = 0, parentId = 0;
		try {
			docId = Integer.parseInt(d.pbl_str_getData("cu_meterservicerent_buttons", "DOCID"));
			parentId = Integer.parseInt(d.pbl_str_getData("cu_meterservicerent_buttons", "cu_namecontacts_detail_id"));
		} catch (Exception ex) {
			// Compiere: parsing exception, the id stays 0
		}
		if (0 == docId) {
			m_pvt_str_Errors = "Document ID Not Found !";
			return null;
		}
		return new int[] { docId, parentId };
	}

	/** was RejectMeterServiceRent */
	public boolean RejectMeterServiceRent(pbl_cls_MeterServiceDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_RejectCUFromDOCID(d, ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromMeterServiceRent(ids[1]);
		return ok;
	}

	/** was AllowEditMeterServiceRent */
	public boolean AllowEditMeterServiceRent(pbl_cls_MeterServiceDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_AllowEditCUFromDOCID(d, ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromMeterServiceRent(ids[1]);
		return ok;
	}

	/** was pbl_bln_ApproveMeterServiceRent */
	public boolean pbl_bln_ApproveMeterServiceRent(pbl_cls_MeterServiceDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		Map<String, Object> row = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + ids[0]);
		if (row == null) {
			m_pvt_str_Errors = "Document Record Not Found !";
			return false;
		}
		int submitted = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		if (pbl_cls_DBChecks.getInt(row, "DOC_DOCS_ID_REF") != submitted) {
			m_pvt_str_Errors = "Approve Action is Allowed only for Submitted Updates Only";
			return false;
		}
		boolean ok = d.pbl_bln_ApproveMSR(ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromMeterServiceRent(ids[1]);
		return ok;
	}

	// ---------------------------------------------------------------- Panel button 1001829

	/**
	 * Customer Updates Panel button 1001829 "Change of MeterRent/ServiceRent" (Compiere pbl_cls_CUPanelFilter line 231 +
	 * pvt_bln_OpenChangeMeterServiceRent line 1632): checks, fill window 1000893 for the customer and open it. Returns "" (window
	 * opened); throws AdempiereException with Compiere's message otherwise.
	 *
	 * @param filterId CU_PANEL_FILTER_ID
	 */
	public static String openChangeMeterServiceRent(int filterId) {
		try {
			int custId = DB.getSQLValue(null, "Select CUSTOMERID from cu_panel_detail where CU_PANEL_FILTER_ID = ?", filterId);
			if (custId <= 0) // Compiere: Integer.parseInt failed -> "RtnError : Exception occured"
				throw new AdempiereException("Invalid Customer ID in Customer Details. Press Details first.");
			// Check # 1: another Customer Updates transaction of this customer is in the queue (current billing cycle)
			int inQueue = DB.getSQLValue(null, "SELECT COUNT(*) FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (9,10,11,12,13,78,129,139) " + " AND doc_docs_id_ref in (18,7,59) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND uCUST_id  = ?", custId);
			if (inQueue > 0)
				throw new AdempiereException(pbl_cls_CUCorporationStateManager.ERROR_2188);
			// pvt_bln_OpenChangeMeterServiceRent, Check # 2: a Change of Meter/Service Rent is already in process (Compiere: dialog)
			int count = DB.getSQLValue(null, "SELECT count(UCUST_ID) FROM tbl_doc_index "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
					+ " doc_doct_id_ref = 139 and " + "  DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
					+ " doc_docs_id_ref in (18,7,59) " + " AND UCUST_ID = ?", custId);
			if (count != 0)
				throw new AdempiereException("The Customer is Already in Process");

			pbl_cls_MeterServiceDocument doc = new pbl_cls_MeterServiceDocument();
			boolean ok = doc.pbl_bln_StartTransaction();
			if (ok)
				ok = doc.pbl_bln_CopyMeterServiceRentFromCustID(custId);
			if (ok)
				ok = doc.pbl_bln_CommitTransaction();
			else
				doc.pbl_bln_RollbackTransaction();
			if (!ok)
				throw new AdempiereException("Unable to load data");
			// Compiere: "StartWindowFromProcess: 1000893" + pi.setWindowRecID
			BillInstalmentWindow.open(WINDOW, pbl_cls_MeterServiceDocument.T_DETAIL, "CU_NAMECONTACTS_DETAIL_ID", doc.m_int_recID);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}
}
