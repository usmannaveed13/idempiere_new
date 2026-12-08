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
 * UI-independent port of the Compiere "PTVFA Submit" (AD_Process 1000402, window 1000385 "PTV Fee Adjustment"):
 * <ul>
 * <li>pbl_cls_CSStateManager.submitPTVFeeAdj (E:\cs\pbl_cls_CSStateManager.java line 1718)</li>
 * <li>pbl_cls_PTVFeeAdjustment checks ({@link PtvFeeAdjustmentChecks})</li>
 * <li>pbl_cls_CSDocument.pbl_int_prepareDoc (line 44) and pbl_int_UpdateDoc (line 397) with table TBL_AdjustPTVFee
 * (same pair as {@link WithdrawInstalmentSubmit}: document OU = customer OU, history action 11)</li>
 * </ul>
 * All writes run in ONE transaction; any failure rolls everything back and throws an {@link AdempiereException} with the Compiere text.
 * <p>
 * Notes:
 * <ul>
 * <li>Tariff must be 1, 2, 3, 4, 5, 6, 76 or 79 (5100). Type 2 (exempt): no value checks, months / sets / amount stay 0.</li>
 * <li>Version 0 of TBL_AdjustPTVFee stores the customer's TOTAL sets in UPTVF_NoOfTVSets (Compiere quirk, kept); version n the entered sets.</li>
 * <li>Empty numeric fields count as 0 (Compiere: a parse error stopped reading the rest of the row silently).</li>
 * <li>Difference: after success the form is set to 'Submitted' with BSTATUS 1 (Compiere has that update commented out and only closed the
 * window), so Submit cannot be pressed twice - same as the Bill Instalment port.</li>
 * </ul>
 */
public final class PtvFeeAdjustmentSubmit {

	private static final CLogger log = CLogger.getCLogger(PtvFeeAdjustmentSubmit.class);

	public static final int PROCESS_ID = 1000402;
	public static final String SUCCESS = "Submitted successfully";

	private static final int DOCS_ALLOW_EDIT = 7;
	private static final int DOCS_SUBMITTED = 18;
	private static final int DOCS_PREPARED = 21;
	private static final int DOCA_SUBMIT = 11;
	private static final int[] TARIFFS = { 1, 2, 3, 4, 5, 6, 76, 79 };

	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";

