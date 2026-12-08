package com.lesco.process.util;

import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;

/**
 * Change MDI History (CMH, doc type 174), Customer Services Panel button "Change MDI History" (AD_Process 1002703), window 1001173
 * (new / editing allowed) and 1001175 (view). Port of Compiere (E:\cs):
 * <ul>
 * <li><code>pbl_cls_CSPanelFilterButton</code>: RunProcess branch pid == 1002703 (line 130), prt_bln_setDoc CMH part (1182),
 * prt_bln_PrepareMDI_history (1660)</li>
 * <li><code>pbl_cls_CSPanelFilterButton_DataEntry</code>: prt_bln_setDoc CMH part (1013), prt_bln_PrepareCMHDoc (2028), prt_bln_updateDoc CMH
 * (1438)</li>
 * </ul>
 * Compiere has no "form in process" check for this button (commented out) and no user / history rows. Not ported:
 * pbl_cls_CSBillingDetail.pbl_dbl_getTotalAmountDue in prt_bln_PrepareMDI_history (its result was never used).
 * Intended difference: SQL errors while preparing are shown and the rows of the new id are removed (Compiere swallowed them).
 */
public final class ChangeMdiHistory {

	private static final CLogger log = CLogger.getCLogger(ChangeMdiHistory.class);

	/** Customer Services Panel button "Change MDI History" */
	public static final int PROCESS_ID = 1002703;
	/** new form / Editing Allowed */
	public static final int AD_WINDOW_ID = 1001173;
	/** Submitted / Approved / Rejected (read-only view) */
	public static final int AD_WINDOW_ID_VIEW = 1001175;
	/** TBL_DOC_TYPES.DOCT_NAME (DOCT_ID 174) */
	public static final String DOC_TYPE = "Change MDI History";

	public static final String T_CMH = "CS_CHANGE_MDI_HISTORY";
	public static final String T_CMH_BUTTON = "CS_CNG_MDI_HIS_BUTTON";

	private static final String[] HELPER_TABLES = { BillInstalment.T_CUSTOMERDETAIL, BillInstalment.T_METERINFO, T_CMH, T_CMH_BUTTON };

	public static final String NOT_MDI = "The consumer does not have an MDI, so this customer is unable to proceed with the transaction.";

	private ChangeMdiHistory() {
	}

	/** CS_QUEUE / CS_FQUEUE.UPDATETYPE of a CMH document */
	public static boolean isCmh(String type) {
		return type != null && DOC_TYPE.equalsIgnoreCase(type.trim());
	}

	/** Compiere branch pid == 1002703: the tariff must have 2 time slices (MDI customer) */
	public static void checkEligibility(int custId) {
		int slices = DB.getSQLValue(null, "SELECT TRF_NOOFTIMESLICES FROM TBL_MD_CUSTOMERS INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_REF "
				+ "WHERE CUST_ID = ?", custId);
		if (slices != 2)
			throw new AdempiereException(NOT_MDI);
	}

	/** window for a queue row: Submitted / Approved / Rejected = view window, otherwise the edit window (DataEntry prt_bln_setDoc) */
	public static int windowFor(String status) {
		String s = status == null ? "" : status.trim();
		return s.equals("Approved") || s.equals("Rejected") || s.equals("Submitted") ? AD_WINDOW_ID_VIEW : AD_WINDOW_ID;
	}

	// ------------------------------------------------------------------ id guard / cleanup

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

	/** panel button: prt_bln_PrepareMDI_history with status "" (empty form, Submit disabled until "Show") */
	public static void prepare(int newRec, int custId) {
		insertRows(newRec, custId, 0, 0, "N");
	}

	/**
	 * Finalized View Details (panel class, status always 'Approved'): prt_bln_PrepareMDI_history; for Approved / Rejected the values of the
	 * document's current version are copied into the form (STATUS = the numeric document status, Compiere quirk kept).
	 */
	public static void prepareFinalized(int newRec, int custId, int docId, String status) {
		int bSts = buttonStatus(status);
		insertRows(newRec, custId, 1, bSts, "N");
		if (bSts == 2)
			copyDocument(newRec, docId);
	}

