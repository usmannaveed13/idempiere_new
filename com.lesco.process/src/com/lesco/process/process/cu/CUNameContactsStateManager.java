package com.lesco.process.process.cu;

import java.util.ArrayList;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.model.MTable;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.pbl_cls_CustomerUpdatesDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_NameContactsDocument;

/**
 * Port of Compiere <code>org.compiere.lesco.CUNameContactsStateManager</code> (E:\lesco), buttons of window 1000341 "Correction of
 * Name/Contacts":
 * <ul>
 * <li>1000280 Submit: checks, then document type 9 Submitted (TBL_DOC_INDEX, TBL_PERSONALINFO / CUSTOMER / CONNECTIONINFO / MISCINFO,
 * TBL_DOC_ENTITIES, TBL_DOC_HISTORY); the window rows are deleted and the window is closed</li>
 * <li>1000282 Approve: new values into TBL_MD_CUSTOMERS, document Approved and posted</li>
 * <li>1000281 Reject / 1000283 Allow Edit: status Rejected / Editing Allowed</li>
 * </ul>
 * Approve / Reject / Allow Edit need DOCID and STATUS in CU_NAMECONTACTS_BUTTONS; in Compiere these are filled when the window is opened
 * from the Customer Updates Queue (window 1000304, not yet ported). Opened from the panel only Submit is enabled (read-only logic).
 * <p>
 * Record_ID: Compiere (Consolidated View) got the CU_NAMECONTACTS_DETAIL_ID. In iDempiere the buttons are on the Buttons tab, so the
 * Record_ID is the CU_NAMECONTACTS_BUTTONS_ID and is mapped to its CU_NAMECONTACTS_DETAIL_ID. Messages: Compiere returned them as process
 * text; here an error is raised (nothing is saved) and a success is shown before the window is closed. Where Compiere returned no text
 * after a failure, a short message is shown.
 */
public class CUNameContactsStateManager extends SvrProcess {

