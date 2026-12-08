package com.lesco.process.util;

import java.math.BigDecimal;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;

/**
 * UI-independent logic of the Customer Services Panel button "Withdraw Installments" (AD_Process 1000354): eligibility checks and
 * preparation of the helper rows that AD window 1000414 "Withdraw Installment" shows; also the View Detail / Edit Transaction loading of
 * a "Withdrawal of Instalment" document of the Customer Services Queue.
 * Port of Compiere <code>pbl_cls_CSPanelFilterButton</code> branch pid==1000354, prt_bln_PrepareWBIDoc, prt_bln_updateDoc (WBI) and
 * prt_bln_BIHistory, and of the <code>_DataEntry</code> copy for the queue (E:\cs). The Customer Detail and Meter rows are filled by
 * CSPanelFilterButton (shared code of the Details and Bill Instalment buttons); the history tab is the Bill Instalment history.
 * <p>
 * Differences from Compiere (same as Bill Instalment, agreed): IDs come from {@link CsSequence}; SQL uses bind parameters; errors are
 * thrown with the Compiere text instead of being swallowed; the private agriculture check (5526) is not done, because it is switched
 * off in the class that AD_Process 1000354 uses.
 */
public final class WithdrawInstalment {

	private static final CLogger log = CLogger.getCLogger(WithdrawInstalment.class);

	/** AD_Process_ID of the button */
	public static final int PROCESS_ID = 1000354;
	/** AD_Window_ID of the window "Withdraw Installment" */
	public static final int AD_WINDOW_ID = 1000414;
	/** CS_QUEUE.UPDATETYPE and TBL_DOC_TYPES.DOCT_NAME (DOCT_ID 24) */
	public static final String DOC_TYPE = "Withdrawal of Instalment";

	public static final String T_WITHDRAW = "CS_WITHDRAWINSTALMENT";
	public static final String T_BUTTON = "CS_WBI_BUTTON";

	/** tables keyed by CS_PANELFILTER_ID = newRec */
	private static final String[] HELPER_TABLES = { BillInstalment.T_CUSTOMERDETAIL, BillInstalment.T_METERINFO, T_WITHDRAW,
			BillInstalment.T_DDE_USER, T_BUTTON, BillInstalment.T_BIHISTORY };

	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";

	private WithdrawInstalment() {
	}

	/**
	 * Pre-checks of the Compiere branch, same order and texts.
	 * @throws AdempiereException with the text to show when the window must not be opened
	 */
	public static void checkEligibility(int custId) {
		// ci_RemainingInstallments > 0 is required: a row with 0 remaining does not count
		int remaining = DB.getSQLValue(null, "SELECT ci_RemainingInstallments FROM TBL_MD_CUSTOMERINSTALLMENTS "
				+ "WHERE CI_INSTALLMENTTYPE=11 AND ci_RemainingInstallments>0 AND CI_CUST_ID_REF=? AND ROWNUM=1", custId);
		if (remaining <= 0)
			throw new AdempiereException("Error Code(5051): No Installments remaining for the Customer.");
		// prt_bln_isDocInProcess(cust, "Withdrawal of Instalment")
		int doc = DB.getSQLValue(null, "SELECT NVL(MAX(doc_id),0) FROM tbl_doc_index INNER JOIN tbl_doc_entities ON doc_id=doce_doc_id_ref "
				+ "INNER JOIN tbl_doc_types ON doc_doct_id_ref=doct_id INNER JOIN tbl_doc_status ON doc_docs_id_ref=docs_id "
				+ "WHERE doce_cust_id_ref=? AND doct_name=? AND DOC_BILLCYC_ID_REF=" + CURRENT_CYCLE
				+ " AND docs_name IN ('Submitted','Editing Allowed')", custId, DOC_TYPE);
		if (doc > 0)
			throw new AdempiereException(DOC_TYPE + " form for Customer ID " + custId + " is in Process");
	}

	/** stop when rows with this CS_PANELFILTER_ID already exist (sequence behind the data). Nothing is written or deleted. */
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

