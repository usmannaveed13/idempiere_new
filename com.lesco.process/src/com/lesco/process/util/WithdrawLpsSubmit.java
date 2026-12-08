package com.lesco.process.util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

/**
 * UI-independent port of the Compiere "WLPS Submit" (AD_Process 1000458, window 1000403 "Withdraw LPS"):
 * pbl_cls_CSStateManager.submitWLPS (E:\cs\pbl_cls_CSStateManager.java line 2051), pbl_cls_WithdrawLPS checks (5005) and the
 * pbl_cls_CSDocument prepareDoc / UpdateDoc pair with table TBL_WithdrawLPS (same as PTV / WEFS: document OU = customer OU, history action
 * 11). Version 0 stores the customer's LPS, version n the LPS to withdraw (Compiere). One transaction; any failure rolls everything back.
 * After success the form shows 'Submitted' with BSTATUS 1 (Submit disabled), same as the other ports; Compiere then closed the window.
 */
public final class WithdrawLpsSubmit {

	private static final CLogger log = CLogger.getCLogger(WithdrawLpsSubmit.class);

	public static final int PROCESS_ID = 1000458;
	public static final String SUCCESS = "Submitted successfully";

	private static final int DOCS_ALLOW_EDIT = 7;
	private static final int DOCS_SUBMITTED = 18;
	private static final int DOCS_PREPARED = 21;
	private static final int DOCA_SUBMIT = 11;
	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";

