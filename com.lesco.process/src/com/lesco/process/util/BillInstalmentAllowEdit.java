package com.lesco.process.util;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

import com.lesco.process.util.BillInstalmentApprove.Result;
import com.lesco.process.util.BillInstalmentApprove.Row;

/**
 * Customer Services Queue, button Allow Edit (AD_Process 1000447), Bill Instalment. Port of Compiere
 * pbl_cls_CSStateManager_DataEntry (E:\cs) queue branch 860-870, prt_int_allowEdit 1305, allowEditBI 3415,
 * prt_int_upDateDoc 6311, prt_int_IsDocStatusOK 7570 and pbl_cls_CSDocument.pbl_int_UpdateDoc 397-499.
 * <p>
 * No DB function is called and no billing / account / instalment table is written. Per document ONE transaction:
 * TBL_DOC_INDEX update, TBL_EOPS_RESPONSE_STATUS update, TBL_DOC_HISTORY insert, CS_QUEUE update. Any error rolls the
 * whole document back. Unlike Approve there is no TBL_LOCKING check (Compiere has none for Allow Edit).
 * {@link Result#approved} counts the documents set to "Editing Allowed".
 */
public final class BillInstalmentAllowEdit {

	private static final CLogger log = CLogger.getCLogger(BillInstalmentAllowEdit.class);

	public static final int PROCESS_ID = 1000447;
	public static final String SUCCESS = "Editing allowed successfully";

	private static final int DOCS_SUBMITTED = 18;
	private static final int DOCS_EDITING_ALLOWED = 7;
	private static final int DOCA_ALLOW_EDIT = 9;
	private static final int MAX_VERSION = 9;