	/** new document from the panel (status ""): cs_WithdrawInstalment, cs_WBI_Button, cs_DDE_User and the Bill Instalment history */
	public static void prepare(int newRec, int custId) {
		prepareEntry(newRec, custId, null, 0);
		BillInstalment.prepareHistory(newRec, custId);
	}

	/** Queue View Detail (isvd=1): status of the queue row, values of the document */
	public static void prepareViewDetail(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status, 1);
		BillInstalment.prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/** Queue Edit Transaction (isvd=0, editable form; status 'Editing Allowed' gives button status 0) */
	public static void prepareEdit(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status, 0);
		BillInstalment.prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/**
	 * was prt_bln_updateDoc, branch Withdrawal of Instalment: version 0 holds the REMAINING instalments of the document, the current
	 * (highest) version the number of withdrawn instalments. Compiere returned false (silently) when a row was missing.
	 */
	private static void applyDocument(int newRec, int docId) {
		BigDecimal remaining = DB.getSQLValueBD(null,
				"SELECT UWI_NoOfWithdrawIntallment FROM tbl_WithdrawInstallment WHERE UWI_Version=0 AND UWI_Doc_ID_Ref=?", docId);
		if (remaining == null)
			throw new AdempiereException("Withdrawal of Instalment document " + docId + " has no data (version 0 not found).");
		BigDecimal withdrawn = DB.getSQLValueBD(null, "SELECT UWI_NoOfWithdrawIntallment FROM tbl_WithdrawInstallment WHERE UWI_Version="
				+ "(SELECT MAX(UWI_Version) FROM tbl_WithdrawInstallment WHERE UWI_Doc_ID_Ref=?) AND UWI_Doc_ID_Ref=?", docId, docId);
		if (withdrawn == null)
			throw new AdempiereException("Withdrawal of Instalment document " + docId + " has no current version.");
		DB.executeUpdateEx("UPDATE CS_WithdrawInstalment SET NO_OF_WITHDRAWINSTALMENT=?, REMAINING_INSTALLMENT=?, Doc_ID=? WHERE cs_WBI_ID=?",
				new Object[] { withdrawn.intValue(), remaining.intValue(), docId, newRec }, null);
	}

	/** was prt_bln_PrepareWBIDoc + prt_bln_PrepareUser */
	private static void prepareEntry(int newRec, int custId, String status, int isvd) {
		int remaining = Math.max(0, DB.getSQLValue(null,
				"SELECT CI_REMAININGINSTALLMENTS FROM tbl_md_CustomerInstallments WHERE CI_INSTALLMENTTYPE=11 AND CI_Cust_id_Ref=?", custId));

		DB.executeUpdateEx("DELETE FROM cs_WithdrawInstalment WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("DELETE FROM cs_WBI_Button WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("DELETE FROM cs_DDE_User WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);

		// NO_OF_WITHDRAWINSTALMENT starts at 1 (Compiere); the queue loaders overwrite it with the document's value
		DB.executeUpdateEx("INSERT INTO cs_WithdrawInstalment(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "CS_WBI_ID,Cs_PanelFilter_Id,doc_id,Status,NO_OF_WITHDRAWINSTALMENT,REMAINING_INSTALLMENT,isvd,cust_id_ref) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y',?,?,0,?,1,?,?,?)",
				new Object[] { newRec, newRec, status == null ? "" : status, remaining, isvd, custId }, null);
		DB.executeUpdateEx("INSERT INTO cs_WBI_Button(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Print_Trans,Print_RevisedBill,Submit,Approve,Reject,AllowEdit,CS_Button_ID,Cs_PanelFilter_Id,BStatus) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N','N','N','N','N','N',?,?,?)",
				new Object[] { newRec, newRec, BillInstalment.buttonStatus(status) }, null);
		DB.executeUpdateEx("INSERT INTO cs_DDE_User(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Trans_Pre_Approved,By_User,ADCTION,Ref_No,CS_User_ID,Cs_PanelFilter_Id) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N',1,Sysdate,0,?,?)", new Object[] { newRec, newRec }, null);
	}
}
