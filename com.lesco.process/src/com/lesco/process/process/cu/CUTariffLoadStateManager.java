package com.lesco.process.process.cu;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.MDI_MRChecks;
import com.lesco.process.process.cm.MRChecks;
import com.lesco.process.process.cm.cls_OutCome;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.pbl_cls_CustomerUpdatesDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_TariffLoadDocument;
import com.lesco.process.util.cu.tariff.TariffLoadChecks;
import com.lesco.process.util.cu.tariff.pbl_cls_SecurityAmount;

/**
 * Port of Compiere <code>org.compiere.lesco.CUTariffLoadStateManager</code> (E:\lesco, 6097 lines), buttons of window 1000383 "Change of
 * Tariff/Load" (document type 12):
 * <ul>
 * <li>1000424 Submit: all checks of pbl_bln_ValidateTariffLoad, then document type 12 Submitted (pbl_cls_TariffLoadDocument), window rows
 * deleted, window closed</li>
 * <li>1000427 Approve: prepare-disconnection check, document must be Submitted, then pbl_cls_TariffLoadDocument.pbl_bln_ApproveTariffLoad</li>
 * <li>1000430 Reject, 1000432 Allow Edit</li>
 * </ul>
 * Record_ID: the CU_TARIFF_BUTTONS_ID of the Buttons tab is mapped to its CU_NAMECONTACTS_DETAIL_ID (Compiere used Record_ID as
 * CU_NAMECONTACTS_DETAIL_ID everywhere, also for the street light rows, the bank guarantee rows and the meter code check of the KVARH / MDI
 * meters).
 * <p>
 * Compiere quirks kept (see the comments in the code):
 * <ul>
 * <li>"if (str_CONNECTIONTYPE != str_MD_CONNECTIONTYPE)" compared two String objects, so it is always true</li>
 * <li>"Meter Changed" with a general (old connection type 1) customer: the check for "no removed meter" (2334) reads the first removed meter,
 * so the loop starts at the second one (the same for industrial meters); the removed meters are still all saved (the _save tables)</li>
 * <li>the second MDI_MRChecks argument list binds RESETNO to corrMonthUnits, 0 to setno and the set no to DOCID (13-argument constructor)</li>
 * <li>KWH meter of an industrial set with METERTYPE 3: the query reads only METERCODE, Compiere then read METERRANGE and failed, so the
 * meter type id stays empty</li>
 * <li>bank guarantee date check: "days[newmonth]" uses the month as a 0-based index; a start date on the 1st of January makes it fail
 * (index 12), which ends the validation with 2556</li>
 * <li>"Meter Status is Locked" (CA_LockedAge &gt; 0) stops the validation with only this text (code 2197)</li>
 * <li>the security of a load increase compares the old tariff by its TRF_ID (int_Tariff) and in the "tariff changed, same load" case by its
 * code</li>
 * </ul>
 * Not ported: pbl_bln_MeterCodesCheck (only called from commented-out code); the unused second batch type query (int_BatchType_MD).
 */
public class CUTariffLoadStateManager extends SvrProcess {

	public static final int PROCESS_SUBMIT = 1000424;
	public static final int PROCESS_APPROVE = 1000427;
	public static final int PROCESS_REJECT = 1000430;
	public static final int PROCESS_ALLOW_EDIT = 1000432;

	private static final String VALID = "Valid User Information";

	private String m_pvt_str_Errors = "";
	private boolean flag = true;
	private int m_User_ID = 0;
	/** CU_NAMECONTACTS_DETAIL_ID of the window (Compiere: m_int_recID = Record_ID) */
	private int m_int_recID = 0;

