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
 * Approve / Reject / Allow Edit of a "Change MDI History" document from the Customer Services Queue (AD_Process 1000443 / 1000445 / 1000447).
 * Port of Compiere pbl_cls_CSStateManager_DataEntry (E:\cs): prt_int_approve (1069) + approveCMH (2900), prt_int_reject + rejectCMH (6057),
 * prt_int_allowEdit + allowEditCMH (6073). Same pattern as {@link DueDateExtensionActions}: one transaction per document, null = done.
 * <ul>
 * <li>Approve: status must be 18 (5065), lock check (TBL_LOCKING), {@code FNC_MDI_CORRECTION_HIS_POST(doc,user,ou)}: "1" = commit,
 * "0" = 5093, other = that error code. The function does the posting; the queue row is set to 'Approved' in the same transaction.
 * NOTE: the function is INVALID on the test copy (30 Nov 2026) until the DBA recompiles it - the error is then shown.</li>
 * <li>Allow Edit: {@link DocStatusChange} 7 / action 9, version 9 gives 5009. Reject: {@link DocStatusChange} 9 / action 8.</li>
 * </ul>
 */
public final class ChangeMdiHistoryActions {

	private static final CLogger log = CLogger.getCLogger(ChangeMdiHistoryActions.class);

	public static final String APPROVED_OK = "Approved successfully";
	public static final String ALLOW_EDIT_OK = "Editing allowed successfully";
	public static final String REJECT_OK = "Rejected successfully";

	private static final int DOCS_SUBMITTED = 18;
	private static final int MAX_VERSION = 9;
	private static final String FUNCTION = "FNC_MDI_CORRECTION_HIS_POST";

	private static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5009, "This Document enough time updated no more Updation Allowed.");
		ERRORS.put(5010, "Customer Record Not Found.");
		ERRORS.put(5065, "Invalid Document Status. Document Must be in Submited Status.");
		ERRORS.put(5093, "The Record cannot be Approved !");
	}

	private ChangeMdiHistoryActions() {
	}

	public static String approve(int docId, int userId) {
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		if (BillInstalmentApprove.isLocked(docId))
			return BillInstalmentApprove.LOCKED;
		int ouId = BillInstalment.officeOf(userId); // Compiere: TBL_USERS.UUSR_OU_ID_REF, 0 when not found

		String trxName = Trx.createTrxName("CMHApprove");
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
				log.info(ChangeMdiHistory.DOC_TYPE + " document " + docId + " approved by user " + userId + " (Ou_id " + ouId + ")");
				return null;
			}
			trx.rollback();
			return text(code == 0 ? 5093 : code);
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, "Approve of change MDI history document " + docId, e);
			return "Database error, nothing was changed: " + e.getMessage();
		} finally {
			trx.close();
		}
	}

	/** { ? = call FNC_MDI_CORRECTION_HIS_POST(doc,user,ou) } on the transaction connection (Compiere ReturnString3) */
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

	public static String allowEdit(int docId, int userId) {
		return changeStatus(docId, userId, DocStatusChange.DOCS_EDITING_ALLOWED, DocStatusChange.DOCA_ALLOW_EDIT, "Editing Allowed", true);
	}

	public static String reject(int docId, int userId) {
		return changeStatus(docId, userId, DocStatusChange.DOCS_REJECTED, DocStatusChange.DOCA_REJECT, "Rejected", false);
	}

	private static String changeStatus(int docId, int userId, int newStatus, int action, String queueStatus, boolean checkVersion) {
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		if (checkVersion && DB.getSQLValue(null, "SELECT DOC_CURRENTVERSION FROM tbl_doc_index WHERE doc_id=?", docId) == MAX_VERSION)
			return text(5009);
		if (DB.getSQLValueEx(null, "SELECT COUNT(*) FROM tbl_doc_entities WHERE doce_doc_id_ref=?", docId) < 1)
			return text(5010);

		String trxName = Trx.createTrxName("CMHStatus");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			if (status != null) // Compiere quirk kept: no TBL_DOC_INDEX row -> nothing updated, still "done"
				DocStatusChange.apply(docId, userId, newStatus, action, trxName);
			DB.executeUpdateEx("UPDATE CS_QUEUE SET STATUS=?, SELECTED='N' WHERE DOC_ID=?", new Object[] { queueStatus, docId }, trxName);
			try {
				trx.commit(true);
			} catch (SQLException e) {
				log.log(Level.SEVERE, "commit of document " + docId, e);
				trx.rollback();
				return text(5004);
			}
			log.info(ChangeMdiHistory.DOC_TYPE + " document " + docId + " set to " + queueStatus + " by user " + userId);
			return null;
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, queueStatus + " of change MDI history document " + docId, e);
			return "Database error, nothing was changed: " + e.getMessage();
		} finally {
			trx.close();
		}
	}

	private static String text(int code) {
		String t = ERRORS.get(code);
		return "Error Code(" + code + "): " + (t == null ? "(no description)" : t);
	}
}
