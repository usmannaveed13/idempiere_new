package com.lesco.process.util;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

/**
 * Submit of the window "Withdraw Installment" (AD_Process 1000479, CS_WBI_SUBMIT). Port of Compiere
 * <code>pbl_cls_CSStateManager.submitWBI</code> (E:\cs\pbl_cls_CSStateManager.java 3240-3392; AD_Process 1000479 uses this class, not
 * the _DataEntry copy), <code>pbl_cls_CSDocument.pbl_int_prepareDoc</code> (44) and <code>pbl_int_UpdateDoc</code> (397).
 * <p>
 * Bill Instalment document stored with the withdrawal (UWI_INSTALLMENT_DOC_ID_REF): the LATEST POSTED approved Bill Instalment of the
 * customer of ANY cycle (MAX(doc_id), DOC_ISPOSTED=1, status 10, doc type 23, current version) - the lookup of pbl_cls_CSStateManager.
 * <p>
 * All writes run in ONE transaction; any failure rolls everything back and throws an {@link AdempiereException} with the Compiere text
 * ("RtnError: Error Code(n): description"). Pure Java and SQL: no DB function is involved in Submit.
 */
public final class WithdrawInstalmentSubmit {

	private static final CLogger log = CLogger.getCLogger(WithdrawInstalmentSubmit.class);

	public static final int PROCESS_ID = 1000479;
	public static final String SUCCESS = "Submitted successfully";

	private static final int DOCS_ALLOW_EDIT = 7;
	private static final int DOCS_SUBMITTED = 18;
	/** status given to the new document by prepareDoc (sId=21) */
	private static final int DOCS_PREPARED = 21;
	private static final int DOCA_SUBMIT = 11;

	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";

