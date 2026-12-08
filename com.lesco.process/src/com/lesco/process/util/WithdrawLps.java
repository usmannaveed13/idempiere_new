package com.lesco.process.util;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;

/**
 * Withdraw LPS (WLPS, doc type 26 "Withdrawl of LPS"), Customer Services Panel button "Withdraw LPS" (AD_Process 1000360), window 1000403.
 * Port of Compiere <code>pbl_cls_CSPanelFilterButton</code> (E:\cs): RunProcess branch pid == 1000360 (line 552), prt_bln_isDocInProcess
 * (generic branch), prt_bln_setDoc WLPS part (1195), prt_bln_PrepareWLPSDoc (1869), prt_bln_PrepareUser, prt_bln_WLPSHistory (2926),
 * prt_bln_updateDoc WLPS (1318).
 * <p>
 * Note: there are NO documents of this type in the database (checked 30 Nov 2026), so the history tab stays empty. Compiere took the
 * history ids from DB.getNextID("CS_WLPSHistory"); the matching Oracle sequence CS_WLPSHISTORY_SEQ does not exist, so a history row would
 * fail with a clear message (only possible after a WLPS document is approved, which is not ported).
 */
public final class WithdrawLps {

	private static final CLogger log = CLogger.getCLogger(WithdrawLps.class);

	public static final int PROCESS_ID = 1000360;
	public static final int AD_WINDOW_ID = 1000403;
	/** TBL_DOC_TYPES.DOCT_NAME (DOCT_ID 26) - Compiere's spelling */
	public static final String DOC_TYPE = "Withdrawl of LPS";

	public static final String T_WLPS = "CS_WITHDRAWLPS";
	public static final String T_WLPS_BUTTON = "CS_WLPS_BUTTON";
	public static final String T_WLPS_HISTORY = "CS_WLPSHISTORY";
	static final String SEQ_WLPS_HISTORY = "CS_WLPSHISTORY_SEQ";

	private static final String[] HELPER_TABLES = { BillInstalment.T_CUSTOMERDETAIL, BillInstalment.T_METERINFO, T_WLPS,
			BillInstalment.T_DDE_USER, T_WLPS_BUTTON, T_WLPS_HISTORY };

	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";
	private static final String[] MONTHS = { "Jan ", "Feb ", "Mar ", "Apr ", "May ", "Jun ", "Jul ", "Aug ", "Sep ", "Oct ", "Nov ", "Dec " };

	private WithdrawLps() {
	}

	public static boolean isWlps(String type) {
		return type != null && DOC_TYPE.equalsIgnoreCase(type.trim());
	}

	/** Compiere branch pid == 1000360: only the "form is in process" check */
	public static void checkEligibility(int custId) {
		if (isDocInProcess(custId, null))
			throw new AdempiereException(DOC_TYPE + " form for Customer ID " + custId + " is in Process"); // prt_vid_ErrorMsg
	}

	/** prt_bln_isDocInProcess, generic branch: a WLPS document of the customer in the current cycle is Submitted / Editing Allowed */
	public static boolean isDocInProcess(int custId, String trxName) {
		String sql = "SELECT NVL(MAX(doc_id),0) FROM tbl_doc_index INNER JOIN tbl_doc_entities ON doc_id = doce_doc_id_ref"
				+ " INNER JOIN tbl_doc_types ON doc_doct_id_ref = doct_id INNER JOIN tbl_doc_status ON doc_docs_id_ref = docs_id"
				+ " WHERE doce_cust_id_ref = ? AND doct_name = ? AND DOC_BILLCYC_ID_REF = " + CURRENT_CYCLE
				+ " AND docs_name IN ('Submitted','Editing Allowed')";
		try {
			return DB.getSQLValueEx(trxName, sql, custId, DOC_TYPE) > 0;
		} catch (Exception e) {
			log.log(Level.WARNING, "isDocInProcess " + custId, e);
			return false;
		}
	}

	public static void assertIdFree(int newRec) {
		for (String table : HELPER_TABLES) {
			int n = DB.getSQLValue(null, "SELECT COUNT(*) FROM " + table + " WHERE CS_PANELFILTER_ID=?", newRec);
			if (n > 0)
				throw new AdempiereException("The generated panel id " + newRec + " already exists in " + table + " (Oracle sequence "
						+ CsSequence.SEQ_CUSTOMERDETAIL + " is behind the data). Nothing was changed. Please ask the administrator to advance the sequence.");
		}
	}

