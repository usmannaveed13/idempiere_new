package com.lesco.process.util;

import java.util.List;

import org.compiere.util.DB;

/**
 * Generic document status change of the live TBL_DOC_* tables (not the CP-52 *_DATAENTRY tables), used for the Allow Edit and Reject
 * of a document that has no other business effect.
 * <p>
 * Port of Compiere <code>pbl_cls_CSDocument.pbl_int_UpdateDoc</code> (E:\cs\pbl_cls_CSDocument.java 397-519) for the statuses that are
 * not "Submitted" / "Approved": the status, the history action and the OU of the last Submit (history row with status 18).
 * <ul>
 * <li>Editing Allowed: status 7, action 9</li>
 * <li>Rejected: status 9, action 8</li>
 * </ul>
 * Runs on the transaction the caller passes; the caller commits or rolls back. Every SQL error is thrown.
 * Also used by Bill Instalment Reject (BillInstalmentAllowEdit.reject).
 */
public final class DocStatusChange {

	public static final int DOCS_EDITING_ALLOWED = 7;
	public static final int DOCS_REJECTED = 9;
	public static final int DOCA_ALLOW_EDIT = 9;
	public static final int DOCA_REJECT = 8;

	private static final int DOCS_SUBMITTED = 18;

	private DocStatusChange() {
	}

	/**
	 * @param newStatus {@link #DOCS_EDITING_ALLOWED} or {@link #DOCS_REJECTED}
	 * @param action {@link #DOCA_ALLOW_EDIT} or {@link #DOCA_REJECT}
	 * @throws IllegalStateException when the Submitted history row has no OU (Compiere: error 5004, rollback)
	 */
	public static void apply(int docId, int userId, int newStatus, int action, String trxName) {
		// OU of the last Submit of this document (Compiere: first row, version descending)
		List<Object> ouRow = DB.getSQLValueObjectsEx(trxName, "SELECT ou FROM (SELECT DocH_ou_id_ref ou FROM tbl_Doc_History "
				+ "WHERE doch_docs_id_ref=? AND doch_doc_id_ref=? ORDER BY docH_Version DESC) WHERE ROWNUM=1", DOCS_SUBMITTED, docId);
		int ouId = 0;
		if (ouRow != null && !ouRow.isEmpty()) {
			if (!(ouRow.get(0) instanceof Number))
				throw new IllegalStateException(
						"Error Code(5004): Database or Required Fields Not Available. (no OU in the Submitted history row of document " + docId + ")");
			ouId = ((Number) ouRow.get(0)).intValue();
		}
		DB.executeUpdateEx("UPDATE Tbl_Doc_Index SET Doc_Usr_Id_ref=?, doc_docS_Id_ref=?, doc_ExecutionDate=SYSDATE, "
				+ "doc_ou_id_ref=?, Doc_isPosted=0 WHERE Doc_id=?", new Object[] { userId, newStatus, ouId, docId }, trxName);
		DB.executeUpdateEx("UPDATE TBL_EOPS_RESPONSE_STATUS SET STATUS='Rejected', UPDATED_DATE=SYSDATE WHERE Doc_Id_Ref=?",
				new Object[] { docId }, trxName);
		int version = DB.getSQLValue(trxName, "SELECT NVL(MAX(DocH_Version),0) FROM tbl_Doc_History WHERE docH_doc_id_ref=?", docId);
		DB.executeUpdateEx("INSERT INTO Tbl_Doc_History(DocH_Doc_ID_Ref,DocH_TimeStamp,DocH_DocS_id_ref,DocH_ou_id_ref,"
				+ "DocH_Usr_Id_ref,DocH_DocA_Id_ref,DocH_Version,DocH_Remarks) VALUES(?,SYSDATE,?,?,?,?,?,' ')",
				new Object[] { docId, newStatus, ouId, userId, action, Math.max(version, 0) }, trxName);
	}
}
