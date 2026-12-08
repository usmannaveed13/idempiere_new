package com.lesco.process.process.cu;

import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.pbl_cls_CustomerUpdatesDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_FTDocument;

/**
 * Port of Compiere <code>org.compiere.lesco.CUFTStateManager</code> (E:\lesco), buttons of window 1000833 "Change of Feeder and
 * Transformer":
 * <ul>
 * <li>1001683 Submit: checks, then document type 130 Submitted; the window rows are deleted and the window is closed</li>
 * <li>1001685 Approve: new feeder / transformer into TBL_MD_CUSTOMERS and the customer's meters, document Approved and posted</li>
 * <li>1001689 Reject: status Rejected</li>
 * <li>1001687 Allow Edit: in Compiere it reads the table "cu_ftbuttons", which does not exist (typo of cu_ft_buttons), so it always ends
 * with "Records Missing". Kept as it is (only what works in Compiere is made functional).</li>
 * </ul>
 * Not ported: 1002223 / 1002225 (TRIFFCHANGE / Info, tariff test code, not on this window).
 * <p>
 * Approve / Reject / Allow Edit need DOCID and STATUS in CU_FT_BUTTONS, filled when the window is opened from the Customer Updates
 * Queue (not yet ported). Record_ID: the CU_FT_BUTTONS_ID of the Buttons tab is mapped to its CU_NAMECONTACTS_DETAIL_ID.
 */
public class CUFTStateManager extends SvrProcess {

