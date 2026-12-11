package com.lesco.process.process.cu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.model.MTable;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.CuQueueButtons;
import com.lesco.process.util.cu.FinalizedButtons;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_FTDocument;
import com.lesco.process.util.cu.pbl_cls_NameContactsDocument;
import com.lesco.process.util.cu.pbl_cls_NameOwnershipDocument;
import com.lesco.process.util.cu.pbl_cls_MutiplyingFactorDocument;
import com.lesco.process.util.cu.pbl_cls_EdGovDocument;
import com.lesco.process.util.cu.pbl_cls_CCDocument;
import com.lesco.process.util.cu.tariff.TariffLoadQueue;
import com.lesco.process.util.cu.nca.ActApproveQueue;
import com.lesco.process.util.cu.nca.NcaQueue;
import com.lesco.process.util.cu.pbl_cls_MiscUpdatesDocument;
import com.lesco.process.util.cu.pbl_cls_MeterServiceDocument;
import com.lesco.process.util.cu.pbl_cls_FBRExemptionDocument;
import com.lesco.process.util.cu.pbl_cls_ReferenceNoDocument;
import com.lesco.process.util.cu.pbl_cls_ConnectionActivationDocument;
import com.lesco.process.util.cu.pbl_cls_OccupantDocument;

/**
 * Port of Compiere <code>org.compiere.lesco.CUQueueStateManager</code> (E:\lesco), buttons of window 1000304 "Customer Updates Queue"
 * for the ticked queue rows:
 * <ul>
 * <li>1000264 Approve (was pvt_bln_ApproveCUDocument): each Submitted document in its own transaction (approve + queue row deleted)</li>
 * <li>1000221 Reject (was pvt_bln_rejectCUDocument): one transaction, status Rejected + history + queue row deleted</li>
 * <li>1000222 Allow Edit (was pvt_bln_allowEditCUDocument): one transaction, status Editing Allowed + history, the queue row is
 * unticked with status Editing Allowed</li>
 * </ul>
 * Ported for document types 9 (Name/Contacts), 10 (Reference No), 11 (Ownership), 12 (Tariff/Load), 13 (Misc), 78 (Meter Info /
 * Multiplying Factor), 129 (ED &amp; Govt), 130 (Feeder &amp; Transformer), 131 (Corporation), 139 (Meter/Service Rent) and
 * 164 (FBR Tax Exemption) (see CustomerUpdatesFilter.isPorted): if a ticked row has
 * another type, a message is shown and nothing is changed. Step 6 (New Connection): type 2 New Connection Application (Reject) and
 * type 3 Connection Activation (Approve / Reject / Allow Edit); button 1000224 Connection Activation (util.cu.nca.NcaQueue) and
 * 1000274 Re-Open Application (window 1000329 Finalized Customer Updates; Record_ID FINALIZED_BUTTONS_ID mapped to the filter id, then
 * the button state is recalculated and the tabs reloaded). Step 8: type 125 Un-Registered Consumers (Approve =
 * pbl_cls_ConnectionActivationDocument.pbl_bln_ApproveUnRegisteredConsumers after the activation's reference no check; Reject / Allow
 * Edit generic). Step 9: type 170 Occupant CNIC: as in Compiere its document is in the data entry tables (TBL_DOC_INDEX_cu_dataentry /
 * TBL_DOC_HISTORY_cu_dataentry / TBL_DOC_Entities_cu_dataentry, chosen by the queue row's UPDATETYPE 'Occupant CNIC'); Approve =
 * pbl_cls_OccupantDocument.pbl_bln_ApproveOccupantCNIC, Reject / Allow Edit generic on those tables. Supervise and Remarks are not ported.
 * <p>
 * Differences to Compiere: Record_ID (CUQUEUE_BUTTONS_ID) is mapped to the filter id; errors are raised as messages (Compiere returned
 * no text for a failed Reject); after the action the button counters are recalculated (Compiere left them as they were). Same SQL
 * otherwise, including the history user of Reject / Allow Edit (the document's last user, DOC_USR_ID_REF, as in Compiere).
 */
