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
 * UI-independent logic of the Customer Services Panel button "Bill Installments" (AD_Process 1000366), Step 1:
 * eligibility checks and preparation of the helper rows that AD window 1000409 shows.
 * Port of Compiere <code>pbl_cls_CSPanelFilterButton</code> branch pid==1000366, prt_bln_PrepareBIDoc_BI,
 * prt_bln_PrepareUser, prt_bln_BIHistory (E:\cs). The Customer Detail and Meter rows are filled by
 * CSPanelFilterButton (shared code of the Details button).
 * <p>
 * Differences from Compiere (agreed): NULL installable arrear stops with a message; the history row is updated by its
 * own DDEXT_ID instead of MAX(DDExt_ID); IDs come from {@link CsSequence}; SQL uses bind parameters.
 */
public final class BillInstalment {

	private static final CLogger log = CLogger.getCLogger(BillInstalment.class);

	/** AD_Process_ID of the button */
	public static final int PROCESS_ID = 1000366;
	/** AD_Window_ID of the window "Bill Installment" */
	public static final int AD_WINDOW_ID = 1000409;
	public static final String DOC_TYPE = "Bill Instalment";

	public static final String T_CUSTOMERDETAIL = "CS_CUSTOMERDETAIL";
	public static final String T_METERINFO = "CS_METERINFO";
	public static final String T_BILLINSTALMENT = "CS_BILLINSTALMENT";
	public static final String T_DDE_USER = "CS_DDE_USER";
	public static final String T_BI_BUTTON = "CS_BI_BUTTON";
	public static final String T_BIHISTORY = "CS_BIHISTORY";

	/** tables keyed by CS_PANELFILTER_ID = newRec */
	private static final String[] HELPER_TABLES = { T_CUSTOMERDETAIL, T_METERINFO, T_BILLINSTALMENT, T_DDE_USER, T_BI_BUTTON,
			T_BIHISTORY };

	private static final String[] MONTHS = { "Jan ", "Feb ", "Mar ", "Apr ", "May ", "Jun ", "Jul ", "Aug ", "Sep ", "Oct ",
			"Nov ", "Dec " };

	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";

	private BillInstalment() {
	}

	// ------------------------------------------------------------------ lookups

	/** Customer of the panel record: CS_PanelFilterButton.BUTTON_CUST_ID_REF */
	public static int customerOf(int panelFilterId) {
		int cust = DB.getSQLValue(null, "SELECT BUTTON_CUST_ID_REF FROM CS_PanelFilterButton WHERE CS_PANELFILTER_ID=?",
				panelFilterId);
		if (cust <= 0)
			throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
		return cust;
	}

	/** was plb_int_returnOUid: operation unit/office of the user, 0 when not found */
	public static int officeOf(int userId) {
		int office = DB.getSQLValue(null, "SELECT UUSR_OU_ID_REF FROM TBL_USERS WHERE UUSR_ID=? AND uusr_doc_id_ref="
				+ "(SELECT MAX(uusr_doc_id_ref) FROM TBL_USERS WHERE UUSR_ID=?)", userId, userId);
		return Math.max(office, 0);
	}

	// ------------------------------------------------------------------ pre-checks

