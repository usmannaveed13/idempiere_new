package com.lesco.process.util;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

/**
 * UI-independent port of the Compiere "DDE Submit" (AD_Process 1000368, window 1000127 "Due Date Extension"):
 * <ul>
 * <li>pbl_cls_CSStateManager.submitDueDateExtention_1 (E:\cs\pbl_cls_CSStateManager.java line 1305)</li>
 * <li>pbl_cls_DueDateExtention checks ({@link DueDateExtentionChecks})</li>
 * <li>pbl_cls_CSDocument.pbl_int_prepareDoc_1 (line 132) and pbl_int_UpdateDoc_1 (line 521) with table TBL_DueDateExtension</li>
 * <li>prt_int_IsDocStatusOK / prt_bln_isDocInProcess</li>
 * </ul>
 * All writes run in ONE transaction; any failure rolls everything back and throws an {@link AdempiereException} with the Compiere text
 * ("RtnError: Error Code(n): description"). Same tables, columns, values, status ids and versions as Compiere. SQL uses bind parameters.
 * <p>
 * Notes:
 * <ul>
 * <li>Version 0 of TBL_DueDateExtension stores the OLD due date, the 2nd-due-date offset of the account and the bill amount (in
 * UDDE_MarkupAmout) - Compiere quirk, kept.</li>
 * <li>The version n row stores the extended date, DAYSBETWEEN(CS_DDE_DD2, extended date) as offset and the markup amount.</li>
 * <li>Pre-approved branch: the fields of tab CS_DDE_User are not displayed, so TRANS_PRE_APPROVED stays 'N'. If it is 'Y', Compiere
 * ends with 5068 (no user) or 5069 (it reads column " " instead of ADCTION, so it always fails): kept.</li>
 * <li>The queue OU (int_queueOUCode / m_int_Index_OU) is not ported: pbl_int_UpdateDoc_1 computes it but writes officManagment.</li>
 * </ul>
 */
public final class DueDateExtensionSubmit {

	private static final CLogger log = CLogger.getCLogger(DueDateExtensionSubmit.class);

	public static final int PROCESS_ID = 1000368;
	public static final String SUCCESS = "Submitted successfully";

	private static final int DOCS_ALLOW_EDIT = 7;
	private static final int DOCS_SUBMITTED = 18;
	/** status given to the new document by prepareDoc_1 (Compiere sId=21) */
	private static final int DOCS_PREPARED = 21;
	/** Tbl_Doc_Actions id for "Submit" (Compiere docAction="11") */
	private static final int DOCA_SUBMIT = 11;

	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";