	/**
	 * Queue View Detail / Edit Transaction: prt_bln_PrepareCMHDoc (Submit 'N' for Submitted / Approved / Rejected, else 'Y') then
	 * prt_bln_updateDoc CMH: values of the document's current version, Submit 'N' when the document is Submitted (18) or Approved (10).
	 */
	public static void prepareQueue(int newRec, int custId, int docId, String status, int isvd) {
		int bSts = buttonStatus(status);
		insertRows(newRec, custId, isvd, bSts, bSts == 1 || bSts == 2 ? "N" : "Y");
		// MAX over no row gives NULL = 0 here
		int docStatus = DB.getSQLValueEx(null, "SELECT MAX(doc_docs_id_Ref) FROM tbl_mr_mdi_change_history INNER JOIN TBL_DOC_INDEX "
				+ "ON DOC_ID = MMCH_DOC_ID_REF AND DOC_CURRENTVERSION = MMCH_VERSION WHERE DOC_ID = ?", docId);
		if (docStatus <= 0)
			throw new AdempiereException(DOC_TYPE + " document " + docId + " has no data.");
		String view = docStatus == 18 || docStatus == 10 ? "N" : "Y";
		copyDocument(newRec, docId);
		DB.executeUpdateEx("UPDATE cs_cng_mdi_his_button SET submit = ? WHERE CS_PANELFILTER_ID = ?", new Object[] { view, newRec }, null);
	}

	/** Compiere: Submitted = 1, Approved / Rejected = 2, otherwise 0 */
	static int buttonStatus(String status) {
		if ("Submitted".equalsIgnoreCase(status))
			return 1;
		if ("Approved".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status))
			return 2;
		return 0;
	}

	/** the two insert statements of prt_bln_PrepareMDI_history / prt_bln_PrepareCMHDoc (status 0, show 'Y') */
	private static void insertRows(int newRec, int custId, int isvd, int bSts, String submit) {
		DB.executeUpdateEx("DELETE FROM cs_change_mdi_history WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("DELETE FROM cs_cng_mdi_his_button WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("INSERT INTO cs_change_mdi_history(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "cs_change_mdi_history_id,cs_panelfilter_id,status,doc_id,billcyc,isvd,cust_id_ref,old_peak_mdi,old_offpeak_mdi,new_peak_mdi,"
				+ "new_offpeak_mdi,show) VALUES(0,0,Sysdate,0,Sysdate,0,'Y',?,?,'0',NULL,NULL,?,?,NULL,NULL,NULL,NULL,'Y')",
				new Object[] { newRec, newRec, isvd, custId }, null);
		DB.executeUpdateEx("INSERT INTO cs_cng_mdi_his_button(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "submit,approve,reject,allowedit,cs_cng_mdi_his_button_id,cs_panelfilter_id,bstatus) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y',?,'N','N','N',?,?,?)", new Object[] { submit, newRec, newRec, bSts }, null);
	}

	/** billing cycle, old / new MDI, status (numeric document status) and doc id of the document's current version */
	private static void copyDocument(int newRec, int docId) {
		DB.executeUpdateEx("UPDATE cs_change_mdi_history SET (billcyc, OLD_PEAK_MDI, OLD_OFFPEAK_MDI, NEW_PEAK_MDI, NEW_OFFPEAK_MDI, STATUS, DOC_ID) = "
				+ "(SELECT MMCH_BILLCYC_ID_REF, MMCH_MDI_PEAK, MMCH_MDI_OFFPEAK, MMCH_MDI_PEAK_UPDATED, MMCH_MDI_OFFPEAK_UPDATED, doc_docs_id_Ref, DOC_ID "
				+ "FROM tbl_mr_mdi_change_history INNER JOIN TBL_DOC_INDEX ON DOC_ID = MMCH_DOC_ID_REF AND DOC_CURRENTVERSION = MMCH_VERSION "
				+ "WHERE DOC_ID = ?) WHERE CS_PANELFILTER_ID = ?", new Object[] { docId, newRec }, null);
	}
}
