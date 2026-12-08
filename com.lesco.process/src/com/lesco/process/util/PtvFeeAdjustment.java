package com.lesco.process.util;

import java.math.BigDecimal;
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
 * Adjust PTV Fee (PTVFA), Customer Services Panel button "Adjust PTV Fee" (AD_Process 1000356) and window 1000385.
 * Port of Compiere <code>pbl_cls_CSPanelFilterButton</code> (E:\cs): RunProcess branch pid == 1000356 (line 453), prt_bln_setDoc PTVFA part,
 * prt_bln_PreparePTVFADoc (1825), prt_bln_PrepareUser, prt_bln_PTVFAHistory (2885), prt_bln_updateDoc PTVFA (1295; same text in the
 * _DataEntry class), prt_bln_isDocInProcess (generic branch).
 * <p>
 * CS_CUSTOMERDETAIL and CS_METERINFO are filled by the caller (same code as Bill Instalment). Intended difference from Compiere: SQL errors
 * while preparing are not swallowed; the caller removes everything written for the new id and shows the error.
 */
public final class PtvFeeAdjustment {

	private static final CLogger log = CLogger.getCLogger(PtvFeeAdjustment.class);

	/** Customer Services Panel button "Adjust PTV Fee" */
	public static final int PROCESS_ID = 1000356;
	/** AD window "PTV Fee Adjustment" (7 tabs) */
	public static final int AD_WINDOW_ID = 1000385;
	/** TBL_DOC_TYPES.DOCT_NAME (DOCT_ID 18) */
	public static final String DOC_TYPE = "PTV Fee Adjustment";

	public static final String T_PTVFA = "CS_PTVFEEADJ";
	public static final String T_PTVFA_BUTTON = "CS_PTVFA_BUTTON";
	public static final String T_PTVFA_HISTORY = "CS_PTVFAHISTORY";
	/** DDExt_ID of CS_PTVFAHISTORY (Compiere DB.getNextID(ctx,"CS_PTVFAHistory") = this Oracle sequence) */
	public static final String SEQ_PTVFA_HISTORY = "CS_PTVFAHISTORY_SEQ";

	private static final String[] HELPER_TABLES = { BillInstalment.T_CUSTOMERDETAIL, BillInstalment.T_METERINFO, T_PTVFA,
			BillInstalment.T_DDE_USER, T_PTVFA_BUTTON, T_PTVFA_HISTORY };

	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";

	private static final String[] MONTHS = { "Jan ", "Feb ", "Mar ", "Apr ", "May ", "Jun ", "Jul ", "Aug ", "Sep ", "Oct ",
			"Nov ", "Dec " };

	private PtvFeeAdjustment() {
	}

	public static boolean isPtv(String type) {
		return type != null && DOC_TYPE.equalsIgnoreCase(type.trim());
	}

	// ------------------------------------------------------------------ pre-checks

	/**
	 * Compiere branch pid == 1000356: Govt department customers refused (5060), then "form is in process".
	 * @throws AdempiereException with the text to show when the window must not be opened
	 */
	public static void checkEligibility(int custId) {
		int gdc = DB.getSQLValue(null, "SELECT NVL(CUST_GDC_ID_REF,0) FROM TBL_MD_CUSTOMERS WHERE CUST_ID=?", custId);
		if (gdc != 0)
			throw new AdempiereException("Error Code(5060): PTV fee is not applicable to Govt customers.");
		if (isDocInProcess(custId, null))
			throw new AdempiereException(DOC_TYPE + " form for Customer ID " + custId + " is in Process"); // prt_vid_ErrorMsg
	}

	/** prt_bln_isDocInProcess, generic branch: a PTVFA document of the customer in the current cycle is Submitted / Editing Allowed */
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

	// ------------------------------------------------------------------ id guard / cleanup

	/** stop when rows with this CS_PANELFILTER_ID already exist (sequence behind the data). Call BEFORE writing anything. */
	public static void assertIdFree(int newRec) {
		for (String table : HELPER_TABLES) {
			int n = DB.getSQLValue(null, "SELECT COUNT(*) FROM " + table + " WHERE CS_PANELFILTER_ID=?", newRec);
			if (n > 0)
				throw new AdempiereException("The generated panel id " + newRec + " already exists in " + table
						+ " (Oracle sequence " + CsSequence.SEQ_CUSTOMERDETAIL + " is behind the data). Nothing was changed."
						+ " Please ask the administrator to advance the sequence.");
		}
	}

