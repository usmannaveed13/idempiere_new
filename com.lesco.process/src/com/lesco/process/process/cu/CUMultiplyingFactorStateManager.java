package com.lesco.process.process.cu;

import java.util.ArrayList;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_MutiplyingFactorDocument;

/**
 * Port of Compiere <code>org.compiere.lesco.CUMultiplyingFactorStateManager</code> (E:\lesco, 597 lines), buttons of window 1000722
 * "Change of Multiplying Factor" (Customer Updates type 78 "Change of Meter Information"):
 * <ul>
 * <li>1001106 Submit (line 54): checks, then the document Submitted (new MF / meter range / meter number per meter); window rows
 * deleted, window closed</li>
 * <li>1001110 Approve (line 140): the new values into TBL_MD_CUSTOMERMETERDETAILS, document Approved and posted</li>
 * <li>1001108 Reject (line 194), 1001112 Allow Edit (line 234)</li>
 * </ul>
 * Record_ID: Compiere used it as the CU_NAMECONTACTS_DETAIL_ID (all tabs level 0). A record of the Buttons tab CU_MF_Buttons is mapped
 * to its CU_NAMECONTACTS_DETAIL_ID by CU_TARIFF_BUTTONS_ID. <b>AD change needed:</b> CU_MF_Buttons has no key column in the AD
 * (CU_TARIFF_BUTTONS_ID is IsKey=N), so iDempiere gives the buttons tab no Record_ID; CU_TARIFF_BUTTONS_ID must be made the key column of
 * table CU_MF_Buttons (listed in the report, not done here).
 * <p>
 * Kept as in Compiere:
 * <ul>
 * <li>Submit when a type 78 document of the customer is already Submitted (any billing cycle): the message "A Document is already in
 * Progress" was overwritten by "Records Missing", which is shown</li>
 * <li>Submit validation: one "nothing changed" check over all meters (one changed meter is enough); the meter range check is "&lt; 4"
 * for General and "&lt; 5" (not for meter type 3) for Industrial meters</li>
 * <li>Approve in the window does not check that the document is Submitted (the buttons' display logic does; the Queue checks it)</li>
 * <li>after a successful Submit the CU_MF_Buttons rows are deleted once more outside the transaction (already deleted inside it)</li>
 * </ul>
 * Intended differences: a failing Submit statement showed "Valid User Information Save/Updated Successfully !" in Compiere; here
 * "Submit failed, nothing was saved." A value that cannot be read as a number (no master meter for a set no, no customer) crashed the
 * Compiere process; here it rolls back and shows the reason. Messages without text in Compiere (transaction not started, Allow Edit
 * failures) get one. pi.refreshWindow / setCloseWindow: {@link BillInstalmentWindow#closeAfterSubmit}.
 */
public class CUMultiplyingFactorStateManager extends SvrProcess {

	public static final int PROCESS_SUBMIT = 1001106;
	public static final int PROCESS_REJECT = 1001108;
	public static final int PROCESS_APPROVE = 1001110;
	public static final int PROCESS_ALLOW_EDIT = 1001112;

	private static final String VALID_SAVED = "Valid User Information Save/Updated Successfully !";