	/**
	 * All pre-checks of the Compiere branch, in the same order and with the same messages.
	 * @throws AdempiereException with the text to show when the window must not be opened
	 */
	public static void checkEligibility(int custId, int officeId) {
		// a. customer service centres (9001..9020): tariffs 1, 3, 4 only
		if (officeId >= 9001 && officeId <= 9020) {
			int tariff = DB.getSQLValue(null, "SELECT CUST_TRF_ID_REF FROM TBL_MD_CUSTOMERS WHERE CUST_ID=?", custId);
			if (!(tariff == 1 || tariff == 3 || tariff == 4))
				throw new AdempiereException(
						"You are only allow for bill installment of  of Tariff 1 , 3 and 4 Consumers Only ");
		}
		// b. account balance in credit
		BigDecimal balance = DB.getSQLValueBDEx(null, "SELECT CA_TOTALACCOUNTBALANCE FROM TBL_MD_CUSTOMERACCOUNT WHERE CA_CUST_ID_REF=?",
				custId);
		if (balance == null)
			throw new AdempiereException("Customer account not found for Customer ID " + custId);
		if (balance.signum() < 0)
			throw new AdempiereException(
					"Error Code(5541): Acount Balance Of This Consumer is In Credit So Bill Installment are Not Allowed");
		// c. installable arrear
		BigDecimal arrear = DB.getSQLValueBDEx(null, "SELECT SUM(CBC_BILLINGCOMPONENTAMOUNT) FROM TBL_MD_CUSTOMERBILLCOMPONENTS "
				+ "WHERE CBC_CUST_ID_REF=? AND CBC_TYPE IN (1,2,11,31,32,33,34,35,36,5,6,7,8) "
				+ "AND CBC_BC_ID_REF IN (SELECT BC_ID FROM TBL_MD_BILLINGCOMPONENTS WHERE BC_ISSUBSIDY=0 AND bc_isinstcomp=1)", custId);
		if (arrear == null)
			throw new AdempiereException("No installable arrear found for this customer.");
		if (arrear.signum() < 0)
			throw new AdempiereException(
					"Error Code(5542): Arear Of This Consumer is In Credit So Bill Installment are Not Allowed");
		// d. Compiere sets the message 5587 "already in queue" here but does NOT stop (it is overwritten later): log only
		int locked = DB.getSQLValue(null, "SELECT COUNT(*) FROM tbl_approvallockunlockposition WHERE alup_billcyc_id_ref IN "
				+ "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND ALUP_MONTHEND_STATUS=0");
		if (locked > 0) {
			int queued = DB.getSQLValue(null, "SELECT COUNT(*) FROM TBL_DOC_INDEX INNER JOIN tbl_billinstallment ON UBI_DOC_ID_REF=DOC_ID "
					+ "WHERE UBI_INSTALLMENTTYPE=11 AND DOC_BILLCYC_ID_REF IN (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) "
					+ "AND DOC_DOCT_ID_REF=23 AND DOC_DOCS_ID_REF IN (7,18,10) AND DOC_ISPOSTED=0 AND UBI_CUST_ID_REF=?", custId);
			if (queued > 0)
				log.info("Error Code(5587): The transaction already in queue. (customer " + custId + ") - Compiere continues");
		}
		// e. instalments still running
		int remaining = DB.getSQLValue(null, "SELECT ci_RemainingInstallments FROM TBL_MD_CUSTOMERINSTALLMENTS "
				+ "WHERE CI_INSTALLMENTTYPE=11 AND ci_RemainingInstallments>0 AND CI_CUST_ID_REF=? AND ROWNUM=1", custId);
		if (remaining > 0)
			throw new AdempiereException("Error Code(5050): Installments remaining for the customer.");
		// f. a document is already submitted / editing allowed in the current cycle
		int doc = DB.getSQLValue(null, "SELECT NVL(MAX(doc_id),0) FROM tbl_doc_index "
				+ "INNER JOIN TBL_BILLINSTALLMENT ON doc_id=ubi_doc_id_ref AND doc_currentversion=ubi_version "
				+ "INNER JOIN tbl_doc_types ON doc_doct_id_ref=doct_id INNER JOIN tbl_doc_status ON doc_docs_id_ref=docs_id "
				+ "WHERE UBI_CUST_ID_REF=? AND doct_name=? AND DOC_BILLCYC_ID_REF=" + CURRENT_CYCLE
				+ " AND docs_name IN ('Submitted','Editing Allowed')", custId, DOC_TYPE);
		if (doc > 0)
			throw new AdempiereException(DOC_TYPE + " form for Customer ID " + custId + " is in Process");
	}

	// ------------------------------------------------------------------ id guard / cleanup

	/**
	 * Defensive guard: stop when rows with this CS_PANELFILTER_ID already exist (sequence behind the data). Nothing is
	 * deleted or overwritten. Call BEFORE writing anything.
	 */
	public static void assertIdFree(int newRec) {
		for (String table : HELPER_TABLES) {
			int n = DB.getSQLValue(null, "SELECT COUNT(*) FROM " + table + " WHERE CS_PANELFILTER_ID=?", newRec);
			if (n > 0)
				throw new AdempiereException("The generated panel id " + newRec + " already exists in " + table
						+ " (Oracle sequence " + CsSequence.SEQ_CUSTOMERDETAIL + " is behind the data). Nothing was changed."
						+ " Please ask the administrator to advance the sequence.");
		}
	}

