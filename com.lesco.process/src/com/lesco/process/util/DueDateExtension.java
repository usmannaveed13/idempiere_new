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
 * Due Date Extension (DDE), Customer Services Panel button "Due Date Extension" (AD_Process 1000343) and window 1000127.
 * Port of Compiere <code>pbl_cls_CSPanelFilterButton</code> (E:\cs): RunProcess branch pid == 1000343 (line 166), prt_bln_setDoc DDE part
 * (1154), prt_bln_PrepareDDEDoc (1766), prt_bln_PrepareUser (1804), prt_bln_DDEHistory (2839), prt_rst_getHistoryDocs (3149),
 * prt_bln_isDocInProcess (generic branch, 1053).
 * <p>
 * CS_CUSTOMERDETAIL and CS_METERINFO are filled by the caller (same code as Bill Instalment). Intended difference from Compiere: SQL errors
 * while preparing are not swallowed; the caller removes everything written for the new id and shows the error.
 */
public final class DueDateExtension {

	private static final CLogger log = CLogger.getCLogger(DueDateExtension.class);

	/** Customer Services Panel button "Due Date Extension" */
	public static final int PROCESS_ID = 1000343;
	/** AD window "Due Date Extension" (6 tabs, all TabLevel 0, no link column) */
	public static final int AD_WINDOW_ID = 1000127;
	/** TBL_DOC_TYPES.DOCT_NAME (DOCT_ID 16) */
	public static final String DOC_TYPE = "Due Date Extension";

	public static final String T_DDE = "CS_DUEDATEEXT";
	public static final String T_DDE_BUTTON = "CS_DDE_BUTTON";
	public static final String T_DDE_HISTORY = "CS_DUEDATEEXTHISTORY";
	/** DDExt_ID of CS_DUEDATEEXTHISTORY (Compiere DB.getNextID(ctx,"CS_DUEDATEEXTHISTORY") = this Oracle sequence) */
	public static final String SEQ_DDE_HISTORY = "CS_DUEDATEEXTHISTORY_SEQ";

	private static final String[] HELPER_TABLES = { BillInstalment.T_CUSTOMERDETAIL, BillInstalment.T_METERINFO, T_DDE,
			BillInstalment.T_DDE_USER, T_DDE_BUTTON, T_DDE_HISTORY };

	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";

	private static final String[] MONTHS = { "Jan ", "Feb ", "Mar ", "Apr ", "May ", "Jun ", "Jul ", "Aug ", "Sep ", "Oct ",
			"Nov ", "Dec " };

	private DueDateExtension() {
	}

	/** customer service centres (OU 9001..9020) */
	public static boolean isServiceCentre(int officeId) {
		return officeId >= 9001 && officeId <= 9020;
	}

	// ------------------------------------------------------------------ pre-checks

	/**
	 * Compiere branch pid == 1000343, in the same order and with the same messages: tariff check for service centres, then "form is in
	 * process" check.
	 * @throws AdempiereException with the text to show when the window must not be opened
	 */
	public static void checkEligibility(int custId, int officeId) {
		if (isServiceCentre(officeId)) {
			int tariff = DB.getSQLValue(null, "SELECT CUST_TRF_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID=?", custId);
			if (!(tariff == 1 || tariff == 3 || tariff == 4))
				throw new AdempiereException("You are only allow to Extend Due Date of Tariff 1 , 3 and 4  consumers Only");
		}
		if (isDocInProcess(custId, null))
			throw new AdempiereException(DOC_TYPE + " form for Customer ID " + custId + " is in Process"); // prt_vid_ErrorMsg
	}

	/**
	 * prt_bln_isDocInProcess, generic branch (Due Date Extension has no own branch): a DDE document of the customer in the current
	 * billing cycle is Submitted or Editing Allowed. Any SQL error counts as "not in process" (Compiere).
	 */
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

	/**
	 * prt_bln_setDoc for DDE with doc id 0 / status "": prt_bln_PrepareDDEDoc + prt_bln_PrepareUser, and prt_bln_DDEHistory only for
	 * users outside the customer service centres (Compiere: plb_int_returnOUid() &lt; 9001, "history not be upload in customer services
	 * centers 2022-02-25").
	 */
	public static void prepare(int newRec, int custId, int officeId) {
		prepareEntry(newRec, custId, "", 0);
		if (officeId < 9001)
			prepareHistory(newRec, custId);
	}