public class CUQueueStateManager extends SvrProcess {

	public static final int PROCESS_REJECT = 1000221;
	public static final int PROCESS_ALLOW_EDIT = 1000222;
	public static final int PROCESS_APPROVE = 1000264;

	/** Compiere lockedMsg (without the trailing new line) */
	private static final String LOCKED = "The transaction(s) cannot be approved at this time because Billing and Updation is under process";

	private String m_pvt_str_Errors = "";
	private int m_int_UsrId;
	private int m_int_recID;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		ErrorDescription.pbl_bln_PrepareErrors();
		int pid = getProcessInfo().getAD_Process_ID();
		m_int_UsrId = getAD_User_ID();
		String table = getTable_ID() > 0 ? MTable.getTableName(getCtx(), getTable_ID()) : null;
		m_int_recID = CuQueueButtons.filterId(table, getRecord_ID());
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CUQUEUE_FILTER_ID=" + m_int_recID + " user=" + m_int_UsrId);
		if (pid == NcaQueue.PROCESS_CONNECTION_ACTIVATION) { // queue button "Connection Activation": application -> window 1000287
			try {
				return NcaQueue.connectionActivation(m_int_recID, m_int_UsrId);
			} finally {
				try {
					CuQueueButtons.update(m_int_recID);
				} catch (Exception e) {
					log.log(Level.WARNING, "button counters", e);
				}
			}
		}
		if (pid == NcaQueue.PROCESS_REOPEN_APPLICATION) { // window 1000329 Finalized Customer Updates: FINALIZED_BUTTONS_ID -> filter id
			int finalizedFilterId = FinalizedButtons.filterId(table, getRecord_ID());
			try {
				return NcaQueue.reopenApplication(finalizedFilterId);
			} finally {
				try {
					FinalizedButtons.update(finalizedFilterId);
				} catch (Exception e) {
					log.log(Level.WARNING, "finalized buttons", e);
				}
				ProcessWindowRefresh.refreshAllTabs(getProcessInfo()); // Compiere: refreshWindow(1)
			}
		}
		if (pid != PROCESS_REJECT && pid != PROCESS_ALLOW_EDIT && pid != PROCESS_APPROVE)
			return CSPanelFilterButton.NOT_PORTED;