	/** remove everything written for newRec after a failed preparation (the id is unique, guarded by assertIdFree) */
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
	 * Fill cs_BillInstalment, cs_BI_Button, cs_DDE_User and CS_BIHistory for newRec (port of prt_bln_PrepareBIDoc_BI with
	 * doc id 0 / status "", prt_bln_PrepareUser and prt_bln_BIHistory). CS_CUSTOMERDETAIL and CS_METERINFO are filled by the caller.
	 */
	public static void prepare(int newRec, int custId) {
		prepareEntry(newRec, custId, null, 0);
		prepareHistory(newRec, custId);
	}

	/**
	 * View Detail of a Bill Instalment document of the Customer Services Queue (Compiere prt_bln_setDoc + prt_bln_PrepareBIDoc +
	 * prt_bln_BIHistory + prt_bln_updateDoc, ViewDetail=1): same helper rows as {@link #prepare}, but with the status of the queue
	 * row, isvd=1, the button status of that status and the values of the document (current version; actual amount from version 0).
	 * CS_CUSTOMERDETAIL and CS_METERINFO are filled by the caller.
	 * @throws AdempiereException when the document has no Bill Instalment data
	 */
	public static void prepareViewDetail(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status, 1);
		prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/**
	 * View Details of the finalized queue (window 1000420, Compiere pbl_cls_CSPanelFilterButton pid 1000508 -> prt_bln_setDoc with
	 * prt_bln_PrepareBIDoc_BI(doc) + prt_bln_BIHistory + prt_bln_updateDoc, ViewDetail=1). Same as {@link #prepareViewDetail}, except that
	 * prt_bln_PrepareBIDoc_BI fills ARREAR_AMOUNT and INSTALLABLEAMOUNT with version 0 UBI_DOWNPAYMENT of the document (0 when there is no
	 * such row) instead of the current installable amount ("for view detail of posted records", Compiere 2021-11-01).
	 */
	public static void prepareViewDetailFinalized(int newRec, int custId, int docId, String status) {
		prepareViewDetail(newRec, custId, docId, status);
		BigDecimal v0 = DB.getSQLValueBD(null, "SELECT UBI_DOWNPAYMENT FROM tbl_BillInstallment WHERE UBI_Version=0 AND ubi_cust_id_ref=? "
				+ "AND UBI_doc_id_ref=?", custId, docId);
		BigDecimal installable = v0 == null ? BigDecimal.ZERO : v0;
		DB.executeUpdateEx("UPDATE cs_BillInstalment SET ARREAR_AMOUNT=?, INSTALLABLEAMOUNT=? WHERE cs_Billinstalment_id=?",
				new Object[] { installable, installable, newRec }, null);
	}

	/**
	 * Edit Transaction (Compiere pid 1000849 = same branch as View Detail with ViewDetail=0): same helper rows as
	 * {@link #prepareViewDetail}, but isvd=0 so the form is editable. The status of the queue row ('Editing Allowed') gives button status 0.
	 */
	public static void prepareEdit(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status, 0);
		prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/** was prt_bln_updateDoc, branch Bill Instalment: values of the document into the entry row and the authorisation name */
	private static void applyDocument(int newRec, int docId) {
		BigDecimal v0 = DB.getSQLValueBD(null, "SELECT UBI_DownPayment FROM tbl_BillInstallment WHERE UBI_Version=0 AND UBI_Doc_ID_Ref=?",
				docId);
		if (v0 == null)
			throw new AdempiereException("Bill Instalment document " + docId + " has no data (version 0 not found).");
		List<Object> cur = DB.getSQLValueObjectsEx(null, "SELECT UBI_DownPayment,UBI_NOOFINSTALLMENT,UBI_AMOUNTPERINSTALLMENTS,"
				+ "UBI_MarkupAmount,NVL(DOC_PREAPPROVEDREFNO,' ') FROM tbl_BillInstallment "
				+ "INNER JOIN tbl_doc_index ON doc_id=UBI_Doc_ID_Ref AND DOC_CURRENTVERSION=ubi_version AND doc_doct_id_ref=23 "
				+ "AND doc_id=?", docId);
		if (cur == null || cur.isEmpty())
			throw new AdempiereException("Bill Instalment document " + docId + " has no current version.");
		int markup = toInt(cur.get(3));
		DB.executeUpdateEx("UPDATE cs_Billinstalment SET ACTUAL_AMOUNT=?,DOWN_PAYMENT=?,NO_OF_INSTALMENT=?,AMOUNT_PER_INSTALMENT=?,"
				+ "MARKUP_AMOUNT=?,APPLY_MARKUP=?,Doc_ID=? WHERE cs_Billinstalment_id=?",
				new Object[] { v0.intValue(), toInt(cur.get(0)), toInt(cur.get(1)), toInt(cur.get(2)), markup, markup == 0 ? "N" : "Y",
						docId, newRec },
				null);
		DB.executeUpdateEx("UPDATE CS_DDE_USER SET AUTH_NAME=? WHERE Cs_PanelFilter_Id=?",
				new Object[] { String.valueOf(cur.get(4)), newRec }, null);
	}