	private static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5003, "Invalid Document Status.Document Must be in (Prepare)/(Editing Allowed) Status.");
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5010, "Customer Record Not Found.");
		ERRORS.put(5013, "No. of Withdraw Installments must be less or equal to Total remaining Installments.");
		ERRORS.put(5036, "Invalid record.");
		ERRORS.put(5067, "Form for this Customer is in process.");
	}

	private WithdrawInstalmentSubmit() {
	}

	/**
	 * @param recID  Record_ID of the clicked button row = CS_PANELFILTER_ID of the helper rows
	 * @param userId AD_User_ID of the session
	 * @return {@link #SUCCESS}
	 * @throws AdempiereException with the Compiere error text; nothing is written in that case
	 */
	public static String submit(int recID, int userId) {
		String custStr = DB.getSQLValueString(null, "SELECT cust_id_ref FROM CS_WITHDRAWINSTALMENT WHERE CS_PanelFilter_ID=?", recID);
		if (custStr == null || custStr.trim().isEmpty())
			throw error(5010);
		int custId = Integer.parseInt(custStr.trim());

		List<Object> v = DB.getSQLValueObjectsEx(null, "SELECT REMAINING_INSTALLMENT, NO_OF_WITHDRAWINSTALMENT, STATUS, DOC_ID "
				+ "FROM CS_WITHDRAWINSTALMENT WHERE CS_PanelFilter_ID=?", recID);
		if (v == null || v.isEmpty())
			throw error(5036);
		// Compiere swallowed every parse error here (the checks were then skipped); here a missing number is an error (5004)
		if (!(v.get(0) instanceof Number) || !(v.get(1) instanceof Number))
			throw error(5004);
		int tI = ((Number) v.get(0)).intValue(); // remaining
		int wI = ((Number) v.get(1)).intValue(); // to withdraw
		String status = v.get(2) == null ? null : v.get(2).toString();
		int docID = v.get(3) instanceof Number ? ((Number) v.get(3)).intValue() : 0;
		if (docStatusCheck(docID, DOCS_SUBMITTED) != 0)
			throw error(5003);
		// Compiere: no check that wI >= 1 (kept)
		if (tI < wI)
			throw error(5013);
		if (!(status == null || status.equals("") || status.equals("Editing Allowed")))
			throw error(5003);

		// Bill Instalment document of the customer: latest posted one of any cycle
		int biDoc = DB.getSQLValue(null, "SELECT NVL(MAX(doc_id),0) FROM tbl_doc_index INNER JOIN TBL_BILLINSTALLMENT ON doc_id=ubi_doc_id_ref "
				+ "AND doc_currentversion=ubi_version WHERE doc_docs_id_ref=10 AND doc_doct_id_ref=23 AND DOC_ISPOSTED=1 AND UBI_CUST_ID_REF=?",
				custId);
		if (biDoc == 0)
			log.warning("No posted Bill Instalment document found for customer " + custId + " (stored as 0, as Compiere would)");

		String trxName = Trx.createTrxName("WBISubmit");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			if ((status == null || status.equals("")) && docID == 0) {
				if (isDocInProcess(custId, trxName))
					throw error(5067);
				docID = prepareDoc(trxName, custId, tI, biDoc, userId);
			}
			if (docID == 0)
				throw error(5004);
			int ver = 1;
			if ("Editing Allowed".equals(status)) {
				Integer max = latestVersion(trxName, docID);
				if (max == null)
					throw error(5004);
				ver = max + 1;
			}
			int rc = updateDoc(trxName, docID, custId, ver, wI, biDoc, userId);
			if (rc != 0)
				throw error(rc);
			// form state in the same transaction (Compiere has these updates commented out): BSTATUS 1 = Submitted, Submit is disabled
			DB.executeUpdateEx("UPDATE CS_WITHDRAWINSTALMENT SET STATUS='Submitted', DOC_ID=? WHERE CS_PANELFILTER_ID=?",
					new Object[] { docID, recID }, trxName);
			DB.executeUpdateEx("UPDATE CS_WBI_BUTTON SET BSTATUS=1 WHERE CS_PANELFILTER_ID=?", new Object[] { recID }, trxName);
			try {
				trx.commit(true);
			} catch (java.sql.SQLException e) {
				log.log(Level.WARNING, "commit", e);
				throw error(5004);
			}
			log.info("Withdrawal of Instalment document " + docID + " submitted for customer " + custId + " (panel id " + recID
					+ ", version " + ver + ", withdraw " + wI + " of " + tI + ", Bill Instalment doc " + biDoc + ")");
			return SUCCESS;
		} catch (RuntimeException e) {
			trx.rollback();
			throw e;
		} finally {
			trx.close();
		}
	}

	/** prt_int_IsDocStatusOK(docId, 18): 0 = ok, 5003 when the document exists and is not in Editing Allowed (7) */
	private static int docStatusCheck(int docId, int newStatus) {
		if (docId == 0 && newStatus == DOCS_SUBMITTED)
			return 0;
		String old = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (old != null && !old.equals("" + DOCS_ALLOW_EDIT))
			return 5003;
		return 0;
	}

	private static Integer latestVersion(String trxName, int docID) {
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("SELECT UWI_Version FROM TBL_WITHDRAWInstallment WHERE UWI_Doc_id_Ref=? AND UWI_Version="
					+ "(SELECT MAX(UWI_Version) FROM TBL_WITHDRAWInstallment WHERE UWI_Doc_id_Ref=?)", trxName);
			ps.setInt(1, docID);
			ps.setInt(2, docID);
			rs = ps.executeQuery();
			return rs.next() ? rs.getInt(1) : null;
		} catch (java.sql.SQLException e) {
			log.log(Level.WARNING, "version lookup", e);
			throw error(5004);
		} finally {
			DB.close(rs, ps);
		}
	}

	/** prt_bln_isDocInProcess for the generic branch (tbl_doc_entities); an SQL error is an error here (Compiere: treated as false) */
	private static boolean isDocInProcess(int custId, String trxName) {
		int doc = DB.getSQLValueEx(trxName, "SELECT NVL(MAX(doc_id),0) FROM tbl_doc_index INNER JOIN tbl_doc_entities ON doc_id=doce_doc_id_ref "
				+ "INNER JOIN tbl_doc_types ON doc_doct_id_ref=doct_id INNER JOIN tbl_doc_status ON doc_docs_id_ref=docs_id "
				+ "WHERE doce_cust_id_ref=? AND doct_name=? AND DOC_BILLCYC_ID_REF=" + CURRENT_CYCLE
				+ " AND docs_name IN ('Submitted','Editing Allowed')", custId, WithdrawInstalment.DOC_TYPE);
		return doc > 0;
	}

	/**
	 * pbl_int_prepareDoc: new document id (Oracle sequence TBL_DOC_INDEX_DOC_ID), Tbl_Doc_Index (status 21), Tbl_Doc_Entities and
	 * TBL_WITHDRAWInstallment version 0 (UWI_NOOFWITHDRAWINTALLMENT = the REMAINING instalments, Compiere quirk).
	 * @return doc id, 0 on a missing customer (Compiere: leads to 5004)
	 */
	private static int prepareDoc(String trxName, int custId, int remaining, int biDoc, int userId) {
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
				new Object[] { docID, WithdrawInstalment.DOC_TYPE, DOCS_PREPARED, ouId, userId }, trxName);
		DB.executeUpdateEx("INSERT INTO Tbl_Doc_Entities(DocE_Doc_ID_Ref,DocE_def_id_Ref,DocE_Cust_Id_Ref,DocE_B_Id_Ref,DocE_ou_id_ref,"
				+ "DocE_ConsumerNo,DocE_f_id_Ref) VALUES(?,0,?,?,?,?,0)", new Object[] { docID, custId, bId, ouId, cNo }, trxName);
		DB.executeUpdateEx("INSERT INTO TBL_WITHDRAWInstallment(UWI_Doc_id_Ref,UWI_Version,UWI_NOOFWITHDRAWINTALLMENT,"
				+ "UWI_INSTALLMENT_DOC_ID_REF) VALUES(?,0,?,?)", new Object[] { docID, remaining, biDoc }, trxName);
		return docID;
	}

	/**
	 * pbl_int_UpdateDoc for "Submitted": Tbl_Doc_Index (status 18, version+1, OU of the customer), TBL_EOPS_RESPONSE_STATUS,
	 * Tbl_Doc_History (action 11) and TBL_WITHDRAWInstallment version ver.
	 * @return 0 or 5004
	 */
	private static int updateDoc(String trxName, int docID, int custId, int ver, int wI, int biDoc, int userId) {
		try {
			String ouStr = DB.getSQLValueStringEx(trxName, "SELECT cust_ou_id_ref FROM tbl_md_Customers WHERE cust_id=?", custId);
			int ouId = (ouStr == null || ouStr.equals("")) ? 0 : Integer.parseInt(ouStr);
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
			DB.executeUpdateEx("INSERT INTO TBL_WITHDRAWInstallment(UWI_Doc_id_Ref,UWI_Version,UWI_NOOFWITHDRAWINTALLMENT,"
					+ "UWI_INSTALLMENT_DOC_ID_REF) VALUES(?,?,?,?)", new Object[] { docID, ver, wI, biDoc }, trxName);
		} catch (Exception e) {
			log.log(Level.WARNING, "updateDoc", e);
			return 5004;
		}
		return 0;
	}

	private static AdempiereException error(int code) {
		return new AdempiereException("RtnError: Error Code(" + code + "): " + ERRORS.get(code) + "\n");
	}
}
