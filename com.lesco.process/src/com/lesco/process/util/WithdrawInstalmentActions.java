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
 * Approve / Reject / Allow Edit of a "Withdrawal of Instalment" document, for the Customer Services Queue (AD_Process 1000443 / 1000445 /
 * 1000447) and for the window "Withdraw Installment" (1000481 / 1000483 / 1000485). Port of Compiere
 * pbl_cls_CSStateManager_DataEntry prt_int_approve / prt_int_reject / prt_int_allowEdit with approveWBI 3606, rejectWBI, allowEditWBI,
 * prt_int_upDateDoc, prt_int_IsDocStatusOK.
 * <p>
 * Per document ONE transaction; any error rolls the whole document back. Every method returns null when done, otherwise the error text.
 * <ul>
 * <li>Approve: status check (must be 18), lock check, {@code FNC_POST_WD_OF_BILLINSTALLMENT(doc,user,ou)} (result 1 = commit, 0 = 5093,
 * other = error code), CS_QUEUE update. The function reads {@code CS_Queue WHERE SELECTED='Y' AND DOC_ID=doc} for the customer, so the
 * function is called BEFORE the CS_QUEUE row is set to 'N'. For the window (Compiere used the Java withdrawal of pbl_cls_CSStateManager there,
 * not the function) the row is marked SELECTED='Y' inside the same transaction first, so the function finds the customer.</li>
 * <li>Allow Edit: {@link DocStatusChange} status 7 / action 9; document version 9 gives 5009.</li>
 * <li>Reject: {@link DocStatusChange} status 9 / action 8. No remarks form (as for CP-52).</li>
 * </ul>
 */
public final class WithdrawInstalmentActions {

	private static final CLogger log = CLogger.getCLogger(WithdrawInstalmentActions.class);

	public static final String APPROVED_OK = "Approved successfully";
	public static final String ALLOW_EDIT_OK = "Editing allowed successfully";
	public static final String REJECT_OK = "Rejected successfully";

	private static final int DOCS_SUBMITTED = 18;
	private static final int MAX_VERSION = 9;
	private static final String FUNCTION = "FNC_POST_WD_OF_BILLINSTALLMENT";

	/** texts of E:\cs ErrorDescription.java */
	private static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5007, "No Data Change Found.");
		ERRORS.put(5009, "This Document enough time updated no more Updation Allowed.");
		ERRORS.put(5010, "Customer Record Not Found.");
		ERRORS.put(5011, "No. Record Exsisted.");
		ERRORS.put(5036, "Invalid record.");
		ERRORS.put(5065, "Invalid Document Status. Document Must be in Submited Status.");
		ERRORS.put(5085, "Remaining Installments are less than the instalments being withdrawn");
		ERRORS.put(5093, "The Record cannot be Approved !");
		ERRORS.put(5566, "Invalid Transaction Status.");
		ERRORS.put(5567, "Customer Account Unpaiddebt Already Exists.");
		ERRORS.put(5572, "Billing of this customer is under process so wait for bill posting of this cusotmer. ");
	}

	private WithdrawInstalmentActions() {
	}

	public static boolean isWithdrawal(String type) {
		return type != null && WithdrawInstalment.DOC_TYPE.equalsIgnoreCase(type.trim());
	}

	/** DOC_ID of the form of the window (CS_WITHDRAWINSTALMENT row of the panel id); 0 when there is none (Compiere: 0) */
	public static int docOfForm(int panelFilterId) {
		return Math.max(0, DB.getSQLValue(null, "SELECT DOC_ID FROM CS_WITHDRAWINSTALMENT WHERE CS_PANELFILTER_ID=?", panelFilterId));
	}

	// ------------------------------------------------------------------ Approve

	/** @param fromWindow true for the window button 1000481 (see class comment) */
	public static String approve(int docId, int userId, boolean fromWindow) {
		// prt_int_IsDocStatusOK(doc, 10): a missing TBL_DOC_INDEX row passes (the function then decides), as in Compiere
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		if (BillInstalmentApprove.isLocked(docId))
			return BillInstalmentApprove.LOCKED;
		int ouId = BillInstalment.officeOf(userId);

		String trxName = Trx.createTrxName("WBIApprove");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			if (fromWindow)
				DB.executeUpdateEx("UPDATE CS_QUEUE SET SELECTED='Y' WHERE DOC_ID=?", new Object[] { docId }, trxName);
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
				log.info("Withdrawal of Instalment document " + docId + " approved by user " + userId + " (Ou_id " + ouId + ")");
				return null;
			}
			trx.rollback();
			return text(code == 0 ? 5093 : code);
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, "Approve of withdrawal document " + docId, e);
			return "Database error, nothing was changed: " + e.getMessage();
		} finally {
			trx.close();
		}
	}

	/** { ? = call FNC_POST_WD_OF_BILLINSTALLMENT(doc,user,ou) } on the transaction connection; output read as text (Compiere ReturnString) */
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

	/** prt_int_IsDocStatusOK + allowEditWBI version check + prt_int_upDateDoc + the CS_QUEUE update, one transaction */
	private static String changeStatus(int docId, int userId, int newStatus, int action, String queueStatus, boolean checkVersion) {
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		// allowEditWBI: version 9 = updated enough times
		if (checkVersion && DB.getSQLValue(null, "SELECT DOC_CURRENTVERSION FROM tbl_doc_index WHERE doc_id=?", docId) == MAX_VERSION)
			return text(5009);
		// prt_int_upDateDoc: customer must exist in TBL_DOC_ENTITIES
		if (DB.getSQLValueEx(null, "SELECT COUNT(*) FROM tbl_doc_entities WHERE doce_doc_id_ref=?", docId) < 1)
			return text(5010);

		String trxName = Trx.createTrxName("WBIStatus");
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
			log.info("Withdrawal of Instalment document " + docId + " set to " + queueStatus + " by user " + userId);
			return null;
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, queueStatus + " of withdrawal document " + docId, e);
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