	/** texts of E:\cs\ErrorDescription.java */
	private static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5003, "Invalid Document Status.Document Must be in (Prepare)/(Editing Allowed) Status.");
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5010, "Customer Record Not Found.");
		ERRORS.put(5011, "No. Record Exsisted.");
		ERRORS.put(5020, "No.of Months should be less than or equal to 24.");
		ERRORS.put(5021, "Adjusted Amount must be the Multiple of 25(for Domestic Tariff) or 50((for all other tariffs).");
		ERRORS.put(5022, "No. of TV sets must be less or equal to Total No. of TV sets. in case of Credit.");
		ERRORS.put(5023, "Adjusted Amount must be Non-Zero.");
		ERRORS.put(5067, "Form for this Customer is in process.");
		ERRORS.put(5100, "PTV FEE IS NOT APPLICABLE FOR THIS TARIFF");
	}

	private PtvFeeAdjustmentSubmit() {
	}

	/**
	 * @param recID  Record_ID of the clicked button row = CS_PANELFILTER_ID of the helper rows
	 * @param userId AD_User_ID of the session
	 * @return {@link #SUCCESS}
	 * @throws AdempiereException with the Compiere error text; nothing is written in that case
	 */
	public static String submit(int recID, int userId) {
		int custId = DB.getSQLValue(null, "SELECT Cust_id_ref FROM CS_PTVFeeAdj WHERE CS_PAnelFilter_ID=?", recID);
		if (custId <= 0)
			throw error(5010);
		int aSets = Math.max(0, DB.getSQLValue(null, "SELECT case when NVL(cust_nooftvsets,0) = 999 then 0 else NVL(cust_nooftvsets,0) end "
				+ "FROM tbl_md_customers WHERE cust_id=?", custId));

		List<Object> row = DB.getSQLValueObjectsEx(null, "SELECT AdjType, No_of_Sets, No_of_Months, Amount, Exempt_Fee, STATUS, NVL(DOC_ID,0), "
				+ "TOTAL_SETS, MULTIPLAYVALUE FROM CS_PTVFeeAdj WHERE CS_PANELFILTER_ID=?", recID);
		if (row == null || row.isEmpty())
			throw error(5011);
		int dbrCrdType = PtvFeeAdjustment.toInt(row.get(0));
		int nSets = 0, nMonths = 0, aAmount = 0;
		if (dbrCrdType != 2) {
			nSets = PtvFeeAdjustment.toInt(row.get(1));
			nMonths = PtvFeeAdjustment.toInt(row.get(2));
			aAmount = PtvFeeAdjustment.toInt(row.get(3));
		}
		String exemptFee = "Y".equals(row.get(4) == null ? null : row.get(4).toString()) ? "1" : "0";
		String status = row.get(5) == null ? null : row.get(5).toString();
		int docID = PtvFeeAdjustment.toInt(row.get(6));
		int tTvs = PtvFeeAdjustment.toInt(row.get(7));
		int mulVal = PtvFeeAdjustment.toInt(row.get(8));
		if (docStatusCheck(docID) != 0)
			throw error(5003);
		if (!(status == null || status.equals("") || status.equals("Editing Allowed")))
			throw error(5003);

		// tariff (Compiere: lescoprod.tbl_md_customers / tbl_md_tariffs)
		String trf = DB.getSQLValueString(null, "SELECT trf_Code FROM tbl_md_customers INNER JOIN tbl_md_tariffs ON cust_trf_id_ref = trf_id "
				+ "WHERE cust_id = ?", custId);
		int trfCode;
		try {
			trfCode = Integer.parseInt(trf == null ? "" : trf.trim());
		} catch (NumberFormatException e) {
			trfCode = -1;
		}
		boolean allowed = false;
		for (int t : TARIFFS)
			allowed |= t == trfCode;
		if (!allowed)
			throw error(5100);

		if (dbrCrdType != 2) {
			int[] codes = new PtvFeeAdjustmentChecks(dbrCrdType, aAmount, nMonths, mulVal == 35, aSets, nSets).pbl_int_perfromChecks();
			if (codes[0] != 0)
				throw error(codes);
		}

		String trxName = Trx.createTrxName("PTVSubmit");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			if ((status == null || status.equals("")) && docID == 0) {
				if (PtvFeeAdjustment.isDocInProcess(custId, trxName))
					throw error(5067);
				docID = prepareDoc(trxName, custId, dbrCrdType, tTvs, nMonths, aAmount, exemptFee, userId);
			}
			if (docID == 0)
				throw error(5004);
			int ver = 1;
			if (status != null && status.equals("Editing Allowed")) {
				List<Object> v = DB.getSQLValueObjectsEx(trxName, "SELECT UPTVF_Version FROM TBL_AdjustPTVFee WHERE UPTVF_Doc_ID_Ref=? "
						+ "AND UPTVF_Version=(SELECT DOC_CURRENTVERSION FROM tbl_doc_index WHERE Doc_ID=?)", docID, docID);
				if (v == null || v.isEmpty())
					throw error(5004);
				ver = PtvFeeAdjustment.toInt(v.get(0)) + 1;
			}
			int rc = updateDoc(trxName, docID, custId, ver, dbrCrdType, nSets, nMonths, aAmount, exemptFee, userId);
			if (rc != 0)
				throw error(rc);
			// form state (see class comment): Submit disabled by @BSTATUS@!0 & @BSTATUS@!4
			DB.executeUpdateEx("UPDATE CS_PTVFEEADJ SET STATUS='Submitted', DOC_ID=? WHERE CS_PANELFILTER_ID=?", new Object[] { docID, recID },
					trxName);
			DB.executeUpdateEx("UPDATE CS_PTVFA_BUTTON SET BSTATUS=1 WHERE CS_PANELFILTER_ID=?", new Object[] { recID }, trxName);
			try {
				trx.commit(true);
			} catch (java.sql.SQLException e) {
				log.log(Level.WARNING, "commit", e);
				throw error(5004);
			}
			log.info("PTV Fee Adjustment document " + docID + " submitted for customer " + custId + " (panel id " + recID + ", version " + ver
					+ ", type " + dbrCrdType + ", amount " + aAmount + ")");
			return SUCCESS;
		} catch (AdempiereException e) {
			trx.rollback();
			throw e;
		} catch (RuntimeException e) {
			trx.rollback();
			log.log(Level.SEVERE, "PTV submit " + recID, e);
			throw new AdempiereException(printError(new int[] { 5004 }) + " " + e.getMessage(), e);
		} finally {
			trx.close();
		}
	}

	/** prt_int_IsDocStatusOK(docId, 18): 0 = ok, 5003 when an existing document is not in Editing Allowed (7) */
	private static int docStatusCheck(int docId) {
		if (docId == 0)
			return 0;
		String old = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (old != null && !old.equals("" + DOCS_ALLOW_EDIT))
			return 5003;
		return 0;
	}

	/**
	 * pbl_int_prepareDoc: new document id, Tbl_Doc_Index (status 21, OU of the customer), Tbl_Doc_Entities and TBL_AdjustPTVFee version 0
	 * (type, TOTAL sets, months, amount, exempt).
	 * @return doc id, 0 on a missing customer (leads to 5004)
	 */
	private static int prepareDoc(String trxName, int custId, int dbrCrdType, int tTvs, int nMonths, int aAmount, String exemptFee, int userId) {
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
				new Object[] { docID, PtvFeeAdjustment.DOC_TYPE, DOCS_PREPARED, ouId, userId }, trxName);
		DB.executeUpdateEx("INSERT INTO Tbl_Doc_Entities(DocE_Doc_ID_Ref,DocE_def_id_Ref,DocE_Cust_Id_Ref,DocE_B_Id_Ref,DocE_ou_id_ref,"
				+ "DocE_ConsumerNo,DocE_f_id_Ref) VALUES(?,0,?,?,?,?,0)", new Object[] { docID, custId, bId, ouId, cNo }, trxName);
		DB.executeUpdateEx("INSERT INTO TBL_AdjustPTVFee(UPTVF_Doc_ID_Ref,UPTVF_Version,UPTVF_DBCRTYPE,UPTVF_NoOfTVSets,UPTVF_NoOfMonths,"
				+ "UPTVF_AdjustmentAmount,UPTVF_IsExemptFromPtvFee) VALUES(?,0,?,?,?,?,?)",
				new Object[] { docID, dbrCrdType, tTvs, nMonths, aAmount, Integer.valueOf(exemptFee) }, trxName);
		return docID;
	}

	/**
	 * pbl_int_UpdateDoc for "Submitted": Tbl_Doc_Index (status 18, version+1, OU of the customer), TBL_EOPS_RESPONSE_STATUS,
	 * Tbl_Doc_History (action 11) and TBL_AdjustPTVFee version ver.
	 * @return 0 or 5004
	 */
	private static int updateDoc(String trxName, int docID, int custId, int ver, int dbrCrdType, int nSets, int nMonths, int aAmount,
			String exemptFee, int userId) {
		try {
			int ouId = Math.max(0, DB.getSQLValueEx(trxName, "SELECT cust_ou_id_ref FROM tbl_md_Customers WHERE cust_id=?", custId));
			DB.executeUpdateEx("UPDATE Tbl_Doc_Index SET Doc_Usr_Id_ref=?, doc_docS_Id_ref=?, doc_ExecutionDate=sysdate, doc_ou_id_ref=?,"
					+ " Doc_CurrentVersion=Doc_CurrentVersion+1, Doc_isPosted=0 WHERE Doc_id=?",
					new Object[] { userId, DOCS_SUBMITTED, ouId, docID }, trxName);
			DB.executeUpdateEx("UPDATE TBL_EOPS_RESPONSE_STATUS SET STATUS='Rejected', UPDATED_DATE=SYSDATE WHERE Doc_Id_Ref=?",
					new Object[] { docID }, trxName);
			int hVersion = DB.getSQLValueEx(trxName, "SELECT NVL(Max(DocH_Version),0) FROM tbl_Doc_History WHERE docH_doc_id_ref=?", docID);
			hVersion++; // Submitted
			DB.executeUpdateEx("INSERT INTO Tbl_Doc_History(DocH_Doc_ID_Ref,DocH_TimeStamp,DocH_DocS_id_ref,DocH_ou_id_ref,"
					+ "DocH_Usr_Id_ref,DocH_DocA_Id_ref,DocH_Version,DocH_Remarks) VALUES(?,sysdate,?,?,?,?,?,' ')",
					new Object[] { docID, DOCS_SUBMITTED, ouId, userId, DOCA_SUBMIT, hVersion }, trxName);
			DB.executeUpdateEx("INSERT INTO TBL_AdjustPTVFee(UPTVF_Doc_ID_Ref,UPTVF_Version,UPTVF_DBCRTYPE,UPTVF_NoOfTVSets,UPTVF_NoOfMonths,"
					+ "UPTVF_AdjustmentAmount,UPTVF_IsExemptFromPtvFee) VALUES(?,?,?,?,?,?,?)",
					new Object[] { docID, ver, dbrCrdType, nSets, nMonths, aAmount, Integer.valueOf(exemptFee) }, trxName);
		} catch (Exception e) {
			log.log(Level.WARNING, "updateDoc", e);
			return 5004;
		}
		return 0;
	}

	private static AdempiereException error(int... codes) {
		return new AdempiereException(printError(codes));
	}

	/** pbl_str_PrintError(int[]): "RtnError: " + "Error Code(n): text\n" for every non zero code */
	static String printError(int[] codes) {
		StringBuilder sb = new StringBuilder("RtnError: ");
		for (int c : codes) {
			if (c != 0)
				sb.append("Error Code(").append(c).append("): ").append(ERRORS.get(c)).append("\n");
		}
		return sb.toString();
	}
}