	private static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5003, "Invalid Document Status.Document Must be in (Prepare)/(Editing Allowed) Status.");
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5005, "Withdraw LPS Must Greater than Zero.");
		ERRORS.put(5006, "Withdraw LPS Must be less or equal to LPS.");
		ERRORS.put(5010, "Customer Record Not Found.");
		ERRORS.put(5011, "No. Record Exsisted.");
		ERRORS.put(5067, "Form for this Customer is in process.");
	}

	private WithdrawLpsSubmit() {
	}

	public static String submit(int recID, int userId) {
		String v = WapdaEmpFreeSupplyChecks.first("SELECT cust_id_ref FROM CS_WITHDRAWLPS WHERE CS_PAnelFilter_ID = ?", recID);
		if (v.equals(""))
			throw error(5010);
		int custId = WapdaEmpFreeSupply.toInt(v);

		List<Object> r = DB.getSQLValueObjectsEx(null, "SELECT LPS, WITHDRAW_LPS, STATUS, NVL(DOC_ID,0) FROM CS_WITHDRAWLPS WHERE CS_PANELFILTER_ID = ?",
				recID);
		if (r == null || r.isEmpty())
			throw error(5011);
		int lps = WapdaEmpFreeSupply.toInt(r.get(0));
		int wLps = WapdaEmpFreeSupply.toInt(r.get(1)); // empty = 0 -> 5005 below
		String status = r.get(2) == null ? null : r.get(2).toString();
		int docID = WapdaEmpFreeSupply.toInt(r.get(3));
		if (docStatusCheck(docID) != 0)
			throw error(5003);
		if (lps < wLps)
			throw error(5006);
		if (!(status == null || status.equals("") || status.equals("Editing Allowed")))
			throw error(5003);
		// pbl_cls_WithdrawLPS.pbl_int_perfromChecks
		if (wLps < 1)
			throw error(5005);

		String trxName = Trx.createTrxName("WLPSSubmit");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			if ((status == null || status.equals("")) && docID == 0) {
				if (WithdrawLps.isDocInProcess(custId, trxName))
					throw error(5067);
				docID = prepareDoc(trxName, custId, lps, userId);
			}
			if (docID == 0)
				throw error(5004);
			int ver = 1;
			if (status != null && status.equals("Editing Allowed")) {
				List<Object> cur = DB.getSQLValueObjectsEx(trxName, "SELECT UWLPS_Version FROM TBL_WithdrawLPS WHERE UWLPS_Doc_ID_Ref = ? "
						+ "AND UWLPS_Version = (SELECT DOC_CURRENTVERSION FROM tbl_doc_index WHERE Doc_ID = ?)", docID, docID);
				if (cur == null || cur.isEmpty())
					throw error(5004);
				ver = WapdaEmpFreeSupply.toInt(cur.get(0)) + 1;
			}
			updateDoc(trxName, docID, custId, ver, wLps, userId);
			DB.executeUpdateEx("UPDATE CS_WITHDRAWLPS SET STATUS='Submitted', DOC_ID=? WHERE CS_PANELFILTER_ID=?", new Object[] { docID, recID }, trxName);
			DB.executeUpdateEx("UPDATE CS_WLPS_BUTTON SET BSTATUS=1 WHERE CS_PANELFILTER_ID=?", new Object[] { recID }, trxName);
			try {
				trx.commit(true);
			} catch (java.sql.SQLException e) {
				log.log(Level.WARNING, "commit", e);
				throw error(5004);
			}
			log.info(WithdrawLps.DOC_TYPE + " document " + docID + " submitted for customer " + custId + " (panel id " + recID + ", version " + ver
					+ ", withdraw " + wLps + " of LPS " + lps + ")");
			return SUCCESS;
		} catch (AdempiereException e) {
			trx.rollback();
			throw e;
		} catch (RuntimeException e) {
			trx.rollback();
			log.log(Level.SEVERE, "WLPS submit " + recID, e);
			throw new AdempiereException(printError(new int[] { 5004 }) + " " + e.getMessage(), e);
		} finally {
			trx.close();
		}
	}

	private static int docStatusCheck(int docId) {
		if (docId == 0)
			return 0;
		String old = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (old != null && !old.equals("" + DOCS_ALLOW_EDIT))
			return 5003;
		return 0;
	}

	/** pbl_int_prepareDoc: Tbl_Doc_Index (status 21, customer OU), Tbl_Doc_Entities, TBL_WithdrawLPS version 0 = the customer's LPS */
	private static int prepareDoc(String trxName, int custId, int lps, int userId) {
		int docID = CsSequence.nextId(CsSequence.SEQ_DOC_INDEX);
		List<Object> c = DB.getSQLValueObjectsEx(trxName, "SELECT Cust_b_id_ref,cust_ou_id_ref,cust_consumerNo FROM tbl_md_Customers WHERE cust_id=?",
				custId);
		if (c == null || c.size() < 3 || !(c.get(0) instanceof Number) || !(c.get(1) instanceof Number) || !(c.get(2) instanceof Number))
			return 0;
		int bId = ((Number) c.get(0)).intValue();
		int ouId = ((Number) c.get(1)).intValue();
		long cNo = ((Number) c.get(2)).longValue();
		DB.executeUpdateEx("INSERT INTO Tbl_Doc_Index(Doc_ID,Doc_Doct_id_ref,Doc_Docs_id_ref,Doc_ou_id_ref,Doc_ExecutionDate,"
				+ "Doc_PreApprovedRefNo,Doc_Usr_Id_ref,Doc_PreApprovedDate,Doc_BillCyc_Id_Ref,Doc_CurrentVersion,Doc_isPosted)"
				+ " VALUES(?,(SELECT doct_ID FROM tbl_doc_Types WHERE upper(doct_name)=upper(?)),?,?,sysdate,0,?,sysdate," + CURRENT_CYCLE + ",0,0)",
				new Object[] { docID, WithdrawLps.DOC_TYPE, DOCS_PREPARED, ouId, userId }, trxName);
		DB.executeUpdateEx("INSERT INTO Tbl_Doc_Entities(DocE_Doc_ID_Ref,DocE_def_id_Ref,DocE_Cust_Id_Ref,DocE_B_Id_Ref,DocE_ou_id_ref,"
				+ "DocE_ConsumerNo,DocE_f_id_Ref) VALUES(?,0,?,?,?,?,0)", new Object[] { docID, custId, bId, ouId, cNo }, trxName);
		DB.executeUpdateEx("INSERT INTO TBL_WithdrawLPS(UWLPS_Doc_ID_Ref,UWLPS_Version,UWLPS_AMOUNT) VALUES(?,0,?)", new Object[] { docID, lps },
				trxName);
		return docID;
	}

	/** pbl_int_UpdateDoc "Submitted" + TBL_WithdrawLPS version ver = the LPS to withdraw */
	private static void updateDoc(String trxName, int docID, int custId, int ver, int wLps, int userId) {
		int ouId = Math.max(0, DB.getSQLValueEx(trxName, "SELECT cust_ou_id_ref FROM tbl_md_Customers WHERE cust_id=?", custId));
		DB.executeUpdateEx("UPDATE Tbl_Doc_Index SET Doc_Usr_Id_ref=?, doc_docS_Id_ref=?, doc_ExecutionDate=sysdate, doc_ou_id_ref=?,"
				+ " Doc_CurrentVersion=Doc_CurrentVersion+1, Doc_isPosted=0 WHERE Doc_id=?", new Object[] { userId, DOCS_SUBMITTED, ouId, docID },
				trxName);
		DB.executeUpdateEx("UPDATE TBL_EOPS_RESPONSE_STATUS SET STATUS='Rejected', UPDATED_DATE=SYSDATE WHERE Doc_Id_Ref=?", new Object[] { docID },
				trxName);
		int hVersion = DB.getSQLValueEx(trxName, "SELECT NVL(Max(DocH_Version),0) FROM tbl_Doc_History WHERE docH_doc_id_ref=?", docID) + 1;
		DB.executeUpdateEx("INSERT INTO Tbl_Doc_History(DocH_Doc_ID_Ref,DocH_TimeStamp,DocH_DocS_id_ref,DocH_ou_id_ref,"
				+ "DocH_Usr_Id_ref,DocH_DocA_Id_ref,DocH_Version,DocH_Remarks) VALUES(?,sysdate,?,?,?,?,?,' ')",
				new Object[] { docID, DOCS_SUBMITTED, ouId, userId, DOCA_SUBMIT, hVersion }, trxName);
		DB.executeUpdateEx("INSERT INTO TBL_WithdrawLPS(UWLPS_Doc_ID_Ref,UWLPS_Version,UWLPS_AMOUNT) VALUES(?,?,?)", new Object[] { docID, ver, wLps },
				trxName);
	}

	private static AdempiereException error(int... codes) {
		return new AdempiereException(printError(codes));
	}

	static String printError(int[] codes) {
		StringBuilder sb = new StringBuilder("RtnError: ");
		for (int c : codes) {
			if (c != 0)
				sb.append("Error Code(").append(c).append("): ").append(ERRORS.get(c) == null ? "(no description)" : ERRORS.get(c)).append("\n");
		}
		return sb.toString();
	}
}
