package com.lesco.process.util;

import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

/**
 * Reject / Allow Edit of a "PTV Fee Adjustment" document from the Customer Services Queue (AD_Process 1000445 / 1000447).
 * Port of Compiere pbl_cls_CSStateManager_DataEntry prt_int_reject / prt_int_allowEdit with rejectFTVFeeAdj / allowEditFTVFeeAdj
 * (prt_int_upDateDoc, prt_int_IsDocStatusOK). One transaction per document; every method returns null when done, otherwise the error text.
 * <ul>
 * <li>Allow Edit: status must be 18, version 9 gives 5009, {@link DocStatusChange} status 7 / action 9.</li>
 * <li>Reject: status must be 18, {@link DocStatusChange} status 9 / action 8. No remarks form (as CP-52 / DDE / Withdrawal).</li>
 * </ul>
 * Queue Approve (approvePTVFeeAdj: billing check 5528, "PTV Fee" bill component through cls_ComponentWriter, TV sets) is NOT ported yet.
 */
public final class PtvFeeAdjustmentActions {

	private static final CLogger log = CLogger.getCLogger(PtvFeeAdjustmentActions.class);

	public static final String ALLOW_EDIT_OK = "Editing allowed successfully";
	public static final String REJECT_OK = "Rejected successfully";

	private static final int DOCS_SUBMITTED = 18;
	private static final int MAX_VERSION = 9;

	private static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5009, "This Document enough time updated no more Updation Allowed.");
		ERRORS.put(5010, "Customer Record Not Found.");
		ERRORS.put(5065, "Invalid Document Status. Document Must be in Submited Status.");
	}

	private PtvFeeAdjustmentActions() {
	}

	public static String allowEdit(int docId, int userId) {
		return changeStatus(docId, userId, DocStatusChange.DOCS_EDITING_ALLOWED, DocStatusChange.DOCA_ALLOW_EDIT, "Editing Allowed", true);
	}

	public static String reject(int docId, int userId) {
		return changeStatus(docId, userId, DocStatusChange.DOCS_REJECTED, DocStatusChange.DOCA_REJECT, "Rejected", false);
	}

	/** prt_int_IsDocStatusOK + version check (allow edit) + prt_int_upDateDoc + the CS_QUEUE update, one transaction */
	private static String changeStatus(int docId, int userId, int newStatus, int action, String queueStatus, boolean checkVersion) {
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		if (checkVersion && DB.getSQLValue(null, "SELECT DOC_CURRENTVERSION FROM tbl_doc_index WHERE doc_id=?", docId) == MAX_VERSION)
			return text(5009);
		if (DB.getSQLValueEx(null, "SELECT COUNT(*) FROM tbl_doc_entities WHERE doce_doc_id_ref=?", docId) < 1)
			return text(5010);

		String trxName = Trx.createTrxName("PTVStatus");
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
			log.info("PTV Fee Adjustment document " + docId + " set to " + queueStatus + " by user " + userId);
			return null;
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, queueStatus + " of PTV fee adjustment document " + docId, e);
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
