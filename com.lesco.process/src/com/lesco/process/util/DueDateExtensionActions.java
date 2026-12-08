package com.lesco.process.util;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

/**
 * Approve / Reject / Allow Edit of a "Due Date Extension" document from the Customer Services Queue (AD_Process 1000443 / 1000445 / 1000447).
 * Port of Compiere pbl_cls_CSStateManager_DataEntry (E:\cs): prt_int_approve (1069) + approveDueDateExtention (1590), prt_int_reject (1227)
 * + rejectDueDateExtention (1867), prt_int_allowEdit (1305) + allowEditDueDateExtention (1898), prt_int_upDateDoc, prt_int_IsDocStatusOK.
 * <p>
 * Per document ONE transaction; any error rolls the whole document back. Every method returns null when done, otherwise the error text.
 * <ul>
 * <li>Approve: status check (must be 18), lock check (TBL_LOCKING), {@code FNC_POST_DUEDATEEXTENSION(doc,user,ou)}: 1 = commit, 0 = 5093,
 * other = error code. The function does all the posting (status 10, account due date / 2nd due date offset, history, revised bill data,
 * provisional bills); it does not use CS_QUEUE, so the queue row is set to 'Approved' afterwards in the same transaction.</li>
 * <li>Allow Edit: {@link DocStatusChange} status 7 / action 9; document version 9 gives 5009.</li>
 * <li>Reject: {@link DocStatusChange} status 9 / action 8. Compiere also ran "update CS_DUEDATEEXT/CS_DDE_Button ... where CS_PANELFILTER_ID =
 * recID" with recID = the CS_QUEUEFILTER_ID, which matches no form row: not ported. No remarks form (as for CP-52 / Withdrawal).</li>
 * </ul>
 */
public final class DueDateExtensionActions {

	private static final CLogger log = CLogger.getCLogger(DueDateExtensionActions.class);

	public static final String APPROVED_OK = "Approved successfully";
	public static final String ALLOW_EDIT_OK = "Editing allowed successfully";
	public static final String REJECT_OK = "Rejected successfully";

	private static final int DOCS_SUBMITTED = 18;
	private static final int MAX_VERSION = 9;
	private static final String FUNCTION = "FNC_POST_DUEDATEEXTENSION";

