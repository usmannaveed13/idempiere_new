package com.lesco.process.process.cu;

import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.pbl_cls_CustomerUpdatesDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_ReferenceNoDocument;

/**
 * Port of Compiere <code>org.compiere.lesco.CUReferenceNoStateManager</code> (E:\lesco), buttons of window 1000349 "Correction of
 * Reference Number":
 * <ul>
 * <li>1000291 Submit: checks, then document type 10 Submitted (new reference no / feeder / transformer); window rows deleted, window
 * closed</li>
 * <li>1000292 Approve: Approved; posted into TBL_MD_CUSTOMERS at once when the batches are not in billing, else at month end</li>
 * <li>1000293 Reject, 1000294 Allow Edit</li>
 * </ul>
 * Compiere quirk kept: in the validation the query <code>select F_OU_ID_REF From tbl_md_feeders where f_id = Feeder</code> names a
 * column that does not exist, so it always fails and the rest of that block never runs: the feeder / sub-division check 2326 there and
 * the batch-type range check 2199 are skipped for a readable new reference no (2199 only comes when the new reference no cannot be read;
 * 2326 is still made by the feeder check further down when the reference no changes).
 * Record_ID: the CU_REFNO_BUTTONS_ID of the Buttons tab is mapped to its CU_NAMECONTACTS_DETAIL_ID.
 */
public class CUReferenceNoStateManager extends SvrProcess {

	public static final int PROCESS_SUBMIT = 1000291;
	public static final int PROCESS_APPROVE = 1000292;
	public static final int PROCESS_REJECT = 1000293;
	public static final int PROCESS_ALLOW_EDIT = 1000294;