	/**
	 * Queue "View Detail" (Compiere pbl_cls_CSPanelFilterButton_DataEntry pid 1000451, ViewDetail=1): prt_bln_setDoc for DDE with the status
	 * of the queue row, then prt_bln_updateDoc with the values of the document. The _DataEntry copy always loads the history (no office check).
	 * CS_CUSTOMERDETAIL and CS_METERINFO are filled by the caller.
	 * @throws org.adempiere.exceptions.AdempiereException when the document has no current version row
	 */
	public static void prepareViewDetail(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status == null ? "" : status, 1);
		prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/**
	 * View Details of the finalized queue (window 1000420, Compiere pbl_cls_CSPanelFilterButton pid 1000508 -> prt_bln_setDoc of the PANEL
	 * class, ViewDetail=1): like {@link #prepareViewDetail}, but the history is loaded only for users outside the customer service centres
	 * (OU &lt; 9001), as the Panel class does.
	 */
	public static void prepareViewDetailFinalized(int newRec, int custId, int docId, String status, int officeId) {
		prepareEntry(newRec, custId, status == null ? "" : status, 1);
		if (officeId < 9001)
			prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/**
	 * Queue "Edit Transaction" (pid 1000849 = same branch with ViewDetail=0): same as {@link #prepareViewDetail} but isvd=0, so the form is
	 * editable when the status is 'Editing Allowed' (button status 0 = Submit enabled; re-submit is DDE Submit 1000368).
	 */
	public static void prepareEdit(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status == null ? "" : status, 0);
		prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/**
	 * prt_bln_updateDoc, branch DDE: extended date and markup of the CURRENT document version into the form, the doc id, and the
	 * authorisation name (DOC_PREAPPROVEDREFNO) into CS_DDE_USER. Compiere returned false silently when the row was missing; here an error
	 * is shown (same as the Bill Instalment port). CS_DDE_DD2 is not filled (Compiere neither): it is set again when the date is changed.
	 */
	private static void applyDocument(int newRec, int docId) {
		List<Object> cur = DB.getSQLValueObjectsEx(null, "SELECT TRUNC(UDDE_ExtendedDueDate), UDDE_MarkupAmout, NVL(DOC_PREAPPROVEDREFNO,' ') "
				+ "FROM Tbl_DueDateExtension INNER JOIN TBL_DOC_INDEX ON DOC_ID = UDDE_DOC_ID_REF AND UDDE_VERSION = DOC_CURRENTVERSION "
				+ "AND UDDE_Doc_ID_Ref = ?", docId);
		if (cur == null || cur.isEmpty())
			throw new AdempiereException("Due Date Extension document " + docId + " has no current version.");
		BigDecimal markup = cur.get(1) instanceof BigDecimal ? (BigDecimal) cur.get(1)
				: (cur.get(1) instanceof Number ? BigDecimal.valueOf(((Number) cur.get(1)).longValue()) : BigDecimal.ZERO);
		String isMarkup = markup.signum() == 0 ? "N" : "Y"; // Compiere: sp.equals("0") ? "N" : "Y"
		DB.executeUpdateEx("UPDATE cs_duedateExt SET CS_DDE_DD=?, MarkupAmount=?, IsMarkup=?, Doc_ID=? WHERE Cs_PanelFilter_Id=?",
				new Object[] { cur.get(0), markup, isMarkup, docId, newRec }, null);
		DB.executeUpdateEx("UPDATE CS_DDE_USER SET AUTH_NAME=? WHERE Cs_PanelFilter_Id=?",
				new Object[] { cur.get(2) == null ? " " : cur.get(2).toString(), newRec }, null);
	}

	/** Compiere: Submitted = 1, Approved / Rejected = 2, otherwise 0 */
	static int buttonStatus(String status) {
		if ("Submitted".equalsIgnoreCase(status))
			return 1;
		if ("Approved".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status))
			return 2;
		return 0;
	}