	public static void cleanup(int newRec) {
		for (String table : HELPER_TABLES) {
			try {
				DB.executeUpdateEx("DELETE FROM " + table + " WHERE CS_PANELFILTER_ID=?", new Object[] { newRec }, null);
			} catch (Exception e) {
				log.log(Level.WARNING, "cleanup " + table + " " + newRec, e);
			}
		}
	}

	// ------------------------------------------------------------------ prepare

	public static void prepare(int newRec, int custId) {
		prepareEntry(newRec, custId, "", 0);
		prepareHistory(newRec, custId);
	}

	/** Queue / Finalized View Detail (isvd=1) */
	public static void prepareViewDetail(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status == null ? "" : status, 1);
		prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/** Queue Edit Transaction (isvd=0) */
	public static void prepareEdit(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status == null ? "" : status, 0);
		prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	static int buttonStatus(String status) {
		if ("Submitted".equalsIgnoreCase(status))
			return 1;
		if ("Approved".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status))
			return 2;
		return 0;
	}

	/** prt_bln_PrepareWLPSDoc + prt_bln_PrepareUser: LPS = sum of the customer's "Late Payment Surcharge" components (type 1 and 2) */
	private static void prepareEntry(int newRec, int custId, String status, int isvd) {
		int lps = Math.max(0, DB.getSQLValueEx(null, "SELECT NVL(SUM(CBC_BILLINGCOMPONENTAMOUNT),0) FROM tbl_md_customerbillComponents "
				+ "INNER JOIN tbl_md_billingcomponents ON CBC_BC_ID_REF = BC_id WHERE upper(bc_name) = upper('Late Payment Surcharge') "
				+ "AND (CBC_Type=2 OR CBC_Type=1) AND CBC_CUST_ID_REF = ?", custId));
		DB.executeUpdateEx("DELETE FROM cs_WithdrawLPS WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("DELETE FROM cs_WLPS_Button WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("INSERT INTO cs_WithdrawLPS(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "LPS,WITHDRAW_LPS,CS_WITHDRAWLPS_ID,Cs_PanelFilter_Id,doc_id,Status,isvd,cust_id_ref) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y',?,?,?,?,0,?,?,?)", new Object[] { lps, lps, newRec, newRec, status, isvd, custId }, null);
		DB.executeUpdateEx("INSERT INTO cs_WLPS_Button(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Print_Trans,Print_RevisedBill,Submit,Approve,Reject,AllowEdit,CS_Button_ID,Cs_PanelFilter_Id,BStatus) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N','N','N','N','N','N',?,?,?)", new Object[] { newRec, newRec, buttonStatus(status) }, null);
		// prt_bln_PrepareUser
		DB.executeUpdateEx("DELETE FROM cs_DDE_User WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("INSERT INTO cs_DDE_User(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Trans_Pre_Approved,By_User,ADCTION,Ref_No,CS_User_ID,Cs_PanelFilter_Id) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N',1,Sysdate,0,?,?)", new Object[] { newRec, newRec }, null);
	}

	/** one approved WLPS document of the customer in the current billing cycle (prt_rst_getHistoryDocs) */
	private static final class HistoryDoc {
		int docId, month, year;
		Object approvedBy;
		Timestamp date;
	}

	/** prt_bln_WLPSHistory: one CS_WLPSHISTORY row per approved WLPS document of the current billing cycle */
	static void prepareHistory(int newRec, int custId) {
		DB.executeUpdateEx("DELETE FROM CS_WLPSHISTORY WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		int doctId = DB.getSQLValue(null, "SELECT MIN(DOCT_ID) FROM TBL_DOC_TYPES WHERE DOCT_NAME LIKE ?", DOC_TYPE);
		List<HistoryDoc> docs = new ArrayList<>();
		PreparedStatement pstmt = null;
		ResultSet rs = null;
		try {
			pstmt = DB.prepareStatement("SELECT doc_id, TO_CHAR(BILLCYC_MONTH,'MM'), Doc_usr_ID_Ref, TRUNC(Doc_ExecutionDate), "
					+ "TO_CHAR(BILLCYC_MONTH,'YYYY') FROM tbl_doc_index INNER JOIN tbl_doc_entities ON doc_id=doce_doc_id_ref "
					+ "INNER JOIN tbl_md_billingcycles ON doc_billcyc_id_ref=billcyc_id AND billcyc_iscurrent=1 "
					+ "WHERE DOC_DOCT_ID_REF=? AND DOC_DOCS_ID_REF=10 AND DocE_Cust_ID_Ref=?", null);
			pstmt.setInt(1, doctId);
			pstmt.setInt(2, custId);
			rs = pstmt.executeQuery();
			while (rs.next()) {
				HistoryDoc d = new HistoryDoc();
				d.docId = rs.getInt(1);
				d.month = rs.getInt(2);
				d.approvedBy = rs.getObject(3);
				d.date = rs.getTimestamp(4);
				d.year = rs.getInt(5);
				docs.add(d);
			}
		} catch (SQLException e) {
			throw new AdempiereException("Could not read the Withdraw LPS history: " + e.getMessage(), e);
		} finally {
			DB.close(rs, pstmt);
		}
		// Compiere keeps these variables across the loop
		int lps = 0, withdraw = 0;
		Timestamp dueDate = null;
		for (HistoryDoc d : docs) {
			List<Object> v0 = DB.getSQLValueObjectsEx(null, "SELECT UWLPS_Amount FROM tbl_WithdrawLPS WHERE UWLPS_Version = 0 AND UWLPS_doc_id_ref = ?",
					d.docId);
			if (v0 != null && !v0.isEmpty())
				lps = WapdaEmpFreeSupply.toInt(v0.get(0));
			Timestamp due = DB.getSQLValueTSEx(null, "SELECT CA_CURRENTDUEDATE FROM tbl_md_customeraccount WHERE CA_Cust_ID_Ref = ?", custId);
			if (due != null)
				dueDate = due;
			List<Object> vn = DB.getSQLValueObjectsEx(null, "SELECT UWLPS_Amount FROM tbl_WithdrawLPS WHERE UWLPS_Version = (SELECT MAX(UWLPS_Version) "
					+ "FROM tbl_WithdrawLPS WHERE UWLPS_Doc_ID_Ref = ?) AND UWLPS_doc_id_ref = ?", d.docId, d.docId);
			if (vn != null && !vn.isEmpty())
				withdraw = WapdaEmpFreeSupply.toInt(vn.get(0));
			String billMonth = (d.month >= 1 && d.month <= 12 ? MONTHS[d.month - 1] : "") + d.year;
			DB.executeUpdateEx("INSERT INTO CS_WLPSHistory(Ad_Org_Id,Ad_Client_ID,Created,Updated,CreatedBy,UpdatedBy,isActive,"
					+ "DDExt_ID,CS_PanelFilter_ID,Transaction_Date,Bill_Month,Approve_By,LPS,Withdraw,DUEDATE) "
					+ "VALUES(0,0,sysdate,sysdate,0,0,'Y',?,?,?,?,?,?,?,TRUNC(?))",
					new Object[] { CsSequence.nextId(SEQ_WLPS_HISTORY), newRec, d.date, billMonth, d.approvedBy, lps, withdraw, dueDate }, null);
		}
	}

	/** prt_bln_updateDoc WLPS: amount of the document's highest version and the doc id into the form */
	private static void applyDocument(int newRec, int docId) {
		List<Object> v = DB.getSQLValueObjectsEx(null, "SELECT UWLPS_Amount FROM tbl_WithdrawLPS WHERE UWLPS_Version = (SELECT MAX(UWLPS_Version) "
				+ "FROM tbl_WithdrawLPS WHERE UWLPS_Doc_ID_Ref = ?) AND UWLPS_Doc_ID_Ref = ?", docId, docId);
		if (v == null || v.isEmpty())
			throw new AdempiereException(DOC_TYPE + " document " + docId + " has no data.");
		DB.executeUpdateEx("UPDATE CS_WithdrawLPS SET Withdraw_LPS = ?, Doc_ID = ? WHERE CS_WITHDRAWLPS_ID = ?",
				new Object[] { WapdaEmpFreeSupply.toInt(v.get(0)), docId, newRec }, null);
	}
}