	private String m_pvt_str_Errors = "";
	private boolean flag = true;
	private int m_User_ID = 0;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		m_User_ID = getAD_User_ID();
		int int_ParentLinkID = CUNameContactsStateManager.detailId(getTable_ID(), getRecord_ID(), pbl_cls_MutiplyingFactorDocument.T_BUTTONS,
				pbl_cls_MutiplyingFactorDocument.KEY_BUTTONS);
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CU_NAMECONTACTS_DETAIL_ID=" + int_ParentLinkID + " user=" + m_User_ID);
		try {
			boolean ok;
			if (PROCESS_SUBMIT == pid)
				ok = submit(int_ParentLinkID);
			else if (PROCESS_APPROVE == pid)
				ok = action(int_ParentLinkID, "Approved successfully.", "Approve");
			else if (PROCESS_REJECT == pid)
				ok = action(int_ParentLinkID, "Rejected successfully.", "Reject");
			else if (PROCESS_ALLOW_EDIT == pid)
				ok = action(int_ParentLinkID, "Allow Edit done successfully.", "Allow Edit");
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

	// ---------------------------------------------------------------- Submit (1001106)

	private boolean submit(int int_ParentLinkID) {
		pbl_cls_MutiplyingFactorDocument obj_UserDoc = new pbl_cls_MutiplyingFactorDocument(m_User_ID);
		obj_UserDoc.pbl_bln_addNewTable("cu_namecontacts_detail",
				"Select * from cu_namecontacts_detail where cu_namecontacts_detail_id=" + int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("cu_namecontacts_meters",
				"Select * from cu_namecontacts_meters where cu_namecontacts_detail_id=" + int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("mu_generalmeters_r",
				"select * from mu_generalmeters_r where cu_namecontacts_detail_id=" + int_ParentLinkID + "  order by METER_SEQ_NO");
		obj_UserDoc.pbl_bln_addNewTable("mu_generalmeters_r_v",
				"select * from mu_generalmeters_r where cu_namecontacts_detail_id=" + int_ParentLinkID + "  order by METER_SEQ_NO");
		obj_UserDoc.pbl_bln_addNewTable("mu_industrialmeters_r",
				"select * from mu_industrialmeters_r where cu_namecontacts_detail_id=" + int_ParentLinkID + "  order by SETNO,METERTYPE");
		obj_UserDoc.pbl_bln_addNewTable("mu_industrialmeters_r_v",
				"select * from mu_industrialmeters_r where cu_namecontacts_detail_id=" + int_ParentLinkID + "  order by SETNO,METERTYPE");
		obj_UserDoc.pbl_bln_addNewTable("cu_namecontacts_approval",
				"select * from cu_namecontacts_approval where cu_namecontacts_detail_id=" + int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("CU_MF_Buttons", "Select * from CU_MF_Buttons where cu_namecontacts_detail_id=" + int_ParentLinkID);

		// Check # 2: the customer of the window
		String cust = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select CUSTOMERID from CU_NAMECONTACTS_DETAIL where CU_NAMECONTACTS_DETAIL_ID=" + int_ParentLinkID);
		int int_cust_id;
		try {
			int_cust_id = Integer.parseInt(cust);
		} catch (Exception e) { // Compiere: Integer.parseInt threw, the process ended without a message
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		// Check # 3: a Change of Meter Information of this customer is already Submitted (any billing cycle)
		int int_count = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT count(doce_cust_id_ref) FROM tbl_doc_index "
				+ "inner join tbl_doc_entities on doc_id = doce_doc_id_ref " + "WHERE " + "doc_doct_id_ref = 78 and " + "doc_docs_id_ref in (18) "
				+ "AND doce_cust_id_ref = " + int_cust_id);
		if (int_count != 0) {
			// Compiere: "A Document is already in Progress", then overwritten by "Records Missing" (kept)
			m_pvt_str_Errors = "Records Missing";
			return false;
		}
		if (!obj_UserDoc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok;
		try {
			ok = pbl_bln_submitMultiplyingFactorLoad(obj_UserDoc);
		} catch (RuntimeException e) {
			log.log(Level.WARNING, "Submit Change of Multiplying Factor", e);
			obj_UserDoc.pbl_bln_RollbackTransaction();
			m_pvt_str_Errors = "Submit failed, nothing was saved: " + e;
			return false;
		}
		if (ok) {
			m_pvt_str_Errors = "Submitted successfully";
			ok = obj_UserDoc.pbl_bln_CommitTransaction();
			if (!ok) {
				m_pvt_str_Errors = "Submit could not be committed. Nothing was saved.";
				return false;
			}
			// Compiere: once more outside the transaction (the rows are already deleted by pbl_bln_DelMultiplyingFactorLoad)
			obj_UserDoc.prt_vid_setQuery("delete from CU_MF_Buttons where cu_namecontacts_detail_id=" + int_ParentLinkID);
			obj_UserDoc.pbl_bln_executeQuery();
		} else {
			obj_UserDoc.pbl_bln_RollbackTransaction();
			if (flag && (VALID_SAVED.equals(m_pvt_str_Errors) || m_pvt_str_Errors.trim().isEmpty()))
				m_pvt_str_Errors = "Submit failed, nothing was saved. Details are in the server log.";
		}
		return ok;
	}

	/** was pbl_bln_submitMultiplyingFactorLoad (line 284) */
	public boolean pbl_bln_submitMultiplyingFactorLoad(pbl_cls_MutiplyingFactorDocument p_obj_UserData) {
		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("cu_namecontacts_detail"))) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("cu_mf_buttons"))) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return false;
		}
		String str_CustomerID = p_obj_UserData.pbl_str_getData("cu_namecontacts_detail", "CUSTOMERID");
		p_obj_UserData.pbl_bln_addNewTable("tbl_md_customers", "Select * from tbl_md_customers where cust_id=" + str_CustomerID);
		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("tbl_md_customers"))) {
			m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID=" + str_CustomerID;
			return false;
		}
		ArrayList<String> obj_ErrorList = pbl_bln_ValidateMultiplyingFactorLoad(p_obj_UserData, str_CustomerID);
		if (0 == obj_ErrorList.size()) {
			boolean bln_InsertResult = p_obj_UserData.pbl_bln_InsertMultiplyingFactorData();
			if (bln_InsertResult) {
				int int_TL_ID = 0;
				try {
					int_TL_ID = Integer.parseInt(p_obj_UserData.pbl_str_getData("cu_namecontacts_detail", "cu_namecontacts_detail_id"));
				} catch (Exception ex) {
					log.log(Level.WARNING, "detail id", ex);
				}
				bln_InsertResult = p_obj_UserData.pbl_bln_DelMultiplyingFactorLoad(int_TL_ID);
			}
			m_pvt_str_Errors = VALID_SAVED; // Compiere: also when the insert failed (the caller replaces it then)
			return bln_InsertResult;
		}
		flag = false;
		StringBuilder str = new StringBuilder();
		for (String err : obj_ErrorList) {
			if (err.equals("NOCHANGED"))
				str.append("Meter Number, Muliplying Factor or Meter Range must be changed.");
			else
				str.append(err).append(" \n");
		}
		m_pvt_str_Errors = str.toString();
		return false;
	}

	// ---------------------------------------------------------------- Approve / Reject / Allow Edit

	private boolean action(int int_ParentLinkID, String success, String actionName) {
		pbl_cls_MutiplyingFactorDocument obj_UserDoc = new pbl_cls_MutiplyingFactorDocument(m_User_ID);
		if (!obj_UserDoc.pbl_bln_addNewTable("cu_mf_buttons", "Select * from cu_mf_buttons where cu_namecontacts_detail_id=" + int_ParentLinkID)) {
			m_pvt_str_Errors = "Records Missing";
			return false;
		}
		if (!obj_UserDoc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok;
		try {
			if ("Approve".equals(actionName))
				ok = pbl_bln_approveChangeofMultiplyingFactor(obj_UserDoc);
			else if ("Reject".equals(actionName))
				ok = pbl_bln_rejectChangeofMultiplyingFactor(obj_UserDoc);
			else
				ok = pbl_bln_AllowEditMultiplyingFactor(obj_UserDoc);
		} catch (RuntimeException e) {
			log.log(Level.WARNING, actionName + " Change of Multiplying Factor", e);
			obj_UserDoc.pbl_bln_RollbackTransaction();
			m_pvt_str_Errors = actionName + " failed, nothing was changed: " + e;
			return false;
		}
		if (ok) {
			m_pvt_str_Errors = success;
			ok = obj_UserDoc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = actionName + " could not be committed. Nothing was changed.";
		} else {
			if ("Approve".equals(actionName) && !obj_UserDoc.AproveError.isEmpty())
				m_pvt_str_Errors += obj_UserDoc.AproveError;
			obj_UserDoc.pbl_bln_RollbackTransaction();
			if (m_pvt_str_Errors == null || m_pvt_str_Errors.trim().isEmpty())
				m_pvt_str_Errors = actionName + " failed. Nothing was changed.";
		}
		return ok;
	}

	/** DOCID and parent id of the buttons row; null = error text set */
	private int[] buttons(pbl_cls_MutiplyingFactorDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_mf_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return null;
		}
		int docId = 0, parentId = 0;
		try {
			docId = Integer.parseInt(d.pbl_str_getData("cu_mf_buttons", "DOCID"));
			parentId = Integer.parseInt(d.pbl_str_getData("cu_mf_buttons", "cu_namecontacts_detail_id"));
		} catch (Exception ex) {
			// Compiere: "Parsing Exception", the id stays 0
		}
		if (0 == docId) {
			m_pvt_str_Errors = "Document ID Not Found !";
			return null;
		}
		return new int[] { docId, parentId };
	}

	/** was pbl_bln_approveChangeofMultiplyingFactor (line 361); no Submitted check, as in Compiere */
	public boolean pbl_bln_approveChangeofMultiplyingFactor(pbl_cls_MutiplyingFactorDocument p_obj_UserData) {
		int[] ids = buttons(p_obj_UserData);
		if (ids == null)
			return false;
		boolean bln_IsExecuted = p_obj_UserData.pbl_bln_ApproveMutiplyingFactor(ids[0]);
		if (bln_IsExecuted)
			bln_IsExecuted = p_obj_UserData.pbl_bln_DelMultiplyingFactorLoad(ids[1]);
		return bln_IsExecuted;
	}

	/** was pbl_bln_rejectChangeofMultiplyingFactor (line 399) */
	public boolean pbl_bln_rejectChangeofMultiplyingFactor(pbl_cls_MutiplyingFactorDocument p_obj_UserData) {
		int[] ids = buttons(p_obj_UserData);
		if (ids == null)
			return false;
		boolean bln_IsExecuted = p_obj_UserData.pbl_bln_RejectMultiplyingFactor(ids[0]);
		if (bln_IsExecuted)
			bln_IsExecuted = p_obj_UserData.pbl_bln_DelMultiplyingFactorLoad(ids[1]);
		return bln_IsExecuted;
	}

	/** was pbl_bln_AllowEditMultiplyingFactor (line 438) */
	public boolean pbl_bln_AllowEditMultiplyingFactor(pbl_cls_MutiplyingFactorDocument p_obj_UserData) {
		int[] ids = buttons(p_obj_UserData);
		if (ids == null)
			return false;
		boolean bln_IsExecuted = p_obj_UserData.pbl_bln_AllowEditMultiplyingFactor(ids[0]);
		if (bln_IsExecuted)
			bln_IsExecuted = p_obj_UserData.pbl_bln_DelMultiplyingFactorLoad(ids[1]);
		return bln_IsExecuted;
	}

	// ---------------------------------------------------------------- Validation

	/**
	 * was pbl_bln_ValidateMultiplyingFactorLoad (line 478): per meter of the window, MF &gt;= 1, meter range &gt;= 4 (General) / 5
	 * (Industrial, not meter type 3), meter number not empty; and at least one MF / range / meter number differs from the master meter
	 * ("NOCHANGED"). Same SQL; a value that is not a number throws (as in Compiere).
	 */
	public ArrayList<String> pbl_bln_ValidateMultiplyingFactorLoad(pbl_cls_MutiplyingFactorDocument p_obj_UserData, String str_CustomerID) {
		ArrayList<String> al_setList;
		boolean bln_MFChanged = false;
		boolean bln_MRangeChange = false;
		boolean bln_MeterNumber = false;
		pbl_cls_MutiplyingFactorDocument obj_MF_Doc = new pbl_cls_MutiplyingFactorDocument();

		p_obj_UserData.prt_vid_setQuery("select CUST_CONNECTIONTYPE from TBL_MD_CUSTOMERS where CUST_ID=" + str_CustomerID);
		int int_ConnectionType = Integer.parseInt(p_obj_UserData.pbl_bln_executeQuery(1));

		if (int_ConnectionType == 1) {
			String t = "mu_generalmeters_r_v";
			al_setList = new ArrayList<>();
			while (p_obj_UserData.pbl_bln_isNextRowAvailable(t)) {
				String seq = p_obj_UserData.pbl_str_getData(t, "METER_SEQ_NO");
				obj_MF_Doc.prt_vid_setQuery("select CMD_MULTIPLYINGFACTOR,CMD_METERRANGE,CMD_METERNUMBER from tbl_md_customermeterdetails where "
						+ "cmd_cust_id_ref=" + str_CustomerID + " and cmd_setno=" + seq + " and cmd_meterstatus>=0");
				double int_CMD_MF = Double.parseDouble(obj_MF_Doc.pbl_bln_executeQuery(1));
				int int_CMD_MRange = Integer.parseInt(obj_MF_Doc.pbl_bln_executeQuery(2));
				String str_MeterNumber = obj_MF_Doc.pbl_bln_executeQuery(3);

				String mf = p_obj_UserData.pbl_str_getData(t, "MULTIPLYFACTOR");
				if (mf != null && Double.parseDouble(mf) != int_CMD_MF)
					bln_MFChanged = true;
				if (mf == null || Double.parseDouble(mf) < 1)
					al_setList.add(seq + " MF Value can not be Null and less than 1");

				String range = p_obj_UserData.pbl_str_getData(t, "METERRANGE");
				if (range != null && Integer.parseInt(range) != int_CMD_MRange)
					bln_MRangeChange = true;
				if (range == null || Double.parseDouble(range) < 4)
					al_setList.add(seq + " Meter Range Value can not be Null and less than 4");

				String meterNo = p_obj_UserData.pbl_str_getData(t, "METERNUMBER");
				if (meterNo != null && !meterNo.equals(str_MeterNumber))
					bln_MeterNumber = true;
				if (meterNo == null || meterNo.equals(""))
					al_setList.add(seq + " Meter Number can not be Null");
			}
			if (!bln_MFChanged && !bln_MRangeChange && !bln_MeterNumber)
				al_setList.add("NOCHANGED");
			return al_setList;
		} else if (int_ConnectionType == 2 || int_ConnectionType == 3) {
			String t = "mu_industrialmeters_r_v";
			al_setList = new ArrayList<>();
			while (p_obj_UserData.pbl_bln_isNextRowAvailable(t)) {
				String setNo = p_obj_UserData.pbl_str_getData(t, "SETNO");
				String meterType = p_obj_UserData.pbl_str_getData(t, "METERTYPE");
				obj_MF_Doc.prt_vid_setQuery("select CMD_MULTIPLYINGFACTOR,CMD_METERRANGE,CMD_METERNUMBER from tbl_md_customermeterdetails where "
						+ "cmd_cust_id_ref=" + str_CustomerID + " and cmd_setno=" + setNo + " and cmd_metercategory=" + meterType
						+ " and cmd_meterstatus>=0");
				double int_CMD_MF = Double.parseDouble(obj_MF_Doc.pbl_bln_executeQuery(1));
				int int_CMD_MRange = Integer.parseInt(obj_MF_Doc.pbl_bln_executeQuery(2));
				String str_MeterNumber = obj_MF_Doc.pbl_bln_executeQuery(3).toString(); // null throws, as in Compiere

				String mf = p_obj_UserData.pbl_str_getData(t, "MULTIPLYFACTOR");
				if (mf != null && Double.parseDouble(mf) != int_CMD_MF)
					bln_MFChanged = true;
				if (mf == null || Double.parseDouble(mf) < 1)
					al_setList.add(setNo + " MF Value can not be Null and less than 1");

				String range = p_obj_UserData.pbl_str_getData(t, "METERRANGE");
				if (range != null && Integer.parseInt(range) != int_CMD_MRange)
					bln_MRangeChange = true;
				if ((range == null || Double.parseDouble(range) < 5) && Double.parseDouble(meterType) != 3)
					al_setList.add(setNo + " Meter Range Value can not be Null and less than 5");

				String meterNo = p_obj_UserData.pbl_str_getData(t, "METERNO");
				if (meterNo != null && !meterNo.equals(str_MeterNumber))
					bln_MeterNumber = true;
				if (meterNo == null || meterNo.equals(""))
					al_setList.add(setNo + " Meter Number can not be Null");
			}
			if (!bln_MFChanged && !bln_MRangeChange && !bln_MeterNumber)
				al_setList.add("NOCHANGED");
			return al_setList;
		}
		return new ArrayList<>();
	}
}