	/** remove everything written for newRec after a failed preparation */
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

	/** prt_bln_setDoc for PTVFA with doc id 0 / status "": prt_bln_PreparePTVFADoc (+ PrepareUser) and prt_bln_PTVFAHistory */
	public static void prepare(int newRec, int custId) {
		prepareEntry(newRec, custId, "", 0);
		prepareHistory(newRec, custId);
	}

	/** Queue / Finalized View Detail (isvd=1): status of the row, values of the document's latest version */
	public static void prepareViewDetail(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status == null ? "" : status, 1);
		prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/** Queue Edit Transaction (isvd=0; status 'Editing Allowed' gives button status 0 = Submit enabled) */
	public static void prepareEdit(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status == null ? "" : status, 0);
		prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/**
	 * prt_bln_updateDoc, branch PTVFA: type, sets, months, amount and exempt flag of the document's HIGHEST version (Compiere: Max(UPTVF_Version))
	 * into the form. Compiere returned false silently when the row was missing; here an error is shown.
	 */
	private static void applyDocument(int newRec, int docId) {
		List<Object> cur = DB.getSQLValueObjectsEx(null, "SELECT UPTVF_dbcrtype, Uptvf_nooftvsets, uptvf_noofmonths, uptvf_adjustmentamount, "
				+ "uptvf_isExemptfromPtvFee FROM tbl_AdjustPtvFee WHERE UPTVF_Version = (SELECT MAX(UPTVF_Version) FROM tbl_AdjustPtvFee "
				+ "WHERE UPTVF_Doc_ID_Ref = ?) AND UPTVF_Doc_ID_Ref = ?", docId, docId);
		if (cur == null || cur.isEmpty())
			throw new AdempiereException("PTV Fee Adjustment document " + docId + " has no data.");
		String exempt = cur.get(4) == null ? "" : cur.get(4).toString();
		DB.executeUpdateEx("UPDATE cs_ptvfeeadj SET adjType=?, no_of_sets=?, No_of_months=?, Amount=?, Exempt_Fee=?, Doc_ID=? "
				+ "WHERE cs_ptvfeeadj_Id=?",
				new Object[] { toInt(cur.get(0)), toInt(cur.get(1)), toInt(cur.get(2)), toInt(cur.get(3)), exempt.equals("0") ? "N" : "Y",
						docId, newRec },
				null);
	}