	/** texts of E:\cs\ErrorDescription.java for the codes reachable from this process */
	private static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5000, "Extended Date Must be greater than Due date.");
		ERRORS.put(5001, "Extended Date Must be less than or Equal to (Due date+10 Days).");
		ERRORS.put(5002, "Markup Amount Must be non-zero if applicable.");
		ERRORS.put(5003, "Invalid Document Status.Document Must be in (Prepare)/(Editing Allowed) Status.");
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5010, "Customer Record Not Found.");
		ERRORS.put(5035, "No Due Date Found for the customer.");
		ERRORS.put(5036, "Invalid record.");
		ERRORS.put(5067, "Form for this Customer is in process.");
		ERRORS.put(5068, "Please select User for pre-approved applications.");
		ERRORS.put(5069, "Memo # and Pre-Approved date must be given.");
		ERRORS.put(5563, "Extended Date Must be less than or Equal to (Due date+3 Working Days) for this user. ");
	}

	private DueDateExtensionSubmit() {
	}

	/**
	 * @param recID  Record_ID of the clicked button row = CS_PANELFILTER_ID of the helper rows
	 * @param office office of the user (BillInstalment.officeOf), Compiere int_office
	 * @param userId AD_User_ID of the session, Compiere m_User_ID
	 * @return {@link #SUCCESS}
	 * @throws AdempiereException with the Compiere error text; nothing is written in that case
	 */
	public static String submit(int recID, int office, int userId) {
		// --- customer of the form
		int custId = DB.getSQLValue(null, "SELECT cust_id_ref FROM CS_DUEDATEEXT WHERE CS_PanelFilter_ID=?", recID);
		if (custId <= 0)
			throw error(5010);

		// --- current due date and 2nd-due-date offset of the account (day dates, as Compiere parsed "yyyy-MM-dd")
		List<Object> acc = DB.getSQLValueObjectsEx(null, "SELECT TRUNC(ca_CurrentDueDate), NVL(CA_2ND_DUEDATE_OFFSET,0) "
				+ "FROM tbl_md_customerAccount WHERE ca_cust_id_ref=?", custId);
		if (acc == null || acc.isEmpty() || !(acc.get(0) instanceof Timestamp))
			throw error(5035);
		Timestamp dueDate = (Timestamp) acc.get(0);
		int dueDateOffset = acc.get(1) instanceof Number ? ((Number) acc.get(1)).intValue() : 0;

		// --- the form row
		Timestamp extDate;
		String extDate2;
		int billAmount = 0, mAmount = 0, docID;
		boolean isMarkup;
		String status;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("SELECT TRUNC(CS_DDE_DD), CS_DDE_DD2, ACTUAL_AMOUNT, MARKUPAMOUNT, ISMARKUP, STATUS, NVL(DOC_ID,0) "
					+ "FROM CS_DUEDATEEXT WHERE CS_PANELFILTER_ID=?", null);
			ps.setInt(1, recID);
			rs = ps.executeQuery();
			if (!rs.next())
				throw error(5036);
			extDate = rs.getTimestamp(1);
			extDate2 = rs.getString(2);
			// Compiere: bill amount, then markup in one try; a failure leaves the markup 0
			BigDecimal ba = rs.getBigDecimal(3);
			BigDecimal ma = rs.getBigDecimal(4);
			if (ba != null) {
				billAmount = ba.intValue();
				mAmount = ma == null ? 0 : ma.intValue();
			}
			isMarkup = "Y".equals(rs.getString(5));
			status = rs.getString(6);
			docID = rs.getInt(7);
		} catch (AdempiereException e) {
			throw e;
		} catch (Exception e) {
			log.log(Level.WARNING, "read CS_DUEDATEEXT " + recID, e);
			throw error(5004);
		} finally {
			DB.close(rs, ps);
		}
		if (docStatusCheck(docID, DOCS_SUBMITTED) != 0)
			throw error(5003);
		if (!(status == null || status.equals("") || status.equals("Editing Allowed")))
			throw error(5003);
		if (extDate == null)
			throw error(5000); // Compiere: unparsable date -> NullPointerException; shown as "must be greater than due date"

		// --- checks (service centres: 3 working days, others: 10)
		DueDateExtentionChecks dDE = new DueDateExtentionChecks(dueDate, extDate, mAmount);
		int[] codes = DueDateExtension.isServiceCentre(office) ? dDE.pbl_int_perfromChecks_1(isMarkup) : dDE.pbl_int_perfromChecks(isMarkup);
		if (codes[0] != 0)
			throw error(codes);

		// --- all writes in ONE transaction
		String trxName = Trx.createTrxName("DDESubmit");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			if ((status == null || status.equals("")) && docID == 0) {
				if (DueDateExtension.isDocInProcess(custId, trxName))
					throw error(5067);
				docID = prepareDoc(trxName, custId, dueDate, dueDateOffset, billAmount, office, userId);
			}
			if (docID == 0)
				throw error(5004);
			int ver = 1;
			if (status != null && status.equals("Editing Allowed")) {
				Integer curVer = currentVersion(trxName, docID);
				if (curVer == null)
					throw error(5004);
				ver = curVer + 1;
			}
			int rc = updateDoc(trxName, docID, custId, ver, extDate, extDate2, mAmount, office, userId);
			if (rc != 0)
				throw error(rc);

			// pre-approved transaction / authorisation name of the user tab
			List<Object> user = DB.getSQLValueObjectsEx(trxName, "SELECT TRANS_PRE_APPROVED, BY_USER, AUTH_NAME FROM CS_DDE_USER "
					+ "WHERE CS_PANELFILTER_ID=?", recID);
			if (user != null && !user.isEmpty()) {
				if ("Y".equals(user.get(0))) {
					int byUser = user.get(1) instanceof Number ? ((Number) user.get(1)).intValue() : 0;
					throw error(byUser == 0 ? 5068 : 5069); // see class comment
				}
				String ref = user.get(2) == null ? "" : user.get(2).toString();
				if (!ref.equals(""))
					DB.executeUpdateEx("UPDATE TBL_DOC_INDEX SET DOC_PREAPPROVEDREFNO=? WHERE doc_id=?", new Object[] { ref, docID }, trxName);
			}

			// form state (Compiere: STATUS 'Submitted', doc id, BSTATUS 2 -> Submit disabled by @BSTATUS@!0)
			DB.executeUpdateEx("UPDATE CS_DUEDATEEXT SET STATUS='Submitted', DOC_ID=? WHERE CS_PANELFILTER_ID=?", new Object[] { docID, recID },
					trxName);
			DB.executeUpdateEx("UPDATE CS_DDE_BUTTON SET BSTATUS=2 WHERE CS_PANELFILTER_ID=?", new Object[] { recID }, trxName);
			try {
				trx.commit(true);
			} catch (java.sql.SQLException e) {
				log.log(Level.WARNING, "commit", e);
				throw error(5004);
			}
			log.info("Due Date Extension document " + docID + " submitted for customer " + custId + " (panel id " + recID + ", version "
					+ ver + ", extended date " + extDate + ")");
			return SUCCESS;
		} catch (AdempiereException e) {
			trx.rollback();
			throw e;
		} catch (RuntimeException e) {
			trx.rollback();
			log.log(Level.SEVERE, "DDE submit " + recID, e);
			throw new AdempiereException(printError(new int[] { 5004 }) + " " + e.getMessage(), e);
		} finally {
			trx.close();
		}
	}

	// ------------------------------------------------------------------ CSStateManager helpers

	/** version of the current document version row (Compiere: select ... and UDDE_Version = DOC_CURRENTVERSION; no row -> 5004) */
	private static Integer currentVersion(String trxName, int docID) {
		List<Object> row = DB.getSQLValueObjectsEx(trxName, "SELECT UDDE_Version FROM TBL_DueDateExtension WHERE UDDE_Doc_id_Ref=? "
				+ "AND UDDE_Version=(SELECT DOC_CURRENTVERSION FROM tbl_doc_index WHERE Doc_ID=?)", docID, docID);
		if (row == null || row.isEmpty() || !(row.get(0) instanceof Number))
			return null;
		return ((Number) row.get(0)).intValue();
	}

	/** prt_int_IsDocStatusOK(docId, 18): 0 = ok, 5003 when an existing document is not in Editing Allowed (7) */
	private static int docStatusCheck(int docId, int newStatus) {
		if (docId == 0 && newStatus == DOCS_SUBMITTED)
			return 0;
		String old = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (old != null && !old.equals("" + DOCS_ALLOW_EDIT))
			return 5003;
		return 0;
	}

	// ------------------------------------------------------------------ pbl_cls_CSDocument

	/**
	 * pbl_int_prepareDoc_1: new document id, Tbl_Doc_Index (status 21), Tbl_Doc_Entities and TBL_DueDateExtension version 0
	 * (old due date, account 2nd-due-date offset, bill amount in UDDE_MarkupAmout).
	 * @return doc id, 0 on any failure (Compiere behaviour, leads to 5004)
	 */
	private static int prepareDoc(String trxName, int custId, Timestamp dueDate, int dueDateOffset, int billAmount, int office, int userId) {
		int docID = CsSequence.nextId(CsSequence.SEQ_DOC_INDEX); // pbl_int_getNextDocID
		try {
			List<Object> c = DB.getSQLValueObjectsEx(trxName,
					"SELECT Cust_b_id_ref, cust_ou_id_ref, cust_consumerNo FROM tbl_md_Customers WHERE cust_id=?", custId);
			if (c == null || c.isEmpty())
				return 0;
			int bId = toInt(c.get(0)), ouId = toInt(c.get(1)), cNo = toInt(c.get(2));
			int officeManagement = (office >= 9001 && office <= 9012) ? office : ouId;

			DB.executeUpdateEx("INSERT INTO Tbl_Doc_Index(Doc_ID,Doc_Doct_id_ref,Doc_Docs_id_ref,Doc_ou_id_ref,Doc_ExecutionDate,"
					+ "Doc_PreApprovedRefNo,Doc_Usr_Id_ref,Doc_PreApprovedDate,Doc_BillCyc_Id_Ref,Doc_CurrentVersion,Doc_isPosted)"
					+ " VALUES(?,(SELECT doct_ID FROM tbl_doc_Types WHERE UPPER(doct_name)=UPPER(?)),?,?,sysdate,0,?,sysdate,"
					+ CURRENT_CYCLE + ",0,0)",
					new Object[] { docID, DueDateExtension.DOC_TYPE, DOCS_PREPARED, officeManagement, userId }, trxName);

			DB.executeUpdateEx("INSERT INTO Tbl_Doc_Entities(DocE_Doc_ID_Ref,DocE_def_id_Ref,DocE_Cust_Id_Ref,DocE_B_Id_Ref,"
					+ "DocE_ou_id_ref,DocE_ConsumerNo,DocE_f_id_Ref) VALUES(?,0,?,?,?,?,0)",
					new Object[] { docID, custId, bId, ouId, cNo }, trxName);

			DB.executeUpdateEx("INSERT INTO TBL_DueDateExtension(UDDE_Doc_id_Ref,UDDE_Version,UDDE_ExtendedDueDate,"
					+ "UDDE_EXTENDEDDUEDATE_OFFSET,UDDE_MarkupAmout) VALUES(?,0,?,?,?)",
					new Object[] { docID, dueDate, dueDateOffset, billAmount }, trxName);
		} catch (Exception e) {
			log.log(Level.WARNING, "prepareDoc", e);
			return 0;
		}
		return docID;
	}

	/**
	 * pbl_int_UpdateDoc_1 for "Submitted": Tbl_Doc_Index (status 18, version+1), Tbl_Doc_History (action 11) and TBL_DueDateExtension
	 * version ver (extended date, DAYSBETWEEN(2nd due date text DD/MM/YYYY, extended date), markup).
	 * @return 0 or 5004
	 */
	private static int updateDoc(String trxName, int docID, int custId, int ver, Timestamp extDate, String extDate2, int mAmount,
			int office, int userId) {
		try {
			int ouId = Math.max(0, DB.getSQLValueEx(trxName, "SELECT cust_ou_id_ref FROM tbl_md_Customers WHERE cust_id=?", custId));
			int officeManagement = (office >= 9001 && office <= 9012) ? office : ouId;

			DB.executeUpdateEx("UPDATE Tbl_Doc_Index SET Doc_Usr_Id_ref=?, doc_docS_Id_ref=?, doc_ExecutionDate=sysdate,"
					+ " doc_ou_id_ref=?, Doc_CurrentVersion=Doc_CurrentVersion+1, Doc_isPosted=0 WHERE Doc_id=?",
					new Object[] { userId, DOCS_SUBMITTED, officeManagement, docID }, trxName);

			int hVersion = DB.getSQLValueEx(trxName, "SELECT NVL(MAX(DocH_Version),0) FROM tbl_Doc_History WHERE docH_doc_id_ref=?", docID);
			hVersion++; // Submitted
			DB.executeUpdateEx("INSERT INTO Tbl_Doc_History(DocH_Doc_ID_Ref,DocH_TimeStamp,DocH_DocS_id_ref,DocH_ou_id_ref,"
					+ "DocH_Usr_Id_ref,DocH_DocA_Id_ref,DocH_Version,DocH_Remarks) VALUES(?,sysdate,?,?,?,?,?,' ')",
					new Object[] { docID, DOCS_SUBMITTED, officeManagement, userId, DOCA_SUBMIT, hVersion }, trxName);

			DB.executeUpdateEx("INSERT INTO TBL_DueDateExtension(UDDE_Doc_id_Ref,UDDE_Version,UDDE_ExtendedDueDate,"
					+ "UDDE_EXTENDEDDUEDATE_OFFSET,UDDE_MarkupAmout) VALUES(?,?,?,DAYSBETWEEN(TO_DATE(?,'DD/MM/YYYY'),?),?)",
					new Object[] { docID, ver, extDate, extDate2, extDate, mAmount }, trxName);
		} catch (Exception e) {
			log.log(Level.WARNING, "updateDoc", e);
			return 5004;
		}
		return 0;
	}

	// ------------------------------------------------------------------ messages

	private static int toInt(Object o) {
		return o instanceof Number ? ((Number) o).intValue() : 0;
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