	/** texts of E:\cs\ErrorDescription.java for the codes reachable here (incl. the codes the function returns) */
	private static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5000, "Extended Date Must be greater than Due date.");
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5009, "This Document enough time updated no more Updation Allowed.");
		ERRORS.put(5010, "Customer Record Not Found.");
		ERRORS.put(5065, "Invalid Document Status. Document Must be in Submited Status.");
		ERRORS.put(5093, "The Record cannot be Approved !");
		ERRORS.put(5566, "Invalid Transaction Status.");
	}

	private DueDateExtensionActions() {
	}

	/** CS_QUEUE.UPDATETYPE of a Due Date Extension document */
	public static boolean isDde(String type) {
		return type != null && DueDateExtension.DOC_TYPE.equalsIgnoreCase(type.trim());
	}

	// ------------------------------------------------------------------ Approve

	public static String approve(int docId, int userId) {
		// prt_int_IsDocStatusOK(doc, 10): a missing TBL_DOC_INDEX row passes (the function then decides), as in Compiere
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		if (BillInstalmentApprove.isLocked(docId))
			return BillInstalmentApprove.LOCKED;
		int ouId = BillInstalment.officeOf(userId); // Compiere: TBL_USERS.UUSR_OU_ID_REF, 0 when not found

		String trxName = Trx.createTrxName("DDEApprove");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			log.info(FUNCTION + " called with doc=" + docId + " user=" + userId + " Ou_id=" + ouId);
			String ret = callFunction(trx, docId, userId, ouId);
			int code;
			try {
				code = Integer.parseInt(ret == null ? "" : ret.trim());
			} catch (NumberFormatException e) {
				trx.rollback();
				return FUNCTION + " returned '" + ret + "' (not a number). Nothing was changed.";
			}
			if (code == 1) {
				DB.executeUpdateEx("UPDATE CS_QUEUE SET STATUS='Approved', SELECTED='N' WHERE DOC_ID=?", new Object[] { docId }, trxName);
				try {
					trx.commit(true);
				} catch (SQLException e) {
					log.log(Level.SEVERE, "commit of document " + docId, e);
					trx.rollback();
					return text(5004);
				}
				log.info("Due Date Extension document " + docId + " approved by user " + userId + " (Ou_id " + ouId + ")");
				return null;
			}
			trx.rollback();
			return text(code == 0 ? 5093 : code);
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, "Approve of due date extension document " + docId, e);
			// the Oracle text (ORA-nnnnn ...) is shown as it is
			return "Database error, nothing was changed: " + e.getMessage();
		} finally {
			trx.close();
		}
	}

	/** { ? = call FNC_POST_DUEDATEEXTENSION(doc,user,ou) } on the transaction connection; output read as text (Compiere ReturnString3) */
	private static String callFunction(Trx trx, int docId, int userId, int ouId) throws SQLException {
		Connection conn = trx.getConnection();
		CallableStatement cs = null;
		try {
			cs = conn.prepareCall("{ ? = call " + FUNCTION + "(?,?,?) }");
			cs.registerOutParameter(1, Types.VARCHAR);
			cs.setInt(2, docId);
			cs.setInt(3, userId);
			cs.setInt(4, ouId);
			cs.execute();
			return cs.getString(1);
		} finally {
			DB.close(cs);
		}
	}

	// ------------------------------------------------------------------ Allow Edit / Reject

	public static String allowEdit(int docId, int userId) {
		return changeStatus(docId, userId, DocStatusChange.DOCS_EDITING_ALLOWED, DocStatusChange.DOCA_ALLOW_EDIT, "Editing Allowed", true);
	}

	public static String reject(int docId, int userId) {
		return changeStatus(docId, userId, DocStatusChange.DOCS_REJECTED, DocStatusChange.DOCA_REJECT, "Rejected", false);
	}

	/** prt_int_IsDocStatusOK + allowEditDueDateExtention version check + prt_int_upDateDoc + the CS_QUEUE update, one transaction */
	private static String changeStatus(int docId, int userId, int newStatus, int action, String queueStatus, boolean checkVersion) {
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		// allowEditDueDateExtention: version 9 = updated enough times
		if (checkVersion && DB.getSQLValue(null, "SELECT DOC_CURRENTVERSION FROM tbl_doc_index WHERE doc_id=?", docId) == MAX_VERSION)
			return text(5009);
		// prt_int_upDateDoc: customer must exist in TBL_DOC_ENTITIES
		if (DB.getSQLValueEx(null, "SELECT COUNT(*) FROM tbl_doc_entities WHERE doce_doc_id_ref=?", docId) < 1)
			return text(5010);

		String trxName = Trx.createTrxName("DDEStatus");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			// Compiere quirk kept: with no TBL_DOC_INDEX row nothing is updated and the call still succeeds
			if (status != null)
				DocStatusChange.apply(docId, userId, newStatus, action, trxName);
			DB.executeUpdateEx("UPDATE CS_QUEUE SET STATUS=?, SELECTED='N' WHERE DOC_ID=?", new Object[] { queueStatus, docId }, trxName);
			try {
				trx.commit(true);
			} catch (SQLException e) {
				log.log(Level.SEVERE, "commit of document " + docId, e);
				trx.rollback();
				return text(5004);
			}
			log.info("Due Date Extension document " + docId + " set to " + queueStatus + " by user " + userId);
			return null;
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, queueStatus + " of due date extension document " + docId, e);
			return "Database error, nothing was changed: " + e.getMessage();
		} finally {
			trx.close();
		}
	}

	/** "Error Code(n): text" (pbl_str_PrintError) */
	private static String text(int code) {
		String t = ERRORS.get(code);
		return "Error Code(" + code + "): " + (t == null ? "(no description)" : t);
	}
}