	public static final int PROCESS_SUBMIT = 1000280;
	public static final int PROCESS_REJECT = 1000281;
	public static final int PROCESS_APPROVE = 1000282;
	public static final int PROCESS_ALLOW_EDIT = 1000283;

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
		int ncId = detailId(getTable_ID(), getRecord_ID(), pbl_cls_NameContactsDocument.T_BUTTONS, "CU_NAMECONTACTS_BUTTONS_ID");
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CU_NAMECONTACTS_DETAIL_ID=" + ncId + " user=" + m_User_ID);
		try {
			boolean ok;
			if (PROCESS_SUBMIT == pid)
				ok = submit(ncId);
			else if (PROCESS_REJECT == pid)
				ok = action(ncId, "Rejected successfully.", "Reject");
			else if (PROCESS_APPROVE == pid)
				ok = action(ncId, "Approved successfully.", "Approve");
			else if (PROCESS_ALLOW_EDIT == pid)
				ok = action(ncId, "Allow Edit done successfully.", "Allow Edit");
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

	/**
	 * Record_ID of a button -&gt; CU_NAMECONTACTS_DETAIL_ID: a record of the buttons table is mapped, any other Record_ID (Compiere
	 * Consolidated View: the detail record) is used as it is.
	 */
	static int detailId(int tableId, int recId, String buttonsTable, String buttonsKey) {
		String tableName = tableId > 0 ? MTable.getTableName(org.compiere.util.Env.getCtx(), tableId) : null;
		if (tableName != null && tableName.equalsIgnoreCase(buttonsTable)) {
			int id = DB.getSQLValue(null, "SELECT CU_NAMECONTACTS_DETAIL_ID FROM " + buttonsTable + " WHERE " + buttonsKey + "=?", recId);
			if (id > 0)
				return id;
		}
		return recId;
	}

	// ---------------------------------------------------------------- Submit (1000280)

	private boolean submit(int ncId) {
		pbl_cls_NameContactsDocument doc = new pbl_cls_NameContactsDocument(m_User_ID);
		doc.pbl_bln_addNewTable("cu_namecontacts_detail", "Select * from cu_namecontacts_detail where cu_namecontacts_detail_id=" + ncId);
		doc.pbl_bln_addNewTable("cu_namecontacts_correction", "Select * from cu_namecontacts_correction where cu_namecontacts_detail_id=" + ncId);
		doc.pbl_bln_addNewTable("cu_namecontacts_buttons", "Select * from cu_namecontacts_buttons where cu_namecontacts_detail_id=" + ncId);

		String custId = pbl_cls_DBChecks
				.pbl_stc_str_getStringFromSelectQuery("Select CUSTOMERID from cu_namecontacts_detail where cu_namecontacts_detail_id=" + ncId);
		if (custId == null || custId.trim().isEmpty()) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		// Check # 4: this customer already has a Submitted Correction of Name/Contacts in this billing cycle
		int count = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT count(UCUST_ID) FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
				+ " doc_doct_id_ref = 9 and " + " DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
				+ " doc_docs_id_ref in (18,59) " + " AND UCUST_ID = " + custId);
		if (count != 0) {
			m_pvt_str_Errors = "The Customer is already in Process";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = pbl_bln_submitNameContacts(doc);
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

	/** was pbl_bln_submitNameContacts */
	public boolean pbl_bln_submitNameContacts(pbl_cls_NameContactsDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_namecontacts_detail")) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_namecontacts_correction")) {
			m_pvt_str_Errors = "Correction Information Record Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_namecontacts_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return false;
		}
		String custId = d.pbl_str_getData("cu_namecontacts_detail", "CUSTOMERID");
		d.pbl_bln_addNewTable("tbl_md_customers", "Select * from tbl_md_customers where cust_id=" + custId);
		if (!d.pbl_bln_isNextRowAvailable("tbl_md_customers")) {
			m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID=" + custId;
			return false;
		}
		if (0 != pbl_bln_ValidateNameContacts(d).size())
			return false;
		boolean ok = d.pbl_bln_InsertNameContactsData();
		if (ok) {
			int ncId = 0;
			try {
				ncId = Integer.parseInt(d.pbl_str_getData("cu_namecontacts_detail", "cu_namecontacts_detail_id"));
			} catch (Exception ex) {
				ex.printStackTrace();
			}
			ok = d.pbl_bln_DelFromNameContacts(ncId);
		}
		return ok;
	}

