package com.lesco.process.util;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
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
 * UI-independent port of the Compiere "BI Submit" (AD_Process 1000470):
 * <ul>
 * <li>pbl_cls_CSStateManager.submitBI_1 (E:\cs\pbl_cls_CSStateManager.java line 2614)</li>
 * <li>pbl_cls_BillInstallment.pbl_int_perfromChecks (pbl_cls_BillInstallment.java line 52)</li>
 * <li>pbl_cls_CSDocument.pbl_int_prepareDoc_1 (line 132) and pbl_int_UpdateDoc_1 (line 521)</li>
 * <li>pbl_cls_CSStateManager.prt_bln_isDocInProcess (line 7201) / prt_int_IsDocStatusOK (line 7259)</li>
 * </ul>
 * All writes run in ONE transaction; any failure rolls everything back and throws an {@link AdempiereException}
 * with the Compiere text ("RtnError: Error Code(n): description"). Same tables, columns, values, status ids and versions as
 * Compiere. SQL uses bind parameters. The document id comes from the Oracle sequence TBL_DOC_INDEX_DOC_ID (as in Compiere).
 */
public final class BillInstalmentSubmit {

	private static final CLogger log = CLogger.getCLogger(BillInstalmentSubmit.class);

	public static final int PROCESS_ID = 1000470;
	public static final String SUCCESS = "Submitted successfully";

	/** doc status ids (Compiere m_int_*) */
	private static final int DOCS_ALLOW_EDIT = 7;
	private static final int DOCS_SUBMITTED = 18;
	/** status given to the new document by prepareDoc_1 (Compiere sId=21) */
	private static final int DOCS_PREPARED = 21;
	/** Tbl_Doc_Actions id for "Submit" (Compiere docAction="11") */
	private static final int DOCA_SUBMIT = 11;

	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";