	/** prt_bln_PrepareDDEDoc + prt_bln_PrepareUser */
	private static void prepareEntry(int newRec, int custId, String status, int isvd) {
		// pbl_cls_CSBillingDetail.pbl_dbl_getTotalAmountDue: CA_TOTALACCOUNTBALANCE, 0 when there is no account row
		BigDecimal aAmount = DB.getSQLValueBD(null, "SELECT CA_TOTALACCOUNTBALANCE FROM TBL_MD_CUSTOMERACCOUNT WHERE CA_CUST_ID_REF=?",
				custId);
		if (aAmount == null)
			aAmount = BigDecimal.ZERO;

		DB.executeUpdateEx("DELETE FROM cs_DueDateExt WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("DELETE FROM cs_DDE_Button WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("INSERT INTO cs_DueDateExt(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "ExtDate,MarkupAmount,cs_DueDateExt_ID,Cs_PanelFilter_Id,IsMArkUp,doc_id,Status,isvd,Cust_ID_Ref,ACTUAL_AMOUNT,CS_DDE_DD) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y',Sysdate,0,?,?,'N',0,?,?,?,?,"
				+ "NVL((SELECT ca_CurrentDueDate FROM tbl_md_customerAccount WHERE ca_cust_id_ref=?),sysdate))",
				new Object[] { newRec, newRec, status, isvd, custId, aAmount, custId }, null);
		DB.executeUpdateEx("INSERT INTO cs_DDE_Button(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Print_Trans,Print_RevisedBill,Submit,Approve,Reject,AllowEdit,CS_Button_ID,Cs_PanelFilter_Id,BStatus) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N','N','N','N','N','N',?,?,?)",
				new Object[] { newRec, newRec, buttonStatus(status) }, null);

		// prt_bln_PrepareUser
		DB.executeUpdateEx("DELETE FROM cs_DDE_User WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("INSERT INTO cs_DDE_User(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Trans_Pre_Approved,By_User,ADCTION,Ref_No,CS_User_ID,Cs_PanelFilter_Id) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N',1,Sysdate,0,?,?)", new Object[] { newRec, newRec }, null);
	}

	/** one approved DDE document of the customer in the current billing cycle (prt_rst_getHistoryDocs) */
	private static final class HistoryDoc {
		int docId;
		int month;
		Object approvedBy;
		Timestamp date;
		int year;
	}

	/** prt_bln_DDEHistory: one CS_DUEDATEEXTHISTORY row per approved DDE document of the current billing cycle */
	static void prepareHistory(int newRec, int custId) {
		DB.executeUpdateEx("DELETE FROM CS_DUEDATEEXTHISTORY WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);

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
			throw new AdempiereException("Could not read the due date extension history: " + e.getMessage(), e);
		} finally {
			DB.close(rs, pstmt);
		}

		// Compiere keeps these variables across the loop: a document without a row keeps the previous values
		Timestamp actualDate = null, extDate = null;
		int amount = 0;
		for (HistoryDoc d : docs) {
			Timestamp v0 = DB.getSQLValueTSEx(null, "SELECT TRUNC(UDDE_ExtendedDueDate) FROM tbl_duedateextension "
					+ "WHERE UDDE_Version=0 AND UDDE_doc_id_ref=?", d.docId);
			if (v0 != null)
				actualDate = v0;
			List<Object> cur = DB.getSQLValueObjectsEx(null, "SELECT TRUNC(UDDE_ExtendedDueDate), UDDE_MarkupAmout FROM tbl_duedateextension "
					+ "WHERE UDDE_Version=(SELECT MAX(UDDE_Version) FROM tbl_DueDateExtension WHERE UDDE_Doc_ID_Ref=?) "
					+ "AND UDDE_doc_id_ref=?", d.docId, d.docId);
			if (cur != null && !cur.isEmpty()) {
				extDate = cur.get(0) instanceof Timestamp ? (Timestamp) cur.get(0) : null;
				amount = cur.get(1) instanceof Number ? ((Number) cur.get(1)).intValue() : 0;
			}
			int ddext = CsSequence.nextId(SEQ_DDE_HISTORY);
			String billMonth = (d.month >= 1 && d.month <= 12 ? MONTHS[d.month - 1] : "") + d.year;
			DB.executeUpdateEx("INSERT INTO CS_DUEDATEEXTHISTORY(Ad_Org_Id,Ad_Client_ID,Created,Updated,CreatedBy,UpdatedBy,isActive,"
					+ "DDExt_ID,CS_PanelFilter_ID,Transaction_Date,Bill_Month,Approve_By,Amount,ActualDate,ExtDate) "
					+ "VALUES(0,0,sysdate,sysdate,0,0,'Y',?,?,?,?,?,?,?,?)",
					new Object[] { ddext, newRec, d.date, billMonth, d.approvedBy, amount, actualDate, extDate }, null);
		}
	}
}