	/** Compiere: Submitted = 1, Approved / Rejected = 2, otherwise 0 */
	static int buttonStatus(String status) {
		if ("Submitted".equalsIgnoreCase(status))
			return 1;
		if ("Approved".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status))
			return 2;
		return 0;
	}

	private static void prepareEntry(int newRec, int custId, String status, int isvd) {
		BigDecimal balanceBD = DB.getSQLValueBDEx(null, "SELECT CA_TOTALACCOUNTBALANCE FROM TBL_MD_CUSTOMERACCOUNT WHERE CA_CUST_ID_REF=?", custId);
		double balance = balanceBD == null ? 0 : balanceBD.doubleValue();
		BigDecimal arrearBD = DB.getSQLValueBDEx(null, "SELECT NVL(SUM(NVL(CBC_BILLINGCOMPONENTAMOUNT,0)),0) FROM TBL_MD_CUSTOMERBILLCOMPONENTS "
				+ "WHERE CBC_BC_ID_REF IN (SELECT BC_ID FROM TBL_MD_BILLINGCOMPONENTS WHERE BC_ISINSTCOMP=1) "
				+ "AND CBC_TYPE IN (1,2,11,31,32,33,34,35,36,5,6,7,8) AND CBC_CUST_ID_REF=?", custId);
		double arrear = arrearBD == null ? 0 : arrearBD.doubleValue();
		// installable amount = the smaller of arrear and account balance, rounded
		long minValue = Math.round(arrear < balance ? arrear : balance);

		DB.executeUpdateEx("DELETE FROM cs_BillInstalment WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("DELETE FROM cs_BI_Button WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("DELETE FROM cs_DDE_User WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);

		DB.executeUpdateEx("INSERT INTO cs_BillInstalment(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "CS_BILLINSTALMENT_ID,Cs_PanelFilter_Id,doc_id,Status,ACTUAL_AMOUNT,DOWN_PAYMENT,NO_OF_INSTALMENT,"
				+ "AMOUNT_PER_INSTALMENT,APPLY_MARKUP,MARKUP_AMOUNT,isvd,cust_id_ref,ARREAR_AMOUNT,INSTALLABLEAMOUNT) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y',?,?,0,?,?,?,0,0,'N',0,?,?,?,?)",
				new Object[] { newRec, newRec, status == null ? "" : status, minValue, minValue, isvd, custId, minValue, minValue }, null);
		DB.executeUpdateEx("INSERT INTO cs_BI_Button(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Print_Trans,Print_RevisedBill,Submit,Approve,Reject,AllowEdit,CS_Button_ID,Cs_PanelFilter_Id,BStatus) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N','N','N','N','N','N',?,?,?)",
				new Object[] { newRec, newRec, buttonStatus(status) }, null);
		DB.executeUpdateEx("INSERT INTO cs_DDE_User(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Trans_Pre_Approved,By_User,ADCTION,Ref_No,CS_User_ID,Cs_PanelFilter_Id) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N',1,Sysdate,0,?,?)", new Object[] { newRec, newRec }, null);
	}

	/** one approved Bill Instalment document of the customer (current billing cycle) */
	private static final class HistoryDoc {
		int docId;
		int month;
		Object approvedBy;
		Timestamp date;
		int year;
	}

	/** was prt_bln_BIHistory */
	static void prepareHistory(int newRec, int custId) {
		DB.executeUpdateEx("DELETE FROM CS_BIHISTORY WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);

		int doctId = DB.getSQLValue(null, "SELECT MIN(DOCT_ID) FROM TBL_DOC_TYPES WHERE DOCT_NAME LIKE ?", DOC_TYPE);
		List<HistoryDoc> docs = new ArrayList<>();
		PreparedStatement pstmt = null;
		ResultSet rs = null;
		try {
			pstmt = DB.prepareStatement("SELECT doc_id, TO_CHAR(BILLCYC_MONTH,'MM') MONTH, Doc_usr_ID_Ref, Doc_ExecutionDate, "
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
			throw new AdempiereException("Could not read the installment history: " + e.getMessage(), e);
		} finally {
			DB.close(rs, pstmt);
		}

		// Compiere keeps these variables across the loop: a document without a row keeps the previous values
		int aAmount = 0, dPayment = 0, nInstalment = 0, aPInstalment = 0;
		int lastDdext = 0;
		for (HistoryDoc d : docs) {
			BigDecimal v0 = DB.getSQLValueBD(null, "SELECT UBI_DOWNPAYMENT FROM tbl_BillInstallment WHERE UBI_Version=0 "
					+ "AND ubi_cust_id_ref=? AND UBI_doc_id_ref=?", custId, d.docId);
			if (v0 != null)
				aAmount = v0.intValue();
			List<Object> cur = DB.getSQLValueObjectsEx(null, "SELECT UBI_DOWNPAYMENT,UBI_NOOFINSTALLMENT,UBI_AMOUNTPERINSTALLMENTS "
					+ "FROM tbl_BillInstallment INNER JOIN tbl_doc_index ON doc_id=UBI_doc_id_ref AND UBI_Version=DOC_CURRENTVERSION "
					+ "WHERE UBI_Doc_ID_Ref=? AND ubi_cust_id_ref=?", d.docId, custId);
			if (cur != null && !cur.isEmpty()) {
				dPayment = toInt(cur.get(0));
				nInstalment = toInt(cur.get(1));
				aPInstalment = toInt(cur.get(2));
			}
			int paidInstalment = nInstalment; // approved documents: all instalments counted as paid, balance 0
			int ddext = CsSequence.nextId(CsSequence.SEQ_BIHISTORY);
			String billMonth = (d.month >= 1 && d.month <= 12 ? MONTHS[d.month - 1] : "") + d.year;
			DB.executeUpdateEx("INSERT INTO CS_BIHistory(Ad_Org_Id,Ad_Client_ID,Created,Updated,CreatedBy,UpdatedBy,isActive,"
					+ "DDExt_ID,CS_PanelFilter_ID,Transaction_Date,Bill_Month,Approve_By,ACTUAL_AMOUNT,DOWN_PAYMENT,"
					+ "NO_OF_INSTALMENT,AMOUNT_PER_INSTALMENT,PAID_INSTALMENT,BALANCE_AMOUNT) "
					+ "VALUES(0,0,sysdate,sysdate,0,0,'Y',?,?,TRUNC(?),?,?,?,?,?,?,?,0)",
					new Object[] { ddext, newRec, d.date, billMonth, d.approvedBy, aAmount, dPayment, nInstalment, aPInstalment,
							paidInstalment },
					null);
			lastDdext = ddext;
		}

		// Remaining instalments: update the row WE inserted last (Compiere used MAX(DDExt_ID) of the whole table)
		if (lastDdext > 0) {
			BigDecimal rem = DB.getSQLValueBD(null, "SELECT CI_REMAININGINSTALLMENTS FROM tbl_md_CustomerInstallments "
					+ "WHERE CI_Cust_ID_Ref=? AND CI_INSTALLMENTTYPE=11", custId);
			int paid = nInstalment;
			int balance = 0;
			if (rem != null) {
				paid = nInstalment - rem.intValue();
				balance = rem.intValue() * aPInstalment;
			}
			DB.executeUpdateEx("UPDATE CS_BIHistory SET PAID_INSTALMENT=?,BALANCE_AMOUNT=? WHERE DDExt_ID=?",
					new Object[] { paid, balance, lastDdext }, null);
		}
	}

	private static int toInt(Object o) {
		return o instanceof Number ? ((Number) o).intValue() : 0;
	}
}