	/** error text / codes of the running validation (Compiere str_ErrorList / al_ErrorList) */
	private StringBuilder t;
	private ArrayList<Integer> al;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		ErrorDescription.pbl_bln_PrepareErrors();
		int pid = getProcessInfo().getAD_Process_ID();
		m_User_ID = getAD_User_ID();
		m_int_recID = CUNameContactsStateManager.detailId(getTable_ID(), getRecord_ID(), pbl_cls_TariffLoadDocument.T_BUTTONS,
				"CU_TARIFF_BUTTONS_ID");
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CU_NAMECONTACTS_DETAIL_ID=" + m_int_recID + " user=" + m_User_ID);
		try {
			boolean ok;
			if (PROCESS_SUBMIT == pid)
				ok = submit(m_int_recID);
			else if (PROCESS_REJECT == pid)
				ok = action(m_int_recID, "Rejected successfully.", "Reject");
			else if (PROCESS_APPROVE == pid)
				ok = action(m_int_recID, "Approved successfully.", "Approve");
			else if (PROCESS_ALLOW_EDIT == pid)
				ok = action(m_int_recID, "Allow Edit done successfully.", "Allow Edit");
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

	// ---------------------------------------------------------------- Submit (1000424)

	/** Compiere Integer.parseInt(doc.pbl_bln_executeQuery(1)) of a count: a failing query is an error */
	private static int count(pbl_cls_Document d, String sql) {
		d.prt_vid_setQuery(sql);
		String v = d.pbl_bln_executeQuery(1);
		try {
			return Integer.parseInt(v);
		} catch (NumberFormatException e) {
			throw new AdempiereException("Query failed (see the server log): " + sql);
		}
	}

	private boolean submit(int int_ParentLinkID) {
		pbl_cls_TariffLoadDocument doc = new pbl_cls_TariffLoadDocument(m_User_ID);
		int int_count_bg = count(doc, " SELECT count(*) fROM cu_trf_bg WHERE  cu_namecontacts_detail_id  = " + int_ParentLinkID);
		String w = " where cu_namecontacts_detail_id=" + int_ParentLinkID;
		doc.pbl_bln_addNewTable("cu_namecontacts_detail", "Select * from cu_namecontacts_detail" + w);
		doc.pbl_bln_addNewTable("cu_connectioninfo", "Select * from cu_connectioninfo" + w);
		doc.pbl_bln_addNewTable("cu_tariff_othercharges", "Select * from cu_tariff_othercharges" + w);
		doc.pbl_bln_addNewTable("cu_tariff_othercharges_detail", "Select * from cu_tariff_othercharges_detail" + w);
		doc.pbl_bln_addNewTable("cu_capitalcost", "Select * from cu_capitalcost" + w);
		doc.pbl_bln_addNewTable("cu_tariff_meterchanged", "Select * from cu_tariff_meterchanged" + w);
		doc.pbl_bln_addNewTable("mu_generalmeters_r", "select * from mu_generalmeters_r" + w + " and SELECTED='Y' order by METER_SEQ_NO");
		doc.pbl_bln_addNewTable("mu_generalmeters_r_save", "select * from mu_generalmeters_r" + w + " and SELECTED='Y' order by METER_SEQ_NO");
		doc.pbl_bln_addNewTable("mu_industrialmeters_r", "select * from mu_industrialmeters_r" + w + " and SELECTED='Y' order by SETNO,METERTYPE");
		doc.pbl_bln_addNewTable("mu_industrialmeters_r_save",
				"select * from mu_industrialmeters_r" + w + " and SELECTED='Y' order by SETNO,METERTYPE");
		doc.pbl_bln_addNewTable("cu_tariff_noofmeters", "Select * from cu_tariff_noofmeters" + w);
		doc.pbl_bln_addNewTable("mu_generalmeters", "select * from mu_generalmeters" + w + " order by METER_SEQ_NO");
		doc.pbl_bln_addNewTable("mu_generalmeters_save", "select * from mu_generalmeters" + w + " order by METER_SEQ_NO");
		doc.pbl_bln_addNewTable("mu_industrialmeters", "select * from mu_industrialmeters" + w + " order by SETNO,METERTYPE");
		doc.pbl_bln_addNewTable("mu_industrialmeters_save", "select * from mu_industrialmeters" + w + " order by SETNO,METERTYPE");
		doc.pbl_bln_addNewTable("cu_tariff_category", "select * from cu_tariff_category" + w);
		doc.pbl_bln_addNewTable("cu_tariff_buttons", "Select * from cu_tariff_buttons" + w);
		// no CU_TRF_BG row: the table is not added and the Submit stops with "Bank Guarantee Record Not Found !" (as in Compiere)
		if (int_count_bg == 1)
			doc.pbl_bln_addNewTable("cu_trf_bg", bgQuery(false, int_ParentLinkID));
		if (int_count_bg >= 2)
			doc.pbl_bln_addNewTable("cu_trf_bg", bgQuery(true, int_ParentLinkID));

		String str_CustomerID = pbl_cls_DBChecks
				.pbl_stc_str_getStringFromSelectQuery("Select CUSTOMERID from cu_namecontacts_detail where cu_namecontacts_detail_id=" + int_ParentLinkID);
		if (str_CustomerID == null || str_CustomerID.trim().isEmpty()) { // Compiere: the next query failed (NumberFormatException)
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		int int_count = count(doc, "SELECT count(UCUST_ID) FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
				+ " doc_doct_id_ref = 12 and " + " DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
				+ " doc_docs_id_ref in (18,59) " + " AND UCUST_ID = " + str_CustomerID);
		// Prepare Disconnection (type 34) Submitted / Editing Allowed / pending in this billing cycle (data entry tables)
		int int_counter = count(doc, "SELECT count(UMRD_CUST_ID_REF) FROM tbl_doc_index_MU_DATAENTRY "
				+ " inner join TBL_MRDetail_MU_DATAENTRY on doc_id = UMRD_DOC_ID_REF and doc_currentversion = UMRD_VERSION " + " WHERE "
				+ " doc_doct_id_ref = 34 and " + " DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
				+ " doc_docs_id_ref in (18,7,59) " + " AND UMRD_CUST_ID_REF = " + str_CustomerID);
		if (int_counter != 0) {
			m_pvt_str_Errors = "Prepare Disconnection is Submitted For this Customer,So, you cann't Submit this Transaction. ";
			return false;
		}
		if (int_count != 0) {
			m_pvt_str_Errors = "The Customer is already in Process";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = pbl_bln_submitTariffLoad(doc, int_ParentLinkID);
		if (ok) {
			m_pvt_str_Errors = "Submitted successfully.";
			ok = doc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = "Submit could not be committed. Nothing was saved.";
		} else {
			doc.pbl_bln_RollbackTransaction();
			// validation passed, a statement failed (Compiere then showed "RtnError: Valid User Information")
			if (m_pvt_str_Errors == null || m_pvt_str_Errors.trim().isEmpty() || VALID.equals(m_pvt_str_Errors))
				m_pvt_str_Errors = "Submit failed, nothing was saved. Details are in the server log.";
		}
		return ok;
	}

	/** the CU_TRF_BG rows of the window: one row as it is, several rows only the active (not existing) guarantees */
	private static String bgQuery(boolean several, int id) {
		return "Select NVL(BG_EXIST,0) BG_EXIST_1 , cu_trf_bg.*,CASE WHEN EXPIRY_DATE = (ADD_MONTHS(START_DATE,36)-1) "
				+ "Then 1 else 0 end CResult  from cu_trf_bg  where  "
				+ (several ? " ( BG_INVOLVED = 'Y' OR PARTIAL_BG_INVOLVED = 'Y' ) " + " AND NVL(BG_EXIST,0)  = 0 " + " AND " : " ")
				+ "cu_namecontacts_detail_id=" + id;
	}

	/** was pbl_bln_submitTariffLoad */
	public boolean pbl_bln_submitTariffLoad(pbl_cls_TariffLoadDocument d, int int_record_id) {
		try {
			if (!d.pbl_bln_isNextRowAvailable("cu_namecontacts_detail")) {
				m_pvt_str_Errors = "Customer Detail Record Not Found !";
				return false;
			} else if (!d.pbl_bln_isNextRowAvailable("cu_connectioninfo")) {
				m_pvt_str_Errors = "Tariff & Load Information Record Not Found !";
				return false;
			} else if (!d.pbl_bln_isNextRowAvailable("cu_tariff_othercharges")) {
				m_pvt_str_Errors = "Other Charges Information Record Not Found !";
				return false;
			} else if (!d.pbl_bln_isNextRowAvailable("cu_capitalcost")) {
				m_pvt_str_Errors = "Capital Cost & Security Information Record Not Found !";
				return false;
			} else if (!d.pbl_bln_isNextRowAvailable("cu_tariff_meterchanged")) {
				m_pvt_str_Errors = "Meter Changed [Checkbox] Record Not Found !";
				return false;
			} else if (!d.pbl_bln_isNextRowAvailable("cu_tariff_noofmeters")) {
				m_pvt_str_Errors = "No Of Meters/Sets Record Not Found !";
				return false;
			} else if (!d.pbl_bln_isNextRowAvailable("cu_tariff_buttons")) {
				m_pvt_str_Errors = "Buttons Record Not Found !";
				return false;
			} else if (!d.pbl_bln_isNextRowAvailable("cu_trf_bg")) {
				m_pvt_str_Errors = "Bank Guarantee Record Not Found !";
				return false;
			}
			String str_CustomerID = d.pbl_str_getData("cu_namecontacts_detail", "CUSTOMERID");
			d.pbl_bln_addNewTable("tbl_md_customers", "Select * from tbl_md_customers where cust_id=" + str_CustomerID);
			if (!d.pbl_bln_isNextRowAvailable("tbl_md_customers")) {
				m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID=" + str_CustomerID;
				return false;
			}
			if (0 != pbl_bln_ValidateTariffLoad(d).size())
				return false;
			boolean bln_InsertResult = d.pbl_bln_InsertTariffLoadData(int_record_id);
			if (bln_InsertResult) {
				int int_TL_ID = 0;
				try {
					int_TL_ID = Integer.parseInt(d.pbl_str_getData("cu_namecontacts_detail", "cu_namecontacts_detail_id"));
				} catch (Exception ex) {
					log.log(Level.WARNING, "detail id", ex);
				}
				bln_InsertResult = d.pbl_bln_DelFromTariffLoad(int_TL_ID);
			}
			return bln_InsertResult;
		} catch (Exception e) {
			log.log(Level.WARNING, "submitTariffLoad", e);
			return false;
		}
	}

	// ---------------------------------------------------------------- validation

	/** str_ErrorList += "\n" + description; al_ErrorList.add(code) */
	private void add(int code) {
		t.append("\n").append(ErrorDescription.pbl_stc_getCompleteErrorDesc(code));
		al.add(code);
	}

	private static boolean empty(String s) {
		return null == s || s.trim().equals("");
	}

	private static boolean isRow(Map<String, Object> r) {
		return r != null && r != TariffLoadChecks.NO_ROW;
	}

	/** was pbl_bln_ValidateTariffLoad: all checks of Change of Tariff/Load, the error texts are collected in m_pvt_str_Errors */
	public ArrayList<Integer> pbl_bln_ValidateTariffLoad(pbl_cls_TariffLoadDocument d) {
		al = new ArrayList<>();
		t = new StringBuilder();

		String str_RefDocID = d.pbl_str_getData("cu_tariff_buttons", "DOCID");
		int int_NextDocID = 0;
		if (!empty(str_RefDocID))
			int_NextDocID = Integer.parseInt(str_RefDocID);
		int int_AllowEdit_DocS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Editing Allowed");
		int int_docs_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "doc_docs_id_ref", "doc_id", int_NextDocID);
		boolean bln_IsEditingAllowed = int_AllowEdit_DocS_ID == int_docs_id;

		try {
			String str_CustID = d.pbl_str_getData("tbl_md_customers", "cust_id");
			String str_Tariff = d.pbl_str_getData("tbl_md_customers", "CUST_TRF_ID_REF");
			String str_Load_old = d.pbl_str_getData("tbl_md_customers", "CUST_LOAD");
			String str_appNo = d.pbl_str_getData("tbl_md_customers", "CUST_APPLICATIONNO");
			String str_cust_bg_md = d.pbl_str_getData("tbl_md_customers", "CUST_IS_BG");
			int int_CustID = 0;
			try {
				int_CustID = Integer.parseInt(str_CustID);
			} catch (Exception exp) {
				log.fine("cust_id " + str_CustID);
			}
			int int_Tariff = 0;
			try {
				int_Tariff = Integer.parseInt(str_Tariff);
			} catch (Exception exp) {
				log.fine("CUST_TRF_ID_REF " + str_Tariff);
			}
			String str_ParentLinkID = d.pbl_str_getData("cu_namecontacts_detail", "cu_namecontacts_detail_id");

			String str_NewRefNo = d.pbl_str_getData("cu_connectioninfo", "ReferenceNo");
			String str_CONNECTIONTYPE = d.pbl_str_getData("cu_connectioninfo", "CONNECTIONTYPE");
			String str_TARIFF = d.pbl_str_getData("cu_connectioninfo", "TARIFF");
			String str_BNo = d.pbl_str_getData("cu_connectioninfo", "BNO");
			String str_LOAD = d.pbl_str_getData("cu_connectioninfo", "LOAD");
			String str_EXECUTIONDATE = d.pbl_str_getData("cu_connectioninfo", "EXECUTIONDATE");
			String str_SeasonalCode = d.pbl_str_getData("cu_connectioninfo", "SEASONALCODE");
			String str_StndClasCode = d.pbl_str_getData("cu_connectioninfo", "STANDARDCLASSIFICATIONCODE");
			String str_ITCode = d.pbl_str_getData("cu_connectioninfo", "INCOMETAXCODE");
			String str_ED = d.pbl_str_getData("cu_connectioninfo", "ELECTRICITYDUTY");
			String str_AppLetterNO = d.pbl_str_getData("cu_connectioninfo", "APPNO") == null ? "" : d.pbl_str_getData("cu_connectioninfo", "APPNO");

			String str_IsOC = d.pbl_str_getData("cu_tariff_othercharges", "OTHERCHARGES");
			String str_TotalOC = d.pbl_str_getData("cu_tariff_othercharges", "TOTALOTHERCHARGES");
			String str_MeterChanged = d.pbl_str_getData("cu_tariff_meterchanged", "METERCHANGED");

			String str_IsBankGuarantee = d.pbl_str_getData("cu_trf_bg", "BG_INVOLVED");
			String str_BG_Bank = d.pbl_str_getData("cu_trf_bg", "BANK_NAME");
			String str_BG_Amount = d.pbl_str_getData("cu_trf_bg", "AMOUNT");
			String str_BG_StartDate = d.pbl_str_getData("cu_trf_bg", "START_DATE");
			String str_BG_ExpiryDate = d.pbl_str_getData("cu_trf_bg", "EXPIRY_DATE");
			String str_CResult = d.pbl_str_getData("cu_trf_bg", "CResult");

			CuChecks.RefNo obj_Ref_Parser1 = new CuChecks.RefNo(str_NewRefNo);
			if (obj_Ref_Parser1.pbl_int_ParseIDs(2) == 0)
				str_BNo = obj_Ref_Parser1.m_int_BID + "";

			// total amount of the new (not existing) bank guarantees of the window
			d.prt_vid_setQuery("select sum(AMOUNT) from CU_TRF_BG  where NVL(BG_EXIST,0) = 0 and CU_NAMECONTACTS_DETAIL_ID = " + m_int_recID);
			str_BG_Amount = d.pbl_bln_executeQuery(1);

			if (str_BNo.equalsIgnoreCase("26") || str_BNo.equalsIgnoreCase("36"))
				add(2579);
			boolean industrialBatch = str_BNo.equalsIgnoreCase("24") || str_BNo.equalsIgnoreCase("27") || str_BNo.equalsIgnoreCase("36")
					|| str_BNo.equalsIgnoreCase("41") || str_BNo.equalsIgnoreCase("42") || str_BNo.equalsIgnoreCase("43")
					|| str_BNo.equalsIgnoreCase("44") || str_BNo.equalsIgnoreCase("45") || str_BNo.equalsIgnoreCase("46");
			if (str_CONNECTIONTYPE.equalsIgnoreCase("1") && industrialBatch)
				add(2144);
			if (str_CONNECTIONTYPE.equalsIgnoreCase("2") && !industrialBatch)
				add(2143);

			int int_ISBG_MD = 0;
			if (!empty(str_cust_bg_md)) {
				try {
					if (Integer.parseInt(str_cust_bg_md) == 1)
						int_ISBG_MD = 1;
				} catch (Exception p_obj_E) {
					log.fine("CUST_IS_BG " + str_cust_bg_md);
				}
			}

			String custIdQ = d.pbl_str_getData("tbl_md_customers", "CUST_ID");
			// another Customer Updates transaction (Submitted / Editing Allowed / pending) of this customer in this cycle
			String str_value = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (9,10,11,13,78,129) " + " AND doc_docs_id_ref in (18,7,59) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND UCUST_ID = '" + custIdQ + "'");
			if (str_value != null && !str_value.equals(""))
				add(2188);
			// Correction of Reference No approved in this cycle
			String str_value1 = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref = 10 " + " AND doc_docs_id_ref  = 10 "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND UCUST_ID = '" + custIdQ + "'");
			if (str_value1 != null && !str_value1.equals(""))
				add(2195);
			// document type 129 approved and not posted in this cycle
			String str_value2 = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref = 129 AND DOC_ISPOSTED = 0 " + " AND doc_docs_id_ref  = 10 "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND UCUST_ID = '" + custIdQ + "'");
			if (str_value2 != null && !str_value2.equals(""))
				add(2248);
			// Change of Tariff/Load approved and not posted in this cycle
			String str_isposted = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT doc_isposted FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (12) " + " AND doc_docs_id_ref in (10) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND UCUST_ID = '" + custIdQ + "'");
			if (str_isposted.equals("0"))
				add(2340);

			// meter locked: stop here (Compiere returned at once, the text is only "Meter Status is Locked")
			Map<String, Object> rsl = TariffLoadChecks.firstRow("Select CA_LockedAge from tbl_md_customerAccount where ca_cust_id_ref = " + str_CustID);
			if (isRow(rsl) && TariffLoadChecks.getInt(rsl, "CA_LockedAge") > 0) {
				m_pvt_str_Errors = "Meter Status is Locked";
				t.append("Meter Status is Locked");
				al.add(2197);
				return al;
			}

			double dbl_Load = -1;
			double dbl_Load_old = -1;
			int int_TariffID = -1;
			int int_tariffCode_old = 0;
			int int_tariffCode_new = 0, int_tariffType_new = 0;

			if (empty(str_TARIFF)) {
				add(2020);
			} else if (empty(str_LOAD)) {
				add(2021);
			} else {
				try {
					int_TariffID = Integer.parseInt(str_TARIFF);
				} catch (Exception p_obj_ex) {
					add(2037);
				}
				int_tariffCode_old = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select trf_code from tbl_md_tariffs where trf_id=" + int_Tariff + "");
				int_tariffCode_new = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select trf_code from tbl_md_tariffs where trf_id=" + int_TariffID + "");
				int_tariffType_new = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select TRF_TYPE from tbl_md_tariffs where trf_id=" + int_TariffID + "");
				if (str_CONNECTIONTYPE.equalsIgnoreCase("1") && int_tariffType_new == 2)
					add(2350);
				try {
					dbl_Load = Double.parseDouble(str_LOAD);
					dbl_Load_old = Double.parseDouble(str_Load_old);
				} catch (Exception p_obj_ex) {
					add(2036);
				}
				if (-1 != int_TariffID && -1 != dbl_Load) {
					try {
						if (Integer.parseInt(str_cust_bg_md) == 1)
							int_ISBG_MD = 1;
					} catch (Exception p_obj_E) {
						log.fine("CUST_IS_BG " + str_cust_bg_md);
					}
					boolean isTrf66 = true;
					if (int_tariffCode_old == 66 && int_tariffCode_new != 66) {
						// tariff 66 customers may only go back to their old tariff (TBL_TRANSTARIFF_66)
						try {
							String tariff = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
									"select OLD_TRF_CODE  From TBL_TRANSTARIFF_66  WHERE CUST_ID = '" + custIdQ + "'");
							int int_tariff = Integer.parseInt(tariff);
							if (int_tariffCode_new != int_tariff) {
								t.append("\n   ").append(ErrorDescription.pbl_stc_getCompleteErrorDesc(2223)).append(" ").append(int_tariff)
										.append(" ) only... ");
								al.add(2223);
							}
							if (int_tariffCode_new == int_tariff)
								isTrf66 = false;
						} catch (Exception p_obj_E) {
							log.fine("TBL_TRANSTARIFF_66: " + p_obj_E);
						}
					}
					if (int_tariffCode_new != int_tariffCode_old) {
						// the allowed tariff code changes (Compiere lines 1007-2144)
						int n = TariffLoadChecks.tariffChangeErrors(isTrf66, int_tariffCode_old, int_tariffCode_new);
						for (int i = 0; i < n; i++)
							add(2174);
						int int_GDC_id = 0;
						try {
							int_GDC_id = Integer.parseInt(d.pbl_str_getData("tbl_md_customers", "CUST_GDC_ID_REF"));
						} catch (Exception ex) {
							log.fine("CUST_GDC_ID_REF");
						}
						int int_SCCode1 = Integer.parseInt(str_StndClasCode);
						int int_ED = Integer.parseInt(str_ED);
						if (int_tariffCode_new == 66) {
							if (!((int_SCCode1 >= 549 && int_SCCode1 <= 574) || (int_SCCode1 >= 317 && int_SCCode1 <= 343) || (int_SCCode1 == 7)
									|| ((int_SCCode1 == 9 || int_SCCode1 == 10 || int_GDC_id > 0) && (int_ED == 6 || int_ED == 5))))
								add(2218);
						}
					}
					TariffLoadChecks.TariffAndLoad obj_TL = new TariffLoadChecks.TariffAndLoad(int_TariffID, dbl_Load);
					int r = obj_TL.pbl_int_CheckTariffExistence();
					if (0 != r) {
						add(r);
					} else {
						r = obj_TL.pbl_int_MatchLoadWithTariff();
						if (0 != r) {
							add(r);
						} else {
							r = obj_TL.pbl_int_MatchConnectionTypeWithTariff(Integer.parseInt(str_CONNECTIONTYPE));
							if (0 != r)
								add(r);
						}
					}
				}
			}

			if (str_CONNECTIONTYPE.equals("1") && dbl_Load > 40)
				add(2173);

			String str_MD_B_ID = d.pbl_str_getData("tbl_md_customers", "cust_b_id_ref");
			String str_MD_OU_ID = d.pbl_str_getData("tbl_md_customers", "cust_ou_id_ref");
			String str_MD_CNo = d.pbl_str_getData("tbl_md_customers", "cust_consumerno");
			String str_MD_CONNECTIONTYPE = d.pbl_str_getData("tbl_md_customers", "cust_connectiontype");
			String str_MD_TARIFF = d.pbl_str_getData("tbl_md_customers", "cust_trf_id_ref");
			String str_MD_LOAD = d.pbl_str_getData("tbl_md_customers", "cust_load");
			int int_TOTAL_KWH_METER = Integer.parseInt(d.pbl_str_getData("tbl_md_customers", "TOTAL_KWH_METER"));

			String str_IsCapCost = d.pbl_str_getData("cu_capitalcost", "CAPITALCOSTINVOLVED");
			String str_CC_Total = d.pbl_str_getData("cu_capitalcost", "TOTAL_CC");
			String str_CC_DP = d.pbl_str_getData("cu_capitalcost", "DOWNPAYMENT_CC");
			String str_CC_DP_Date = d.pbl_str_getData("cu_capitalcost", "DOWNPAYMENTDATE_CC");
			String str_CC_Bank = d.pbl_str_getData("cu_capitalcost", "BANKCODE_CC");
			String str_CC_Inst = d.pbl_str_getData("cu_capitalcost", "INSTALLMENT_CC");
			String str_CC_AmountInst = d.pbl_str_getData("cu_capitalcost", "AMOUNTPERINSTALLMENT_CC");
			String str_IsSecurity = d.pbl_str_getData("cu_capitalcost", "SECURITYINVOLVED");
			String str_Sec_Total = d.pbl_str_getData("cu_capitalcost", "TOTAL_S");
			String str_Sec_DP = d.pbl_str_getData("cu_capitalcost", "DOWNPAYMENT_S");
			String str_Sec_DP_Date = d.pbl_str_getData("cu_capitalcost", "DOWNPAYMENTDATE_S");
			String str_Sec_Bank = d.pbl_str_getData("cu_capitalcost", "BANKCODE_S");
			String str_Sec_Inst = d.pbl_str_getData("cu_capitalcost", "INSTALLMENT_S");
			String str_Sec_AmountInst = d.pbl_str_getData("cu_capitalcost", "AMOUNTPERINSTALLMENT_S");

			boolean bln_IsRefNoChanged = true;
			int BID = 0;
			int OUID = 0;
			int CNo = 0;
			int int_CType = 0;
			try {
				int int_BID = Integer.parseInt(str_MD_B_ID);
				int int_OUID = Integer.parseInt(str_MD_OU_ID);
				int int_CNo = Integer.parseInt(str_MD_CNo);
				CuChecks.RefNo obj_Ref_Parser = new CuChecks.RefNo(str_NewRefNo);
				if (obj_Ref_Parser.pbl_int_ParseIDs(2) == 0) {
					BID = obj_Ref_Parser.m_int_BID;
					OUID = obj_Ref_Parser.m_int_OUID;
					CNo = obj_Ref_Parser.m_int_ConsumerNo;
					if (BID == int_BID && OUID == int_OUID && CNo == int_CNo)
						bln_IsRefNoChanged = false;
				} else
					OUID = int_OUID;
			} catch (Exception exp) {
				log.fine("reference no: " + exp);
			}

			// batch type of the (new) batch must fit the connection type (Compiere also ran the same query again as int_BatchType_MD, unused)
			int int_BatchType = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT B_TYPE FROM tbl_md_batches WHERE B_NO = " + BID + "");
			if ((str_CONNECTIONTYPE.equals("1") && int_BatchType != 1)
					|| ((str_CONNECTIONTYPE.equals("2") || str_CONNECTIONTYPE.equals("3")) && int_BatchType != 2))
				add(2179);

			boolean bln_IsSameData = pbl_bln_IsSameString(str_TARIFF, str_MD_TARIFF);
			if (bln_IsSameData)
				bln_IsSameData = pbl_bln_IsSameString(str_LOAD, str_MD_LOAD);
			if (bln_IsSameData) {
				add(2155); // nothing changed
			} else {
				validateChange(d, str_ParentLinkID, str_CustID, int_CustID, int_Tariff, str_NewRefNo, str_CONNECTIONTYPE, str_TARIFF, str_LOAD,
						str_EXECUTIONDATE, str_SeasonalCode, str_StndClasCode, str_ITCode, str_ED, str_AppLetterNO, str_IsOC, str_TotalOC,
						str_MeterChanged, str_IsBankGuarantee, str_BG_Bank, str_BG_Amount, str_BG_StartDate, str_BG_ExpiryDate, str_CResult,
						str_appNo, int_ISBG_MD, str_MD_CONNECTIONTYPE, int_TOTAL_KWH_METER, str_IsCapCost, str_CC_Total, str_CC_DP,
						str_CC_DP_Date, str_CC_Bank, str_CC_Inst, str_CC_AmountInst, str_IsSecurity, str_Sec_Total, str_Sec_DP, str_Sec_DP_Date,
						str_Sec_Bank, str_Sec_Inst, str_Sec_AmountInst, bln_IsRefNoChanged, OUID, int_CType, bln_IsEditingAllowed,
						int_NextDocID, str_RefDocID, dbl_Load, dbl_Load_old, int_TariffID, int_tariffCode_old, int_tariffCode_new);
			}
		} catch (Exception p_obj_ex) {
			log.log(Level.WARNING, "ValidateTariffLoad", p_obj_ex);
			add(2556);
		}
		if (t.toString().trim().equals("")) {
			m_pvt_str_Errors = VALID;
		} else {
			flag = false;
			m_pvt_str_Errors = t.toString().trim();
		}
		return al;
	}

	/**
	 * The part of pbl_bln_ValidateTariffLoad after "tariff or load changed" (Compiere line 2446 to 5777), moved to its own method only
	 * because of the Java method size; the values are the local variables of Compiere at that point.
	 */
	private void validateChange(pbl_cls_TariffLoadDocument d, String str_ParentLinkID, String str_CustID, int int_CustID, int int_Tariff,
			String str_NewRefNo, String str_CONNECTIONTYPE, String str_TARIFF, String str_LOAD, String str_EXECUTIONDATE, String str_SeasonalCode,
			String str_StndClasCode, String str_ITCode, String str_ED, String str_AppLetterNO, String str_IsOC, String str_TotalOC,
			String str_MeterChanged, String str_IsBankGuarantee, String str_BG_Bank, String str_BG_Amount, String str_BG_StartDate,
			String str_BG_ExpiryDate, String str_CResult, String str_appNo, int int_ISBG_MD, String str_MD_CONNECTIONTYPE, int int_TOTAL_KWH_METER,
			String str_IsCapCost, String str_CC_Total, String str_CC_DP, String str_CC_DP_Date, String str_CC_Bank, String str_CC_Inst,
			String str_CC_AmountInst, String str_IsSecurity, String str_Sec_Total, String str_Sec_DP, String str_Sec_DP_Date, String str_Sec_Bank,
			String str_Sec_Inst, String str_Sec_AmountInst, boolean bln_IsRefNoChanged, int OUID, int int_CType, boolean bln_IsEditingAllowed,
			int int_NextDocID, String str_RefDocID, double dbl_Load, double dbl_Load_old, int int_TariffID, int int_tariffCode_old,
			int int_tariffCode_new) throws Exception {

		if (empty(str_CONNECTIONTYPE))
			add(2067);
		else
			int_CType = Integer.parseInt(str_CONNECTIONTYPE);

		// ---- new reference no
		if (bln_IsRefNoChanged) {
			CuChecks.RefNo obj_parser_new = new CuChecks.RefNo(str_NewRefNo);
			int int_new_result = obj_parser_new.pbl_int_ParseIDs(2);
			if (1 == int_new_result) {
				add(2084);
			} else if (2 == int_new_result || 3 == int_new_result) {
				add(2152);
			} else if (4 == int_new_result || 5 == int_new_result) {
				add(2153);
			} else if (6 == int_new_result) {
				add(2154);
			} else if (7 == int_new_result || 8 == int_new_result) {
				add(2038);
			} else {
				int int_BID = obj_parser_new.m_int_BID;
				int int_OUID = obj_parser_new.m_int_OUID;
				int int_CNo = obj_parser_new.m_int_ConsumerNo;
				if (-1 == int_BID)
					add(2027);
				if (-1 == int_OUID)
					add(2029);
				if (-1 != int_BID && -1 != int_OUID) {
					int int_BatchResult = CuChecks.batchCheck(int_BID);
					if (0 != int_BatchResult) {
						add(int_BatchResult);
					} else if (int_CType != 0) {
						int_BatchResult = TariffLoadChecks.matchConnectionTypeWithBatch(int_BID, int_CType);
						if (0 != int_BatchResult)
							add(int_BatchResult);
					}
					int int_OUResult = CuChecks.ouCheck(int_OUID);
					if (0 != int_OUResult)
						add(int_OUResult);
					if (0 == int_BatchResult && 0 == int_OUResult) {
						int int_result = CuChecks.refNoActiveInMasterData(int_BID, int_OUID, int_CNo);
						if (0 != int_result) {
							add(int_result);
						} else {
							int_result = CuChecks.refNoActiveInFormData(int_BID, int_OUID, int_CNo, bln_IsEditingAllowed ? int_NextDocID : 0);
							if (0 != int_result)
								add(int_result);
						}
					}
				}
			}
		}

		// ---- tariff and load
		int int_TrfCode = -1;
		int int_IsSeasonalTariff = -1;
		if (empty(str_TARIFF)) {
			add(2020);
		} else if (empty(str_LOAD)) {
			add(2021);
		} else {
			try {
				int_TariffID = Integer.parseInt(str_TARIFF);
			} catch (Exception p_obj_ex) {
				add(2037);
			}
			try {
				dbl_Load = Double.parseDouble(str_LOAD);
			} catch (Exception p_obj_ex) {
				add(2036);
			}
			if (-1 != int_TariffID && -1 != dbl_Load) {
				TariffLoadChecks.TariffAndLoad obj_TL = new TariffLoadChecks.TariffAndLoad(int_TariffID, dbl_Load);
				int r = obj_TL.pbl_int_CheckTariffExistence();
				if (0 != r) {
					add(r);
				} else {
					r = obj_TL.pbl_int_MatchLoadWithTariff();
					if (0 != r) {
						add(r);
					} else {
						int_TrfCode = obj_TL.pbl_int_getTariffCode();
						int_IsSeasonalTariff = obj_TL.pbl_int_getIsSeasonal();
						// a WAPDA employee may only have tariff code 1 / 3 with a general connection
						int int_IsWapdaEmployee = pbl_cls_DBChecks
								.pbl_stc_str_getIntFromSelectQuery("select cust_isWapdaEmployee from tbl_md_customers where cust_id=" + str_CustID);
						if ((int_IsWapdaEmployee == 1) && ((int_TrfCode != 1 && int_TrfCode != 3) || !(str_CONNECTIONTYPE.trim().equals("1"))))
							add(2119);
						r = obj_TL.pbl_int_MatchConnectionTypeWithTariff(Integer.parseInt(str_CONNECTIONTYPE));
						if (0 != r)
							add(r);
					}
				}
			}
		}

		// ---- execution date (a text that is not yyyy-MM-dd fails with 2556, as in Compiere)
		if (empty(str_EXECUTIONDATE)) {
			add(2501);
		} else {
			SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd");
			java.util.Date ExecDate = format.parse(str_EXECUTIONDATE, new ParsePosition(0));
			int r = TariffLoadChecks.executionDateCheck(new java.sql.Date(ExecDate.getTime()));
			if (0 != r)
				add(r);
		}

		if (empty(str_ED))
			add(2050);

		int int_SeasonCode = -1;
		if (empty(str_SeasonalCode)) {
			add(2054);
		} else {
			int_SeasonCode = Integer.parseInt(str_SeasonalCode);
			if (int_IsSeasonalTariff != -1) {
				int r = TariffLoadChecks.seasonalCodeCheck(int_SeasonCode, int_IsSeasonalTariff);
				if (0 != r)
					add(r);
			}
		}

		if (empty(str_StndClasCode)) {
			add(2050); // sic: same code as the electricity duty
		} else {
			int r = TariffLoadChecks.standardClassChangeCheck(Integer.parseInt(str_StndClasCode), int_CustID);
			if (0 != r)
				add(r);
		}

		if (empty(str_ITCode))
			add(2093);

		// ---- other charges: the total must be the sum of the detail rows
		if (null != str_IsOC && str_IsOC.equalsIgnoreCase("Y")) {
			int int_TotalOC = 0;
			int int_Total_OC_Calculated = 0;
			if (empty(str_TotalOC)) {
				add(2060);
			} else {
				try {
					int_TotalOC = Integer.parseInt(str_TotalOC);
				} catch (Exception p_obj_E) {
					log.fine("TOTALOTHERCHARGES " + str_TotalOC);
				}
				if (int_TotalOC == 0)
					add(2061);
			}
			d.pbl_bln_addNewTable("otherchargesdetail1", "SELECT * FROM cu_tariff_othercharges_detail WHERE cu_namecontacts_detail_id=" + str_ParentLinkID);
			while (d.pbl_bln_isNextRowAvailable("otherchargesdetail1")) {
				int int_Amount = 0;
				try {
					int_Amount = Integer.parseInt(d.pbl_str_getData("otherchargesdetail1", "AMOUNT"));
				} catch (Exception p_obj_Exp) {
					log.fine("AMOUNT");
				}
				int_Total_OC_Calculated += int_Amount;
			}
			if (int_Total_OC_Calculated != int_TotalOC)
				add(2122);
		}

		// ---- time slices / connection type changed: the meters must be changed
		int int_oldCType = Integer.parseInt(str_MD_CONNECTIONTYPE);
		int new_trf_ts = timeSlices(int_tariffCode_new);
		int old_trf_ts = timeSlices(int_tariffCode_old);
		if (null == str_MeterChanged || str_MeterChanged.equals("N")) {
			if ((new_trf_ts != old_trf_ts) || (1 == int_CType && (int_oldCType == 2 || int_oldCType == 3)) || (int_CType == 2 && int_oldCType == 1)) {
				if (int_tariffCode_new != 66)
					add(2200);
			}
		}

		// ---- meters (Compiere: "if (str_CONNECTIONTYPE != str_MD_CONNECTIONTYPE)" = two String objects, always true)
		if (null != str_MeterChanged && str_MeterChanged.equals("Y"))
			validateMeters(d, str_ParentLinkID, int_CustID, int_CType, int_oldCType, int_TrfCode, int_TariffID, OUID, int_TOTAL_KWH_METER,
					str_RefDocID, str_MeterChanged);

		// ---- street light (tariff codes 72 / 73)
		if (int_TrfCode == 72 || int_TrfCode == 73)
			validateStreetLight(d);

		// ---- capital cost
		if (null != str_IsCapCost && str_IsCapCost.equalsIgnoreCase("Y")) {
			int int_CC_Total = 0;
			int int_CC_NoOfInstallments = 0;
			int int_CC_DownPayment = 0;
			double dbl_CC_AmountPerInstallment = 0.0;
			if (empty(str_CC_Total)) {
				add(2062);
			} else {
				try {
					int_CC_Total = Integer.parseInt(str_CC_Total);
				} catch (Exception p_obj_E) {
					log.fine("TOTAL_CC " + str_CC_Total);
				}
				try {
					int_CC_DownPayment = Integer.parseInt(str_CC_DP == null ? "0" : str_CC_DP);
				} catch (Exception exp) {
					log.fine("DOWNPAYMENT_CC " + str_CC_DP);
				}
				try {
					int_CC_NoOfInstallments = Integer.parseInt(str_CC_Inst == null ? "0" : str_CC_Inst);
				} catch (Exception exp) {
					log.fine("INSTALLMENT_CC " + str_CC_Inst);
				}
				try {
					dbl_CC_AmountPerInstallment = Double.parseDouble(str_CC_AmountInst == null ? "0" : str_CC_AmountInst);
				} catch (Exception exp) {
					log.fine("AMOUNTPERINSTALLMENT_CC " + str_CC_AmountInst);
				}
				if (int_CC_Total == 0)
					add(2063);
				double dbl_CC_CalTotalCC = int_CC_DownPayment + (int_CC_NoOfInstallments * dbl_CC_AmountPerInstallment);
				if ((int_CC_Total - dbl_CC_CalTotalCC) >= 1 || (dbl_CC_CalTotalCC - int_CC_Total) >= 1)
					add(2169);
			}
			if (empty(str_CC_DP_Date))
				add(2134);
			else if (!TariffLoadChecks.isDateLessThanSystem(str_CC_DP_Date))
				add(2168);
			if (empty(str_CC_Bank))
				add(2133);
		}

		// ---- bank guarantee / security
		char char_AppNo_Letter = str_appNo.charAt(0); // sic: no application no fails with 2556
		if (str_IsBankGuarantee != null && str_IsSecurity != null) {
			if (str_IsBankGuarantee.equalsIgnoreCase("Y") && str_IsSecurity.equalsIgnoreCase("Y"))
				add(2318);
		}
		String str_IsPartialBG = d.pbl_str_getData("CU_TRF_BG", "PARTIAL_BG_INVOLVED");
		boolean isPartialBG = false;
		if (str_IsPartialBG != null && str_IsPartialBG.equalsIgnoreCase("Y")) {
			isPartialBG = true;
			validatePartialBG(d, str_IsBankGuarantee, str_AppLetterNO, int_TariffID, int_Tariff, int_CustID, int_TrfCode, int_SeasonCode,
					dbl_Load, dbl_Load_old, str_BG_Amount);
		}
		if (!isPartialBG && !al.contains(2318)) {
			if (!al.contains(2176) && !al.contains(2300) && !al.contains(2302) && !al.contains(2310) && !al.contains(2323)) {
				if (null != str_IsBankGuarantee && str_IsBankGuarantee.equalsIgnoreCase("Y"))
					validateBG(str_IsBankGuarantee, str_IsSecurity, char_AppNo_Letter, int_TariffID, int_ISBG_MD, str_BG_StartDate,
							str_BG_ExpiryDate, str_CResult, str_BG_Bank, str_BG_Amount, int_CustID, int_TrfCode, int_SeasonCode, dbl_Load,
							dbl_Load_old);
				else
					validateSecurity(str_IsSecurity, str_Sec_Total, str_Sec_DP, str_Sec_DP_Date, str_Sec_Bank, str_Sec_Inst, str_Sec_AmountInst,
							int_CustID, int_Tariff, int_TrfCode, int_SeasonCode, dbl_Load, dbl_Load_old, int_tariffCode_old, int_tariffCode_new);
			}
		}
	}

	/** TRF_NOOFTIMESLICES of a tariff code (0 when not found); an SQL error is thrown (Compiere: Statement outside a try) */
	private static int timeSlices(int trfCode) {
		Map<String, Object> r = TariffLoadChecks.firstRow("select TRF_NOOFTIMESLICES from tbl_md_tariffs where TRF_CODE=" + trfCode + "");
		if (r == null)
			throw new IllegalStateException("TRF_NOOFTIMESLICES query failed for TRF_CODE " + trfCode);
		return r == TariffLoadChecks.NO_ROW ? 0 : TariffLoadChecks.getInt(r, "TRF_NOOFTIMESLICES");
	}

	/** header once per meter / record, then the error text */
	private boolean addWithHeader(boolean first, String header, int code) {
		if (first)
			t.append(header);
		add(code);
		return false;
	}

	/** MR check errors of a removed meter: only critical ones (err_criticality 1), with their description from tbl_md_Errors */
	private boolean addMRErrors(boolean first, String header, cls_OutCome obj_OC) {
		int[] Errors = obj_OC.pbl_int_getError();
		for (int i = 0; i < Errors.length; i++) {
			if (Errors[i] != 0) {
				if (1 == pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select err_criticality from tbl_md_Errors where err_code=" + Errors[i])) {
					if (first) {
						t.append(header);
						first = false;
					}
					t.append("\nError Code (").append(Errors[i]).append("): ")
							.append(TariffLoadChecks.getDescription("select err_description from tbl_md_Errors where err_code=" + Errors[i]));
					al.add(Errors[i]);
				}
			}
		}
		return first;
	}

	private void addMeterErrors(ArrayList<Integer> al_MeterErrors, String header) {
		if (null != al_MeterErrors && al_MeterErrors.size() > 0) {
			al.addAll(al_MeterErrors);
			t.append(header);
			for (Integer e : al_MeterErrors)
				t.append("\n").append(ErrorDescription.pbl_stc_getCompleteErrorDesc(e.intValue()));
		}
	}

	/** MT_METERCODE of the meter code list entry (the window keeps the MT_VIEW_ID), def when not found / error */
	private static String meterCodeOfView(String viewId, String def) {
		Map<String, Object> r = TariffLoadChecks.firstRow("select MT_METERCODE from AVU_METERCODE_LIST where MT_VIEW_ID=" + viewId + "");
		return isRow(r) ? TariffLoadChecks.getString(r, "MT_METERCODE") : def;
	}

	/** MT_ID of the meter type with this code / manufacturer / range / factor, def when not found / error */
	private static String meterTypeId(String meterCode, String manuf, String range, String mf, String def) {
		Map<String, Object> r = TariffLoadChecks.firstRow("SELECT mt_id FROM tbl_md_metertypes" + " inner join tbl_md_metertypedetails on MTD_MT_ID_REF = MT_ID"
				+ " WHERE MT_METERCODE = '" + meterCode + "'" + " AND MT_MANUF_ID_REF = '" + manuf + "'" + " AND MT_METERRANGE = '" + range + "'"
				+ " AND MTD_MULTIPLYINGFACTORVALUE = '" + mf + "'");
		return isRow(r) ? TariffLoadChecks.getString(r, "MT_ID") : def;
	}

	/** max(set) / min(set) of the tariff, 0 when not found */
	private static int[] minMaxSets(int int_TariffID) {
		int[] mm = { 0, 0 };
		Map<String, Object> r = TariffLoadChecks.firstRow("select min_set,max_set from tbl_md_tariffs where trf_id = " + int_TariffID);
		if (isRow(r)) {
			try {
				mm[0] = Integer.parseInt(TariffLoadChecks.getString(r, "min_set"));
				mm[1] = Integer.parseInt(TariffLoadChecks.getString(r, "max_set"));
			} catch (Exception p_obj_ex) {
				// Compiere: parse error ignored, the values read so far are kept
			}
		}
		return mm;
	}

	/** Compiere lines 2909-3813: "Meter Changed" ticked: the removed and the installed meters */
	private void validateMeters(pbl_cls_TariffLoadDocument d, String str_ParentLinkID, int int_CustID, int int_CType, int int_oldCType,
			int int_TrfCode, int int_TariffID, int OUID, int int_TOTAL_KWH_METER, String str_RefDocID, String str_MeterChanged) throws Exception {
		boolean bln_MeterUpdated = false;
		int counter_sets = 0;
		// Meter Change (type 36) of this or last cycle approved and not yet posted
		try {
			int curr_bill = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(" select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ");
			String q = "SELECT UMRD_CUST_ID_REF,doc_docs_id_ref,doc_isposted FROM TBL_DOC_INDEX_MU_DATAENTRY "
					+ " inner join TBL_MRDETAIL_MU_DATAENTRY on UMRD_DOC_ID_REF = DOC_ID AND UMRD_VERSION = DOC_CURRENTVERSION "
					+ " WHERE doc_doct_id_ref = 36 " + " AND doc_docs_id_ref in (18,7,10) " + " AND doc_billcyc_id_ref in ( " + curr_bill + ","
					+ (curr_bill - 1) + " ) " + " AND UMRD_CUST_ID_REF = " + int_CustID;
			String str_value = TariffLoadChecks.executeQuery(q, 1);
			String str_doc_status = TariffLoadChecks.executeQuery(q, 2);
			String str_doc_isposted = TariffLoadChecks.executeQuery(q, 3);
			if ((str_value != null && !str_value.equals("")) && str_doc_status.equals("10") && str_doc_isposted.equals("0"))
				add(2178);
		} catch (Exception e) {
			log.log(Level.FINE, "meter change check", e);
		}

		int int_NoOfSets_R = 1;
		if (1 == int_CType) {
			// ---- general meters
			if (int_oldCType == 1) {
				if (!d.pbl_bln_isNextRowAvailable("mu_generalmeters_r")) // sic: reads the first removed meter, the loop starts at the second
					add(2334);
			}
			while (d.pbl_bln_isNextRowAvailable("mu_generalmeters_r")) {
				bln_MeterUpdated = true;
				counter_sets = counter_sets + 1;
				boolean first = true;
				String str_Header_Error = "\nError List for Removed Meter No " + d.pbl_str_getData("mu_generalmeters_r", "METER_SEQ_NO");
				String str_PREVIOUSMR = d.pbl_str_getData("mu_generalmeters_r", "PREVIOUSMR");
				String str_FINALMR = d.pbl_str_getData("mu_generalmeters_r", "FINALMR");
				String str_MeterStatus = d.pbl_str_getData("mu_generalmeters_r", "METERSTATUS");
				String str_UnitsAdvanced = d.pbl_str_getData("mu_generalmeters_r", "UNITSADVANCED");
				String str_MeterRange = d.pbl_str_getData("mu_generalmeters_r", "METERRANGE");
				String str_MF = d.pbl_str_getData("mu_generalmeters_r", "MULTIPLYFACTOR");
				String str_SetNo = d.pbl_str_getData("mu_generalmeters_r", "METER_SEQ_NO");
				int int_PREVIOUSMR = -1, int_FINALMR = -1, int_MeterStatus = -1, int_UnitsAdvanced = -1, int_MeterRange = -1, int_SetNo = -1;
				float flt_MF = -1;
				int int_Prv_MeterStatus = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select cmd_meterstatus from tbl_md_customermeterdetails where cmd_cust_id_ref="
						+ int_CustID + " and cmd_meterstatus not in (-1,-2) and cmd_setno=" + str_SetNo);
				try {
					int_PREVIOUSMR = Integer.parseInt(str_PREVIOUSMR);
				} catch (Exception ex) {
					log.fine("PREVIOUSMR " + str_PREVIOUSMR);
				}
				try {
					int_FINALMR = Integer.parseInt(str_FINALMR);
				} catch (Exception ex) {
					log.fine("FINALMR " + str_FINALMR);
				}
				try {
					int_MeterStatus = Integer.parseInt(str_MeterStatus);
				} catch (Exception ex) {
					log.fine("METERSTATUS " + str_MeterStatus);
				}
				try {
					int_UnitsAdvanced = Integer.parseInt(str_UnitsAdvanced);
				} catch (Exception ex) {
					log.fine("UNITSADVANCED " + str_UnitsAdvanced);
				}
				try {
					int_MeterRange = Integer.parseInt(str_MeterRange);
				} catch (Exception ex) {
					log.fine("METERRANGE " + str_MeterRange);
				}
				try {
					flt_MF = Float.parseFloat(str_MF);
				} catch (Exception ex) {
					log.fine("MULTIPLYFACTOR " + str_MF);
				}
				try {
					int_SetNo = Integer.parseInt(str_SetNo);
				} catch (Exception ex) {
					log.fine("METER_SEQ_NO " + str_SetNo);
				}
				int_NoOfSets_R++;
				if (empty(str_FINALMR))
					first = addWithHeader(first, str_Header_Error, 2505);
				if (empty(str_UnitsAdvanced))
					first = addWithHeader(first, str_Header_Error, 2508);
				if (empty(str_MeterStatus))
					first = addWithHeader(first, str_Header_Error, 2507);
				if (first) {
					MRChecks obj_MRC = new MRChecks(int_Prv_MeterStatus, int_MeterStatus, int_FINALMR, int_PREVIOUSMR, int_MeterRange, int_UnitsAdvanced,
							flt_MF, int_TrfCode, int_CustID, 0, int_SetNo, Integer.parseInt(str_RefDocID));
					addMRErrors(first, str_Header_Error, obj_MRC.pbl_cls_OC_performMRChecks());
				}
			}
			counter_sets = int_TOTAL_KWH_METER - counter_sets;

			String str_NoOfMeters = d.pbl_str_getData("cu_tariff_noofmeters", "NOOFMETERS");
			int int_GMCounter = 0;
			int int_NoOfMeters = Integer.parseInt(str_NoOfMeters);
			if (int_NoOfMeters == 0)
				add(2512);
			if (!empty(str_NoOfMeters)) {
				if (int_NoOfSets_R > 0) {
					int[] mm = minMaxSets(int_TariffID);
					if (int_NoOfMeters < 1 || int_NoOfMeters > 4) {
						add(2513);
					} else if (int_NoOfMeters < mm[0] || int_NoOfMeters > mm[1]) {
						add(2518);
					} else {
						while (d.pbl_bln_isNextRowAvailable("mu_generalmeters")) {
							bln_MeterUpdated = true;
							int_GMCounter++;
							String str_Header_MeterError = "\nError List for Installed Meter No " + d.pbl_str_getData("mu_generalmeters", "METER_SEQ_NO");
							String str_Feeder = d.pbl_str_getData("mu_generalmeters", "FEEDER");
							String str_MeterNo = d.pbl_str_getData("mu_generalmeters", "METERNUMBER");
							String str_Loc = d.pbl_str_getData("mu_generalmeters", "LOCATION");
							String str_Manf = d.pbl_str_getData("mu_generalmeters", "MANUFACTURER");
							String str_MCode_CMB = d.pbl_str_getData("mu_generalmeters", "METERCODE");
							String str_MF = d.pbl_str_getData("mu_generalmeters", "MULTIPLYFACTOR");
							String str_MR = d.pbl_str_getData("mu_generalmeters", "METERRANGE");
							String str_InitialMR = d.pbl_str_getData("mu_generalmeters", "INITIALMR");
							String METERCODE = meterCodeOfView(str_MCode_CMB, "");
							String str_MCode = meterTypeId(METERCODE, str_Manf, str_MR, str_MF, "");
							addMeterErrors(TariffLoadChecks.validateKWHMeter(str_Feeder, OUID, str_MeterNo, str_Loc, str_Manf, str_MCode, str_MF, str_MR,
									str_InitialMR), str_Header_MeterError);
						}
						if (int_GMCounter != int_NoOfMeters)
							add(2515);
						counter_sets = counter_sets + int_GMCounter;
					}
				}
			}
		} else if (2 == int_CType || 3 == int_CType) {
			// ---- industrial meters (sets of KWH / KVARH / MDI)
			if (int_oldCType == 2 || int_oldCType == 3) {
				if (!d.pbl_bln_isNextRowAvailable("mu_industrialmeters_r")) // sic: reads the first removed meter, as for general meters
					add(2334);
			}
			while (d.pbl_bln_isNextRowAvailable("mu_industrialmeters_r")) {
				bln_MeterUpdated = true;
				boolean bln_Is_MDI = false;
				int_NoOfSets_R++;
				String str_SETNO = d.pbl_str_getData("mu_industrialmeters_r", "SETNO");
				String str_METERTYPE_CH = d.pbl_str_getData("mu_industrialmeters_r", "METERTYPE");
				String str_METERTYPE;
				if (str_METERTYPE_CH != null && !(str_METERTYPE_CH.equals(""))) {
					if (str_METERTYPE_CH.equals("1"))
						str_METERTYPE = "KWH";
					else if (str_METERTYPE_CH.equals("2"))
						str_METERTYPE = "KVARH";
					else if (str_METERTYPE_CH.equals("3")) {
						str_METERTYPE = "MDI";
						bln_Is_MDI = true;
					} else
						str_METERTYPE = " ";
				} else {
					str_METERTYPE = " ";
				}
				boolean first = true;
				String str_Header_Error = "\nError List for Removed " + str_METERTYPE + " Meter of Set No " + str_SETNO;
				String str_PREVIOUSMR = d.pbl_str_getData("mu_industrialmeters_r", "PREVIOUSMR");
				String str_FINALMR = d.pbl_str_getData("mu_industrialmeters_r", "FINALMR");
				String str_UnitsAdvanced = d.pbl_str_getData("mu_industrialmeters_r", "UNITSADVANCED");
				String str_MeterStatus = d.pbl_str_getData("mu_industrialmeters_r", "METERSTATUS");
				String str_MF = d.pbl_str_getData("mu_industrialmeters_r", "MULTIPLYFACTOR");
				String str_MeterRange = d.pbl_str_getData("mu_industrialmeters_r", "METERRANGE");
				String str_ResetNo = d.pbl_str_getData("mu_industrialmeters_r", "RESETNO");
				double int_PREVIOUSMR = -1, int_FINALMR = -1, int_UnitsAdvanced = -1;
				int int_MeterStatus = -1, int_SetNo = -1, int_MF = -1, int_MeterRange = 0, int_ResetNo = 0;
				int int_Prv_MeterStatus = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select cmd_meterstatus from tbl_md_customermeterdetails where cmd_cust_id_ref="
						+ int_CustID + " and cmd_meterstatus not in (-1,-2) and cmd_setno=" + str_SETNO + " and cmd_metercategory=" + str_METERTYPE_CH);
				try {
					int_PREVIOUSMR = Double.parseDouble(str_PREVIOUSMR);
				} catch (Exception ex) {
					log.fine("PREVIOUSMR " + str_PREVIOUSMR);
				}
				try {
					int_FINALMR = Double.parseDouble(str_FINALMR);
				} catch (Exception ex) {
					log.fine("FINALMR " + str_FINALMR);
				}
				try {
					int_MeterStatus = Integer.parseInt(str_MeterStatus);
				} catch (Exception ex) {
					log.fine("METERSTATUS " + str_MeterStatus);
				}
				try {
					int_UnitsAdvanced = Double.parseDouble(str_UnitsAdvanced);
				} catch (Exception ex) {
					log.fine("UNITSADVANCED " + str_UnitsAdvanced);
				}
				try {
					int_SetNo = Integer.parseInt(str_SETNO);
				} catch (Exception ex) {
					log.fine("SETNO " + str_SETNO);
				}
				try {
					int_MF = Integer.parseInt(str_MF);
				} catch (Exception ex) {
					log.fine("MULTIPLYFACTOR " + str_MF);
				}
				try {
					int_MeterRange = Integer.parseInt(str_MeterRange);
				} catch (Exception ex) {
					log.fine("METERRANGE " + str_MeterRange);
				}
				try {
					int_ResetNo = Integer.parseInt(str_ResetNo);
				} catch (Exception ex) {
					log.fine("RESETNO " + str_ResetNo);
				}
				if (empty(str_FINALMR))
					first = addWithHeader(first, str_Header_Error, bln_Is_MDI ? 2509 : 2505);
				if (empty(str_UnitsAdvanced))
					first = addWithHeader(first, str_Header_Error, 2508);
				if (empty(str_MeterStatus))
					first = addWithHeader(first, str_Header_Error, 2507);
				if (first) {
					// sic: 13-argument constructor (..., type, corrMonthUnits = RESETNO, setno = 0, DOCID = set no), as in Compiere
					MDI_MRChecks obj_MRC = new MDI_MRChecks(int_Prv_MeterStatus, int_MeterStatus, int_FINALMR, int_PREVIOUSMR, int_MeterRange,
							int_UnitsAdvanced, int_MF, int_TrfCode, int_CustID, str_METERTYPE_CH != null ? str_METERTYPE_CH : "1", int_ResetNo, 0,
							int_SetNo);
					addMRErrors(first, str_Header_Error, obj_MRC.pbl_cls_OC_performMRChecks());
				}
			}

			int int_IndSetCounter = 0;
			String str_NoOfMeters = d.pbl_str_getData("cu_tariff_noofmeters", "NOOFMETERS");
			int int_NoOfMeters = 0;
			if ((null == str_NoOfMeters || str_NoOfMeters.trim().equals("") || str_NoOfMeters.trim().equals("0")) && str_MeterChanged.equals("Y")) {
				add(2512);
			} else {
				int_NoOfMeters = Integer.parseInt(str_NoOfMeters);
				if (int_NoOfSets_R > 0) {
					int[] mm = minMaxSets(int_TariffID);
					if (int_NoOfMeters < 1 || int_NoOfMeters > 4) {
						add(2513);
					} else if (int_NoOfMeters < mm[0] || int_NoOfMeters > mm[1]) {
						add(2518);
					} else {
						while (d.pbl_bln_isNextRowAvailable("mu_industrialmeters")) {
							bln_MeterUpdated = true;
							validateIndustrialSet(d, str_ParentLinkID, OUID);
							int_IndSetCounter++;
						}
					}
				}
			}
			if (int_IndSetCounter != int_NoOfMeters)
				add(2515);
		}
		if (!bln_MeterUpdated)
			add(2156);
	}

	/** one installed industrial set: the KWH row read by the caller, then up to two more rows (KVARH / MDI) */
	private void validateIndustrialSet(pbl_cls_TariffLoadDocument d, String str_ParentLinkID, int OUID) {
		String str_SetNo = d.pbl_str_getData("mu_industrialmeters", "SETNO");
		String str_IsCombo = d.pbl_str_getData("mu_industrialmeters", "ISCOMBO");
		String str_MeterType = d.pbl_str_getData("mu_industrialmeters", "METERTYPE");
		String str_FEEDER = d.pbl_str_getData("mu_industrialmeters", "FEEDER");
		String str_METERNO = d.pbl_str_getData("mu_industrialmeters", "METERNO");
		String str_LOCATION = d.pbl_str_getData("mu_industrialmeters", "LOCATION");
		String str_MANUFACTURER = d.pbl_str_getData("mu_industrialmeters", "MANUFACTURER");
		String str_METERCODE_CMB = d.pbl_str_getData("mu_industrialmeters", "METERCODE");
		String str_MULTIPLYFACTOR = d.pbl_str_getData("mu_industrialmeters", "MULTIPLYFACTOR");
		String str_METERRANGE = d.pbl_str_getData("mu_industrialmeters", "METERRANGE");
		String str_INITIALMR = d.pbl_str_getData("mu_industrialmeters", "INITIALMR");
		String str_METERCODE = "";
		String l_str_METERCODE = "";
		String METERCODE = meterCodeOfView(str_METERCODE_CMB, "");
		String setOneKwh = "select METERCODE from mu_industrialmeters where CU_NAMECONTACTS_DETAIL_ID='" + str_ParentLinkID
				+ "' and SETNO='1' and METERTYPE='1'";
		if (METERCODE != null && str_MeterType.equals("3")) {
			Map<String, Object> r = TariffLoadChecks.firstRow(setOneKwh);
			if (isRow(r)) {
				METERCODE = TariffLoadChecks.getString(r, "METERCODE");
				// sic: Compiere then read METERRANGE, which this query does not select: the exception ended the block, MT_ID stays empty
			}
		} else {
			str_METERCODE = meterTypeId(METERCODE, str_MANUFACTURER, str_METERRANGE, str_MULTIPLYFACTOR, str_METERCODE);
		}
		String str_Header_KWHMeterError = "\nError List for Installed KWH Meter of Set No " + str_SetNo;
		TariffLoadChecks.KwhMeter p_obj_KWH_Meter = new TariffLoadChecks.KwhMeter(str_FEEDER, str_METERNO, str_LOCATION, str_MANUFACTURER,
				str_METERCODE, str_MULTIPLYFACTOR, str_METERRANGE, str_INITIALMR);
		addMeterErrors(TariffLoadChecks.validateKWHMeter(str_FEEDER, OUID, str_METERNO, str_LOCATION, str_MANUFACTURER, str_METERCODE,
				str_MULTIPLYFACTOR, str_METERRANGE, str_INITIALMR), str_Header_KWHMeterError);

		for (int i = 2; i <= 3; i++) {
			if (!d.pbl_bln_isNextRowAvailable("mu_industrialmeters"))
				continue;
			String l_str_SetNo = d.pbl_str_getData("mu_industrialmeters", "SETNO");
			String l_str_MeterType = d.pbl_str_getData("mu_industrialmeters", "METERTYPE");
			String l_str_KVARH_CODE = d.pbl_str_getData("mu_industrialmeters", "KVARH_CODE");
			String l_str_RESETNO = d.pbl_str_getData("mu_industrialmeters", "RESETNO");
			String l_str_METERNO = d.pbl_str_getData("mu_industrialmeters", "METERNO");
			String l_str_LOCATION = d.pbl_str_getData("mu_industrialmeters", "LOCATION");
			String l_str_MANUFACTURER = d.pbl_str_getData("mu_industrialmeters", "MANUFACTURER");
			String l_str_METERCODE_CMB = d.pbl_str_getData("mu_industrialmeters", "METERCODE");
			String l_str_MULTIPLYFACTOR = d.pbl_str_getData("mu_industrialmeters", "MULTIPLYFACTOR");
			String l_str_METERRANGE = d.pbl_str_getData("mu_industrialmeters", "METERRANGE");
			String l_str_INITIALMR = d.pbl_str_getData("mu_industrialmeters", "INITIALMR");
			METERCODE = meterCodeOfView(l_str_METERCODE_CMB, METERCODE); // not found: the previous value stays (as in Compiere)
			if (METERCODE != null && l_str_MeterType.equals("3")) {
				Map<String, Object> r = TariffLoadChecks
						.firstRow("select METERCODE,METERRANGE from mu_industrialmeters where CU_NAMECONTACTS_DETAIL_ID='" + str_ParentLinkID
								+ "' and SETNO='1' and METERTYPE='1'");
				if (isRow(r)) {
					METERCODE = TariffLoadChecks.getString(r, "METERCODE");
					l_str_METERRANGE = TariffLoadChecks.getString(r, "METERRANGE");
					// sic: manufacturer / range / factor of the KWH meter of this set
					l_str_METERCODE = meterTypeId(METERCODE, str_MANUFACTURER, str_METERRANGE, str_MULTIPLYFACTOR, l_str_METERCODE);
				}
			} else {
				l_str_METERCODE = meterTypeId(METERCODE, l_str_MANUFACTURER, l_str_METERRANGE, l_str_MULTIPLYFACTOR, l_str_METERCODE);
			}
			String str_M_Type = "";
			if (l_str_MeterType.equals("2"))
				str_M_Type = "KVARH";
			else if (l_str_MeterType.equals("3"))
				str_M_Type = "MDI";
			String str_Header_KM_MeterError = "\nError List for Installed " + str_M_Type + " Meter of Set No " + l_str_SetNo;
			addMeterErrors(TariffLoadChecks.validateKVARH_MDI_Meter(str_IsCombo, l_str_MeterType, l_str_KVARH_CODE, l_str_RESETNO, l_str_METERNO,
					l_str_LOCATION, l_str_MANUFACTURER, l_str_METERCODE, l_str_MULTIPLYFACTOR, l_str_METERRANGE, l_str_INITIALMR,
					Integer.parseInt(l_str_SetNo), false, m_int_recID, p_obj_KWH_Meter), str_Header_KM_MeterError);
		}
	}

	/** Compiere lines 3825-4063: street light category / line length and the fixtures (tariff codes 72 / 73) */
	private void validateStreetLight(pbl_cls_TariffLoadDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_tariff_category")) {
			t.append("\nStreet Light Info Data Not Found");
			al.add(0);
		} else {
			String str_SLC = d.pbl_str_getData("cu_tariff_category", "STREETLIGHTCATEGORY");
			String str_Length = d.pbl_str_getData("cu_tariff_category", "LINELENGTH");
			if (empty(str_SLC)) {
				add(2087);
			} else {
				int int_SLC_ID = -1;
				try {
					int_SLC_ID = Integer.parseInt(str_SLC);
				} catch (Exception p_obj_Exp) {
					log.fine("STREETLIGHTCATEGORY " + str_SLC);
				}
				int r = TariffLoadChecks.streetLightCategoryCheck(int_SLC_ID);
				if (0 != r)
					add(r);
				if (null != str_Length && str_Length.trim().equals("")) {
					add(2099);
				} else {
					double dbl_LineLength = -1;
					try {
						dbl_LineLength = Double.parseDouble(str_Length);
					} catch (Exception p_obj_Exp) {
						log.fine("LINELENGTH " + str_Length);
					}
					if (dbl_LineLength <= 0)
						add(2098);
					if (dbl_LineLength > 999)
						add(2100);
				}
			}
		}

		int int_SLD_counter = 0;
		d.pbl_bln_addNewTable("streetlightfixtures", "SELECT * FROM cu_tariff_streetlight WHERE cu_namecontacts_detail_id=" + m_int_recID
				+ " order by cu_tariff_streetlight_id");
		while (d.pbl_bln_isNextRowAvailable("streetlightfixtures") && (int_SLD_counter < 15)) {
			boolean first = true;
			String str_Header_SLDError = "\nError List for Street Light Fixtures Record No " + (++int_SLD_counter);
			String str_W = d.pbl_str_getData("streetlightfixtures", "WATTAGE");
			String str_TW = d.pbl_str_getData("streetlightfixtures", "TOTALWATTAGE");
			if (empty(str_W))
				continue;
			int int_WID = -1;
			try {
				int_WID = Integer.parseInt(str_W);
			} catch (Exception p_obj_Exp) {
				log.fine("WATTAGE " + str_W);
			}
			if (int_WID == 0)
				continue;
			TariffLoadChecks.Wattage obj_W = new TariffLoadChecks.Wattage(int_WID);
			int r = obj_W.pbl_int_CheckWattageExistence();
			if (0 != r) {
				addWithHeader(first, str_Header_SLDError, r);
				continue;
			}
			if (empty(str_TW))
				continue;
			int int_TW = 0;
			try {
				int_TW = Integer.parseInt(str_TW);
			} catch (Exception p_obj_Exp) {
				log.fine("TOTALWATTAGE " + str_TW);
			}
			if (int_TW <= 0)
				continue;
			String str_WB = d.pbl_str_getData("streetlightfixtures", "WAPDABULB");
			String str_LBB = d.pbl_str_getData("streetlightfixtures", "LOCALBODYBULB");
			String str_LBT = d.pbl_str_getData("streetlightfixtures", "LOCALBODYTUBE");
			String str_LBL = d.pbl_str_getData("streetlightfixtures", "LOCALBODYLAMP");
			int int_WB = 0, int_LBB = 0, int_LBT = 0, int_LBL = 0;
			try {
				if (!empty(str_WB))
					int_WB = Integer.parseInt(str_WB);
				if (!empty(str_LBB))
					int_LBB = Integer.parseInt(str_LBB);
				if (!empty(str_LBT))
					int_LBT = Integer.parseInt(str_LBT);
				if (!empty(str_LBL))
					int_LBL = Integer.parseInt(str_LBL);
			} catch (Exception p_obj_E) {
				log.fine("bulbs: " + p_obj_E);
			}
			int int_Wattage = obj_W.pbl_int_GetWattage();
			if (0 == obj_W.pbl_int_GetIsWapdaBulb() && int_WB > 0)
				first = addWithHeader(first, str_Header_SLDError, 2094);
			if (0 == obj_W.pbl_int_GetIsLocalBulb() && int_LBB > 0)
				first = addWithHeader(first, str_Header_SLDError, 2095);
			if (0 == obj_W.pbl_int_GetIsLocalTube() && int_LBT > 0)
				first = addWithHeader(first, str_Header_SLDError, 2096);
			if (0 == obj_W.pbl_int_GetIsLocalLamp() && int_LBL > 0)
				first = addWithHeader(first, str_Header_SLDError, 2097);
			int int_tot_wattage = (int_Wattage * int_WB) + (int_Wattage * int_LBB) + (int_Wattage * int_LBT) + (int_Wattage * int_LBL);
			if (int_tot_wattage != int_TW * 1000)
				first = addWithHeader(first, str_Header_SLDError, 2114);
		}
	}

	/** Compiere's bank guarantee date check: the expiry date must be start + 3 years - 1 day (CResult of the query); 2315 with the date */
	private void bgDateCheck(String start, String expiry, String cResult) {
		String[] firstDate = start.split("-");
		int[] days = { 31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31 };
		int day1 = Integer.parseInt(firstDate[2]);
		int month1 = Integer.parseInt(firstDate[1]);
		int year1 = Integer.parseInt(firstDate[0]);
		String[] secondDate = expiry.split("-");
		Integer.parseInt(secondDate[2]); // Compiere parsed the expiry date too (only for its own unused comparison)
		Integer.parseInt(secondDate[1]);
		Integer.parseInt(secondDate[0]);
		int newyear = year1 + 3;
		int newmonth = month1;
		int newday;
		if (day1 == 1) {
			newmonth -= 1;
			if (newmonth < 1) {
				newmonth = 12;
				newyear -= 1;
			}
			newday = days[newmonth]; // sic: 1-based month as index (December gives ArrayIndexOutOfBoundsException = 2556)
		} else {
			newday = day1 - 1;
		}
		if (cResult.equals("0")) {
			add(2315);
			t.append(" Expiry Date should be ").append(newday).append("-").append(newmonth).append("-").append(newyear);
		}
	}

	/** the customer's meter type for the security tables: 1 for a meter with MT_VOLTSPHASEWIRES 1 or 2, else 0 */
	private static int[] meterTypeAndRU(int int_CustID) {
		String str_q = "SELECT CUST_TRF_ID_REF,CUST_LOAD,CMD_MT_ID_REF,CUST_SEASONALCODE,CUST_RURALURBAN,CUST_APPLICATIONNO "
				+ " FROM tbl_md_customers " + " inner join TBL_MD_CUSTOMERMETERDETAILS on CMD_CUST_ID_REF = CUST_ID " + " WHERE CUST_ID = '"
				+ int_CustID + "' ";
		int int_MT_ID = Integer.parseInt(TariffLoadChecks.executeQuery(str_q, 3));
		int int_RUCode = Integer.parseInt(TariffLoadChecks.executeQuery(str_q, 5));
		int Meter_phase = Integer
				.parseInt(TariffLoadChecks.executeQuery("SELECT max(MT_VOLTSPHASEWIRES) from TBL_MD_METERTYPES WHERE MT_ID = " + int_MT_ID + " ", 1));
		int int_Meter_Type = (Meter_phase == 1 || Meter_phase == 2) ? 1 : 0;
		return new int[] { int_Meter_Type, int_RUCode };
	}

	private static int currentBillCyc() {
		return Integer.parseInt(TariffLoadChecks.executeQuery("SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ", 1));
	}

	/** Compiere lines 4252-4642: partial bank guarantee (only G application letters, tariff 13 / 14 / 16 / 17) */
	private void validatePartialBG(pbl_cls_TariffLoadDocument d, String str_IsBankGuarantee, String str_AppLetterNO, int int_TariffID,
			int int_Tariff, int int_CustID, int int_TrfCode, int int_SeasonCode, double dbl_Load, double dbl_Load_old, String str_BG_Amount) {
		if (str_IsBankGuarantee != null && str_IsBankGuarantee.trim().equalsIgnoreCase("Y"))
			add(2341);
		if (!str_AppLetterNO.equals("G")) {
			add(2300);
		} else {
			if (!(int_TariffID == 13 || int_TariffID == 14 || int_TariffID == 16 || int_TariffID == 17))
				add(2189);
		}
		int hasDate = 1; // sic: never set back to 1 for the next row
		d.prt_vid_setQuery(" SELECT count(*) fROM cu_trf_bg WHERE  cu_namecontacts_detail_id  =  " + m_int_recID);
		int int_count_bg = Integer.parseInt(d.pbl_bln_executeQuery(1));
		if (int_count_bg == 1)
			d.pbl_bln_addNewTable("cu_trf_bg_tab", bgQuery(false, m_int_recID));
		if (int_count_bg >= 2)
			d.pbl_bln_addNewTable("cu_trf_bg_tab", bgQuery(true, m_int_recID));
		while (d.pbl_bln_isNextRowAvailable("cu_trf_bg_tab")) {
			String str_BG_Bank_ = d.pbl_str_getData("cu_trf_bg_tab", "BANK_NAME");
			String str_BG_Amount_ = d.pbl_str_getData("cu_trf_bg_tab", "AMOUNT");
			String str_BG_StartDate_ = d.pbl_str_getData("cu_trf_bg_tab", "START_DATE");
			String str_BG_ExpiryDate_ = d.pbl_str_getData("cu_trf_bg_tab", "EXPIRY_DATE");
			String str_CResult_ = d.pbl_str_getData("cu_trf_bg_tab", "CResult");
			if (empty(str_BG_StartDate_)) {
				hasDate = 0;
				add(2305);
			}
			if (empty(str_BG_ExpiryDate_)) {
				hasDate = 0;
				add(2308);
			}
			if (hasDate == 1)
				bgDateCheck(str_BG_StartDate_, str_BG_ExpiryDate_, str_CResult_);
			if (empty(str_BG_Bank_))
				add(2307);
			if (empty(str_BG_Amount_))
				add(2303);
		}

		// the partial guarantee must be the security of the new load minus the security / guarantee the customer already has
		int BillCyc_ID = currentBillCyc();
		int[] mr = meterTypeAndRU(int_CustID);
		double int_Load_Option = dbl_Load;
		double dbl_securityAmnt = Double.parseDouble(TariffLoadChecks.executeQuery(
				"SELECT nvl(CUST_TOTALSECURITY,0) + NVL(cust_totalbankguarantee,0) AS SECURITY FROM TBL_MD_CUSTOMERS WHERE  CUST_ID = " + int_CustID + " ", 1));
		double dbl_BGAmount = Double.parseDouble(str_BG_Amount);
		int int_tariffCode_new = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select trf_code from tbl_md_tariffs where trf_id=" + int_TariffID + "");
		int int_tariffCode_old = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select trf_code from tbl_md_tariffs where trf_id=" + int_Tariff + "");
		if ((int_tariffCode_new == int_tariffCode_old) && (dbl_Load != dbl_Load_old)) {
			if (dbl_Load > dbl_Load_old)
				int_Load_Option = (int) (dbl_Load - dbl_Load_old);
		}
		if (dbl_Load > dbl_Load_old) // sic: overrides the increase above
			int_Load_Option = (int) (dbl_Load);
		pbl_cls_SecurityAmount obj_SecCheck = new pbl_cls_SecurityAmount();
		String str_Output_BL = obj_SecCheck.pbl_str_GetSecurityBL(int_TrfCode, int_Load_Option, mr[0], int_SeasonCode, mr[1], 2);
		if (str_Output_BL.equals("NP"))
			return;
		double dbl_CalculatedBG = Math.round(obj_SecCheck.pbl_str_GetSecurityAmount(str_Output_BL, int_Load_Option, BillCyc_ID));
		if (dbl_CalculatedBG == -1) {
			add(2319);
		} else if (dbl_CalculatedBG == -2) {
			add(2320);
		} else if (dbl_CalculatedBG == -3) {
			if (null != str_IsBankGuarantee && str_IsBankGuarantee.equalsIgnoreCase("Y"))
				add(2309);
		} else {
			int entered = (int) dbl_BGAmount;
			int int_entered_printing = (int) dbl_CalculatedBG - ((int) dbl_securityAmnt);
			if (int_entered_printing - (entered) != 0) {
				if (int_entered_printing > 0) {
					t.append("\nError Code (2351) : Total Partial Bank Guarantee Amount must be  equal to " + int_entered_printing + " ");
					al.add(2351);
				}
				if (int_entered_printing < 0) {
					t.append("\nError Code (2236) :  Sceurity already Exceeding range so no need of more  Bank gurantee ");
					al.add(2236);
				}
			}
		}
	}

	/** Compiere lines 4722-5004: bank guarantee instead of security */
	private void validateBG(String str_IsBankGuarantee, String str_IsSecurity, char char_AppNo_Letter, int int_TariffID, int int_ISBG_MD,
			String str_BG_StartDate, String str_BG_ExpiryDate, String str_CResult, String str_BG_Bank, String str_BG_Amount, int int_CustID,
			int int_TrfCode, int int_SeasonCode, double dbl_Load, double dbl_Load_old) {
		int hasDate = 1;
		if (char_AppNo_Letter == 'G') {
			if (!(int_TariffID == 13 || int_TariffID == 14 || int_TariffID == 16 || int_TariffID == 17))
				add(2189);
			if (null != str_IsSecurity && str_IsSecurity.equalsIgnoreCase("Y"))
				add(2302);
			if (int_ISBG_MD == 1 && (null == str_IsBankGuarantee || !str_IsBankGuarantee.equalsIgnoreCase("Y")))
				add(2323);
			else if (null == str_IsBankGuarantee || !str_IsBankGuarantee.equalsIgnoreCase("Y"))
				add(2302);
		} else {
			if (null != str_IsBankGuarantee && str_IsBankGuarantee.equalsIgnoreCase("Y"))
				add(2300);
		}
		if (empty(str_BG_StartDate)) {
			hasDate = 0;
			add(2305);
		}
		if (empty(str_BG_ExpiryDate)) {
			hasDate = 0;
			add(2308);
		}
		if (hasDate == 1)
			bgDateCheck(str_BG_StartDate, str_BG_ExpiryDate, str_CResult);
		if (empty(str_BG_Bank))
			add(2307);
		if (empty(str_BG_Amount)) {
			add(2303);
			return;
		}
		int BillCyc_ID = currentBillCyc();
		double int_Load_Option = -1;
		if (-1 != dbl_Load)
			int_Load_Option = dbl_Load;
		int[] mr = meterTypeAndRU(int_CustID);
		if ((dbl_Load != dbl_Load_old) && (dbl_Load > dbl_Load_old)) {
			pbl_cls_SecurityAmount obj_SecCheck = new pbl_cls_SecurityAmount();
			String str_Output_BL = obj_SecCheck.pbl_str_GetSecurityBL(int_TrfCode, int_Load_Option, mr[0], int_SeasonCode, mr[1], 2);
			if (str_Output_BL.equals("NP"))
				return;
			double dbl_CalculatedBG = Math.round(obj_SecCheck.pbl_str_GetSecurityAmount(str_Output_BL, int_Load_Option, BillCyc_ID));
			if (dbl_CalculatedBG == -1) {
				add(2319);
			} else if (dbl_CalculatedBG == -2) {
				add(2320);
			} else if (dbl_CalculatedBG == -3) {
				if (null != str_IsBankGuarantee && str_IsBankGuarantee.equalsIgnoreCase("Y"))
					add(2309);
			} else {
				if ((long) dbl_CalculatedBG > Integer.parseInt(str_BG_Amount)) {
					double req_amt = (long) dbl_CalculatedBG - Integer.parseInt(str_BG_Amount);
					t.append("\nError Code (2351) : Total Bank Guarantee Amount must be greater then or equal to " + (long) dbl_CalculatedBG + " \n "
							+ " You require More " + req_amt + "  amount");
					al.add(2351);
				}
			}
		}
	}

	/** Compiere lines 5012-5770: security (no bank guarantee) */
	private void validateSecurity(String str_IsSecurity, String str_Sec_Total, String str_Sec_DP, String str_Sec_DP_Date, String str_Sec_Bank,
			String str_Sec_Inst, String str_Sec_AmountInst, int int_CustID, int int_Tariff, int int_TrfCode, int int_SeasonCode, double dbl_Load,
			double dbl_Load_old, int int_tariffCode_old, int int_tariffCode_new) {
		int BillCyc_ID = currentBillCyc();
		int[] mr = meterTypeAndRU(int_CustID);
		int int_Meter_Type = mr[0], int_RUCode = mr[1], int_AppNo_Alpha = 2;
		int old_security = Integer.parseInt(TariffLoadChecks.executeQuery(
				"SELECT nvl(CUST_TOTALSECURITY,0) + NVL(cust_totalbankguarantee,0) AS SECURITY FROM TBL_MD_CUSTOMERS WHERE  CUST_ID = " + int_CustID + " ", 1));
		// the security rates of the billing cycle of the down payment
		int int_downPayment_billcyc_id = 0;
		if (str_Sec_DP_Date != null) {
			int int_billcyc_id_Ref = Integer.parseInt(
					TariffLoadChecks.executeQuery("SELECT TO_CHAR(TO_DATE ('" + str_Sec_DP_Date + "','YYYY-MM-DD'),'YYYYMMDD') FROM DUAL ", 1));
			if (int_billcyc_id_Ref >= 20211208)
				int_downPayment_billcyc_id = 168;
			if (int_billcyc_id_Ref < 20211208 && int_billcyc_id_Ref >= 20110301)
				int_downPayment_billcyc_id = 38;
			if (int_billcyc_id_Ref < 20110301 && int_billcyc_id_Ref >= 20080929)
				int_downPayment_billcyc_id = 32;
			if (int_billcyc_id_Ref < 20080929)
				int_downPayment_billcyc_id = 10;
		} else {
			int_downPayment_billcyc_id = BillCyc_ID;
		}

		pbl_cls_SecurityAmount obj_SecCheck = new pbl_cls_SecurityAmount();
		// A: load increased, same tariff code (sic: the old BL is looked up with the tariff ID, its rate is not used here)
		if ((dbl_Load != dbl_Load_old) && (dbl_Load > dbl_Load_old) && (int_tariffCode_new == int_tariffCode_old)) {
			int int_secuirty = Integer.parseInt(str_Sec_Total);
			securityDifference(obj_SecCheck, int_TrfCode, int_Tariff, dbl_Load, int_Meter_Type, int_SeasonCode, int_RUCode, int_AppNo_Alpha,
					int_downPayment_billcyc_id, str_IsSecurity, int_secuirty, old_security, false, int_tariffCode_new);
		}
		int int_secuirty = Integer.parseInt(str_Sec_Total);
		// B: tariff code changed, same load (not from / to 66): only when the rate changes
		if (int_tariffCode_new != int_tariffCode_old && dbl_Load == dbl_Load_old) {
			if (int_tariffCode_new != 66 && int_tariffCode_old != 66)
				securityDifference(obj_SecCheck, int_TrfCode, int_tariffCode_old, dbl_Load, int_Meter_Type, int_SeasonCode, int_RUCode,
						int_AppNo_Alpha, int_downPayment_billcyc_id, str_IsSecurity, int_secuirty, old_security, true, int_tariffCode_new);
		}
		// C: load and tariff code changed (sic: old BL with the tariff ID, as in A)
		if ((dbl_Load != dbl_Load_old) && (int_tariffCode_new != int_tariffCode_old))
			securityDifference(obj_SecCheck, int_TrfCode, int_Tariff, dbl_Load, int_Meter_Type, int_SeasonCode, int_RUCode, int_AppNo_Alpha,
					int_downPayment_billcyc_id, str_IsSecurity, int_secuirty, old_security, false, int_tariffCode_new);

		if (null != str_IsSecurity && str_IsSecurity.equalsIgnoreCase("Y")) {
			if (null == str_Sec_Total || str_Sec_Total.trim().equals("") || str_Sec_Total.equals("0")) {
				add(2064);
			} else {
				int int_Sec_Total = 0, int_Sec_DownPayment = 0, int_Sec_NoOfInstallments = 0;
				double dbl_Sec_AmountPerInstallment = 0.0;
				try {
					int_Sec_Total = Integer.parseInt(str_Sec_Total);
				} catch (Exception p_obj_E) {
					log.fine("TOTAL_S " + str_Sec_Total);
				}
				try {
					int_Sec_DownPayment = Integer.parseInt(str_Sec_DP == null ? "0" : str_Sec_DP);
				} catch (Exception exp) {
					log.fine("DOWNPAYMENT_S " + str_Sec_DP);
				}
				try {
					int_Sec_NoOfInstallments = Integer.parseInt(str_Sec_Inst == null ? "0" : str_Sec_Inst);
				} catch (Exception exp) {
					log.fine("INSTALLMENT_S " + str_Sec_Inst);
				}
				try {
					dbl_Sec_AmountPerInstallment = Double.parseDouble(str_Sec_AmountInst == null ? "0" : str_Sec_AmountInst);
				} catch (Exception exp) {
					log.fine("AMOUNTPERINSTALLMENT_S " + str_Sec_AmountInst);
				}
				double dbl_Sec_CalTotalSec = int_Sec_DownPayment + (int_Sec_NoOfInstallments * dbl_Sec_AmountPerInstallment);
				if ((int_Sec_Total - dbl_Sec_CalTotalSec) >= 1 || (dbl_Sec_CalTotalSec - int_Sec_Total) >= 1)
					add(2121);
			}
			if (empty(str_Sec_DP_Date))
				add(2049);
			else if (!TariffLoadChecks.isDateLessThanSystem(str_Sec_DP_Date))
				add(2167);
			if (empty(str_Sec_Bank))
				add(2132);
		}
	}

	/**
	 * the security of the new tariff / load against what the customer has plus what the window gives (blocks A, B, C of Compiere).
	 * rateCase (block B): only when the rate of the old and the new BL differ, the new code is not 66, compared as double, and the text has
	 * one space less.
	 */
	private void securityDifference(pbl_cls_SecurityAmount obj_SecCheck, int int_TrfCode, int oldTariffForBL, double dbl_Load, int int_Meter_Type,
			int int_SeasonCode, int int_RUCode, int int_AppNo_Alpha, int int_downPayment_billcyc_id, String str_IsSecurity, int int_secuirty,
			int old_security, boolean rateCase, int int_tariffCode_new) {
		String str_Output_BL = obj_SecCheck.pbl_str_GetSecurityBL(int_TrfCode, dbl_Load, int_Meter_Type, int_SeasonCode, int_RUCode, int_AppNo_Alpha);
		String str_Output_BL_OLD = obj_SecCheck.pbl_str_GetSecurityBL(oldTariffForBL, dbl_Load, int_Meter_Type, int_SeasonCode, int_RUCode,
				int_AppNo_Alpha);
		if (str_Output_BL.equals("NP"))
			return;
		double dbl_CalculatedSec = obj_SecCheck.pbl_str_GetSecurityAmount(str_Output_BL, dbl_Load, int_downPayment_billcyc_id);
		double dbl_tariffRate_old = obj_SecCheck.pbl_str_GetTariffRate(str_Output_BL_OLD, int_downPayment_billcyc_id);
		double dbl_tariffRate_new = obj_SecCheck.pbl_str_GetTariffRate(str_Output_BL, int_downPayment_billcyc_id);
		dbl_CalculatedSec = Math.round(dbl_CalculatedSec);
		if (dbl_CalculatedSec == -1 || dbl_CalculatedSec == -2)
			return;
		if (dbl_CalculatedSec == -3) {
			if (null != str_IsSecurity && str_IsSecurity.equalsIgnoreCase("Y"))
				add(2117);
			return;
		}
		if (rateCase) {
			if (dbl_tariffRate_old != dbl_tariffRate_new && int_tariffCode_new != 66) {
				if ((dbl_CalculatedSec - (int_secuirty + old_security)) != 0) {
					if ((((int) dbl_CalculatedSec) - old_security) > 0) {
						t.append("\nError Code (2118) : Total Security Amount must be equal to " + ((int) dbl_CalculatedSec - old_security));
						al.add(2118);
					}
					if ((((int) dbl_CalculatedSec) - old_security) < 0 && int_secuirty != 0) {
						t.append("\nError Code (2236) : Sceurity already Exceeding range so no need of more security ");
						al.add(2236);
					}
				}
			}
			return;
		}
		if (((int) dbl_CalculatedSec - (int_secuirty + old_security)) != 0) {
			if ((((int) dbl_CalculatedSec) - old_security) > 0) {
				t.append("\nError Code (2118) : Total Security Amount must be  equal to " + (((int) dbl_CalculatedSec) - old_security) + "");
				al.add(2118);
			}
			if ((((int) dbl_CalculatedSec) - old_security) < 0 && int_secuirty != 0) {
				t.append("\nError Code (2236) : Sceurity already Exceeding range so no need of more security ");
				al.add(2236);
			}
		}
	}

	/** was pbl_bln_IsSameString: trimmed, null = "" */
	public boolean pbl_bln_IsSameString(String str_Str1, String str_Str2) {
		if (str_Str1 == null)
			str_Str1 = "";
		if (str_Str2 == null)
			str_Str2 = "";
		return str_Str1.trim().equals(str_Str2.trim());
	}

	// ---------------------------------------------------------------- Approve / Reject / Allow Edit

	private boolean action(int id, String success, String actionName) {
		pbl_cls_TariffLoadDocument doc = new pbl_cls_TariffLoadDocument(m_User_ID);
		if (!doc.pbl_bln_addNewTable("cu_tariff_buttons", "Select * from cu_tariff_buttons where cu_namecontacts_detail_id=" + id)) {
			m_pvt_str_Errors = "Records Missing";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok;
		if ("Approve".equals(actionName))
			ok = pbl_bln_approveTariffLoad(doc);
		else if ("Reject".equals(actionName))
			ok = pbl_bln_rejectTariffLoad(doc);
		else
			ok = pbl_bln_AllowEditTariffLoad(doc);
		if (ok) {
			m_pvt_str_Errors = success;
			ok = doc.pbl_bln_CommitTransaction();
			if (!ok)
				m_pvt_str_Errors = actionName + " could not be committed. Nothing was changed.";
		} else {
			if ("Approve".equals(actionName) && doc.AproveError != null && !doc.AproveError.isEmpty())
				m_pvt_str_Errors += doc.AproveError;
			doc.pbl_bln_RollbackTransaction();
			if (m_pvt_str_Errors == null || m_pvt_str_Errors.trim().isEmpty())
				m_pvt_str_Errors = actionName + " failed. Nothing was changed.";
		}
		return ok;
	}

	/** DOCID and parent id of the buttons row; null = error text set */
	private int[] buttons(pbl_cls_TariffLoadDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_tariff_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return null;
		}
		int docId = 0, parentId = 0;
		try {
			docId = Integer.parseInt(d.pbl_str_getData("cu_tariff_buttons", "DOCID"));
			parentId = Integer.parseInt(d.pbl_str_getData("cu_tariff_buttons", "cu_namecontacts_detail_id"));
		} catch (Exception ex) {
			// Compiere: parsing exception, the id stays 0
		}
		if (0 == docId) {
			m_pvt_str_Errors = "Document ID Not Found !";
			return null;
		}
		return new int[] { docId, parentId };
	}

	/** was pbl_bln_AllowEditTariffLoad */
	public boolean pbl_bln_AllowEditTariffLoad(pbl_cls_TariffLoadDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_AllowEditCUFromDOCID(d, ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromTariffLoad(ids[1]);
		return ok;
	}

	/** was pbl_bln_rejectTariffLoad */
	public boolean pbl_bln_rejectTariffLoad(pbl_cls_TariffLoadDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_RejectCUFromDOCID(d, ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromTariffLoad(ids[1]);
		return ok;
	}

	/** was pbl_bln_approveTariffLoad */
	public boolean pbl_bln_approveTariffLoad(pbl_cls_TariffLoadDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		int int_TL_Doc_ID = ids[0];
		int int_Cust_ID = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_entities", "doce_cust_id_ref", "doce_doc_id_ref", int_TL_Doc_ID);
		// Prepare Disconnection (type 34) Submitted / Editing Allowed / pending in this billing cycle
		int int_counter = count(d, "SELECT count(UMRD_CUST_ID_REF) FROM tbl_doc_index "
				+ " inner join TBL_MRDetail on doc_id = UMRD_DOC_ID_REF and doc_currentversion = UMRD_VERSION " + " WHERE "
				+ " doc_doct_id_ref = 34 and " + " DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
				+ " doc_docs_id_ref in (18,7,59) " + " AND UMRD_CUST_ID_REF = " + int_Cust_ID);
		if (int_counter != 0) {
			m_pvt_str_Errors = "Prepare Disconnection is Submitted For this Customer,So, you cann't Approve this Transaction. ";
			return false;
		}
		Map<String, Object> row = TariffLoadChecks.firstRow("select * from TBL_DOC_INDEX where doc_id=" + int_TL_Doc_ID);
		if (row == TariffLoadChecks.NO_ROW) {
			m_pvt_str_Errors = "Document Record Not Found !";
			return false;
		}
		int int_Submitted_DocS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
		int int_docs_id = row == null ? 0 : TariffLoadChecks.getInt(row, "DOC_DOCS_ID_REF"); // SQL error: Compiere kept 0
		if (int_docs_id != int_Submitted_DocS_ID) {
			m_pvt_str_Errors = "Approve Action is Allowed only for Submitted Updates Only";
			return false;
		}
		boolean ok = d.pbl_bln_ApproveTariffLoad(int_TL_Doc_ID);
		if (ok)
			ok = d.pbl_bln_DelFromTariffLoad(ids[1]);
		return ok;
	}
}
