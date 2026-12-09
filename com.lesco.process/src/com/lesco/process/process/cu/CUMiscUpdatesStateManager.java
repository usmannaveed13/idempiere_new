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
import com.lesco.process.util.cu.pbl_cls_CustomerUpdatesDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_MiscUpdatesDocument;
import com.lesco.process.util.cu.misc.ValidateDate;
import com.lesco.process.util.cu.misc.cls_GovtDepartment;
import com.lesco.process.util.cu.misc.cls_SeasonalCode;
import com.lesco.process.util.cu.misc.cls_StandardClassification;
import com.lesco.process.util.cu.misc.cls_TariffAndLoad;
import com.lesco.process.util.cu.misc.pbl_cls_SecurityAmount;

/**
 * Port of Compiere <code>org.compiere.lesco.CUMiscUpdatesStateManager</code> (C:\Compiere2\lib\Compiere.jar, decompiled to
 * D:\lesco_fixes\compiere_decompiled\misc\src, 1838 lines), buttons of window 1000372 "Miscellaneous Updates" (document type 13):
 * <ul>
 * <li>1000317 Submit (jar line 41): the checks of pbl_bln_ValidateMiscUpdates (jar line 433), then document type 13 Submitted; the
 * window rows are deleted and the window is closed</li>
 * <li>1000319 Approve (jar line 187): only for a Submitted document; the master data is updated at once</li>
 * <li>1000321 Reject (jar line 131) / 1000323 Allow Edit (jar line 159): status Rejected / Editing Allowed</li>
 * </ul>
 * Record_ID: Compiere got the CU_NAMECONTACTS_DETAIL_ID; in iDempiere the buttons are on the Buttons tab (CU_MISC_BUTTONS), so a
 * CU_MISC_BUTTONS_ID is mapped to its CU_NAMECONTACTS_DETAIL_ID (also used for the cable operator checks, as Compiere did with
 * getRecord_ID()).
 * <p>
 * Quirks kept as in Compiere (comments "kept as in Compiere"): the 2315 expiry date text uses days[month] (index = month number, so a
 * start date on the 1st of January fails with 2556); the bank name of the master data is compared only when the customer already had a
 * bank guarantee (Compiere: <code>str_BG_Bank_MD != ""</code>); 2304 of the bank guarantee only for the Submit button; the meter type,
 * the load option, the application letter and the BL code are computed as in Compiere; an exception inside the checks gives 2556.
 * <p>
 * Intended differences: Compiere returned the messages as process text ("RtnError: ..." after a failed check); here an error is raised
 * (nothing is saved) and a success is shown before the window is closed (pi.setCloseWindow / refreshWindow). Where Compiere showed no
 * text or failed with an exception (no customer id on the window, transaction not started, a statement failed after the checks) a
 * short message is shown. Not ported: the System.out tracing; no other code is unreachable from the four buttons.
 */
public class CUMiscUpdatesStateManager extends SvrProcess {

	public static final int PROCESS_SUBMIT = 1000317;
	public static final int PROCESS_APPROVE = 1000319;
	public static final int PROCESS_REJECT = 1000321;
	public static final int PROCESS_ALLOW_EDIT = 1000323;

	private static final String VALID = "Valid User Information";