	public static final int PROCESS_SUBMIT = 1001683;
	public static final int PROCESS_APPROVE = 1001685;
	public static final int PROCESS_ALLOW_EDIT = 1001687;
	public static final int PROCESS_REJECT = 1001689;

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
		int ftId = CUNameContactsStateManager.detailId(getTable_ID(), getRecord_ID(), pbl_cls_FTDocument.T_BUTTONS, "CU_FT_BUTTONS_ID");
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CU_NAMECONTACTS_DETAIL_ID=" + ftId + " user=" + m_User_ID);
		try {
			boolean ok;
			if (PROCESS_SUBMIT == pid)
				ok = submit(ftId);
			else if (PROCESS_REJECT == pid)
				ok = action(ftId, "Rejected successfully.", "Reject");
			else if (PROCESS_APPROVE == pid)
				ok = action(ftId, "Approved successfully.", "Approve");
			else if (PROCESS_ALLOW_EDIT == pid) {
				m_pvt_str_Errors = "Records Missing"; // Compiere: select from cu_ftbuttons (no such table) fails
				ok = false;
			} else
				return CSPanelFilterButton.NOT_PORTED;
			if (!ok)
				throw new AdempiereException(m_pvt_str_Errors);
			BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), m_pvt_str_Errors); // Compiere: pi.setCloseWindow()
			return m_pvt_str_Errors;
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	// ---------------------------------------------------------------- Submit (1001683)

	private boolean submit(int ftId) {
		pbl_cls_FTDocument doc = new pbl_cls_FTDocument(m_User_ID);
		doc.pbl_bln_addNewTable("cu_namecontacts_detail", "Select * from cu_namecontacts_detail where cu_namecontacts_detail_id=" + ftId);
		doc.pbl_bln_addNewTable("cu_refno_correction", "Select * from cu_refno_correction where cu_namecontacts_detail_id=" + ftId);
		doc.pbl_bln_addNewTable("cu_ft_buttons", "Select * from cu_ft_buttons where cu_namecontacts_detail_id=" + ftId);

		String custId = pbl_cls_DBChecks
				.pbl_stc_str_getStringFromSelectQuery("Select CUSTOMERID from cu_namecontacts_detail where cu_namecontacts_detail_id=" + ftId);
		if (custId == null || custId.trim().isEmpty()) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		// Check # 2: this customer already has a Submitted Change of Feeder/Transformer in this billing cycle
		int count = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT count(UCUST_ID) FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
				+ " doc_doct_id_ref = 130 and " + "  DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
				+ " doc_docs_id_ref in (18) " + " AND UCUST_ID = " + custId);
		if (count != 0) {
			m_pvt_str_Errors = "The Customer is already in Process";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = pbl_bln_submitFT(doc);
		if (ok) {
			m_pvt_str_Errors = "Submitted successfully.";
			ok = doc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = "Submit could not be committed. Nothing was saved.";
		} else {
			doc.pbl_bln_RollbackTransaction();
			if (flag) // validation passed, a statement failed (Compiere then showed "Valid User Information")
				m_pvt_str_Errors = "Submit failed, nothing was saved. Details are in the server log.";
		}
		return ok;
	}

	/** was pbl_bln_submitFT */
	public boolean pbl_bln_submitFT(pbl_cls_FTDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_namecontacts_detail")) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_refno_correction")) {
			m_pvt_str_Errors = "Correction Information Record Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_ft_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return false;
		}
		String custId = d.pbl_str_getData("cu_namecontacts_detail", "CUSTOMERID");
		d.pbl_bln_addNewTable("tbl_md_customers", "Select * from tbl_md_customers where cust_id=" + custId);
		if (!d.pbl_bln_isNextRowAvailable("tbl_md_customers")) {
			m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID=" + custId;
			return false;
		}
		if (0 != pbl_bln_ValidateFT(d).size())
			return false;
		boolean ok = d.pbl_bln_InsertFTData();
		if (ok) {
			int id = 0;
			try {
				id = Integer.parseInt(d.pbl_str_getData("cu_namecontacts_detail", "cu_namecontacts_detail_id"));
			} catch (Exception ex) {
				ex.printStackTrace();
			}
			ok = d.pbl_bln_DelFromFT(id);
		}
		return ok;
	}

	/** was pbl_bln_ValidateFT: all checks of Change of Feeder/Transformer, the error texts are collected in m_pvt_str_Errors */
	public ArrayList<Integer> pbl_bln_ValidateFT(pbl_cls_FTDocument d) {
		ArrayList<Integer> errors = new ArrayList<>();
		StringBuilder text = new StringBuilder();
		String custId = d.pbl_str_getData("tbl_md_customers", "CUST_ID");

		// Check # 3: another Customer Updates transaction (Submitted / Editing Allowed) of this customer
		String v = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID FROM TBL_DOC_INDEX "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
				+ " WHERE doc_doct_id_ref in (9,11,12,13,78) " + " AND doc_docs_id_ref in (18,7) "
				+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
				+ " AND UCUST_ID = '" + custId + "'");
		if (v != null && !v.equals(""))
			add(errors, text, 2188);
		// Check # 4: Change of Tariff/Load (type 12) approved in this billing cycle
		v = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID FROM TBL_DOC_INDEX "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
				+ " WHERE doc_doct_id_ref = 12 " + " AND doc_docs_id_ref = 10 "
				+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
				+ " AND UCUST_ID = '" + custId + "'");
		if (v != null && !v.equals(""))
			add(errors, text, 2196);

		try {
			String feeder = d.pbl_str_getData("cu_refno_correction", "FEEDER");
			String transformer = d.pbl_str_getData("cu_refno_correction", "TRANSFORMER");
			String mdFeeder = d.pbl_str_getData("tbl_md_customers", "cust_f_id_ref");
			String mdTransformer = d.pbl_str_getData("tbl_md_customers", "cust_dt_id_ref");
			String mdOu = d.pbl_str_getData("tbl_md_customers", "cust_ou_id_ref");

			if (feeder.trim().equals(mdFeeder) && transformer.trim().equals(mdTransformer))
				add(errors, text, 2327); // feeder or transformer must be changed

			if (null == feeder || feeder.trim().equals("")) {
				add(errors, text, 2069);
			} else {
				int r = CuChecks.feederCheck(Integer.parseInt(feeder), Integer.parseInt(mdOu));
				if (0 != r)
					add(errors, text, r);
			}
			if (null == transformer || transformer.trim().equals("")) {
				add(errors, text, 2055);
			} else {
				int r = CuChecks.transformerCheck(Integer.parseInt(transformer));
				if (0 != r)
					add(errors, text, r);
			}
		} catch (Exception ex) {
			log.log(Level.WARNING, "ValidateFT", ex);
			add(errors, text, 2556);
		}
		if (text.length() == 0) {
			m_pvt_str_Errors = "Valid User Information";
		} else {
			flag = false;
			m_pvt_str_Errors = text.toString().trim();
		}
		return errors;
	}

	private static void add(ArrayList<Integer> errors, StringBuilder text, int code) {
		text.append("\n").append(ErrorDescription.pbl_stc_getCompleteErrorDesc(code));
		errors.add(code);
	}

	// ---------------------------------------------------------------- Approve / Reject

	private boolean action(int ftId, String success, String actionName) {
		pbl_cls_FTDocument doc = new pbl_cls_FTDocument(m_User_ID);
		if (!doc.pbl_bln_addNewTable("cu_ft_buttons", "Select * from cu_ft_buttons where cu_namecontacts_detail_id=" + ftId)) {
			m_pvt_str_Errors = "Records Missing";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = "Approve".equals(actionName) ? pbl_bln_ApproveFT(doc) : pbl_bln_rejectFT(doc);
		if (ok) {
			m_pvt_str_Errors = success;
			ok = doc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = actionName + " could not be committed. Nothing was changed.";
		} else {
			if ("Approve".equals(actionName) && !doc.AproveError.isEmpty())
				m_pvt_str_Errors += doc.AproveError;
			doc.pbl_bln_RollbackTransaction();
			if (m_pvt_str_Errors == null || m_pvt_str_Errors.trim().isEmpty())
				m_pvt_str_Errors = actionName + " failed (allowed only for a Submitted document). Nothing was changed.";
		}
		return ok;
	}

	/** DOCID and parent id of the buttons row; null = error text set */
	private int[] buttons(pbl_cls_FTDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_ft_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return null;
		}
		int docId = 0, parentId = 0;
		try {
			docId = Integer.parseInt(d.pbl_str_getData("cu_ft_buttons", "DOCID"));
			parentId = Integer.parseInt(d.pbl_str_getData("cu_ft_buttons", "cu_namecontacts_detail_id"));
		} catch (Exception ex) {
			// Compiere: parsing exception, the id stays 0
		}
		if (0 == docId) {
			m_pvt_str_Errors = "Document ID Not Found !";
			return null;
		}
		return new int[] { docId, parentId };
	}

	/** was pbl_bln_ApproveFT(doc) */
	public boolean pbl_bln_ApproveFT(pbl_cls_FTDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		Map<String, Object> row = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + ids[0]);
		int submitted = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		if (row == null) {
			m_pvt_str_Errors = "Document Record Not Found !";
			return false;
		}
		if (pbl_cls_DBChecks.getInt(row, "DOC_DOCS_ID_REF") != submitted) {
			m_pvt_str_Errors = "Approve Action is Allowed only for Submitted Updates Only";
			return false;
		}
		boolean ok = d.pbl_bln_ApproveFT(ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromFT(ids[1]);
		return ok;
	}

	/** was pbl_bln_rejectFT(doc) */
	public boolean pbl_bln_rejectFT(pbl_cls_FTDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_RejectCUFromDOCID(d, ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromFT(ids[1]);
		return ok;
	}
}
