package com.lesco.process.util;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

/**
 * Customer Services Queue, button Approve (AD_Process 1000443), Bill Instalment. Port of Compiere
 * pbl_cls_CSStateManager_DataEntry (E:\cs) queue branch lines 817-835, prt_int_approve 1069-1173, approveBI 2818-2898,
 * prt_int_IsDocStatusOK 7570 and pbl_cls_TransactionLockStaus.pbl_stc_isDocumentTransLocked (Compiere.jar).
 * <p>
 * Per document ONE transaction: status check (must be 18), lock check (TBL_LOCKING), FNC_POST_BILLINSTALLMENT(doc,user,ou) and the
 * CS_QUEUE update. Commit only when the function returns 1; every other result rolls the whole document back.
 */
public final class BillInstalmentApprove {

	private static final CLogger log = CLogger.getCLogger(BillInstalmentApprove.class);

	public static final int PROCESS_ID = 1000443;
	public static final String SUCCESS = "Approved successfully";
	public static final String LOCKED = "The transaction(s) cannot be approved at this time because Billing and Updation is under process "
			+ "for customer(s) involved in the transaction(s). Please try after some time.";

	private static final int DOCS_SUBMITTED = 18;

	/** texts of E:\cs ErrorDescription.java */
	private static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5065, "Invalid Document Status. Document Must be in Submited Status.");
		ERRORS.put(5093, "The Record cannot be Approved !");
		ERRORS.put(5566, "Invalid Transaction Status.");
		ERRORS.put(5567, "Customer Account Unpaiddebt Already Exists.");
		ERRORS.put(5568, "Customer Total Balance Is Less Than Down Payment.");
		ERRORS.put(5569, "Customer Arrear Is Less Than Down Payment.");
		ERRORS.put(5570, "Customer Balances Changed.");
		ERRORS.put(5571, "Customer Arrear Is Less Than Down Payment.");
		ERRORS.put(5573, "CP-52 In Queue for Month End so installments not possible . ");
		// ErrorDescription.java puts 5587 twice ("already in queue", then "category B only"); the text asked for is used
		ERRORS.put(5587, "Transaction already in queue.");
	}

	/** a selected queue row (UPDATETYPE, DOC_ID) */
	public static final class Row {
		public final String type;
		public final int docId;

		public Row(String type, int docId) {
			this.type = type;
			this.docId = docId;
		}
	}

	/** result of an approve run: one line per document */
	public static final class Result {
		public final List<String> lines = new ArrayList<>();
		public int approved = 0;
		public int failed = 0;

		public String text() {
			return String.join("\n", lines);
		}
	}

	private BillInstalmentApprove() {
	}

	/** the selected rows of the filter (Compiere read them without ORDER BY) */
	public static List<Row> selectedRows(int filterId) {
		List<Row> rows = new ArrayList<>();
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("SELECT UPDATETYPE, DOC_ID FROM CS_QUEUE WHERE SELECTED='Y' AND CS_QUEUEFILTER_ID=?", null);
			ps.setInt(1, filterId);
			rs = ps.executeQuery();
			while (rs.next())
				rows.add(new Row(rs.getString(1), rs.getInt(2)));
		} catch (SQLException e) {
			throw new AdempiereException("Could not read the selected queue rows: " + e.getMessage(), e);
		} finally {
			DB.close(rs, ps);
		}
		return rows;
	}

	/** approve every row; a single document never throws (its line says what happened) */
	public static Result approve(List<Row> rows, int userId) {
		Result r = new Result();
		int office = BillInstalment.officeOf(userId);
		for (Row row : rows) {
			String type = row.type == null ? "" : row.type.trim();
			if (com.lesco.process.util.cs.Cp52QueueActions.isCp52(type)) {
				// CP-52: FNC_POST_CP_52, see Cp52QueueActions
				String error = com.lesco.process.util.cs.Cp52QueueActions.approve(row.docId, userId);
				if (error == null) {
					r.approved++;
					r.lines.add("Doc " + row.docId + ": " + com.lesco.process.util.cs.Cp52QueueActions.APPROVED_OK);
				} else {
					r.failed++;
					r.lines.add("Doc " + row.docId + ": " + error);
				}
				continue;
			}
			if (WithdrawInstalmentActions.isWithdrawal(type)) {
				// Withdrawal of Instalment: FNC_POST_WD_OF_BILLINSTALLMENT, see WithdrawInstalmentActions
				String error = WithdrawInstalmentActions.approve(row.docId, userId, false);
				if (error == null) {
					r.approved++;
					r.lines.add("Doc " + row.docId + ": " + WithdrawInstalmentActions.APPROVED_OK);
				} else {
					r.failed++;
					r.lines.add("Doc " + row.docId + ": " + error);
				}
				continue;
			}
			if (ChangeMdiHistory.isCmh(type)) {
				// Change MDI History: FNC_MDI_CORRECTION_HIS_POST, see ChangeMdiHistoryActions
				String error = ChangeMdiHistoryActions.approve(row.docId, userId);
				if (error == null) {
					r.approved++;
					r.lines.add("Doc " + row.docId + ": " + ChangeMdiHistoryActions.APPROVED_OK);
				} else {
					r.failed++;
					r.lines.add("Doc " + row.docId + ": " + error);
				}
				continue;
			}
			if (DueDateExtensionActions.isDde(type)) {
				// Due Date Extension: FNC_POST_DUEDATEEXTENSION, see DueDateExtensionActions
				String error = DueDateExtensionActions.approve(row.docId, userId);
				if (error == null) {
					r.approved++;
					r.lines.add("Doc " + row.docId + ": " + DueDateExtensionActions.APPROVED_OK);
				} else {
					r.failed++;
					r.lines.add("Doc " + row.docId + ": " + error);
				}
				continue;
			}
			if (!BillInstalment.DOC_TYPE.equalsIgnoreCase(type)) {
				r.failed++;
				r.lines.add("Doc " + row.docId + ": Approve for " + (type.isEmpty() ? "this transaction type" : type)
						+ " is not yet ported to iDempiere");
				continue;
			}
			String error = approveOne(row.docId, userId, office);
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

	/** @return null when approved, otherwise the error text (nothing of the document stays written) */
	private static String approveOne(int docId, int userId, int office) {
		// prt_int_IsDocStatusOK(doc, 10): a missing TBL_DOC_INDEX row passes (the function then fails), as in Compiere
		String status = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (status != null && !status.equals(String.valueOf(DOCS_SUBMITTED)))
			return text(5065);
		if (isLocked(docId))
			return LOCKED;

		String trxName = Trx.createTrxName("BIApprove");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			String ret = callFunction(trx, docId, userId, office);
			int code;
			try {
				code = Integer.parseInt(ret == null ? "" : ret.trim());
			} catch (NumberFormatException e) {
				trx.rollback();
				return "FNC_POST_BILLINSTALLMENT returned '" + ret + "' (not a number). Nothing was changed.";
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
				log.info("Bill Instalment document " + docId + " approved by user " + userId + " (office " + office + ")");
				return null;
			}
			trx.rollback();
			return text(code == 0 ? 5093 : code);
		} catch (Exception e) {
			trx.rollback();
			log.log(Level.SEVERE, "Approve of document " + docId, e);
			// the Oracle text (ORA-nnnnn ...) is shown as it is, so the table / sequence involved can be seen
			return "Database error, nothing was changed: " + e.getMessage();
		} finally {
			trx.close();
		}
	}

	/** { ? = call FNC_POST_BILLINSTALLMENT(doc,user,ou) } on the transaction connection; output read as text (Compiere ReturnString) */
	private static String callFunction(Trx trx, int docId, int userId, int office) throws SQLException {
		Connection conn = trx.getConnection();
		CallableStatement cs = null;
		try {
			cs = conn.prepareCall("{ ? = call FNC_POST_BILLINSTALLMENT(?,?,?) }");
			cs.registerOutParameter(1, Types.VARCHAR);
			cs.setInt(2, docId);
			cs.setInt(3, userId);
			cs.setInt(4, office);
			cs.execute();
			return cs.getString(1);
		} finally {
			DB.close(cs);
		}
	}

	/** pbl_stc_isDocumentTransLocked: TBL_LOCKING.LCK_STATUS = 1 of the document's batch/subdivision in the current billing cycle */
	public static boolean isLocked(int docId) {
		List<Object> e = DB.getSQLValueObjectsEx(null,
				"SELECT doce_b_id_ref, doce_ou_id_ref FROM TBL_DOC_ENTITIES WHERE doce_doc_id_ref=? ORDER BY doce_b_id_ref", docId);
		if (e == null || e.size() < 2 || !(e.get(0) instanceof Number) || !(e.get(1) instanceof Number))
			return false;
		int st = DB.getSQLValue(null, "SELECT LCK_STATUS FROM TBL_LOCKING WHERE LCK_B_ID_REF=? AND LCK_SDIV_ID_REF=? "
				+ "AND LCK_BILLCYC_ID_REF=(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)",
				((Number) e.get(0)).intValue(), ((Number) e.get(1)).intValue());
		return st == 1;
	}

	/** "Error Code(n): text" (pbl_str_PrintError) */
	static String text(int code) {
		String t = ERRORS.get(code);
		return "Error Code(" + code + "): " + (t == null ? "(no description)" : t);
	}
}