	private String m_pvt_str_Errors = "";
	private boolean flag = true;
	private int m_User_ID = 0;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		ErrorDescription.pbl_bln_PrepareErrors();
		int pid = getProcessInfo().getAD_Process_ID();
		m_User_ID = getAD_User_ID();
		int refId = CUNameContactsStateManager.detailId(getTable_ID(), getRecord_ID(), pbl_cls_ReferenceNoDocument.T_BUTTONS,
				"CU_REFNO_BUTTONS_ID");
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CU_NAMECONTACTS_DETAIL_ID=" + refId + " user=" + m_User_ID);
		try {
			boolean ok;
			if (PROCESS_SUBMIT == pid)
				ok = submit(refId);
			else if (PROCESS_REJECT == pid)
				ok = action(refId, "Rejected successfully.", "Reject");
			else if (PROCESS_APPROVE == pid)
				ok = action(refId, "Approved successfully.", "Approve");
			else if (PROCESS_ALLOW_EDIT == pid)
				ok = action(refId, "Allow Edit done successfully.", "Allow Edit");
			else
				return CSPanelFilterButton.NOT_PORTED;
			if (!ok)
				throw new AdempiereException(m_pvt_str_Errors);
			BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), m_pvt_str_Errors); // Compiere: pi.setCloseWindow()
			return m_pvt_str_Errors;
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	// ---------------------------------------------------------------- Submit (1000291)

	private boolean submit(int refId) {
		pbl_cls_ReferenceNoDocument doc = new pbl_cls_ReferenceNoDocument(m_User_ID);
		doc.pbl_bln_addNewTable("cu_namecontacts_detail", "Select * from cu_namecontacts_detail where cu_namecontacts_detail_id=" + refId);
		doc.pbl_bln_addNewTable("cu_refno_correction", "Select * from cu_refno_correction where cu_namecontacts_detail_id=" + refId);
		doc.pbl_bln_addNewTable("cu_refno_buttons", "Select * from cu_refno_buttons where cu_namecontacts_detail_id=" + refId);

		String custId = pbl_cls_DBChecks
				.pbl_stc_str_getStringFromSelectQuery("Select CUSTOMERID from cu_namecontacts_detail where cu_namecontacts_detail_id=" + refId);
		if (custId == null || custId.trim().isEmpty()) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		// Check # 3: this customer already has a Submitted / pending Correction of Reference No in this billing cycle
		int count = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT count(UCUST_ID) FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
				+ " doc_doct_id_ref = 10 and " + " DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
				+ " doc_docs_id_ref in (18,59) " + " AND UCUST_ID = " + custId);
		if (count != 0) {
			m_pvt_str_Errors = "The Customer is already in Process";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = pbl_bln_submitReferenceNumber(doc);
		if (ok) {
			m_pvt_str_Errors = "Submitted successfully.";
			ok = doc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = "Submit could not be committed. Nothing was saved.";
		} else {
			doc.pbl_bln_RollbackTransaction();
			if (flag) // validation passed, a statement failed (Compiere then showed "Valid User Information")
				m_pvt_str_Errors = "Submit failed, nothing was saved. Details are in the server log.";
		}
		return ok;
	}

	/** was pbl_bln_submitReferenceNumber */
	public boolean pbl_bln_submitReferenceNumber(pbl_cls_ReferenceNoDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_namecontacts_detail")) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_refno_correction")) {
			m_pvt_str_Errors = "Correction Information Record Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_refno_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return false;
		}
		String custId = d.pbl_str_getData("cu_namecontacts_detail", "CUSTOMERID");
		d.pbl_bln_addNewTable("tbl_md_customers", "Select * from tbl_md_customers where cust_id=" + custId);
		if (!d.pbl_bln_isNextRowAvailable("tbl_md_customers")) {
			m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID=" + custId;
			return false;
		}
		if (0 != pbl_bln_ValidateReferenceNo(d).size())
			return false;
		boolean ok = d.pbl_bln_InsertReferenceNoData();
		if (ok) {
			int id = 0;
			try {
				id = Integer.parseInt(d.pbl_str_getData("cu_namecontacts_detail", "cu_namecontacts_detail_id"));
			} catch (Exception ex) {
				log.log(Level.WARNING, "detail id", ex);
			}
			ok = d.pbl_bln_DelFromReferenceNo(id);
		}
		return ok;
	}

	/** was pbl_bln_ValidateReferenceNo: all checks of Correction of Reference No, the error texts are collected in m_pvt_str_Errors */
	public ArrayList<Integer> pbl_bln_ValidateReferenceNo(pbl_cls_ReferenceNoDocument d) {
		ArrayList<Integer> errors = new ArrayList<>();
		StringBuilder text = new StringBuilder();

		String str_RefDocID = d.pbl_str_getData("cu_refno_buttons", "DOCID");
		int int_NextDocID = 0;
		if (null != str_RefDocID && !(str_RefDocID.trim().equals("")))
			int_NextDocID = Integer.parseInt(str_RefDocID);
		int editingAllowed = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Editing Allowed");
		boolean bln_IsEditingAllowed = editingAllowed == pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "doc_docs_id_ref", "doc_id",
				int_NextDocID);
		int old_batch = -1; // Compiere set it after the failing feeder query, so it stays -1 (only printed by the batch check)

		String custId = d.pbl_str_getData("tbl_md_customers", "CUST_ID");
		// Check # 4: another Customer Updates transaction (Submitted / Editing Allowed / pending) of this customer
		String v = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID FROM TBL_DOC_INDEX "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
				+ " WHERE doc_doct_id_ref in (9,11,12,13,78) " + " AND doc_docs_id_ref in (18,7,59) "
				+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
				+ " AND UCUST_ID = '" + custId + "'");
		if (v != null && !v.equals(""))
			add(errors, text, 2188);
		// Check # 5: Change of Tariff/Load (type 12) approved in this billing cycle
		v = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID FROM TBL_DOC_INDEX "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
				+ " WHERE doc_doct_id_ref = 12 " + " AND doc_docs_id_ref = 10 "
				+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
				+ " AND UCUST_ID = '" + custId + "'");
		if (v != null && !v.equals(""))
			add(errors, text, 2196);

		try {
			String str_NewRefNo = d.pbl_str_getData("cu_refno_correction", "ReferenceNo");
			String str_Feeder_ID = d.pbl_str_getData("cu_refno_correction", "FEEDER");
			String str_Transformer_ID = d.pbl_str_getData("cu_refno_correction", "TRANSFORMER");
			String str_MD_B_ID = d.pbl_str_getData("tbl_md_customers", "cust_b_id_ref");
			String str_MD_OU_ID = d.pbl_str_getData("tbl_md_customers", "cust_ou_id_ref");
			String str_MD_CNo = d.pbl_str_getData("tbl_md_customers", "cust_consumerno");
			String str_MD_Feeder_ID = d.pbl_str_getData("tbl_md_customers", "cust_f_id_ref");
			String str_ConnectionType = d.pbl_str_getData("tbl_md_customers", "cust_connectiontype");
			double dou_load = Double.parseDouble(d.pbl_str_getData("tbl_md_customers", "CUST_LOAD"));

			int int_batchno = Integer.parseInt(str_MD_B_ID);
			if (int_batchno == 26 || int_batchno == 36)
				add(errors, text, 2241);

			int BID = 0, OUID = 0, CNo = 0;
			boolean bln_IsRefNoChanged = true;
			try {
				int int_BID = Integer.parseInt(str_MD_B_ID);
				int int_OUID = Integer.parseInt(str_MD_OU_ID);
				int int_CNo = Integer.parseInt(str_MD_CNo);
				int int_Feeder = Integer.parseInt(str_MD_Feeder_ID);
				int Feeder = Integer.parseInt(str_Feeder_ID);
				CuChecks.RefNo parser = new CuChecks.RefNo(str_NewRefNo);
				if (parser.pbl_int_ParseIDs(2) == 0) {
					BID = parser.m_int_BID;
					OUID = parser.m_int_OUID;
					CNo = parser.m_int_ConsumerNo;
					if (BID == int_BID && OUID == int_OUID && CNo == int_CNo && Feeder == int_Feeder) {
						bln_IsRefNoChanged = false;
						add(errors, text, 2148); // nothing changed
					}
					if (BID == int_BID && OUID == int_OUID && CNo == int_CNo)
						bln_IsRefNoChanged = false;
					if (BID == 26 || BID == 36)
						add(errors, text, 2579); // reference no must not be moved to batch 26 / 36
					// Compiere: "select F_OU_ID_REF From tbl_md_feeders where f_id = Feeder" (no such column) always failed here, so the
					// feeder / sub-division check (2326) and the batch-type range check (2199) after it never ran. Kept as it is.
				} else {
					// new reference no not readable: Compiere skipped the block above and reached the range check (BID stays 0)
					CuChecks.refNoFromIds(int_BID, int_OUID, int_CNo).substring(0, 16);
					String oldType = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("select B_Type from tbl_md_batches where b_id = " + int_BID);
					String newType = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("select B_Type from tbl_md_batches where b_id = " + BID);
					if (!oldType.equals(newType) && (!oldType.equals("1") || dou_load < 5))
						add(errors, text, 2199); // range 01-20 / 21-46 of the batch must stay the same
				}
			} catch (Exception exp) {
				log.log(Level.FINE, "ValidateReferenceNo (inner)", exp);
			}

			if (bln_IsRefNoChanged) {
				// Check # 6: the new reference no is in an approved, not yet posted Correction of Reference No (this or last cycle)
				String ucust = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT ucust_id FROM tbl_customer "
						+ " inner join tbl_doc_index on doc_id = ucust_doc_id_ref AND doc_currentversion = ucust_version "
						+ " WHERE doc_doct_id_ref = 10" + " AND doc_docs_id_ref = 10  AND DOC_BILLCYC_ID_REF  IN ( (SELECT BILLCYC_ID fROM "
						+ "TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) , (SELECT BILLCYC_ID fROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)-1)   "
						+ " AND doc_isposted = 0" + " AND ucust_b_id_ref = " + BID + " " + " AND ucust_ou_id_ref = " + OUID + " "
						+ " AND ucust_consumerno = " + CNo + " ");
				if (ucust != null && !ucust.equals(""))
					add(errors, text, 2040);

				// new reference no check
				CuChecks.RefNo parser = new CuChecks.RefNo(str_NewRefNo);
				int r = parser.pbl_int_ParseIDs(2);
				if (1 == r)
					add(errors, text, 2084); // empty
				else if (2 == r || 3 == r) {
					text.append("\n").append(ErrorDescription.pbl_stc_getCompleteErrorDesc(2128)); // sic: text 2128, code 2028
					errors.add(2028);
				} else if (4 == r || 5 == r)
					add(errors, text, 2129);
				else if (6 == r)
					add(errors, text, 2039);
				else if (7 == r)
					add(errors, text, 2130);
				else if (8 == r)
					add(errors, text, 2038);
				else {
					int int_BID = parser.m_int_BID, int_OUID = parser.m_int_OUID, int_CNo = parser.m_int_ConsumerNo;
					int batchResult = CuChecks.batchCheck(int_BID);
					if (0 != batchResult) {
						add(errors, text, batchResult);
					} else {
						int cType = Integer.parseInt(str_ConnectionType);
						if (cType != 0) {
							if (log.isLoggable(Level.FINE))
								log.fine("batch check new=" + int_BID + " old=" + old_batch);
							batchResult = CuChecks.matchConnectionTypeWithBatch(int_BID, cType);
							if (0 != batchResult)
								add(errors, text, batchResult);
						}
					}
					int ouResult = CuChecks.ouCheck(int_OUID);
					if (0 != ouResult)
						add(errors, text, ouResult);
					if (0 == batchResult && 0 == ouResult) {
						int res = CuChecks.refNoActiveInMasterData(int_BID, int_OUID, int_CNo);
						if (0 == res)
							res = CuChecks.refNoActiveInFormData(int_BID, int_OUID, int_CNo, bln_IsEditingAllowed ? int_NextDocID : 0);
						if (0 != res)
							add(errors, text, res);
					}
				}

				// feeder check (exists, active, same sub-division as the new reference no)
				if (null == str_Feeder_ID || str_Feeder_ID.trim().equals("")) {
					add(errors, text, 2069);
				} else {
					int res = CuChecks.feederCheck(Integer.parseInt(str_Feeder_ID), OUID);
					if (0 != res)
						add(errors, text, res);
				}
				// transformer check
				if (null == str_Transformer_ID || str_Transformer_ID.trim().equals("")) {
					add(errors, text, 2055);
				} else {
					int res = CuChecks.transformerCheck(Integer.parseInt(str_Transformer_ID));
					if (0 != res)
						add(errors, text, res);
				}
			}
		} catch (Exception ex) {
			log.log(Level.WARNING, "ValidateReferenceNo", ex);
			add(errors, text, 2556);
		}
		if (text.toString().trim().isEmpty()) {
			m_pvt_str_Errors = "Valid User Information";
		} else {
			flag = false;
			m_pvt_str_Errors = text.toString().trim();
		}
		return errors;
	}

	private static void add(ArrayList<Integer> errors, StringBuilder text, int code) {
		text.append("\n").append(ErrorDescription.pbl_stc_getCompleteErrorDesc(code));
		errors.add(code);
	}

	// ---------------------------------------------------------------- Approve / Reject / Allow Edit

	private boolean action(int refId, String success, String actionName) {
		pbl_cls_ReferenceNoDocument doc = new pbl_cls_ReferenceNoDocument(m_User_ID);
		if (!doc.pbl_bln_addNewTable("cu_refno_buttons", "Select * from cu_refno_buttons where cu_namecontacts_detail_id=" + refId)) {
			m_pvt_str_Errors = "Records Missing";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok;
		if ("Approve".equals(actionName))
			ok = pbl_bln_ApproveReferenceNo(doc);
		else if ("Reject".equals(actionName))
			ok = pbl_bln_rejectReferenceNo(doc);
		else
			ok = pbl_bln_AllowEditReferecneNo(doc);
		if (ok) {
			m_pvt_str_Errors = success;
			ok = doc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = actionName + " could not be committed. Nothing was changed.";
		} else {
			if ("Approve".equals(actionName) && !doc.AproveError.isEmpty())
				m_pvt_str_Errors += doc.AproveError;
			doc.pbl_bln_RollbackTransaction();
			if (m_pvt_str_Errors == null || m_pvt_str_Errors.trim().isEmpty())
				m_pvt_str_Errors = actionName + " failed. Nothing was changed.";
		}
		return ok;
	}

	/** DOCID and parent id of the buttons row; null = error text set */
	private int[] buttons(pbl_cls_ReferenceNoDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_refno_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return null;
		}
		int docId = 0, parentId = 0;
		try {
			docId = Integer.parseInt(d.pbl_str_getData("cu_refno_buttons", "DOCID"));
			parentId = Integer.parseInt(d.pbl_str_getData("cu_refno_buttons", "cu_namecontacts_detail_id"));
		} catch (Exception ex) {
			// Compiere: parsing exception, the id stays 0
		}
		if (0 == docId) {
			m_pvt_str_Errors = "Document ID Not Found !";
			return null;
		}
		return new int[] { docId, parentId };
	}

	/** was pbl_bln_ApproveReferenceNo(doc) */
	public boolean pbl_bln_ApproveReferenceNo(pbl_cls_ReferenceNoDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		int docId = ids[0];
		Map<String, Object> row = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + docId);
		if (row == null) {
			m_pvt_str_Errors = "Document Record Not Found !";
			return false;
		}
		int submitted = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		if (pbl_cls_DBChecks.getInt(row, "DOC_DOCS_ID_REF") != submitted) {
			m_pvt_str_Errors = "Approve Action is Allowed only for Submitted Updates Only";
			return false;
		}
		String err = approveChecks(docId);
		if (err != null) {
			m_pvt_str_Errors = err;
			return false;
		}
		boolean ok = d.pbl_bln_ApproveReferenceNo(docId);
		if (ok)
			ok = d.pbl_bln_DelFromReferenceNo(ids[1]);
		return ok;
	}

	/**
	 * Approve checks of Compiere (window and Customer Updates Queue): the new reference no must not belong to a customer when it changed,
	 * and must not be in another approved, not yet posted Correction of Reference No / Change of Tariff/Load. null = ok.
	 */
	public static String approveChecks(int docId) {
		Map<String, Object> n = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT UCUST_B_ID_REF,UCUST_OU_ID_REF,UCUST_CONSUMERNO FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version WHERE doc_id = " + docId);
		Map<String, Object> o = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT UCUST_B_ID_REF,UCUST_OU_ID_REF,UCUST_CONSUMERNO FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and  ucust_version = 0 WHERE doc_id = " + docId);
		int bNew = pbl_cls_DBChecks.getInt(n, "UCUST_B_ID_REF"), ouNew = pbl_cls_DBChecks.getInt(n, "UCUST_OU_ID_REF"),
				cNew = pbl_cls_DBChecks.getInt(n, "UCUST_CONSUMERNO");
		int bOld = pbl_cls_DBChecks.getInt(o, "UCUST_B_ID_REF"), ouOld = pbl_cls_DBChecks.getInt(o, "UCUST_OU_ID_REF"),
				cOld = pbl_cls_DBChecks.getInt(o, "UCUST_CONSUMERNO");
		if ((bNew != bOld || ouNew != ouOld || cNew != cOld) && 0 != CuChecks.refNoActiveInMasterData(bNew, ouNew, cNew))
			return "Reference Number Already Exists in Master Data";
		if (pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT UCUST_B_ID_REF,UCUST_OU_ID_REF,UCUST_CONSUMERNO FROM TBL_DOC_ENTITIES "
				+ "INNER JOIN TBL_CUSTOMER ON UCUST_DOC_ID_REF = DOCE_DOC_ID_REF inner join tbl_doc_index on doc_id = UCUST_DOC_ID_REF "
				+ "WHERE doc_doct_id_ref in (10,12) AND doc_docs_id_ref = 10 AND doc_isposted = 0 AND UCUST_B_ID_REF = " + bNew
				+ " AND UCUST_OU_ID_REF = " + ouNew + " AND UCUST_CONSUMERNO = " + cNew + " ") != null)
			return "Reference Number Already Exists in Record to be posted at month end";
		return null;
	}

	/** was pbl_bln_rejectReferenceNo(doc) */
	public boolean pbl_bln_rejectReferenceNo(pbl_cls_ReferenceNoDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_RejectCUFromDOCID(d, ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromReferenceNo(ids[1]);
		return ok;
	}

	/** was pbl_bln_AllowEditReferecneNo(doc) */
	public boolean pbl_bln_AllowEditReferecneNo(pbl_cls_ReferenceNoDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_AllowEditCUFromDOCID(d, ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromReferenceNo(ids[1]);
		return ok;
	}
}
