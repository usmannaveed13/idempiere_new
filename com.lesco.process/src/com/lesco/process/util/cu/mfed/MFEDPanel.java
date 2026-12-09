package com.lesco.process.util.cu.mfed;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.model.MTable;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.pbl_cls_EdGovDocument;
import com.lesco.process.util.cu.pbl_cls_MutiplyingFactorDocument;

/**
 * Customer Updates Panel (window 1000340), Buttons tab, the two buttons of the Change of Meter Information / Change of ED &amp; Govt.
 * Dept. port:
 * <ul>
 * <li>Change of Multiplying Factor, AD_Process 1001104: Compiere <code>org.compiere.lesco.pbl_cls_initChangeofMutiplyingFactorSM</code>
 * (a ProcessCall, E:\lesco, 92 lines). Called by the ported SvrProcess
 * {@link com.lesco.process.process.cu.pbl_cls_initChangeofMutiplyingFactorSM}. Fills window 1000722 and opens it.</li>
 * <li>Change of ED &amp; Gov, AD_Process 1001639: Compiere <code>pbl_cls_CUPanelFilter</code> doIt branch (line 521) +
 * pvt_bln_OpenEdGov (line 1427). Called by CUPanelFilter (one line, see the report). Fills window 1000825 and opens it.</li>
 * </ul>
 * UI converted: Compiere's JOptionPane "This customer is already in process" / "The Customer is Already in Process" and the message
 * 2188 are thrown as AdempiereException; an invalid customer (Compiere: only a log line, nothing opened) and a failed copy (Compiere:
 * nothing opened) get a message. Intended difference: the Change of Multiplying Factor window is opened on the new record (Compiere
 * started window 1000722 without a record id).
 */
public final class MFEDPanel {

	public static final int PROCESS_MULTIPLYING_FACTOR = 1001104;
	public static final int PROCESS_ED_GOV = 1001639;
	public static final int WINDOW_MULTIPLYING_FACTOR = 1000722;
	public static final int WINDOW_ED_GOV = 1000825;
	/** was prt_vid_ErrorMsg_CU(2188) */
	private static final String ERROR_2188 = "Error Code(2188): Another Transaction of Customer Updates is already in Queue for this Customer";
	private static final String INVALID_CUSTOMER = "Invalid Customer ID in Customer Details. Press Details first.";

	private MFEDPanel() {
	}

	/**
	 * The buttons are on the Buttons tab: Record_ID is then the CU_PANEL_BUTTONS_ID (Compiere, all tabs level 0: the
	 * CU_PANEL_FILTER_ID). Returns the CU_PANEL_FILTER_ID (same as CUPanelFilter.filterId).
	 */
	public static int filterId(int tableId, int recID) {
		String table = tableId > 0 ? MTable.getTableName(Env.getCtx(), tableId) : null;
		if (table != null && table.equalsIgnoreCase("cu_panel_buttons")) {
			int id = DB.getSQLValue(null, "SELECT cu_panel_filter_id FROM cu_panel_buttons WHERE cu_panel_buttons_id = ?", recID);
			if (id > 0)
				return id;
		}
		return recID;
	}

	// ---------------------------------------------------------------- Change of Multiplying Factor (1001104)

	/** was pbl_cls_initChangeofMutiplyingFactorSM.startProcess (pid 1001104): fill window 1000722 for the customer and open it */
	public static String openChangeofMultiplyingFactor(int filterId) {
		try {
			int int_cust_id = DB.getSQLValue(null, "select customerid from cu_panel_detail where cu_panel_filter_id = ?", filterId);
			if (int_cust_id <= 0)
				throw new AdempiereException(INVALID_CUSTOMER);
			// Check # 1: a Change of Meter Information of this customer is Submitted / Editing Allowed in the current billing cycle
			int int_count = DB.getSQLValue(null, "SELECT count(doce_cust_id_ref) FROM tbl_doc_index "
					+ " inner join tbl_doc_entities on doc_id = doce_doc_id_ref " + " WHERE " + " doc_doct_id_ref = 78 and "
					+ " doc_docs_id_ref in (18,7) " + " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND doce_cust_id_ref = ?", int_cust_id);
			if (int_count != 0)
				throw new AdempiereException("This customer is already in process");

			pbl_cls_MutiplyingFactorDocument doc = new pbl_cls_MutiplyingFactorDocument(Env.getAD_User_ID(Env.getCtx()));
			boolean ok = doc.pbl_bln_StartTransaction();
			if (ok)
				ok = doc.pbl_bln_CopyMultiplyingFactorFromCustID(int_cust_id);
			if (ok)
				ok = doc.pbl_bln_CommitTransaction();
			else
				doc.pbl_bln_RollbackTransaction();
			if (!ok)
				throw new AdempiereException("Unable to load data");
			// Compiere: "StartWindowFromProcess: 1000722"
			BillInstalmentWindow.open(WINDOW_MULTIPLYING_FACTOR, pbl_cls_MutiplyingFactorDocument.T_DETAIL, "CU_NAMECONTACTS_DETAIL_ID",
					doc.m_int_recid);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	// ---------------------------------------------------------------- Change of ED & Gov (1001639)

	/** was pbl_cls_CUPanelFilter doIt branch 1001639 + pvt_bln_OpenEdGov: fill window 1000825 for the customer and open it */
	public static String openEdGov(int filterId) {
		try {
			int custID = DB.getSQLValue(null, "Select CUSTOMERID from cu_panel_detail where CU_PANEL_FILTER_ID = ?", filterId);
			// Check # 1: another Customer Updates transaction of this customer is Submitted / Editing Allowed / pending (current cycle)
			int inQueue = DB.getSQLValue(null, " SELECT COUNT(*) " + " FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (9,10,11,12,13,78,129,139) " + " AND doc_docs_id_ref in (18,7,59) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) " + " AND UCUST_ID = ?",
					custID);
			if (inQueue > 0)
				throw new AdempiereException(ERROR_2188);
			// pvt_bln_OpenEdGov: Check # 2, a Change of ED & Gov of this customer in the current billing cycle
			int int_count = DB.getSQLValue(null, " SELECT count(UCUST_ID) FROM tbl_doc_index "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
					+ " doc_doct_id_ref = 129 and " + "  DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
					+ " doc_docs_id_ref in (18,7,59) " + " AND UCUST_ID = ?", custID);
			if (int_count > 0)
				throw new AdempiereException("The Customer is Already in Process");
			if (custID <= 0)
				throw new AdempiereException(INVALID_CUSTOMER);

			pbl_cls_EdGovDocument doc = new pbl_cls_EdGovDocument();
			boolean ok = doc.pbl_bln_StartTransaction();
			if (ok)
				ok = doc.pbl_bln_CopyEdGovFromCustID(custID);
			if (ok)
				ok = doc.pbl_bln_CommitTransaction();
			else
				doc.pbl_bln_RollbackTransaction();
			if (!ok)
				throw new AdempiereException("Unable to load data");
			// Compiere: pi.setWindowRecID(m_int_recID) + "StartWindowFromProcess: 1000825"
			BillInstalmentWindow.open(WINDOW_ED_GOV, pbl_cls_EdGovDocument.T_DETAIL, "CU_NAMECONTACTS_DETAIL_ID", doc.m_int_recID);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}
}
