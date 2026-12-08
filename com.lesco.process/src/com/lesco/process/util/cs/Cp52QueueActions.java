package com.lesco.process.util.cs;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

import com.lesco.process.util.BillInstalmentApprove;

/**
 * Customer Services Queue buttons Approve (1000443), Reject (1000445), Allow Edit (1000447) for UPDATETYPE 'CP-52' (doc type 84).
 * Port of Compiere pbl_cls_CSStateManager_DataEntry (E:\cs): prt_int_approve 1069, approveCP_52 1176, prt_int_reject 1227,
 * prt_int_allowEdit 1305, prt_int_upDateDoc_CP52 6258, prt_int_IsDocStatusOK(_CP52) 7505/7570 and
 * pbl_cls_CSDocument.pbl_int_UpdateDoc_CP52 270-395.
 * <p>
 * All CP-52 tables are the *_DATAENTRY copies. Per document ONE transaction; any error rolls the whole document back
 * (the swallowed exceptions of Compiere are NOT copied). CS_QUEUE is updated inside the same transaction.
 */
public final class Cp52QueueActions {

	private static final CLogger log = CLogger.getCLogger(Cp52QueueActions.class);

	public static final String TYPE = "CP-52";
	public static final String APPROVED_OK = "Approved successfully";
	public static final String ALLOW_EDIT_OK = "Editing allowed successfully";
	public static final String REJECT_OK = "Rejected successfully";

	private static final int DOCS_SUBMITTED = 18;
	private static final int DOCS_EDITING_ALLOWED = 7;
	private static final int DOCS_REJECTED = 9;
	private static final int DOCA_ALLOW_EDIT = 9;
	private static final int DOCA_REJECT = 8;

	private Cp52QueueActions() {
	}

	public static boolean isCp52(String type) {
		return type != null && TYPE.equalsIgnoreCase(type.trim());
	}