		try {
			List<int[]> rows = selectedRows();
			checkPorted(rows);
			if (PROCESS_APPROVE == pid) {
				int[] done = pvt_bln_ApproveCUDocument(rows);
				if (done[0] == 1) {
					if (!m_pvt_str_Errors.contains(LOCKED))
						m_pvt_str_Errors = "Approved successfully.";
				} else {
					m_pvt_str_Errors += "\nNot Approved successfully.";
				}
				m_pvt_str_Errors += "\n(" + done[1] + " of " + rows.size() + " approved)";
				if (done[0] != 1)
					throw new AdempiereException(m_pvt_str_Errors.trim());
			} else if (PROCESS_REJECT == pid) {
				if (!pvt_bln_rejectCUDocument(rows))
					throw new AdempiereException(m_pvt_str_Errors.isEmpty() ? "Reject not done. Nothing was changed." : m_pvt_str_Errors);
				m_pvt_str_Errors = "Rejected successfully.";
			} else {
				if (!pvt_bln_allowEditCUDocument(rows))
					throw new AdempiereException((m_pvt_str_Errors + "\nAllow Edit not done successfully.").trim());
				m_pvt_str_Errors = "Allow Edit done successfully.";
			}
			return m_pvt_str_Errors.trim();
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
			try {
				CuQueueButtons.update(m_int_recID);
			} catch (Exception e) {
				log.log(Level.WARNING, "button counters", e);
			}
			ProcessWindowRefresh.refreshAllTabs(getProcessInfo()); // Compiere: m_obj_pi.refreshWindow(1), (2), (3)
		}
	}

	/**
	 * was "select * from cuqueue where SELECTED='Y' and cuqueue_filter_id=.." : { DOC_ID, 1 = Occupant CNIC (data entry tables) else 0 } of
	 * each ticked row
	 */
	private List<int[]> selectedRows() throws Exception {
		List<int[]> rows = new ArrayList<>();
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("select DOC_ID, UPDATETYPE from cuqueue where SELECTED='Y' and cuqueue_filter_id=?", null);
			ps.setInt(1, m_int_recID);
			rs = ps.executeQuery();
			while (rs.next())
				rows.add(new int[] { rs.getInt(1), OCCUPANT_CNIC.equals(rs.getString(2)) ? 1 : 0 });
		} finally {
			DB.close(rs, ps);
		}
		return rows;
	}

	/** Compiere: UPDATETYPE 'Occupant CNIC' -&gt; the data entry tables */
	static final String OCCUPANT_CNIC = "Occupant CNIC";

	/** index table of a ticked row (Compiere str_doc_index) */
	private static String indexTable(int[] r) {
		return r[1] == 1 ? "TBL_DOC_INDEX_cu_dataentry" : "TBL_DOC_INDEX";
	}

	/** history table of a ticked row (Compiere str_DOC_HISTORY) */
	private static String historyTable(int[] r) {
		return r[1] == 1 ? "TBL_DOC_HISTORY_cu_dataentry" : "TBL_DOC_HISTORY";
	}

	/** scope of the port: the document types of CustomerUpdatesFilter.isPorted */
	private void checkPorted(List<int[]> rows) {
		Set<String> other = new LinkedHashSet<>();
		for (int[] r : rows) {
			int doct = pbl_cls_DBChecks.pbl_stc_int_getStatus(indexTable(r), "DOC_DOCT_ID_REF", "doc_id", r[0]);
			if (!CustomerUpdatesFilter.isPorted(doct) && doct != pbl_cls_OccupantDocument.DOCT_OCCUPANT_CNIC) {
				String name = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
						"select UPDATETYPE from cuqueue where doc_id=" + r[0] + " and cuqueue_filter_id=" + m_int_recID);
				other.add(name == null || name.isEmpty() ? "document " + r[0] : name);
			}
		}
		if (!other.isEmpty())
			throw new AdempiereException("These Customer Updates types are not ported to iDempiere yet. "
					+ "Untick: " + String.join(", ", other) + ". Nothing was changed.");
	}

	// ---------------------------------------------------------------- Approve (1000264)

	/**
	 * was pvt_bln_ApproveCUDocument. Each document runs in its own transaction; a document that is not Submitted is skipped. Returns {
	 * result of the last document (1 = ok, Compiere's bln_IsExecuted), number approved }.
	 */
	private int[] pvt_bln_ApproveCUDocument(List<int[]> rows) {
		int submitted = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		boolean bln_IsExecuted = false;
		int approved = 0;
		for (int[] r : rows) {
			int docId = r[0];
			Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from " + indexTable(r) + " where doc_id=" + docId);
			int doct = pbl_cls_DBChecks.getInt(idx, "DOC_DOCT_ID_REF");
			int docs = pbl_cls_DBChecks.getInt(idx, "DOC_DOCS_ID_REF");
			if (docs != submitted) {
				log.info("Approve Action is Allowed for Submitted Updates Only: " + docId);
				continue;
			}
			pbl_cls_Document thisDoc;
			String approveError;
			if (doct == CustomerUpdatesFilter.DOCT_REFERENCE_NO) {
				// Compiere: these checks end the whole Approve (return false); documents approved before stay approved
				String err = refNoChecks(docId);
				if (err != null) {
					m_pvt_str_Errors = err.startsWith("\n") ? m_pvt_str_Errors + err : err;
					return new int[] { 0, approved };
				}
				pbl_cls_ReferenceNoDocument d = new pbl_cls_ReferenceNoDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveReferenceNo(docId);
				thisDoc = d;
				approveError = d.AproveError;
			} else if (doct == CustomerUpdatesFilter.DOCT_NAME_CONTACTS) {
				pbl_cls_NameContactsDocument d = new pbl_cls_NameContactsDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveNameContacts(docId);
				thisDoc = d;
				approveError = d.AproveError;
			} else if (doct == CUNameOwnershipStateManager.DOCT_NAME_OWNERSHIP) {
				pbl_cls_NameOwnershipDocument d = new pbl_cls_NameOwnershipDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveNameOwnership(docId);
				thisDoc = d;
				approveError = d.AproveError == null || d.AproveError.isEmpty() ? d.AproveError : d.AproveError + " "; // Compiere: + " \n" for type 11
			} else if (doct == CustomerUpdatesFilter.DOCT_MULTIPLYING_FACTOR) {
				pbl_cls_MutiplyingFactorDocument d = new pbl_cls_MutiplyingFactorDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveMutiplyingFactor(docId);
				thisDoc = d;
				approveError = d.AproveError;
			} else if (doct == CustomerUpdatesFilter.DOCT_ED_GOVT) {
				pbl_cls_EdGovDocument d = new pbl_cls_EdGovDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveEdGov(docId);
				thisDoc = d;
				approveError = d.AproveError;
			} else if (doct == CustomerUpdatesFilter.DOCT_TARIFF_LOAD) {
				TariffLoadQueue.Result tl = TariffLoadQueue.approve(docId, m_int_UsrId);
				bln_IsExecuted = tl.executed;
				thisDoc = tl.doc;
				approveError = tl.approveError;
			} else if (doct == CustomerUpdatesFilter.DOCT_MISC_UPDATES) {
				pbl_cls_MiscUpdatesDocument d = new pbl_cls_MiscUpdatesDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveMiscUpdates(docId);
				thisDoc = d;
				approveError = d.AproveError;
			} else if (doct == CustomerUpdatesFilter.DOCT_CORPORATION) {
				pbl_cls_CCDocument d = new pbl_cls_CCDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveCC(docId);
				thisDoc = d;
				approveError = d.AproveError;
			} else if (doct == CustomerUpdatesFilter.DOCT_METER_SERVICE_RENT) {
				pbl_cls_MeterServiceDocument d = new pbl_cls_MeterServiceDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveMSR(docId);
				thisDoc = d;
				approveError = d.AproveError;
			} else if (doct == CustomerUpdatesFilter.DOCT_FBR) {
				pbl_cls_FBRExemptionDocument d = new pbl_cls_FBRExemptionDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveFBR_IT_Examption(docId);
				thisDoc = d;
				approveError = d.AproveError;
			} else if (doct == CustomerUpdatesFilter.DOCT_FEEDER_TRANSFORMER) {
				pbl_cls_FTDocument d = new pbl_cls_FTDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveFT(docId);
				thisDoc = d;
				approveError = d.AproveError;
			} else if (doct == ActApproveQueue.DOCT_CONNECTION_ACTIVATION) {
				// Compiere: reference no check ends the whole Approve (return false); documents approved before stay approved
				String err = ActApproveQueue.queueChecks(docId);
				if (err != null) {
					m_pvt_str_Errors += err;
					return new int[] { 0, approved };
				}
				ActApproveQueue.Result ca = ActApproveQueue.approve(docId, m_int_UsrId);
				bln_IsExecuted = ca.executed;
				thisDoc = ca.doc;
				approveError = ca.approveError;
			} else if (doct == CustomerUpdatesFilter.DOCT_UNREGISTERED) {
				// Compiere: same reference no check as the activation (ends the whole Approve), then pbl_bln_ApproveUnRegisteredConsumers
				String err = ActApproveQueue.queueChecks(docId);
				if (err != null) {
					m_pvt_str_Errors += err;
					return new int[] { 0, approved };
				}
				pbl_cls_ConnectionActivationDocument d = new pbl_cls_ConnectionActivationDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveUnRegisteredConsumers(docId);
				thisDoc = d;
				approveError = d.AproveError;
			} else if (doct == pbl_cls_OccupantDocument.DOCT_OCCUPANT_CNIC) {
				pbl_cls_OccupantDocument d = new pbl_cls_OccupantDocument(m_int_UsrId);
				bln_IsExecuted = d.pbl_bln_StartTransaction();
				if (bln_IsExecuted)
					bln_IsExecuted = d.pbl_bln_ApproveOccupantCNIC(docId);
				thisDoc = d;
				approveError = d.AproveError;
			} else {
				log.warning("Approve of document type " + doct + " is not ported, skipped: " + docId);
				continue;
			}
			if (!bln_IsExecuted && !m_pvt_str_Errors.contains(LOCKED) && approveError != null && !approveError.isEmpty())
				m_pvt_str_Errors += approveError + "\n";
			if (bln_IsExecuted)
				bln_IsExecuted = thisDoc
						.pbl_bln_AddToTransaction("delete from cuqueue where doc_id=" + docId + " and cuqueue_filter_id=" + m_int_recID);
			if (bln_IsExecuted) {
				bln_IsExecuted = thisDoc.pbl_bln_CommitTransaction();
				if (bln_IsExecuted)
					approved++;
			} else {
				thisDoc.pbl_bln_RollbackTransaction();
				log.warning("DOC Not Approved: " + docId);
			}
		}
		return new int[] { bln_IsExecuted ? 1 : 0, approved };
	}

	/**
	 * Correction of Reference No checks of the queue Approve (Compiere, doc type 10): the new reference no belongs to a customer (only
	 * when it changed; error text of the code, added to the messages) or is in an approved, not yet posted Correction of Reference No /
	 * Change of Tariff/Load (the message replaces the others). null = ok.
	 */
	private static String refNoChecks(int docId) {
		Map<String, Object> n = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_customer where UCUST_DOC_ID_REF=" + docId
				+ " AND UCUST_VERSION = (select doc_currentversion FROM tbl_doc_index WHERE doc_id = " + docId + ")");
		Map<String, Object> o = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_customer where UCUST_DOC_ID_REF=" + docId
				+ " AND UCUST_VERSION = 0");
		int b = pbl_cls_DBChecks.getInt(n, "UCUST_B_ID_REF"), ou = pbl_cls_DBChecks.getInt(n, "UCUST_OU_ID_REF"),
				cNo = pbl_cls_DBChecks.getInt(n, "UCUST_CONSUMERNO");
		if (pbl_cls_DBChecks.getInt(o, "UCUST_B_ID_REF") != b || pbl_cls_DBChecks.getInt(o, "UCUST_OU_ID_REF") != ou
				|| pbl_cls_DBChecks.getInt(o, "UCUST_CONSUMERNO") != cNo) {
			int r = CuChecks.refNoActiveInMasterData(b, ou, cNo);
			if (0 != r)
				return "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(r);
		}
		if (pbl_cls_DBChecks.pbl_stc_map_firstRow(" SELECT UCUST_B_ID_REF FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
				+ " WHERE doc_doct_id_ref in (10,12) AND doc_docs_id_ref = 10 AND doc_isposted = 0 AND UCUST_B_ID_REF = " + b
				+ " AND UCUST_OU_ID_REF = " + ou + " AND UCUST_CONSUMERNO = " + cNo + " ") != null)
			return "Reference Number Already Exists in Record to be posted at month end";
		return null;
	}

	// ---------------------------------------------------------------- Reject (1000221)

	/** was pvt_bln_rejectCUDocument: all ticked documents in one transaction */
	private boolean pvt_bln_rejectCUDocument(List<int[]> rows) {
		int rejected = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Rejected");
		int rejectedApp = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Rejected Application");
		int submitted = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		int submittedApp = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted Application");
		int rejectAction = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_actions", "doca_id", "doca_name", "Reject");
		int appType = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_types", "doct_id", "doct_name", "New Connection Application");

		pbl_cls_Document doc = new pbl_cls_Document();
		boolean ok = doc.pbl_bln_StartTransaction();
		for (int[] r : rows) {
			int docId = r[0];
			Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from " + indexTable(r) + " where doc_id=" + docId);
			int docs = pbl_cls_DBChecks.getInt(idx, "DOC_DOCS_ID_REF");
			if (docs != submitted && docs != submittedApp) {
				m_pvt_str_Errors = "Reject Action is Applicable on Submitted Updates Only (document " + docId + "). Nothing was changed.";
				doc.pbl_bln_RollbackTransaction();
				return false;
			}
			int status = pbl_cls_DBChecks.getInt(idx, "DOC_DOCT_ID_REF") == appType ? rejectedApp : rejected;
			if (ok)
				ok = doc.pbl_bln_AddToTransaction("update " + indexTable(r) + " set doc_docs_id_ref=" + status
						+ ",DOC_LASTACTION_TIMESTAMP = sysdate where doc_id=" + docId);
			if (ok)
				ok = doc.pbl_bln_AddToTransaction(history(historyTable(r), idx, docId, "Rejected", status, rejectAction));
			if (ok)
				ok = doc.pbl_bln_AddToTransaction("delete from cuqueue where doc_id=" + docId + " and cuqueue_filter_id=" + m_int_recID);
		}
		return finish(doc, ok);
	}

	// ---------------------------------------------------------------- Allow Edit (1000222)

	/** was pvt_bln_allowEditCUDocument: all ticked documents in one transaction */
	private boolean pvt_bln_allowEditCUDocument(List<int[]> rows) {
		int editingAllowed = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Editing Allowed");
		int submitted = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		int allowEditAction = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_actions", "doca_id", "doca_name", "Allow Edit");

		pbl_cls_Document doc = new pbl_cls_Document();
		boolean ok = doc.pbl_bln_StartTransaction();
		for (int[] r : rows) {
			int docId = r[0];
			Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from " + indexTable(r) + " where doc_id=" + docId);
			if (pbl_cls_DBChecks.getInt(idx, "DOC_DOCS_ID_REF") != submitted) {
				m_pvt_str_Errors = "Allow Edit Action is Applicable on Submitted Updates Only! (document " + docId + ")";
				doc.pbl_bln_RollbackTransaction();
				return false;
			}
			if (ok)
				ok = doc.pbl_bln_AddToTransaction("update " + indexTable(r) + " set doc_docs_id_ref=" + editingAllowed
						+ ",DOC_LASTACTION_TIMESTAMP = sysdate where doc_id=" + docId);
			if (ok)
				ok = doc.pbl_bln_AddToTransaction(history(historyTable(r), idx, docId, "Allow Edit", editingAllowed, allowEditAction));
			if (ok)
				ok = doc.pbl_bln_AddToTransaction("update cuqueue set SELECTED='N',STATUS='Editing Allowed'  where DOC_ID=" + docId);
		}
		return finish(doc, ok);
	}

	// ---------------------------------------------------------------- helpers

	/** TBL_DOC_HISTORY row; user / OU / version of the document row (as in Compiere) */
	private static String history(String historyTable, Map<String, Object> idx, int docId, String remarks, int status, int action) {
		return "Insert into " + historyTable + " (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,"
				+ "DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + docId + ",sysdate," + pbl_cls_DBChecks.getInt(idx, "DOC_USR_ID_REF") + ","
				+ pbl_cls_DBChecks.getInt(idx, "DOC_OU_ID_REF") + "," + pbl_cls_DBChecks.getInt(idx, "DOC_CURRENTVERSION") + ",'" + remarks + "',"
				+ status + "," + action + ")";
	}

	/** Compiere: commit when every statement worked, else rollback */
	private boolean finish(pbl_cls_Document doc, boolean ok) {
		if (ok) {
			ok = doc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = "Could not be committed. Nothing was changed.";
			return ok;
		}
		doc.pbl_bln_RollbackTransaction();
		if (m_pvt_str_Errors.isEmpty())
			m_pvt_str_Errors = "A statement failed, nothing was changed. Details are in the server log.";
		return false;
	}
}