	private String m_pvt_str_Errors = "";
	/** CU_NAMECONTACTS_DETAIL_ID of the window (Compiere: getRecord_ID()) */
	int m_int_recID;
	int m_int_pid;
	private int m_User_ID = 0;
	boolean flag = true;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		ErrorDescription.pbl_bln_PrepareErrors();
		m_int_pid = getProcessInfo().getAD_Process_ID();
		m_User_ID = getAD_User_ID();
		m_int_recID = CUNameContactsStateManager.detailId(getTable_ID(), getRecord_ID(), pbl_cls_MiscUpdatesDocument.T_BUTTONS,
				"CU_MISC_BUTTONS_ID");
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + m_int_pid + " Record_ID=" + getRecord_ID() + " CU_NAMECONTACTS_DETAIL_ID=" + m_int_recID + " user=" + m_User_ID);
		try {
			boolean ok;
			if (PROCESS_SUBMIT == m_int_pid)
				ok = submit(m_int_recID);
			else if (PROCESS_REJECT == m_int_pid)
				ok = action(m_int_recID, "Rejected Successfully.", "Reject");
			else if (PROCESS_ALLOW_EDIT == m_int_pid)
				ok = action(m_int_recID, "Allow Edit Done succesfully.", "Allow Edit");
			else if (PROCESS_APPROVE == m_int_pid)
				ok = action(m_int_recID, "Approved successfully.", "Approve");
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

	// ---------------------------------------------------------------- Submit (1000317)

	private boolean submit(int int_ParentLinkID) {
		pbl_cls_MiscUpdatesDocument obj_UserDoc = new pbl_cls_MiscUpdatesDocument(m_User_ID);
		obj_UserDoc.pbl_bln_addNewTable("cu_namecontacts_detail", "Select * from cu_namecontacts_detail where cu_namecontacts_detail_id="
				+ int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("cu_misc_execdate", "Select * from cu_misc_execdate where cu_namecontacts_detail_id=" + int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("cu_misc_cus_attributes", "Select * from cu_misc_cus_attributes where cu_namecontacts_detail_id="
				+ int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("cus_attributes_temp", "Select * from cu_misc_cus_attributes where cu_namecontacts_detail_id="
				+ int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("cu_connectioninfo", "Select cu_connectioninfo.* , nvl(CUST_ISZRIC_CODE,0) ISZRIC_CODE from cu_connectioninfo "
				+ "where cu_namecontacts_detail_id=" + int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("cu_othercharges", "Select * from cu_othercharges where cu_namecontacts_detail_id=" + int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("cu_othercharges_detail", "Select * from cu_othercharges_detail where cu_namecontacts_detail_id="
				+ int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("cu_capitalcost", "Select * from cu_capitalcost where cu_namecontacts_detail_id=" + int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("cu_misc_buttons", "Select * from cu_misc_buttons where cu_namecontacts_detail_id=" + int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("CABLE_OPERATER_HEADER", "Select * from CABLE_OPERATOR_HEADER_MISC where cu_namecontacts_detail_id="
				+ int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("CABLE_OPERATER_DETAIL", "Select * from CABLE_OPERATOR_DETAIL_MISC where cu_namecontacts_detail_id="
				+ int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("cu_bg", "Select cu_bg.*, CASE WHEN EXPIRY_DATE = (ADD_MONTHS(START_DATE,36)-1) Then 1 else 0 end CResult  "
				+ "from cu_bg where cu_namecontacts_detail_id=" + int_ParentLinkID);
		obj_UserDoc.pbl_bln_addNewTable("cu_bg_SUM", "Select SUM(AMOUNT) AS SUM_AMOUNT , count(*) as total_bg    from cu_bg "
				+ "where cu_namecontacts_detail_id=" + int_ParentLinkID);

		String str_CustomerID = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"Select CUSTOMERID from cu_namecontacts_detail where cu_namecontacts_detail_id=" + int_ParentLinkID);
		if (str_CustomerID == null || str_CustomerID.trim().isEmpty()) {
			// Compiere: the count query below failed (NumberFormatException)
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		int int_count = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT count(UCUST_ID) FROM tbl_doc_index  inner join TBL_CUSTOMER "
				+ "on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version  WHERE  doc_doct_id_ref = 13 and   DOC_BILLCYC_ID_REF = "
				+ "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND  doc_docs_id_ref in (18)  AND UCUST_ID = "
				+ str_CustomerID);
		if (int_count != 0) {
			m_pvt_str_Errors = "The Customer is already in Process";
			return false;
		}
		if (!obj_UserDoc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = pbl_bln_submitMiscUpdates(obj_UserDoc);
		if (ok) {
			m_pvt_str_Errors = " Submitted sucessfully."; // kept as in Compiere
			ok = obj_UserDoc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = "Submit could not be committed. Nothing was saved.";
		} else {
			obj_UserDoc.pbl_bln_RollbackTransaction();
			if (flag && (m_pvt_str_Errors == null || m_pvt_str_Errors.trim().isEmpty() || VALID.equals(m_pvt_str_Errors)))
				m_pvt_str_Errors = "Submit failed, nothing was saved. Details are in the server log.";
		}
		return ok;
	}

	/** was pbl_bln_submitMiscUpdates (jar line 353) */
	public boolean pbl_bln_submitMiscUpdates(pbl_cls_MiscUpdatesDocument p_obj_UserData) {
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("cu_namecontacts_detail"))
			return fail("Customer Detail Record Not Found !");
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("cu_misc_execdate"))
			return fail("Execution Date Information Record Not Found !");
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("cu_connectioninfo"))
			return fail("Connection Information Record Not Found !");
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("cu_othercharges"))
			return fail("Other Charges Information Record Not Found !");
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("cu_capitalcost"))
			return fail("Capital Cost & Security Information Record Not Found !");
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("cu_misc_buttons"))
			return fail("Buttons Record Not Found !");
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("cu_bg"))
			return fail("Bank Guarantee Record Not Found !");
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("cu_bg_SUM"))
			return fail("Bank Guarantee sum of Records Not Found !");

		String str_CustomerID = p_obj_UserData.pbl_str_getData("cu_namecontacts_detail", "CUSTOMERID");
		p_obj_UserData.pbl_bln_addNewTable("tbl_md_customers", "Select TBL_MD_CUSTOMERS.*,to_char(CUST_STRN_NO) CUST_STRN_NO_STR , "
				+ "NVL(CUST_ISAMR,0) CUST_ISAMR_MD , NVL(CUST_ISZRIC ,0) AS CUST_ISZRIC_MD from tbl_md_customers where cust_id=" + str_CustomerID);
		p_obj_UserData.pbl_bln_addNewTable("tbl_md_bankgurantee", "select * from tbl_md_bankgurantee where mbg_cust_id_ref=" + str_CustomerID);
		p_obj_UserData.pbl_bln_addNewTable("tbl_md_bankgurantee_sum", "select sum(MBG_AMOUNT) MBG_AMOUNT_SUM from tbl_md_bankgurantee "
				+ "where mbg_cust_id_ref=" + str_CustomerID);
		int int_Misc_Doc_ID = 0;
		try {
			int_Misc_Doc_ID = Integer.parseInt(p_obj_UserData.pbl_str_getData("cu_misc_buttons", "DOCID"));
		} catch (Exception p_obj_ex) {
			log.fine("DOCID: " + p_obj_ex); // Compiere: parsing exception, 0 is used
		}
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("tbl_md_customers"))
			return fail("Customer Record Not Found From Master DB against Cust_ID=" + str_CustomerID);

		ArrayList<Integer> obj_ErrorList = pbl_bln_ValidateMiscUpdates(p_obj_UserData, int_Misc_Doc_ID);
		if (obj_ErrorList.size() != 0)
			return false;
		boolean bln_InsertResult = p_obj_UserData.pbl_bln_InsertMiscUpdatesData();
		if (bln_InsertResult) {
			int int_MiscUpdates_ID = 0;
			try {
				int_MiscUpdates_ID = Integer.parseInt(p_obj_UserData.pbl_str_getData("cu_namecontacts_detail", "cu_namecontacts_detail_id"));
			} catch (Exception ex) {
				log.log(Level.WARNING, "cu_namecontacts_detail_id", ex);
			}
			bln_InsertResult = p_obj_UserData.pbl_bln_DelFromMiscUpdates(int_MiscUpdates_ID);
		}
		return bln_InsertResult;
	}

	private boolean fail(String text) {
		m_pvt_str_Errors = text;
		return false;
	}

	/**
	 * was pbl_bln_ValidateMiscUpdates (jar line 433): all checks of the Miscellaneous Updates; the error texts are collected in
	 * m_pvt_str_Errors (flag = false when there is one).
	 */
	public ArrayList<Integer> pbl_bln_ValidateMiscUpdates(pbl_cls_MiscUpdatesDocument p_obj_UserData, int int_Misc_Doc_ID) {
		pbl_cls_MiscUpdatesDocument obj_UserDoc = new pbl_cls_MiscUpdatesDocument();
		ArrayList<Integer> al_ErrorList = new ArrayList<>();
		StringBuilder err = new StringBuilder();
		try {
			pbl_cls_MiscUpdatesDocument d = p_obj_UserData;
			String ci = "cu_connectioninfo", cc = "cu_capitalcost", md = "tbl_md_customers";
			String str_ParentLinkID = d.pbl_str_getData("cu_namecontacts_detail", "cu_namecontacts_detail_id");
			Integer.parseInt(d.pbl_str_getData("cu_namecontacts_detail", "cu_namecontacts_detail_id")); // (int_cust_id, not used)
			String str_PRESENTOCCUPANT = d.pbl_str_getData("cu_misc_execdate", "PRESENTOCCUPANT");
			String str_CUSTOMERTYPE = d.pbl_str_getData("cu_misc_execdate", "CUSTOMERTYPE");
			String str_CONNECTIONTYPE = d.pbl_str_getData(ci, "CONNECTIONTYPE");
			String str_TARIFF = d.pbl_str_getData(ci, "TARIFF");
			String str_GSTNO = d.pbl_str_getData(ci, "GSTNO");
			String str_NTN = d.pbl_str_getData(ci, "NTN");
			String str_APPNO_CHANGED = d.pbl_str_getData(ci, "APPNO");
			String str_GDC = d.pbl_str_getData(ci, "GOVTDEPARTMENTCODE");
			String str_SCC = d.pbl_str_getData(ci, "STANDARDCLASSIFICATIONCODE");
			String str_RU = d.pbl_str_getData(ci, "RURALURBAN");
			String str_ED = d.pbl_str_getData(ci, "ELECTRICITYDUTY");
			String str_SeasonalCode = d.pbl_str_getData(ci, "SEASONALCODE");
			String str_ITCode = d.pbl_str_getData(ci, "INCOMETAXCODE");
			String str_GST_CODE = d.pbl_str_getData(ci, "GST_CODE");
			String str_ETAX_CODE = d.pbl_str_getData(ci, "ETAX_CODE");
			String str_FTAX_CODE = d.pbl_str_getData(ci, "FTAX_CODE");
			String str_STAX_CODE = d.pbl_str_getData(ci, "STAX_CODE");
			String str_ITS_CODE = d.pbl_str_getData(ci, "ITS_CODE");
			String str_RETAILERSALESTAX = d.pbl_str_getData(ci, "RETAILERSALESTAX");
			String str_ADDITIONALSALESTAX = d.pbl_str_getData(ci, "ADDITIONALSALESTAX");
			String str_ADVANCEINCOMETAX = d.pbl_str_getData(ci, "ADVANCEINCOMETAX");
			String str_CUST_ISZRIC_CODE = d.pbl_str_getData(ci, "ISZRIC_CODE");
			String str_ISAMR = d.pbl_str_getData(ci, "ISAMR");
			String str_METERRENT = d.pbl_str_getData(ci, "METERRENT");
			String str_SERVICERENT = d.pbl_str_getData(ci, "SERVICERENT");
			String str_TRANSCODE = d.pbl_str_getData(ci, "TRANSFORMERCODE");
			String str_SUPPLYPOINTS = d.pbl_str_getData(ci, "SUPPLYPOINTS");
			String str_NOOFTVSETS = d.pbl_str_getData(ci, "NOOFTVSETS");
			String str_NOOFACS = d.pbl_str_getData(ci, "NOOFACS");
			String str_Cable_Operator = d.pbl_str_getData(ci, "CABLEOPERATOR");
			String str_STRN = d.pbl_str_getData(ci, "STRNNO");
			String str_IsOC = d.pbl_str_getData("cu_othercharges", "OTHERCHARGES");
			String str_TotalOC = d.pbl_str_getData("cu_othercharges", "TOTALOTHERCHARGES");
			String str_IsCapCost = d.pbl_str_getData(cc, "CAPITALCOSTINVOLVED");
			String str_CC_Total = d.pbl_str_getData(cc, "TOTAL_CC");
			String str_CC_DP = d.pbl_str_getData(cc, "DOWNPAYMENT_CC");
			String str_CC_DP_Date = d.pbl_str_getData(cc, "DOWNPAYMENTDATE_CC");
			String str_CC_Bank = d.pbl_str_getData(cc, "BANKCODE_CC");
			String str_CC_Inst = d.pbl_str_getData(cc, "INSTALLMENT_CC");
			String str_CC_AmountInst = d.pbl_str_getData(cc, "AMOUNTPERINSTALLMENT_CC");
			String str_IsSecurity = d.pbl_str_getData(cc, "SECURITYINVOLVED");
			String str_Sec_Total = d.pbl_str_getData(cc, "TOTAL_S");
			String str_Sec_DP = d.pbl_str_getData(cc, "DOWNPAYMENT_S");
			String str_Sec_DP_Date = d.pbl_str_getData(cc, "DOWNPAYMENTDATE_S");
			String str_Sec_Bank = d.pbl_str_getData(cc, "BANKCODE_S");
			String str_Sec_Inst = d.pbl_str_getData(cc, "INSTALLMENT_S");
			String str_Sec_AmountInst = d.pbl_str_getData(cc, "AMOUNTPERINSTALLMENT_S");
			String str_IsBankGuarantee = d.pbl_str_getData("cu_bg", "BG_INVOLVED");
			String str_BG_Bank = d.pbl_str_getData("cu_bg", "BANK_NAME");
			String str_BG_Amount = d.pbl_str_getData("cu_bg", "AMOUNT");
			String str_BG_Amount_sum = d.pbl_str_getData("cu_bg_SUM", "SUM_AMOUNT");
			String str_BG_Amount_total = d.pbl_str_getData("cu_bg_SUM", "total_bg");
			String str_BG_StartDate = d.pbl_str_getData("cu_bg", "START_DATE");
			String str_BG_ExpiryDate = d.pbl_str_getData("cu_bg", "EXPIRY_DATE");
			String str_CResult = d.pbl_str_getData("cu_bg", "CResult");
			String str_CU_NAMECONTACTS_DETAIL_ID = d.pbl_str_getData("cu_bg", "CU_NAMECONTACTS_DETAIL_ID");
			if (str_STRN != null && !str_STRN.trim().equals(""))
				Integer.parseInt(str_STRN); // (int_STRN, only traced in Compiere)

			String str_PRESENTOCCUPANT_MD = d.pbl_str_getData(md, "CUST_PRESENTOCCUPANT");
			String str_CUSTOMERTYPE_MD = d.pbl_str_getData(md, "CUST_CTA_ID_REF");
			String str_GSTNO_MD = d.pbl_str_getData(md, "CUST_GST");
			String str_NTN_MD = d.pbl_str_getData(md, "CUST_NTN");
			String str_GDC_MD = d.pbl_str_getData(md, "CUST_GDC_ID_REF");
			String str_SCC_MD = d.pbl_str_getData(md, "CUST_SCC_ID_REF");
			String str_RU_MD = d.pbl_str_getData(md, "CUST_RURALURBAN");
			String str_ED_MD = d.pbl_str_getData(md, "CUST_ELECTRICITYDUTY");
			String str_SeasonalCode_MD = d.pbl_str_getData(md, "CUST_SEASONALCODE");
			String str_ITCode_MD = d.pbl_str_getData(md, "CUST_INCOMETAXCODE");
			String str_GST_CODE_MD = d.pbl_str_getData(md, "CUST_GST_CODE");
			String str_ETAX_CODE_MD = d.pbl_str_getData(md, "CUST_ETAX_CODE");
			String str_FTAX_CODE_MD = d.pbl_str_getData(md, "CUST_FTAX_CODE");
			String str_STAX_CODE_MD = d.pbl_str_getData(md, "CUST_STAX_CODE");
			String str_ITS_CODE_MD = d.pbl_str_getData(md, "CUST_ITS_CODE");
			String str_CUST_RSTAX_CODE = d.pbl_str_getData(md, "CUST_RSTAX_CODE");
			String str_CUST_ASTAX_CODE = d.pbl_str_getData(md, "CUST_ASTAX_CODE");
			String str_CUST_ATAX_CODE = d.pbl_str_getData(md, "CUST_ATAX_CODE");
			String str_METERRENT_MD = d.pbl_str_getData(md, "CUST_METERRENT");
			String str_SERVICERENT_MD = d.pbl_str_getData(md, "CUST_SERVICERENT");
			String str_TRANSCODE_MD = d.pbl_str_getData(md, "CUST_DT_ID_REF");
			String str_SUPPLYPOINTS_MD = d.pbl_str_getData(md, "CUST_SUPPLYPOINTS");
			String str_NOOFTVSETS_MD = d.pbl_str_getData(md, "CUST_NOOFTVSETS");
			String str_NOOFACS_MD = d.pbl_str_getData(md, "CUST_NOOFACS");
			String str_APPNO_MD = d.pbl_str_getData(md, "CUST_APPLICATIONNO");
			String str_LOAD = d.pbl_str_getData(md, "CUST_LOAD");
			String str_TotalOC_MD = d.pbl_str_getData(md, "CUST_TOTALOTHERCHARGES");
			String str_cust_security = d.pbl_str_getData(md, "CUST_TOTALSECURITY");
			String str_cust_ISAMR_md = d.pbl_str_getData(md, "CUST_ISAMR_MD");
			String str_CUST_ZRIC_MD = d.pbl_str_getData(md, "CUST_ISZRIC_MD");
			String str_AppNo_md_letter = String.valueOf(str_APPNO_MD.charAt(0));

			// bank guarantee of the master data: 1 = has one, -1 = MBG_STATUS and CUST_IS_BG differ
			int int_BG_ISBG_MD = 0;
			d.pbl_bln_isNextRowAvailable("tbl_md_bankgurantee_sum");
			if (d.pbl_bln_isNextRowAvailable("tbl_md_bankgurantee")) {
				int int_isbankguarantee_bg = 0;
				int int_isbankguarantee_md = 0;
				try {
					int_isbankguarantee_bg = Integer.parseInt(d.pbl_str_getData("tbl_md_bankgurantee", "MBG_STATUS"));
					String str_is_md_bg = d.pbl_str_getData(md, "CUST_IS_BG");
					if (str_is_md_bg != null && !str_is_md_bg.trim().equals(""))
						int_isbankguarantee_md = Integer.parseInt(str_is_md_bg);
				} catch (Exception p_obj_E) {
					log.log(Level.FINE, "MBG_STATUS / CUST_IS_BG", p_obj_E);
				}
				if (int_isbankguarantee_bg == int_isbankguarantee_md) {
					if (int_isbankguarantee_bg == 1)
						int_BG_ISBG_MD = 1;
				} else {
					int_BG_ISBG_MD = -1;
				}
			}

			String str_BG_Bank_MD = "";
			String str_BG_Amount_MD = "";
			String str_BG_Amount_MD_SUM = "";
			String str_BG_StartDate_MD = "";
			String str_BG_ExpiryDate_MD = "";
			Integer.parseInt(str_cust_ISAMR_md); // (int_cust_ISAMR, not used)

			// Check: at least one value must be changed (2136)
			boolean bln_IsSameData = pbl_bln_IsSameString(str_PRESENTOCCUPANT, str_PRESENTOCCUPANT_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_CUSTOMERTYPE, str_CUSTOMERTYPE_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_GSTNO, str_GSTNO_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_NTN, str_NTN_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_APPNO_CHANGED, str_AppNo_md_letter);
			if (bln_IsSameData) {
				if (str_GDC_MD.equals("0"))
					str_GDC_MD = null;
				bln_IsSameData = pbl_bln_IsSameString(str_GDC, str_GDC_MD);
			}
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_SCC, str_SCC_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_RU, str_RU_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_ED, str_ED_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_SeasonalCode, str_SeasonalCode_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_ITCode, str_ITCode_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_GST_CODE, str_GST_CODE_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_ETAX_CODE, str_ETAX_CODE_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_FTAX_CODE, str_FTAX_CODE_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_STAX_CODE, str_STAX_CODE_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_ITS_CODE, str_ITS_CODE_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_METERRENT, str_METERRENT_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_SERVICERENT, str_SERVICERENT_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_TRANSCODE, str_TRANSCODE_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_SUPPLYPOINTS, str_SUPPLYPOINTS_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_NOOFTVSETS, str_NOOFTVSETS_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_NOOFACS, str_NOOFACS_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_TotalOC, str_TotalOC_MD);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_ISAMR, str_cust_ISAMR_md);
			if (bln_IsSameData) {
				String str_CUST_ZRIC_MD1 = (str_CUST_ZRIC_MD != null && !str_CUST_ZRIC_MD.equals("0")) ? "Y" : "N";
				bln_IsSameData = pbl_bln_IsSameString(str_CUST_ISZRIC_CODE, str_CUST_ZRIC_MD1);
			}

			boolean istrue = Integer.parseInt(str_BG_Amount_total) > 1;
			if (int_BG_ISBG_MD == 1) {
				str_BG_Bank_MD = d.pbl_str_getData("tbl_md_bankgurantee", "MBG_BANK_NAME");
				str_BG_Amount_MD = d.pbl_str_getData("tbl_md_bankgurantee", "MBG_AMOUNT");
				str_BG_Amount_MD_SUM = d.pbl_str_getData("tbl_md_bankgurantee_sum", "MBG_AMOUNT_SUM");
				str_BG_StartDate_MD = d.pbl_str_getData("tbl_md_bankgurantee", "MBG_START_DATE");
				str_BG_ExpiryDate_MD = d.pbl_str_getData("tbl_md_bankgurantee", "MBG_EXPIRY_DATE");
			}
			if (!istrue) {
				if (int_BG_ISBG_MD == 1) {
					if (bln_IsSameData)
						bln_IsSameData = pbl_bln_IsSameString(str_BG_Bank, str_BG_Bank_MD);
					if (bln_IsSameData)
						bln_IsSameData = pbl_bln_IsSameString(str_BG_Amount, str_BG_Amount_MD);
					if (bln_IsSameData)
						bln_IsSameData = pbl_bln_IsSameString(str_BG_Amount_sum, str_BG_Amount_MD_SUM);
					if (bln_IsSameData)
						bln_IsSameData = pbl_bln_IsSameString(str_BG_StartDate, str_BG_StartDate_MD);
					if (bln_IsSameData)
						bln_IsSameData = pbl_bln_IsSameString(str_BG_ExpiryDate, str_BG_ExpiryDate_MD);
				}
			} else {
				d.pbl_bln_addNewTable("BgMoreThenONe", " select BANK_NAME , AMOUNT , START_DATE , EXPIRY_DATE  , MBG_BANK_NAME , MBG_AMOUNT , "
						+ "MBG_START_DATE , MBG_EXPIRY_DATE  from TBL_MD_BANKGURANTEE inner join cu_bg on BG_EXIST= MBG_ID where "
						+ "CU_NAMECONTACTS_DETAIL_ID = " + str_CU_NAMECONTACTS_DETAIL_ID);
				while (d.pbl_bln_isNextRowAvailable("BgMoreThenONe")) {
					if (int_BG_ISBG_MD == 1) {
						String b = "BgMoreThenONe";
						if (bln_IsSameData)
							bln_IsSameData = pbl_bln_IsSameString(d.pbl_str_getData(b, "BANK_NAME"), d.pbl_str_getData(b, "MBG_BANK_NAME"));
						if (bln_IsSameData)
							bln_IsSameData = pbl_bln_IsSameString(d.pbl_str_getData(b, "AMOUNT"), d.pbl_str_getData(b, "MBG_AMOUNT"));
						if (bln_IsSameData)
							bln_IsSameData = pbl_bln_IsSameString(d.pbl_str_getData(b, "START_DATE"), d.pbl_str_getData(b, "MBG_START_DATE"));
						if (bln_IsSameData)
							bln_IsSameData = pbl_bln_IsSameString(d.pbl_str_getData(b, "EXPIRY_DATE"), d.pbl_str_getData(b, "MBG_EXPIRY_DATE"));
					}
				}
			}
			if (bln_IsSameData) {
				String str_Cust_ID = d.pbl_str_getData(md, "CUST_ID");
				while (d.pbl_bln_isNextRowAvailable("cus_attributes_temp")) {
					String str_Attribute = d.pbl_str_getData("cus_attributes_temp", "ATTRIBUTE");
					String str_Value = d.pbl_str_getData("cus_attributes_temp", "VALUE");
					int int_value = 0;
					if (str_Value != null && !str_Value.trim().equals(""))
						int_value = Integer.parseInt(str_Value);
					int int_Value_MD = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select ctd_cav_id_ref from tbl_md_CustomerTypeDetails "
							+ "where ctd_cust_id_ref=" + str_Cust_ID + " and ctd_cta_id_ref=" + str_CUSTOMERTYPE + " and ctd_cav_cta_id_ref="
							+ str_Attribute);
					if (bln_IsSameData && int_Value_MD != int_value) {
						bln_IsSameData = false;
						break;
					}
				}
			}

			if (bln_IsSameData) {
				add(al_ErrorList, err, 2136);
			} else {
				int int_TrfID_1 = Integer.parseInt(str_TARIFF);
				if (str_CUST_ISZRIC_CODE.equals("N") && str_CUST_ZRIC_MD.equals("2"))
					add(al_ErrorList, err, 2235);
				if (int_TrfID_1 != 7 && int_TrfID_1 != 8 && int_TrfID_1 != 9 && int_TrfID_1 != 10 && int_TrfID_1 != 11 && int_TrfID_1 != 12
						&& int_TrfID_1 != 13 && int_TrfID_1 != 14 && int_TrfID_1 != 15 && int_TrfID_1 != 16 && int_TrfID_1 != 17
						&& str_CUST_ISZRIC_CODE.equals("Y"))
					add(al_ErrorList, err, 2233);
				// another Customer Updates transaction of this customer is in the queue
				String str_value = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID FROM TBL_DOC_INDEX  inner join TBL_CUSTOMER "
						+ "on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version  WHERE doc_doct_id_ref in (9,10,11,12,78)  AND "
						+ "doc_docs_id_ref in (18,7)  AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)  "
						+ "AND UCUST_ID = '" + d.pbl_str_getData(md, "CUST_ID") + "'");
				if (str_value != null && !str_value.equals(""))
					add(al_ErrorList, err, 2188);

				int int_TrfID = -1;
				int int_IsSeasonalTariff = -1;
				if (str_TARIFF != null && !str_TARIFF.trim().equals("")) {
					int_TrfID = Integer.parseInt(str_TARIFF);
					cls_TariffAndLoad obj_TL = new cls_TariffAndLoad(int_TrfID, 1.0);
					if (obj_TL.pbl_int_CheckTariffExistence() == 0) {
						obj_TL.pbl_int_MatchLoadWithTariff();
						int_IsSeasonalTariff = obj_TL.pbl_int_getIsSeasonal();
					}
				}

				int int_EDCode = -1;
				if (str_ED != null && !str_ED.trim().equals(""))
					int_EDCode = Integer.parseInt(str_ED);
				else
					add(al_ErrorList, err, 2050);

				if (int_EDCode != 5 && int_EDCode != 6) {
					if ((int_EDCode == 0 || int_EDCode == 1) && str_GDC != null && !str_GDC.trim().equals("") && !str_GDC.trim().equals("0"))
						add(al_ErrorList, err, 2041);
				} else if (str_GDC != null && !str_GDC.trim().equals("")) {
					int int_result = new cls_GovtDepartment(Integer.parseInt(str_GDC)).pbl_int_CheckGovtDeptExistence();
					if (int_result != 0)
						add(al_ErrorList, err, int_result);
				} else {
					add(al_ErrorList, err, 2051);
				}

				if (str_SCC != null && !str_SCC.trim().equals("")) {
					cls_StandardClassification obj_SCC = new cls_StandardClassification(Integer.parseInt(str_SCC));
					int int_result = obj_SCC.pbl_int_CheckStdClfExistence();
					if (int_result != 0) {
						add(al_ErrorList, err, int_result);
					} else if (-1 != int_TrfID) {
						int_result = obj_SCC.pbl_int_PerformCheck(int_TrfID);
						if (int_result != 0)
							add(al_ErrorList, err, int_result);
					}
					int_result = obj_SCC.pbl_int_PerformChangeCheck(Integer.parseInt(d.pbl_str_getData(md, "CUST_ID")));
					if (int_result != 0)
						add(al_ErrorList, err, int_result);
				} else {
					add(al_ErrorList, err, 2052);
				}

				if (str_RU == null || str_RU.trim().equals(""))
					add(al_ErrorList, err, 2053);

				if (str_SeasonalCode != null && !str_SeasonalCode.trim().equals("")) {
					cls_SeasonalCode obj_SC = new cls_SeasonalCode(Integer.parseInt(str_SeasonalCode));
					if (int_IsSeasonalTariff != -1) {
						int int_result = obj_SC.pbl_int_PerformCheck(int_IsSeasonalTariff);
						if (int_result != 0)
							add(al_ErrorList, err, int_result);
					}
				} else {
					add(al_ErrorList, err, 2054);
				}

				taxCode(al_ErrorList, err, 2225, str_GST_CODE, str_GST_CODE_MD);
				taxCode(al_ErrorList, err, 2226, str_ETAX_CODE, str_ETAX_CODE_MD);
				taxCode(al_ErrorList, err, 2227, str_FTAX_CODE, str_FTAX_CODE_MD);
				taxCode(al_ErrorList, err, 2228, str_STAX_CODE, str_STAX_CODE_MD);
				taxCode(al_ErrorList, err, 2229, str_ITS_CODE, str_ITS_CODE_MD);
				taxCode(al_ErrorList, err, 2230, str_RETAILERSALESTAX, str_CUST_RSTAX_CODE);
				taxCode(al_ErrorList, err, 2231, str_ADDITIONALSALESTAX, str_CUST_ASTAX_CODE);
				taxCode(al_ErrorList, err, 2232, str_ADVANCEINCOMETAX, str_CUST_ATAX_CODE);

				if (str_ITCode == null || str_ITCode.trim().equals(""))
					add(al_ErrorList, err, 2093);
				if (str_GST_CODE == null || str_GST_CODE.trim().equals(""))
					add(al_ErrorList, err, 2212);
				if (str_ETAX_CODE == null || str_ETAX_CODE.trim().equals(""))
					add(al_ErrorList, err, 2213);
				if (str_FTAX_CODE == null || str_FTAX_CODE.trim().equals(""))
					add(al_ErrorList, err, 2214);
				if (str_STAX_CODE == null || str_STAX_CODE.trim().equals(""))
					add(al_ErrorList, err, 2215);
				if (str_ITS_CODE == null || str_ITS_CODE.trim().equals(""))
					add(al_ErrorList, err, 2217);

				// other charges
				if (str_IsOC != null && str_IsOC.equalsIgnoreCase("Y")) {
					int int_TotalOC = 0;
					int int_Total_OC_Calculated = 0;
					if (str_TotalOC != null && !str_TotalOC.trim().equals("")) {
						try {
							int_TotalOC = Integer.parseInt(str_TotalOC);
						} catch (Exception p_obj_E) {
							log.fine("TOTALOTHERCHARGES: " + p_obj_E);
						}
						if (int_TotalOC == 0)
							add(al_ErrorList, err, 2061);
					} else {
						add(al_ErrorList, err, 2060);
					}
					d.pbl_bln_addNewTable("otherchargesdetail1", "SELECT * FROM cu_othercharges_detail WHERE cu_namecontacts_detail_id=" + str_ParentLinkID);
					while (d.pbl_bln_isNextRowAvailable("otherchargesdetail1")) {
						int int_Amount = 0;
						try {
							int_Amount = Integer.parseInt(d.pbl_str_getData("otherchargesdetail1", "AMOUNT"));
						} catch (Exception p_obj_Exp) {
							log.fine("AMOUNT: " + p_obj_Exp);
						}
						int_Total_OC_Calculated += int_Amount;
					}
					if (int_Total_OC_Calculated != int_TotalOC)
						add(al_ErrorList, err, 2122);
				}
			}

			// cable operator (Compiere: getRecord_ID() = the CU_NAMECONTACTS_DETAIL_ID of the window)
			if (str_Cable_Operator.equals("Y")) {
				int noOfPoles = 0;
				int quality = 0;
				d.pbl_bln_addNewTable("cableoperaterheader", "select * from CABLE_OPERATOR_HEADER_MISC where CU_NAMECONTACTS_DETAIL_ID=" + m_int_recID);
				while (d.pbl_bln_isNextRowAvailable("cableoperaterheader")) {
					if (d.pbl_str_getData("cableoperaterheader", "CABLEOPERATORTYPE") == null)
						add(al_ErrorList, err, 2165);
					if (d.pbl_str_getData("cableoperaterheader", "NOOFPOLES") != null)
						noOfPoles = Integer.parseInt(d.pbl_str_getData("cableoperaterheader", "NOOFPOLES"));
					else
						add(al_ErrorList, err, 2171);
				}
				d.prt_vid_setQuery(" select scc_code from TBL_MD_STANDARDCLASSCODES where SCC_ID = " + str_SCC);
				int scc_code = Integer.parseInt(d.pbl_bln_executeQuery(1));
				d.prt_vid_setQuery(" select QUALITY from CABLE_OPERATOR_DETAIL_MISC where CU_NAMECONTACTS_DETAIL_ID = " + m_int_recID);
				quality = Integer.parseInt(d.pbl_bln_executeQuery(1));
				if (scc_code == 3207) {
					if (noOfPoles == 0 && quality == 0)
						add(al_ErrorList, err, 2338);
				} else if (noOfPoles != 0 || quality != 0) {
					add(al_ErrorList, err, 2339);
				}
				d.pbl_bln_addNewTable("cableoperaterdetail", "select * from CABLE_OPERATOR_DETAIL_MISC where CU_NAMECONTACTS_DETAIL_ID=" + m_int_recID);
				while (d.pbl_bln_isNextRowAvailable("cableoperaterdetail")) {
					String fixture = d.pbl_str_getData("cableoperaterdetail", "FIXTURES");
					quality = d.pbl_str_getData("cableoperaterdetail", "QUALITY") != null
							? Integer.parseInt(d.pbl_str_getData("cableoperaterdetail", "QUALITY"))
							: 0;
					if (fixture != null && quality == 0)
						add(al_ErrorList, err, 2166);
					if (fixture == null && quality > 0)
						add(al_ErrorList, err, 2170);
				}
			}

			// capital cost
			if (str_IsCapCost != null && str_IsCapCost.equalsIgnoreCase("Y")) {
				if (str_CC_Total != null && !str_CC_Total.trim().equals("")) {
					int int_CC_Total = 0, int_CC_DownPayment = 0, int_CC_NoOfInstallments = 0;
					double dbl_CC_AmountPerInstallment = 0.0;
					try {
						int_CC_Total = Integer.parseInt(str_CC_Total);
					} catch (Exception e) {
						log.fine("TOTAL_CC: " + e);
					}
					try {
						int_CC_DownPayment = Integer.parseInt(str_CC_DP == null ? "0" : str_CC_DP);
					} catch (Exception e) {
						log.fine("DOWNPAYMENT_CC: " + e);
					}
					try {
						int_CC_NoOfInstallments = Integer.parseInt(str_CC_Inst == null ? "0" : str_CC_Inst);
					} catch (Exception e) {
						log.fine("INSTALLMENT_CC: " + e);
					}
					try {
						dbl_CC_AmountPerInstallment = Double.parseDouble(str_CC_AmountInst == null ? "0" : str_CC_AmountInst);
					} catch (Exception e) {
						log.fine("AMOUNTPERINSTALLMENT_CC: " + e);
					}
					if (int_CC_Total == 0)
						add(al_ErrorList, err, 2063);
					double dbl_CC_CalTotalCC = int_CC_DownPayment + int_CC_NoOfInstallments * dbl_CC_AmountPerInstallment;
					if (int_CC_Total - dbl_CC_CalTotalCC >= 1.0 || dbl_CC_CalTotalCC - int_CC_Total >= 1.0)
						add(al_ErrorList, err, 2169);
				} else {
					add(al_ErrorList, err, 2062);
				}
				if (str_CC_DP_Date != null && !str_CC_DP_Date.trim().equals("")) {
					if (!ValidateDate.isDateLessThanSystem(str_CC_DP_Date))
						add(al_ErrorList, err, 2168);
				} else {
					add(al_ErrorList, err, 2134);
				}
				if (str_CC_Bank == null || str_CC_Bank.trim().equals(""))
					add(al_ErrorList, err, 2133);
			}

			// security / bank guarantee
			int int_TrfID = Integer.parseInt(str_TARIFF);
			int int_cust_security = Integer.parseInt(str_cust_security);
			boolean isSecurity = str_IsSecurity != null && str_IsSecurity.equalsIgnoreCase("Y");
			boolean isBG = str_IsBankGuarantee != null && str_IsBankGuarantee.equalsIgnoreCase("Y");
			if (int_BG_ISBG_MD == 1 && isSecurity && isBG)
				add(al_ErrorList, err, 2314);
			else if (isSecurity && isBG)
				add(al_ErrorList, err, 2318);

			if (!al_ErrorList.contains(2314) && !al_ErrorList.contains(2318)) {
				if (int_BG_ISBG_MD == -1) {
					add(al_ErrorList, err, 2321);
				} else if (str_APPNO_CHANGED.trim().equals("G") && !str_AppNo_md_letter.trim().equals("G")) {
					if (int_TrfID != 13 && int_TrfID != 14 && int_TrfID != 16 && int_TrfID != 17)
						add(al_ErrorList, err, 2312);
					else if (int_cust_security != 0)
						add(al_ErrorList, err, 2313);
					else if (str_IsBankGuarantee == null || str_IsBankGuarantee.trim().equals(""))
						add(al_ErrorList, err, 2302);
				} else if (str_APPNO_CHANGED.trim().equals("G")) {
					if (str_AppNo_md_letter.trim().equals("G") && int_BG_ISBG_MD == 1
							&& (str_IsBankGuarantee == null || str_IsBankGuarantee.trim().equals("") || str_IsBankGuarantee.trim().equalsIgnoreCase("N"))) {
						add(al_ErrorList, err, 2322);
						if (str_IsSecurity == null || str_IsSecurity.trim().equals(""))
							add(al_ErrorList, err, 2176);
					}
				} else {
					if (!str_AppNo_md_letter.trim().equals("G") || isSecurity && !str_IsSecurity.trim().equals("")) {
						if (isBG && !str_IsBankGuarantee.trim().equals(""))
							add(al_ErrorList, err, 2300);
					} else {
						add(al_ErrorList, err, 2176);
					}
				}
			}

			if (!al_ErrorList.contains(2321) && !al_ErrorList.contains(2322) && !al_ErrorList.contains(2300) && !al_ErrorList.contains(2302)
					&& !al_ErrorList.contains(2318) && !al_ErrorList.contains(2312) && !al_ErrorList.contains(2313) && !al_ErrorList.contains(2314)
					&& !al_ErrorList.contains(2176)) {
				if (str_IsBankGuarantee != null && !str_IsBankGuarantee.equals("") && str_IsBankGuarantee.equalsIgnoreCase("Y")) {
					// ---- bank guarantee
					int hasDate = 1;
					if (str_BG_StartDate == null || str_BG_StartDate.trim().equals("")) {
						hasDate = 0;
						add(al_ErrorList, err, 2305);
					}
					if (str_BG_ExpiryDate == null || str_BG_ExpiryDate.trim().equals("")) {
						hasDate = 0;
						add(al_ErrorList, err, 2308);
					}
					if (hasDate == 1) {
						String[] firstDate = str_BG_StartDate.split("-");
						int[] days = new int[] { 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31 };
						int day1 = Integer.parseInt(firstDate[2]);
						int month1 = Integer.parseInt(firstDate[1]);
						int year1 = Integer.parseInt(firstDate[0]);
						String[] secondDate = str_BG_ExpiryDate.split("-");
						Integer.parseInt(secondDate[2]); // (day2 / month2 / year2: only traced in Compiere)
						Integer.parseInt(secondDate[1]);
						Integer.parseInt(secondDate[0]);
						int newyear = year1 + 3;
						int newmonth = month1;
						int newday;
						if (day1 == 1) {
							newmonth = month1 - 1;
							if (newmonth < 1) {
								newmonth = 12;
								--newyear;
							}
							newday = days[newmonth]; // kept as in Compiere: index = month number (December -> exception -> 2556)
						} else {
							newday = day1 - 1;
						}
						if (str_CResult.equals("0")) {
							add(al_ErrorList, err, 2315);
							err.append(" Expiry Date should be " + newday + "-" + newmonth + "-" + newyear);
						}
					}
					if (str_BG_Bank == null || str_BG_Bank.trim().equals(""))
						add(al_ErrorList, err, 2307);
					// kept as in Compiere: str_BG_Bank_MD != "" is true only when it was read from the master data (int_BG_ISBG_MD == 1)
					if (int_BG_ISBG_MD == 1 && !str_BG_Bank.trim().equalsIgnoreCase(str_BG_Bank_MD.trim())) {
						String[] firstDate = str_BG_StartDate_MD.split("-");
						String[] secondDate = str_BG_StartDate.split("-");
						int day1 = Integer.parseInt(firstDate[2]);
						int month1 = Integer.parseInt(firstDate[1]);
						int year1 = Integer.parseInt(firstDate[0]);
						int day2 = Integer.parseInt(secondDate[2]);
						int month2 = Integer.parseInt(secondDate[1]);
						int year2 = Integer.parseInt(secondDate[0]);
						if (day2 <= day1 && month2 <= month1 && year2 <= year1)
							add(al_ErrorList, err, 2324);
					}
					if (str_BG_Amount != null && !str_BG_Amount.trim().equals("")) {
						int int_BG_Total_sum = 0;
						try {
							Integer.parseInt(str_BG_Amount); // (int_BG_Total, only traced in Compiere)
						} catch (Exception p_obj_E) {
							log.fine("AMOUNT: " + p_obj_E);
						}
						try {
							int_BG_Total_sum = Integer.parseInt(str_BG_Amount_sum);
						} catch (Exception p_obj_E) {
							log.fine("SUM_AMOUNT: " + p_obj_E);
						}
						double dbl_CalculatedBG = securityAmount(al_ErrorList, err, obj_UserDoc, d, int_TrfID, str_LOAD, str_CONNECTIONTYPE,
								str_SeasonalCode, str_BG_StartDate, str_IsBankGuarantee);
						if (isAmount(dbl_CalculatedBG)) {
							Integer.parseInt(str_cust_security); // (only traced in Compiere)
							if (m_int_pid == PROCESS_SUBMIT && !str_BG_Amount_MD_SUM.equals(str_BG_Amount_sum)
									&& (long) dbl_CalculatedBG > (long) int_BG_Total_sum) {
								err.append("\nError Code (2304) : Total Bank Guarantee Amount must be equal to " + (long) dbl_CalculatedBG);
								al_ErrorList.add(2304);
							}
						}
					} else {
						add(al_ErrorList, err, 2303);
					}
				} else if (isSecurity) {
					// ---- security
					if (str_Sec_DP_Date != null && !str_Sec_DP_Date.trim().equals("")) {
						if (!ValidateDate.isDateLessThanSystem(str_Sec_DP_Date))
							add(al_ErrorList, err, 2167);
					} else {
						add(al_ErrorList, err, 2049);
					}
					if (str_Sec_Bank == null || str_Sec_Bank.trim().equals(""))
						add(al_ErrorList, err, 2132);
					if (str_Sec_Total != null && !str_Sec_Total.trim().equals("") && !str_Sec_Total.equals("0")) {
						int int_Sec_Total = 0;
						try {
							int_Sec_Total = Integer.parseInt(str_Sec_Total);
						} catch (Exception p_obj_E) {
							log.fine("TOTAL_S: " + p_obj_E);
						}
						// (down payment / installments / amount per installment: parsed and only traced in Compiere)
						double dbl_CalcSecurity = securityAmount(al_ErrorList, err, obj_UserDoc, d, int_TrfID, str_LOAD, str_CONNECTIONTYPE,
								str_SeasonalCode, str_Sec_DP_Date, str_IsSecurity);
						if (isAmount(dbl_CalcSecurity) && (long) dbl_CalcSecurity > (long) int_Sec_Total) {
							err.append("\nError Code (2304) : Total Security Amount must be equal to " + (long) dbl_CalcSecurity);
							al_ErrorList.add(2304);
						}
					} else {
						add(al_ErrorList, err, 2064);
					}
				}
			}
		} catch (Exception p_obj_ex) {
			log.log(Level.WARNING, "ValidateMiscUpdates", p_obj_ex);
			add(al_ErrorList, err, 2556);
		}

		if (err.toString().trim().isEmpty()) {
			m_pvt_str_Errors = VALID;
		} else {
			flag = false;
			m_pvt_str_Errors = err.toString().trim();
		}
		return al_ErrorList;
	}

	/**
	 * The part that the bank guarantee and the security checks of Compiere share (jar lines 1478-1609 and 1664-1786, the same code): load
	 * / tariff / connection type / seasonal code checks, then the amount from pbl_cls_SecurityAmount. Returns the amount, or a negative
	 * NaN when no amount was computed (BL "NP" or a parameter missing); errors 2319 / 2320 / 2309 are added here.
	 */
	private double securityAmount(ArrayList<Integer> al, StringBuilder err, pbl_cls_MiscUpdatesDocument obj_UserDoc, pbl_cls_MiscUpdatesDocument d,
			int int_TrfID, String str_LOAD, String str_CONNECTIONTYPE, String str_SeasonalCode, String str_Date, String str_IsInvolved) {
		int int_Meter_Type = 0;
		int int_AppNo_Alpha = 2;
		int int_TrfCode = -1;
		int int_IsSeasonalTariff = -1;
		double dbl_Load = -1.0;
		int int_SeasonCode = -1;
		double int_Load_Option = -1.0;
		try {
			dbl_Load = Double.parseDouble(str_LOAD);
		} catch (Exception e) {
			add(al, err, 2036);
		}
		if (-1 != int_TrfID && -1.0 != dbl_Load) {
			cls_TariffAndLoad obj_TL = new cls_TariffAndLoad(int_TrfID, dbl_Load);
			int int_Tariff_Result = obj_TL.pbl_int_CheckTariffExistence();
			if (int_Tariff_Result != 0) {
				add(al, err, int_Tariff_Result);
			} else {
				int_Tariff_Result = obj_TL.pbl_int_MatchLoadWithTariff();
				if (int_Tariff_Result != 0) {
					add(al, err, int_Tariff_Result);
				} else {
					int_TrfCode = obj_TL.pbl_int_getTariffCode();
					int_IsSeasonalTariff = obj_TL.pbl_int_getIsSeasonal();
					int_Tariff_Result = obj_TL.pbl_int_MatchConnectionTypeWithTariff(Integer.parseInt(str_CONNECTIONTYPE));
					if (int_Tariff_Result != 0)
						add(al, err, int_Tariff_Result);
				}
			}
		}
		if (str_SeasonalCode != null && !str_SeasonalCode.trim().equals("")) {
			int_SeasonCode = Integer.parseInt(str_SeasonalCode);
			cls_SeasonalCode obj_SC = new cls_SeasonalCode(int_SeasonCode);
			if (int_IsSeasonalTariff != -1) {
				int int_result = obj_SC.pbl_int_PerformCheck(int_IsSeasonalTariff);
				if (int_result != 0)
					add(al, err, int_result);
			}
		} else {
			add(al, err, 2054);
		}
		int BillCyc_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select BILLCYC_ID from TBL_MD_BILLINGCYCLES where BILLCYC_MONTH = "
				+ "trunc(to_Date('" + str_Date + "','YYYY-MM-DD'),'MON')");
		obj_UserDoc.prt_vid_setQuery("SELECT CUST_TRF_ID_REF,CUST_LOAD,CMD_MT_ID_REF,CUST_SEASONALCODE,CUST_RURALURBAN,CUST_APPLICATIONNO  "
				+ "FROM tbl_md_customers  inner join TBL_MD_CUSTOMERMETERDETAILS on CMD_CUST_ID_REF = CUST_ID  WHERE CUST_ID = "
				+ d.pbl_str_getData("tbl_md_customers", "CUST_ID"));
		if (-1.0 != dbl_Load)
			int_Load_Option = Math.ceil(dbl_Load);
		int int_MT_ID = Integer.parseInt(obj_UserDoc.pbl_bln_executeQuery(3));
		int int_RUCode = Integer.parseInt(obj_UserDoc.pbl_bln_executeQuery(5));
		obj_UserDoc.prt_vid_setQuery("SELECT max(MT_VOLTSPHASEWIRES) from TBL_MD_METERTYPES WHERE MT_ID = " + int_MT_ID + " ");
		int Meter_phase = Integer.parseInt(obj_UserDoc.pbl_bln_executeQuery(1));
		if (Meter_phase == 1 || Meter_phase == 2)
			int_Meter_Type = 1; // 3 phase
		if (-1 != int_TrfCode && -1.0 != int_Load_Option && -1 != int_Meter_Type && -1 != int_SeasonCode && -1 != int_RUCode && -1 != int_AppNo_Alpha) {
			pbl_cls_SecurityAmount obj_SecCheck = new pbl_cls_SecurityAmount();
			String str_Output_BL = obj_SecCheck.pbl_str_GetSecurityBL(int_TrfCode, int_Load_Option, int_Meter_Type, int_SeasonCode, int_RUCode,
					int_AppNo_Alpha);
			if (str_Output_BL.equals("NP"))
				return Double.NaN; // Invalid Entries (no error in Compiere)
			double amount = obj_SecCheck.pbl_str_GetSecurityAmount(str_Output_BL, int_Load_Option, BillCyc_ID);
			if (amount == -1.0) {
				add(al, err, 2319); // No Business Logic Found
			} else if (amount == -2.0) {
				add(al, err, 2320); // Not Possible Entries
			} else if (amount == -3.0) {
				if (str_IsInvolved != null && str_IsInvolved.equalsIgnoreCase("Y")) // No Check (Wapda Employee)
					add(al, err, 2309);
			}
			return amount;
		}
		return Double.NaN;
	}

	/** Compiere compared the amount only in the last else branch: computed and not -1 / -2 / -3 */
	private static boolean isAmount(double amount) {
		return !Double.isNaN(amount) && amount != -1.0 && amount != -2.0 && amount != -3.0;
	}

	/** the change of a tax code (jar lines 955-1049): only to 0 or to the master data value */
	private static void taxCode(ArrayList<Integer> al, StringBuilder err, int code, String value, String valueMD) {
		if (!value.equals(valueMD) && !value.equals("0")) {
			if (valueMD.equals("0")) {
				err.append("\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(code) + "for this customer  ");
			} else {
				err.append("\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(code) + "or (" + valueMD + ")  for this customer.. ");
			}
			al.add(code);
		}
	}

	private static void add(ArrayList<Integer> errors, StringBuilder text, int code) {
		text.append("\n").append(ErrorDescription.pbl_stc_getCompleteErrorDesc(code));
		errors.add(code);
	}

	/** was pbl_bln_IsSameString (jar line 1821) */
	public boolean pbl_bln_IsSameString(String str_Str1, String str_Str2) {
		if (str_Str1 == null)
			str_Str1 = "";
		if (str_Str2 == null)
			str_Str2 = "";
		return str_Str1.trim().equals(str_Str2.trim());
	}

	// ---------------------------------------------------------------- Approve / Reject / Allow Edit

	private boolean action(int int_ParentLinkID, String success, String actionName) {
		pbl_cls_MiscUpdatesDocument obj_UserDoc = new pbl_cls_MiscUpdatesDocument(m_User_ID);
		if (!obj_UserDoc.pbl_bln_addNewTable("cu_misc_buttons", "Select * from cu_misc_buttons where cu_namecontacts_detail_id=" + int_ParentLinkID))
			return fail("Records Missing");
		if (!obj_UserDoc.pbl_bln_StartTransaction())
			return fail("Transaction Could Not be Started");
		boolean ok;
		if ("Approve".equals(actionName))
			ok = pbl_bln_ApproveMISCUpdates(obj_UserDoc);
		else if ("Reject".equals(actionName))
			ok = pbl_bln_rejectMiscUpdates(obj_UserDoc);
		else
			ok = pbl_bln_AllowEditMiscUpdates(obj_UserDoc);
		if (ok) {
			m_pvt_str_Errors = success;
			ok = obj_UserDoc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = actionName + " could not be committed. Nothing was changed.";
		} else {
			if ("Approve".equals(actionName) && obj_UserDoc.AproveError != null && !obj_UserDoc.AproveError.isEmpty())
				m_pvt_str_Errors += obj_UserDoc.AproveError;
			obj_UserDoc.pbl_bln_RollbackTransaction();
			if (m_pvt_str_Errors == null || m_pvt_str_Errors.trim().isEmpty())
				m_pvt_str_Errors = actionName + " failed, nothing was changed. Details are in the server log.";
		}
		return ok;
	}

	/** DOCID and the parent id of the buttons row, null = not found (the message is set) */
	private int[] buttons(pbl_cls_MiscUpdatesDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_misc_buttons")) {
			fail("Buttons Record Not Found !");
			return null;
		}
		int docId = 0, parentId = 0;
		try {
			docId = Integer.parseInt(d.pbl_str_getData("cu_misc_buttons", "DOCID"));
			parentId = Integer.parseInt(d.pbl_str_getData("cu_misc_buttons", "cu_namecontacts_detail_id"));
		} catch (Exception ex) {
			log.fine("buttons: " + ex); // Compiere: parsing exception, the id stays 0
		}
		if (0 == docId) {
			fail("Document ID Not Found !");
			return null;
		}
		return new int[] { docId, parentId };
	}

	/** was pbl_bln_ApproveMISCUpdates (jar line 228) */
	public boolean pbl_bln_ApproveMISCUpdates(pbl_cls_MiscUpdatesDocument p_obj_UserData) {
		int[] ids = buttons(p_obj_UserData);
		if (ids == null)
			return false;
		Map<String, Object> row = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + ids[0]);
		int int_Submitted_DocS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		if (row == null)
			return fail("Document Record Not Found !");
		if (pbl_cls_DBChecks.getInt(row, "DOC_DOCS_ID_REF") != int_Submitted_DocS_ID)
			return fail("Approve Action is Allowed only for Submitted Updates Only");
		boolean bln_IsExecuted = p_obj_UserData.pbl_bln_ApproveMiscUpdates(ids[0]);
		if (bln_IsExecuted)
			bln_IsExecuted = p_obj_UserData.pbl_bln_DelFromMiscUpdates(ids[1]);
		return bln_IsExecuted;
	}

	/** was pbl_bln_AllowEditMiscUpdates (jar line 285) */
	public boolean pbl_bln_AllowEditMiscUpdates(pbl_cls_MiscUpdatesDocument p_obj_UserData) {
		int[] ids = buttons(p_obj_UserData);
		if (ids == null)
			return false;
		boolean bln_IsExecuted = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_AllowEditCUFromDOCID(p_obj_UserData, ids[0]);
		if (bln_IsExecuted)
			bln_IsExecuted = p_obj_UserData.pbl_bln_DelFromMiscUpdates(ids[1]);
		return bln_IsExecuted;
	}

	/** was pbl_bln_rejectMiscUpdates (jar line 319) */
	public boolean pbl_bln_rejectMiscUpdates(pbl_cls_MiscUpdatesDocument p_obj_UserData) {
		int[] ids = buttons(p_obj_UserData);
		if (ids == null)
			return false;
		boolean bln_IsExecuted = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_RejectCUFromDOCID(p_obj_UserData, ids[0]);
		if (bln_IsExecuted)
			bln_IsExecuted = p_obj_UserData.pbl_bln_DelFromMiscUpdates(ids[1]);
		return bln_IsExecuted;
	}
}