	/** texts of ErrorDescription.java for the codes reachable from this process */
	private static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5002, "Markup Amount Must be non-zero if applicable.");
		ERRORS.put(5003, "Invalid Document Status.Document Must be in (Prepare)/(Editing Allowed) Status.");
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5010, "Customer Record Not Found.");
		ERRORS.put(5012, "No. of Instalment must be greater than one.");
		ERRORS.put(5033, "Down Payment Must be less than Actual Amount to be paid.");
		ERRORS.put(5036, "Invalid record.");
		ERRORS.put(5040, "Down payment Must be greater than zero.");
		ERRORS.put(5067, "Form for this Customer is in process.");
		ERRORS.put(5562, "This user can not install more then 50000 amount ");
		ERRORS.put(5564, "No of installment not be more then 3 for this user. ");
		ERRORS.put(5579, "This user cannot install an amount exceeding 200000. ");
	}

	private BillInstalmentSubmit() {
	}

	/**
	 * @param recID   Record_ID of the clicked button row = CS_PANELFILTER_ID of the helper rows
	 * @param office  office of the user (BillInstalment.officeOf), Compiere int_office
	 * @param userId  AD_User_ID of the session, Compiere m_User_ID
	 * @return {@link #SUCCESS}
	 * @throws AdempiereException with the Compiere error text; nothing is written in that case
	 */
	public static String submit(int recID, int office, int userId) {
		int[] codes;

		// --- read the helper rows (Compiere: userData tables loaded with "Select * ... where CS_PANELFILTER_ID = recID")
		PblDocument doc = new PblDocument();
		List<Object> p = new ArrayList<>();
		p.add(recID);
		doc.setQuery("select cust_id_ref from CS_BILLINSTALMENT where CS_PanelFilter_ID = ?");
		String str = doc.executeQuery(1, p);
		int custId;
		if (!str.equals(""))
			custId = Integer.parseInt(str); // Compiere: NumberFormatException is not caught either
		else
			throw error(5010);
		doc.addNewTable("CS_BILLINSTALMENT", "Select * from CS_BILLINSTALMENT where CS_PANELFILTER_ID = " + recID);
		doc.addNewTable("CS_DDE_USER", "Select * from CS_DDE_USER where CS_PANELFILTER_ID = " + recID);

		int aAmount = 0, aPInstalment = 0, dPayment = 0, nInstalment = 0, mAmount = 0, docID = 0;
		boolean isMarkup = true;
		String status = null;
		if (doc.isNextRowAvailable("CS_BILLINSTALMENT")) {
			boolean badStatus = false;
			try {
				aAmount = Integer.parseInt(doc.getData("CS_BILLINSTALMENT", "ACTUAL_AMOUNT"));
				aPInstalment = Integer.parseInt(doc.getData("CS_BILLINSTALMENT", "AMOUNT_PER_INSTALMENT"));
				dPayment = Integer.parseInt(doc.getData("CS_BILLINSTALMENT", "DOWN_PAYMENT"));
				nInstalment = Integer.parseInt(doc.getData("CS_BILLINSTALMENT", "NO_OF_INSTALMENT"));
				isMarkup = doc.getData("CS_BILLINSTALMENT", "APPLY_MARKUP").equals("Y");
				status = doc.getData("CS_BILLINSTALMENT", "STATUS");
				docID = Integer.parseInt(doc.getData("CS_BILLINSTALMENT", "DOC_ID"));
				mAmount = Integer.parseInt(doc.getData("CS_BILLINSTALMENT", "MARKUP_AMOUNT"));
				if (docStatusCheck(docID, DOCS_SUBMITTED) != 0)
					badStatus = true;
			} catch (Exception e) {
				mAmount = 0; // Compiere quirk: ANY parse error only resets the markup; values parsed before stay
				log.log(Level.FINE, "value parse (ignored, as in Compiere): " + e);
			}
			if (badStatus)
				throw error(5003);
			if (!(status == null || status.equals("") || status.equals("Editing Allowed")))
				throw error(5003);
		} else
			throw error(5036);

		// --- office limits
		if (office == 9001) { // CS centre head quarter
			if (aAmount > 200000)
				throw error(5579);
		}
		if (office >= 9002 && office <= 9020) {
			if (aAmount > 50000)
				throw error(5562);
		}
		if (office >= 9001 && office <= 9020) {
			if (nInstalment > 3)
				throw error(5564);
		}
		// (Compiere computes balance/arrear/min value/designation here, but nothing uses the results: not ported)

		// --- value checks (pbl_cls_BillInstallment.pbl_int_perfromChecks)
		codes = performChecks(dPayment, nInstalment, mAmount, aAmount, isMarkup);
		if (codes[0] != 0)
			throw error(codes);

		// --- all writes in ONE transaction
		String trxName = Trx.createTrxName("BISubmit");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			if ((status == null || status.equals("")) && docID == 0) {
				if (isDocInProcess(custId, BillInstalment.DOC_TYPE, trxName))
					throw error(5067);
				docID = prepareDoc(trxName, custId, aAmount, office, userId);
			}
			if (docID == 0)
				throw error(5004);
			int ver = 1;
			if (status != null && status.equals("Editing Allowed")) {
				Integer maxVer;
				try {
					maxVer = latestVersion(trxName, docID);
				} catch (Exception e) {
					log.log(Level.WARNING, "version lookup", e);
					throw error(5004);
				}
				if (maxVer == null)
					throw error(5004);
				ver = maxVer + 1;
			}
			int rc = updateDoc(trxName, docID, custId, ver, dPayment, nInstalment, aPInstalment, mAmount, office, userId);
			if (rc != 0)
				throw error(rc);

			// pre-approved ref no of the user tab
			if (doc.isNextRowAvailable("CS_DDE_USER")) {
				String ref = doc.getData("CS_DDE_USER", "AUTH_NAME");
				if (ref != null && !ref.equals("")) {
					try {
						DB.executeUpdateEx("update TBL_DOC_INDEX set DOC_PREAPPROVEDREFNO = ? where doc_id = ?",
								new Object[] { ref, docID }, trxName);
					} catch (Exception e) {
						log.log(Level.WARNING, "DOC_PREAPPROVEDREFNO", e);
						throw error(5004);
					}
				}
			}
			// form state, same trx: the update that is commented out in Compiere submitBI_1 (lines 2884-2889);
			// BSTATUS 1 = Submitted (Compiere prepareBIDoc), so Submit is disabled after success
			DB.executeUpdateEx("update CS_BILLINSTALMENT set STATUS = 'Submitted', DOC_ID = ? where CS_PANELFILTER_ID = ?",
					new Object[] { docID, recID }, trxName);
			DB.executeUpdateEx("update CS_BI_BUTTON set BSTATUS = 1 where CS_PANELFILTER_ID = ?", new Object[] { recID }, trxName);
			try {
				trx.commit(true);
			} catch (java.sql.SQLException e) {
				log.log(Level.WARNING, "commit", e);
				throw error(5004); // Compiere: commit failure -> rollback + 5004
			}
			log.info("Bill Instalment document " + docID + " submitted for customer " + custId + " (panel id " + recID + ", version "
					+ ver + ")");
			return SUCCESS;
		} catch (RuntimeException e) {
			trx.rollback();
			throw e;
		} finally {
			trx.close();
		}
	}

	// ------------------------------------------------------------------ pbl_cls_BillInstallment

	/** pbl_int_perfromChecks(chkMA): up to 4 error codes, filled from index 0 */
	static int[] performChecks(int dPAmount, int nInstalment, int mAmount, int actualAmount, boolean chkMA) {
		int[] codes = new int[4];
		int i = 0;
		// down payment
		if (dPAmount <= 0)
			codes[i++] = 5040;
		else if (actualAmount <= dPAmount)
			codes[i++] = 5033;
		// number of instalments
		if (nInstalment <= 1)
			codes[i++] = 5012;
		// markup amount
		if (chkMA && mAmount == 0)
			codes[i++] = 5002;
		return codes;
	}

	// ------------------------------------------------------------------ CSStateManager helpers

	/** highest UBI_Version of the document, null when there is no row (Compiere: !rs.next() -> 5004) */
	private static Integer latestVersion(String trxName, int docID) throws Exception {
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("Select UBI_Version from TBL_BillInstallment where UBI_Doc_id_Ref = ? and UBI_Version ="
					+ " ( Select Max ( UBI_Version ) from TBL_BillInstallment where UBI_Doc_id_Ref = ? )", trxName);
			ps.setInt(1, docID);
			ps.setInt(2, docID);
			rs = ps.executeQuery();
			return rs.next() ? rs.getInt(1) : null;
		} finally {
			DB.close(rs, ps);
		}
	}

	/** prt_bln_isDocInProcess for "Bill Instalment" (any exception -> false, as in Compiere) */
	private static boolean isDocInProcess(int custId, String docType, String trxName) {
		String sql = "select NVL(doc_id,0) from tbl_doc_index inner join TBL_BILLINSTALLMENT on doc_id = ubi_doc_id_ref"
				+ " and doc_currentversion = ubi_version inner join tbl_doc_types on doc_doct_id_ref  =  doct_id"
				+ " inner join tbl_doc_status on doc_docs_id_ref  =  docs_id where UBI_CUST_ID_REF = ? AND doct_name = ?"
				+ " AND DOC_BILLCYC_ID_REF = " + CURRENT_CYCLE + " AND docs_name IN ('Submitted','Editing Allowed')";
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(sql, trxName);
			ps.setInt(1, custId);
			ps.setString(2, docType);
			rs = ps.executeQuery();
			return rs.next();
		} catch (Exception e) {
			log.log(Level.WARNING, "isDocInProcess", e);
			return false;
		} finally {
			DB.close(rs, ps);
		}
	}

	/** prt_int_IsDocStatusOK(docId, newStatus 18): 0 = ok, 5003 when the document is not in Editing Allowed (7) */
	private static int docStatusCheck(int docId, int newStatus) {
		if (docId == 0 && newStatus == DOCS_SUBMITTED)
			return 0;
		String old = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("Select doc_docs_id_ref from tbl_doc_index where doc_id=?", null);
			ps.setInt(1, docId);
			rs = ps.executeQuery();
			if (rs.next())
				old = rs.getString(1);
		} catch (Exception e) {
			log.log(Level.WARNING, "docStatusCheck", e);
		} finally {
			DB.close(rs, ps);
		}
		if (old != null && !old.equals("" + DOCS_ALLOW_EDIT))
			return 5003;
		return 0;
	}

	// ------------------------------------------------------------------ pbl_cls_CSDocument

	/**
	 * pbl_int_prepareDoc_1: new document id, Tbl_Doc_Index (status 21), Tbl_Doc_Entities and TBL_BillInstallment
	 * version 0 (UBI_DownPayment = actual amount).
	 * @return doc id, 0 on any failure (Compiere behaviour, leads to 5004)
	 */
	private static int prepareDoc(String trxName, int custId, int aAmount, int office, int userId) {
		int docID = CsSequence.nextId(CsSequence.SEQ_DOC_INDEX); // pbl_int_getNextDocID
		try {
			int bId, ouId, cNo;
			PreparedStatement ps = null;
			ResultSet rs = null;
			try {
				ps = DB.prepareStatement("Select Cust_b_id_ref,cust_ou_id_ref,cust_consumerNo from tbl_md_Customers where cust_id=?",
						trxName);
				ps.setInt(1, custId);
				rs = ps.executeQuery();
				if (!rs.next())
					return 0;
				bId = Integer.parseInt(nvl(rs.getString(1)));
				ouId = Integer.parseInt(nvl(rs.getString(2)));
				cNo = Integer.parseInt(nvl(rs.getString(3)));
			} finally {
				DB.close(rs, ps);
			}
			int officeManagement = (office >= 9001 && office <= 9012) ? office : ouId;

			DB.executeUpdateEx("Insert into Tbl_Doc_Index(Doc_ID,Doc_Doct_id_ref,Doc_Docs_id_ref,Doc_ou_id_ref,Doc_ExecutionDate,"
					+ "Doc_PreApprovedRefNo,Doc_Usr_Id_ref,Doc_PreApprovedDate,Doc_BillCyc_Id_Ref,Doc_CurrentVersion,Doc_isPosted)"
					+ " Values(?,(select doct_ID from tbl_doc_Types where upper(doct_name)=upper(?)),?,?,sysdate,0,?,sysdate,"
					+ CURRENT_CYCLE + ",0,0)",
					new Object[] { docID, BillInstalment.DOC_TYPE, DOCS_PREPARED, officeManagement, userId }, trxName);

			DB.executeUpdateEx("Insert into Tbl_Doc_Entities(DocE_Doc_ID_Ref,DocE_def_id_Ref,DocE_Cust_Id_Ref,DocE_B_Id_Ref,"
					+ "DocE_ou_id_ref,DocE_ConsumerNo,DocE_f_id_Ref) Values(?,0,?,?,?,?,0)",
					new Object[] { docID, custId, bId, ouId, cNo }, trxName);

			// version 0: the arrear (actual amount) is stored in UBI_DownPayment (Compiere quirk)
			DB.executeUpdateEx("Insert into TBL_BillInstallment(UBI_Doc_id_Ref,UBI_Version,UBI_DownPayment,UBI_NOOFINSTALLMENT,"
					+ "UBI_AMOUNTPERINSTALLMENTS,UBI_MARKUPAMOUNT,UBI_CUST_ID_REF) values(?,0,?,0,0,0,?)",
					new Object[] { docID, aAmount, custId }, trxName);
		} catch (Exception e) {
			log.log(Level.WARNING, "prepareDoc", e);
			return 0;
		}
		return docID;
	}

	/**
	 * pbl_int_UpdateDoc_1 for "Submitted": Tbl_Doc_Index (status 18, version+1), Tbl_Doc_History (action 11) and
	 * TBL_BillInstallment version ver.
	 * @return 0 or 5004
	 */
	private static int updateDoc(String trxName, int docID, int custId, int ver, int dPayment, int nInstalment, int aPInstalment,
			int mAmount, int office, int userId) {
		try {
			String ouStr = DB.getSQLValueStringEx(trxName, "Select cust_ou_id_ref from tbl_md_Customers where cust_id=?", custId);
			int ouId = (ouStr == null || ouStr.equals("")) ? 0 : Integer.parseInt(ouStr);
			int officeManagement = (office >= 9001 && office <= 9012) ? office : ouId;

			DB.executeUpdateEx("update Tbl_Doc_Index set Doc_Usr_Id_ref=?, doc_docS_Id_ref=?, doc_ExecutionDate=sysdate,"
					+ " doc_ou_id_ref=?, Doc_CurrentVersion=Doc_CurrentVersion+1, Doc_isPosted=0 where Doc_id=?",
					new Object[] { userId, DOCS_SUBMITTED, officeManagement, docID }, trxName);

			int hVersion = DB.getSQLValueEx(trxName, "Select NVL(Max(DocH_Version),0) from tbl_Doc_History where docH_doc_id_ref=?",
					docID);
			hVersion++; // Submitted
			DB.executeUpdateEx("Insert into Tbl_Doc_History(DocH_Doc_ID_Ref,DocH_TimeStamp,DocH_DocS_id_ref,DocH_ou_id_ref,"
					+ "DocH_Usr_Id_ref,DocH_DocA_Id_ref,DocH_Version,DocH_Remarks) Values(?,sysdate,?,?,?,?,?,' ')",
					new Object[] { docID, DOCS_SUBMITTED, officeManagement, userId, DOCA_SUBMIT, hVersion }, trxName);

			DB.executeUpdateEx("Insert into TBL_BillInstallment(UBI_Doc_id_Ref,UBI_Version,UBI_DownPayment,UBI_NOOFINSTALLMENT,"
					+ "UBI_AMOUNTPERINSTALLMENTS,UBI_MARKUPAMOUNT,UBI_CUST_ID_REF) values(?,?,?,?,?,?,?)",
					new Object[] { docID, ver, dPayment, nInstalment, aPInstalment, mAmount, custId }, trxName);
		} catch (Exception e) {
			log.log(Level.WARNING, "updateDoc", e);
			return 5004;
		}
		return 0;
	}

	// ------------------------------------------------------------------ messages

	private static String nvl(String s) {
		return s == null ? "" : s;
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