	/** was pbl_bln_ValidateNameContacts: all checks of Correction of Name/Contacts, the error texts are collected in m_pvt_str_Errors */
	public ArrayList<Integer> pbl_bln_ValidateNameContacts(pbl_cls_NameContactsDocument d) {
		ArrayList<Integer> errors = new ArrayList<>();
		StringBuilder text = new StringBuilder();
		try {
			String c = "cu_namecontacts_correction", m = "tbl_md_customers";
			String name = d.pbl_str_getData(c, "NAME"), relType = d.pbl_str_getData(c, "RELATIONTYPE"),
					relName = d.pbl_str_getData(c, "RELATIONNAME"), address1 = d.pbl_str_getData(c, "ADDRESSLINE1"),
					address2 = d.pbl_str_getData(c, "ADDRESSLINE2"), city = d.pbl_str_getData(c, "CITY"), area = d.pbl_str_getData(c, "AREA"),
					block = d.pbl_str_getData(c, "BLOCK"), phone = d.pbl_str_getData(c, "PHONE"), cell = d.pbl_str_getData(c, "CELL"),
					cell1 = d.pbl_str_getData(c, "CELL1"), cell2 = d.pbl_str_getData(c, "CELL2"), cell3 = d.pbl_str_getData(c, "CELL3"),
					cell4 = d.pbl_str_getData(c, "CELL4"), fax = d.pbl_str_getData(c, "FAX"), email = d.pbl_str_getData(c, "EMAIL"),
					nic = d.pbl_str_getData(c, "NIC"), occupantCnic = d.pbl_str_getData(c, "OCCUPANT_CNIC");
			String custId = d.pbl_str_getData(m, "CUST_ID");

			// Check # 5: another Customer Updates transaction of this customer is in the queue
			String v = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (10,11,12,13,78) " + " AND doc_docs_id_ref in (18,7,59) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND UCUST_ID = '" + custId + "'");
			if (v != null && !v.equals(""))
				add(errors, text, 2188);
			v = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (10,12) " + " AND doc_docs_id_ref = 10 AND  doc_isposted = 0 "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND UCUST_ID = '" + custId + "'");
			if (v != null && !v.equals(""))
				add(errors, text, 2188);

			// CNIC of the consumer and of the occupant (Compiere puts the text, also "null", into the SQL)
			v = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
					"SELECT NVL(FNC_GET_VALIDATED_CNIC(REGEXP_REPLACE('" + sqlText(nic) + "', '\\D', '')),0) FROM DUAL");
			if ("0".equals(v))
				add(errors, text, 2251);
			v = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
					"SELECT NVL(FNC_GET_VALIDATED_CNIC(REGEXP_REPLACE('" + sqlText(occupantCnic) + "', '\\D', '')),0) FROM DUAL");
			if ("0".equals(v))
				add(errors, text, 2253);

			if (null == name || name.trim().equals(""))
				add(errors, text, 2019);

			// cell numbers: filled in order (2237), 12 characters starting with 923 (2238)
			if (cell4 != null && (cell3 == null || cell2 == null || cell1 == null || cell == null))
				add(errors, text, 2237);
			if (cell3 != null && (cell2 == null || cell1 == null || cell == null))
				add(errors, text, 2237);
			if (cell2 != null && (cell1 == null || cell == null))
				add(errors, text, 2237);
			if (cell1 != null && cell == null)
				add(errors, text, 2237);
			for (String x : new String[] { cell, cell1, cell2, cell3, cell4 })
				if (x != null && x.length() != 12)
					add(errors, text, 2238);
			for (String x : new String[] { cell, cell1, cell2, cell3, cell4 })
				if (x != null && !x.substring(0, 3).equals("923"))
					add(errors, text, 2238);

			if (null != relType && !(relType.trim().equals("")) && (null == relName || relName.trim().equals("")))
				add(errors, text, 2123);
			if (null == address1 || address1.trim().equals(""))
				add(errors, text, 2035);
			if (null == city || city.trim().equals(""))
				add(errors, text, 2124);
			if (null != area && !(area.trim().equals("")) && (null == block || block.trim().equals("")))
				add(errors, text, 2131);
			int nicResult = CuChecks.nicCheck(nic);
			if (0 != nicResult)
				add(errors, text, nicResult);

			// Check # 6: at least one value must be changed
			if (text.length() == 0) {
				boolean same = pbl_cls_NameContactsDocument.pbl_bln_IsSameString(name, d.pbl_str_getData(m, "CUST_NAME"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(relType, d.pbl_str_getData(m, "CUST_RELATIONTYPE"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(relName, d.pbl_str_getData(m, "CUST_RELATIONNAME"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(address1, d.pbl_str_getData(m, "CUST_ADDRESS1"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(address2, d.pbl_str_getData(m, "CUST_ADDRESS2"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(city, d.pbl_str_getData(m, "CUST_CTY_ID_REF"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(area, d.pbl_str_getData(m, "CUST_AREA_REF"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(block, d.pbl_str_getData(m, "CUST_BLOCK_REF"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(phone, d.pbl_str_getData(m, "CUST_PHONE"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(cell, d.pbl_str_getData(m, "CUST_CELL"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(cell1, d.pbl_str_getData(m, "CUST_CELL1"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(cell2, d.pbl_str_getData(m, "CUST_CELL2"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(cell3, d.pbl_str_getData(m, "CUST_CELL3"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(cell4, d.pbl_str_getData(m, "CUST_CELL4"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(fax, d.pbl_str_getData(m, "CUST_FAX"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(email, d.pbl_str_getData(m, "CUST_EMAIL"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(nic, d.pbl_str_getData(m, "CUST_NIC"))
						&& pbl_cls_NameContactsDocument.pbl_bln_IsSameString(occupantCnic, d.pbl_str_getData(m, "CUST_OCCUPANT_CNIC"));
				if (same)
					add(errors, text, 2136);
			}
		} catch (Exception ex) {
			log.log(Level.WARNING, "ValidateNameContacts", ex);
			add(errors, text, 2556);
		}
		if (text.length() == 0) {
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

	/** the value as Compiere put it between quotes (null -&gt; "null"), ' doubled */
	private static String sqlText(String v) {
		return String.valueOf(v).replace("'", "''");
	}

	// ---------------------------------------------------------------- Approve / Reject / Allow Edit

	private boolean action(int ncId, String success, String actionName) {
		pbl_cls_NameContactsDocument doc = new pbl_cls_NameContactsDocument(m_User_ID);
		if (!doc.pbl_bln_addNewTable("cu_namecontacts_buttons", "Select * from cu_namecontacts_buttons where cu_namecontacts_detail_id=" + ncId)) {
			m_pvt_str_Errors = "Records Missing";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok;
		if ("Approve".equals(actionName))
			ok = pbl_bln_ApproveNameContacts(doc);
		else if ("Reject".equals(actionName))
			ok = pbl_bln_rejectNameContacts(doc);
		else
			ok = pbl_bln_AllowEditNameContacts(doc);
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
				m_pvt_str_Errors = actionName + " failed (allowed only for a Submitted document). Nothing was changed.";
		}
		return ok;
	}

	/** reads DOCID and the parent id of the buttons row; 0 = not found */
	private int[] buttons(pbl_cls_NameContactsDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_namecontacts_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return null;
		}
		int docId = 0, parentId = 0;
		try {
			docId = Integer.parseInt(d.pbl_str_getData("cu_namecontacts_buttons", "DOCID"));
			parentId = Integer.parseInt(d.pbl_str_getData("cu_namecontacts_buttons", "cu_namecontacts_detail_id"));
		} catch (Exception ex) {
			// Compiere: parsing exception, the id stays 0
		}
		if (0 == docId) {
			m_pvt_str_Errors = "Document ID Not Found !";
			return null;
		}
		return new int[] { docId, parentId };
	}

	/** was pbl_bln_ApproveNameContacts(doc) */
	public boolean pbl_bln_ApproveNameContacts(pbl_cls_NameContactsDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		java.util.Map<String, Object> row = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + ids[0]);
		int submitted = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		if (row == null) {
			m_pvt_str_Errors = "Document Record Not Found !";
			return false;
		}
		if (pbl_cls_DBChecks.getInt(row, "DOC_DOCS_ID_REF") != submitted) {
			m_pvt_str_Errors = "Approve Action is Allowed only for Submitted Updates Only";
			return false;
		}
		boolean ok = d.pbl_bln_ApproveNameContacts(ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromNameContacts(ids[1]);
		return ok;
	}

	/** was pbl_bln_AllowEditNameContacts(doc) */
	public boolean pbl_bln_AllowEditNameContacts(pbl_cls_NameContactsDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_AllowEditCUFromDOCID(d, ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromNameContacts(ids[1]);
		return ok;
	}

	/** was pbl_bln_rejectNameContacts(doc) */
	public boolean pbl_bln_rejectNameContacts(pbl_cls_NameContactsDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_RejectCUFromDOCID(d, ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromNameContacts(ids[1]);
		return ok;
	}
}