	/** Compiere: Submitted = 1, Approved / Rejected = 2, otherwise 0 */
	static int buttonStatus(String status) {
		if ("Submitted".equalsIgnoreCase(status))
			return 1;
		if ("Approved".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status))
			return 2;
		return 0;
	}

	/** prt_bln_PreparePTVFADoc + prt_bln_PrepareUser */
	private static void prepareEntry(int newRec, int custId, String status, int isvd) {
		// MultiplayValue 35 for domestic (tariff 01/02/03 with class 101 or 0) else 60; Total_Sets = TV sets (999 = exempt -> 0)
		int mv = 60, tTv = 0;
		List<Object> c = DB.getSQLValueObjectsEx(null, "SELECT case when (TRF_CODE = 01 OR TRF_CODE = 02 OR TRF_CODE = 03) AND "
				+ "(SCC_Code = 101 OR SCC_Code = 0) then 35 else 60 END, case when NVL(cust_nooftvsets,0) = 999 then 0 else NVL(cust_nooftvsets,0) END "
				+ "FROM tbl_md_customers inner join TBL_MD_TARIFFS on cust_TRF_id_ref = TRF_ID "
				+ "inner join tbl_MD_StandardClassCodes on cust_scc_id_ref = scc_ID WHERE cust_ID = ?", custId);
		if (c != null && c.size() >= 2) {
			mv = toInt(c.get(0));
			tTv = toInt(c.get(1));
		}

		DB.executeUpdateEx("DELETE FROM cs_PTVFeeAdj WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("DELETE FROM cs_PTVFA_Button WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("INSERT INTO cs_PTVFeeAdj(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "No_of_Months,adjType,no_of_sets,amount,exempt_fee,cs_PTVFeeAdj_ID,Cs_PanelFilter_Id,doc_id,Status,MultiplayValue,Total_Sets,isvd,cust_id_ref) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y',0,0,0,0,'N',?,?,0,?,?,?,?,?)",
				new Object[] { newRec, newRec, status, mv, tTv, isvd, custId }, null);
		DB.executeUpdateEx("INSERT INTO cs_PTVFA_Button(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Print_Latter,Print_Trans,Print_RevisedBill,Submit,Approve,Reject,AllowEdit,CS_Button_ID,Cs_PanelFilter_Id,BStatus) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N','N','N','N','N','N','N',?,?,?)",
				new Object[] { newRec, newRec, buttonStatus(status) }, null);

		// prt_bln_PrepareUser
		DB.executeUpdateEx("DELETE FROM cs_DDE_User WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("INSERT INTO cs_DDE_User(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Trans_Pre_Approved,By_User,ADCTION,Ref_No,CS_User_ID,Cs_PanelFilter_Id) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N',1,Sysdate,0,?,?)", new Object[] { newRec, newRec }, null);
	}

	/** one approved PTVFA document of the customer in the current billing cycle (prt_rst_getHistoryDocs) */
	private static final class HistoryDoc {
		int docId;
		int month;
		Object approvedBy;
		Timestamp date;
		int year;
	}

	/** prt_bln_PTVFAHistory: one CS_PTVFAHISTORY row per approved PTVFA document of the current billing cycle */
	static void prepareHistory(int newRec, int custId) {
		DB.executeUpdateEx("DELETE FROM CS_PTVFAHISTORY WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);

		int doctId = DB.getSQLValue(null, "SELECT MIN(DOCT_ID) FROM TBL_DOC_TYPES WHERE DOCT_NAME LIKE ?", DOC_TYPE);
		List<HistoryDoc> docs = new ArrayList<>();
		PreparedStatement pstmt = null;
		ResultSet rs = null;
		try {
			pstmt = DB.prepareStatement("SELECT doc_id, TO_CHAR(BILLCYC_MONTH,'MM') MONTH, Doc_usr_ID_Ref, TRUNC(Doc_ExecutionDate), "
					+ "TO_CHAR(BILLCYC_MONTH,'YYYY') YEAR FROM tbl_doc_index INNER JOIN tbl_doc_entities ON doc_id=doce_doc_id_ref "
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
			throw new AdempiereException("Could not read the PTV fee adjustment history: " + e.getMessage(), e);
		} finally {
			DB.close(rs, pstmt);
		}

		// Compiere keeps these variables across the loop: a document without a row keeps the previous values
		int amount = 0, nSets = 0;
		for (HistoryDoc d : docs) {
			List<Object> cur = DB.getSQLValueObjectsEx(null, "SELECT UPtvF_nooftvsets, UPtvF_adjustmentAmount FROM tbl_AdjustPtvFee "
					+ "WHERE UPTVF_Version = (SELECT MAX(UPTVF_Version) FROM tbl_AdjustPtvFee WHERE UPTVF_Doc_ID_Ref = ?) "
					+ "AND UPtvF_doc_id_ref = ?", d.docId, d.docId);
			if (cur != null && !cur.isEmpty()) {
				nSets = toInt(cur.get(0));
				amount = toInt(cur.get(1));
			}
			int ddext = CsSequence.nextId(SEQ_PTVFA_HISTORY);
			String billMonth = (d.month >= 1 && d.month <= 12 ? MONTHS[d.month - 1] : "") + d.year;
			DB.executeUpdateEx("INSERT INTO CS_PTVFAHistory(Ad_Org_Id,Ad_Client_ID,Created,Updated,CreatedBy,UpdatedBy,isActive,"
					+ "DDExt_ID,CS_PanelFilter_ID,Transaction_Date,Bill_Month,Approve_By,Amount,No_TV_sets) "
					+ "VALUES(0,0,sysdate,sysdate,0,0,'Y',?,?,?,?,?,?,?)",
					new Object[] { ddext, newRec, d.date, billMonth, d.approvedBy, amount, nSets }, null);
		}
	}

	static int toInt(Object o) {
		if (o instanceof Number)
			return ((Number) o).intValue();
		if (o != null) {
			try {
				return new BigDecimal(o.toString().trim()).intValue();
			} catch (NumberFormatException e) {
				return 0;
			}
		}
		return 0;
	}
}