	/** @return null when done, otherwise the error text (nothing of the document stays written) */
	public static String allowEdit(int docId, int userId) {
		// prt_int_IsDocStatusOK(doc, 7): reads the live TBL_DOC_INDEX (a CP-52 doc is not there -> passes), as in Compiere
		String live = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (live != null && !live.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		return changeStatus(docId, userId, DOCS_EDITING_ALLOWED, DOCA_ALLOW_EDIT, "Editing Allowed", "set to Editing Allowed");
	}

	/** @return null when done, otherwise the error text */
	public static String reject(int docId, int userId) {
		return changeStatus(docId, userId, DOCS_REJECTED, DOCA_REJECT, "Rejected", "rejected");
	}

	/** prt_int_IsDocStatusOK_CP52 + prt_int_upDateDoc_CP52 + CSDocument.pbl_int_UpdateDoc_CP52 + the CS_QUEUE update */
	private static String changeStatus(int docId, int userId, int newStatus, int action, String queueStatus, String logText) {
		// prt_int_IsDocStatusOK_CP52: row exists -> must be Submitted
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM TBL_DOC_INDEX_DATAENTRY WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		// prt_int_upDateDoc_CP52: customer of the document
		if (DB.getSQLValueEx(null, "SELECT COUNT(*) FROM TBL_DOC_ENTITIES_DATAENTRY WHERE doce_doc_id_ref=?", docId) < 1)
			return text(5010);
		if (status == null) {
			// Compiere updated nothing here and still reported success; the queue row would then say "Rejected"/"Editing Allowed"
			// for a document that was not touched. Not copied: reported as an error.
			return text(5065) + " (no TBL_DOC_INDEX_DATAENTRY row for document " + docId + ")";
		}

		String trxName = Trx.createTrxName("CP52Queue");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			updateDoc(docId, userId, newStatus, action, trxName);
			DB.executeUpdateEx("UPDATE CS_QUEUE SET STATUS=?, SELECTED='N' WHERE DOC_ID=?", new Object[] { queueStatus, docId }, trxName);
			try {
				trx.commit(true);
			} catch (SQLException e) {
				log.log(Level.SEVERE, "commit of document " + docId, e);
				trx.rollback();
				return text(5004);
			}
			log.info("CP-52 document " + docId + " " + logText + " by user " + userId);
			return null;
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, "CP-52 " + queueStatus + " of document " + docId, e);
			return "Database error, nothing was changed: " + e.getMessage();
		} finally {
			trx.close();
		}
	}

	/** ported from decompiled Compiere.jar: pbl_cls_CSDocument.pbl_int_UpdateDoc_CP52 (Allow Edit / Reject branch) */
	private static void updateDoc(int docId, int userId, int newStatus, int action, String trxName) {
		// OU of the last Submit (status 18) of the document
		List<Object> ouRow = DB.getSQLValueObjectsEx(trxName, "SELECT ou FROM (SELECT DocH_ou_id_ref ou FROM TBL_DOC_HISTORY_DATAENTRY "
				+ "WHERE doch_docs_id_ref IN (18) AND doch_doc_id_ref=? ORDER BY docH_Version DESC) WHERE ROWNUM=1", docId);
		int ouId = 0;
		if (ouRow != null && !ouRow.isEmpty()) {
			if (!(ouRow.get(0) instanceof Number))
				throw new IllegalStateException(text(5004) + " (no OU in the Submitted history row of document " + docId + ")");
			ouId = ((Number) ouRow.get(0)).intValue();
		}
		DB.executeUpdateEx("UPDATE TBL_DOC_INDEX_DATAENTRY SET Doc_Usr_Id_ref=?, doc_docS_Id_ref=?, doc_ExecutionDate=SYSDATE, "
				+ "doc_ou_id_ref=?, Doc_isPosted=0 WHERE Doc_id=?", new Object[] { userId, newStatus, ouId, docId }, trxName);
		int version = DB.getSQLValue(trxName, "SELECT NVL(MAX(DocH_Version),0) FROM TBL_DOC_HISTORY_DATAENTRY WHERE docH_doc_id_ref=?",
				docId);
		DB.executeUpdateEx("INSERT INTO TBL_DOC_HISTORY_DATAENTRY(DocH_Doc_ID_Ref,DocH_TimeStamp,DocH_DocS_id_ref,DocH_ou_id_ref,"
				+ "DocH_Usr_Id_ref,DocH_DocA_Id_ref,DocH_Version,DocH_Remarks) VALUES(?,SYSDATE,?,?,?,?,?,' ')",
				new Object[] { docId, newStatus, ouId, userId, action, Math.max(version, 0) }, trxName);
		DB.executeUpdateEx("UPDATE tbl_ADJUSTMENT_HISTORY SET AH_STATUS=? WHERE AH_DOC_ID_REF=?", new Object[] { newStatus, docId }, trxName);
	}

	/** @return null when approved, otherwise the error text */
	public static String approve(int docId, int userId) {
		// prt_int_IsDocStatusOK_CP52(doc, 10): a missing row passes (the function then decides), as in Compiere
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM TBL_DOC_INDEX_DATAENTRY WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		// pbl_stc_isDocumentTransLocked reads TBL_DOC_ENTITIES (same table as for Bill Instalment)
		if (BillInstalmentApprove.isLocked(docId))
			return BillInstalmentApprove.LOCKED;

		// approveCP_52: Ou_id of the user (0 when none)
		int ouId = 0;
		List<Object> ou = DB.getSQLValueObjectsEx(null, "SELECT UUSR_OU_ID_REF FROM TBL_USERS WHERE UUSR_ID=? AND uusr_doc_id_ref="
				+ "(SELECT MAX(uusr_doc_id_ref) FROM TBL_USERS WHERE UUSR_ID=?)", userId, userId);
		if (ou != null && !ou.isEmpty() && ou.get(0) instanceof Number)
			ouId = ((Number) ou.get(0)).intValue();

		String trxName = Trx.createTrxName("CP52Approve");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			log.info("FNC_POST_CP_52 called with doc=" + docId + " user=" + userId + " Ou_id=" + ouId);
			String ret = callFunction(trx, docId, userId, ouId);
			String r = ret == null ? "" : ret.trim();
			if (r.equals("1000")) {
				trx.rollback();
				return text(5036);
			}
			int code;
			try {
				code = Integer.parseInt(r);
			} catch (NumberFormatException e) {
				trx.rollback();
				return "FNC_POST_CP_52 returned '" + ret + "' (not a number). Nothing was changed.";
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
				log.info("CP-52 document " + docId + " approved by user " + userId + " (Ou_id " + ouId + ")");
				return null;
			}
			trx.rollback();
			return text(code == 0 ? 5093 : code);
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, "CP-52 approve of document " + docId, e);
			return "Database error, nothing was changed: " + e.getMessage();
		} finally {
			trx.close();
		}
	}

	/** { ? = call FNC_POST_CP_52(doc,user,Ou_id) } on the transaction connection */
	private static String callFunction(Trx trx, int docId, int userId, int ouId) throws SQLException {
		Connection conn = trx.getConnection();
		CallableStatement cs = null;
		try {
			cs = conn.prepareCall("{ ? = call FNC_POST_CP_52(?,?,?) }");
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

	/** number of the given docs found in the live TBL_DOC_INDEX (LoadRemarksForm(ArrayList) opens the form only when this is > 0) */
	public static int countInLiveIndex(List<Integer> docs) {
		if (docs.isEmpty())
			return 0;
		StringBuilder in = new StringBuilder();
		for (Integer d : docs)
			in.append(in.length() == 0 ? "" : ",").append(d.intValue());
		return DB.getSQLValue(null, "SELECT COUNT(*) FROM TBL_DOC_INDEX WHERE DOC_ID IN (" + in + ")");
	}

	private static String text(int code) {
		return Cp52ErrorDescription.pbl_stc_getCompleteErrorDesc(code);
	}
}