	/** texts of E:\cs ErrorDescription.java */
	private static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5009, "This Document enough time updated no more Updation Allowed.");
		ERRORS.put(5010, "Customer Record Not Found.");
		ERRORS.put(5065, "Invalid Document Status. Document Must be in Submited Status.");
	}

	private BillInstalmentAllowEdit() {
	}

	/** allow edit for every row; a single document never throws (its line says what happened) */
	public static Result allowEdit(List<Row> rows, int userId) {
		Result r = new Result();
		for (Row row : rows) {
			String type = row.type == null ? "" : row.type.trim();
			if (com.lesco.process.util.cs.Cp52QueueActions.isCp52(type)) {
				// CP-52: *_DATAENTRY tables, see Cp52QueueActions
				String error = com.lesco.process.util.cs.Cp52QueueActions.allowEdit(row.docId, userId);
				if (error == null) {
					r.approved++;
					r.lines.add("Doc " + row.docId + ": " + com.lesco.process.util.cs.Cp52QueueActions.ALLOW_EDIT_OK);
				} else {
					r.failed++;
					r.lines.add("Doc " + row.docId + ": " + error);
				}
				continue;
			}
			if (WithdrawInstalmentActions.isWithdrawal(type)) {
				// Withdrawal of Instalment: generic status change, see WithdrawInstalmentActions
				String error = WithdrawInstalmentActions.allowEdit(row.docId, userId);
				if (error == null) {
					r.approved++;
					r.lines.add("Doc " + row.docId + ": " + WithdrawInstalmentActions.ALLOW_EDIT_OK);
				} else {
					r.failed++;
					r.lines.add("Doc " + row.docId + ": " + error);
				}
				continue;
			}
			if (PtvFeeAdjustment.isPtv(type)) {
				// PTV Fee Adjustment: generic status change, see PtvFeeAdjustmentActions
				String error = PtvFeeAdjustmentActions.allowEdit(row.docId, userId);
				if (error == null) {
					r.approved++;
					r.lines.add("Doc " + row.docId + ": " + PtvFeeAdjustmentActions.ALLOW_EDIT_OK);
				} else {
					r.failed++;
					r.lines.add("Doc " + row.docId + ": " + error);
				}
				continue;
			}
			if (ChangeMdiHistory.isCmh(type) || WithdrawLps.isWlps(type)) {
				// Change MDI History / Withdraw LPS: generic status change, see ChangeMdiHistoryActions / WithdrawLpsActions
				String error = ChangeMdiHistory.isCmh(type) ? ChangeMdiHistoryActions.allowEdit(row.docId, userId)
						: WithdrawLpsActions.allowEdit(row.docId, userId);
				if (error == null) {
					r.approved++;
					r.lines.add("Doc " + row.docId + ": " + ChangeMdiHistoryActions.ALLOW_EDIT_OK);
				} else {
					r.failed++;
					r.lines.add("Doc " + row.docId + ": " + error);
				}
				continue;
			}
			if (WapdaEmpFreeSupply.isWefs(type)) {
				// WAPDA Employee Free Supply: generic status change, see WapdaEmpFreeSupplyActions
				String error = WapdaEmpFreeSupplyActions.allowEdit(row.docId, userId);
				if (error == null) {
					r.approved++;
					r.lines.add("Doc " + row.docId + ": " + WapdaEmpFreeSupplyActions.ALLOW_EDIT_OK);
				} else {
					r.failed++;
					r.lines.add("Doc " + row.docId + ": " + error);
				}
				continue;
			}
			if (DueDateExtensionActions.isDde(type)) {
				// Due Date Extension: generic status change, see DueDateExtensionActions
				String error = DueDateExtensionActions.allowEdit(row.docId, userId);
				if (error == null) {
					r.approved++;
					r.lines.add("Doc " + row.docId + ": " + DueDateExtensionActions.ALLOW_EDIT_OK);
				} else {
					r.failed++;
					r.lines.add("Doc " + row.docId + ": " + error);
				}
				continue;
			}
			if (!BillInstalment.DOC_TYPE.equalsIgnoreCase(type)) {
				r.failed++;
				r.lines.add("Doc " + row.docId + ": Allow Edit for " + (type.isEmpty() ? "this transaction type" : type)
						+ " is not yet ported to iDempiere");
				continue;
			}
			String error = allowEditOne(row.docId, userId);
			if (error == null) {
				r.approved++;
				r.lines.add("Doc " + row.docId + ": " + SUCCESS);
			} else {
				r.failed++;
				r.lines.add("Doc " + row.docId + ": " + error);
			}
		}
		return r;
	}

	/** @return null when allowed, otherwise the error text (nothing of the document stays written) */
	private static String allowEditOne(int docId, int userId) {
		// prt_int_IsDocStatusOK(doc, 7): a missing TBL_DOC_INDEX row passes, as in Compiere
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		// allowEditBI: version 9 = updated enough times
		if (DB.getSQLValue(null, "SELECT DOC_CURRENTVERSION FROM tbl_doc_index WHERE doc_id=?", docId) == MAX_VERSION)
			return text(5009);
		// prt_int_upDateDoc: customer must exist in TBL_DOC_ENTITIES
		if (DB.getSQLValueEx(null, "SELECT COUNT(*) FROM tbl_doc_entities WHERE doce_doc_id_ref=?", docId) < 1)
			return text(5010);

		String trxName = Trx.createTrxName("BIAllowEdit");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			// Compiere quirk kept: with no TBL_DOC_INDEX row nothing is updated and the call still succeeds
			if (status != null)
				updateDoc(docId, userId, trxName);
			DB.executeUpdateEx("UPDATE CS_QUEUE SET STATUS='Editing Allowed', SELECTED='N' WHERE DOC_ID=?", new Object[] { docId },
					trxName);
			try {
				trx.commit(true);
			} catch (SQLException e) {
				log.log(Level.SEVERE, "commit of document " + docId, e);
				trx.rollback();
				return text(5004);
			}
			log.info("Bill Instalment document " + docId + " set to Editing Allowed by user " + userId);
			return null;
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, "Allow Edit of document " + docId, e);
			// the Oracle text (ORA-nnnnn ...) is shown as it is, so the table involved can be seen
			return "Database error, nothing was changed: " + e.getMessage();
		} finally {
			trx.close();
		}
	}

	public static final String REJECT_OK = "Rejected successfully";

	/**
	 * Customer Services Queue, button Reject (AD_Process 1000445), Bill Instalment. Port of Compiere pbl_cls_CSStateManager_DataEntry
	 * queue branch 835-858, prt_int_reject 1227 (prt_int_IsDocStatusOK_New: must be 18, else 5065), rejectBI 3385 (only
	 * prt_int_upDateDoc(doc, "Rejected"); its CS_BILLINSTALMENT / CS_BI_Button updates are commented out in Compiere) and prt_int_upDateDoc
	 * 6311 (5010 without TBL_DOC_ENTITIES row, 5065 when not 18). No billing / account / instalment table is written.
	 * One transaction: {@link DocStatusChange} status 9 / action 8 + CS_QUEUE 'Rejected'. Compiere then opened the remarks form (window
	 * 1000777, pbl_cls_viewsRemarks.LoadRemarksForm): not ported, the same as for the other transaction types.
	 * @return null when rejected, otherwise the error text (nothing of the document stays written)
	 */
	public static String reject(int docId, int userId) {
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		if (DB.getSQLValueEx(null, "SELECT COUNT(*) FROM tbl_doc_entities WHERE doce_doc_id_ref=?", docId) < 1)
			return text(5010);

		String trxName = Trx.createTrxName("BIReject");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			// Compiere quirk kept: with no TBL_DOC_INDEX row nothing is updated and the call still succeeds
			if (status != null)
				DocStatusChange.apply(docId, userId, DocStatusChange.DOCS_REJECTED, DocStatusChange.DOCA_REJECT, trxName);
			DB.executeUpdateEx("UPDATE CS_QUEUE SET STATUS='Rejected', SELECTED='N' WHERE DOC_ID=?", new Object[] { docId }, trxName);
			try {
				trx.commit(true);
			} catch (SQLException e) {
				log.log(Level.SEVERE, "commit of document " + docId, e);
				trx.rollback();
				return text(5004);
			}
			log.info("Bill Instalment document " + docId + " rejected by user " + userId);
			return null;
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, "Reject of document " + docId, e);
			return "Database error, nothing was changed: " + e.getMessage();
		} finally {
			trx.close();
		}
	}

	/** pbl_int_UpdateDoc for "Editing Allowed" */
	private static void updateDoc(int docId, int userId, String trxName) {
		// OU of the last Submit of this document (Compiere: first row, version descending; failure there = 5004 + rollback)
		List<Object> ouRow = DB.getSQLValueObjectsEx(trxName, "SELECT ou FROM (SELECT DocH_ou_id_ref ou FROM tbl_Doc_History "
				+ "WHERE doch_docs_id_ref=? AND doch_doc_id_ref=? ORDER BY docH_Version DESC) WHERE ROWNUM=1",
				DOCS_SUBMITTED, docId);
		int ouId = 0;
		if (ouRow != null && !ouRow.isEmpty()) {
			if (!(ouRow.get(0) instanceof Number))
				throw new IllegalStateException(text(5004) + " (no OU in the Submitted history row of document " + docId + ")");
			ouId = ((Number) ouRow.get(0)).intValue();
		}

		DB.executeUpdateEx("UPDATE Tbl_Doc_Index SET Doc_Usr_Id_ref=?, doc_docS_Id_ref=?, doc_ExecutionDate=SYSDATE, "
				+ "doc_ou_id_ref=?, Doc_isPosted=0 WHERE Doc_id=?", new Object[] { userId, DOCS_EDITING_ALLOWED, ouId, docId }, trxName);
		DB.executeUpdateEx("UPDATE TBL_EOPS_RESPONSE_STATUS SET STATUS='Rejected', UPDATED_DATE=SYSDATE WHERE Doc_Id_Ref=?",
				new Object[] { docId }, trxName);
		int version = DB.getSQLValue(trxName, "SELECT NVL(MAX(DocH_Version),0) FROM tbl_Doc_History WHERE docH_doc_id_ref=?", docId);
		DB.executeUpdateEx("INSERT INTO Tbl_Doc_History(DocH_Doc_ID_Ref,DocH_TimeStamp,DocH_DocS_id_ref,DocH_ou_id_ref,"
				+ "DocH_Usr_Id_ref,DocH_DocA_Id_ref,DocH_Version,DocH_Remarks) VALUES(?,SYSDATE,?,?,?,?,?,' ')",
				new Object[] { docId, DOCS_EDITING_ALLOWED, ouId, userId, DOCA_ALLOW_EDIT, Math.max(version, 0) }, trxName);
	}

	/** "Error Code(n): text" (pbl_str_PrintError) */
	private static String text(int code) {
		String t = ERRORS.get(code);
		return "Error Code(" + code + "): " + (t == null ? "(no description)" : t);
	}
}
