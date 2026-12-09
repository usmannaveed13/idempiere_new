package com.lesco.process.process.cu;

import java.util.ArrayList;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.ProcessInfo;
import org.compiere.process.SvrProcess;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cu.pbl_cls_FBRExemptionDocument;
import com.lesco.process.util.cu.cmf.CmfWindowContext;

/**
 * Port of Compiere <code>org.compiere.lesco.CUFBRExemptionStateManager</code> (E:\lesco, 492 lines), button 1002305 SUBMIT_FB of window
 * 1001087 "FBR Tax Exemption" (document type 164): validates the selected (ISELECTED = 'Y') FBR_PANEL_BUTTONS row and submits it as a
 * document 164; the window is closed. Approve / Reject / Allow Edit of this document type exist only in the Customer Updates Queue.
 * <p>
 * Also two buttons of the Customer Updates Panel (Compiere pbl_cls_CUPanelFilter), called by CUPanelFilter:
 * <ul>
 * <li>1002303 "FBR IT Exemption" (line 663 + pvt_bln_OpenFBRForm line 1482): {@link #openFBRForm(int)}</li>
 * <li>1002425 ADD_BTN on tab FBR_ADD_NEWTXT of window 1001087 (line 118 + pvt_bln_AddNewTxtExemptioncode line 888):
 * {@link #addNewTxtExemptioncode(ProcessInfo, int, int)} adds an empty FBR_PANEL_BUTTONS row</li>
 * </ul>
 * Record_ID: see {@link CmfWindowContext} (the buttons tabs are mapped to CU_NAMECONTACTS_DETAIL_ID; FBR_SUBMIT_BUTTONS has two key
 * columns, then the window context is used).
 * <p>
 * Kept as in Compiere: the "customer already in process" checks of the panel button and of the Submit are switched off (their result is
 * overwritten / commented out), only the validation checks per tax component are active; in the validation the "already processed"
 * check tests the count of the "in queue" check (so it never adds its own error); "Tax component must be provided" can never be added
 * (TAX_COMPONENTS is parsed first, an empty value ends the validation); when a value cannot be read as a number the validation stops and
 * only the errors found so far count (Compiere: exception caught, list returned). Intended differences: the error text is an instance
 * field (Compiere: static); a failing Submit without a reason gets "Submit failed ..." instead of an empty message; Compiere's "RtnError: "
 * prefix is not shown (the error is raised as an error).
 */
public class CUFBRExemptionStateManager extends SvrProcess {

	private static final CLogger s_log = CLogger.getCLogger(CUFBRExemptionStateManager.class);

	public static final int PROCESS_SUBMIT = 1002305;
	/** panel button "FBR IT Exemption" of the Customer Updates Panel */
	public static final int PROCESS_PANEL = 1002303;
	/** ADD_BTN of tab FBR_ADD_NEWTXT (handled by CUPanelFilter in Compiere) */
	public static final int PROCESS_ADD_NEWTXT = 1002425;
	public static final int WINDOW = 1001087;

	private String m_pvt_str_Errors = "";
	private int m_User_ID = 0;
	private int m_int_recID;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		ErrorDescription.pbl_bln_PrepareErrors();
		int pid = getProcessInfo().getAD_Process_ID();
		m_User_ID = getAD_User_ID();
		m_int_recID = CmfWindowContext.detailId(getProcessInfo(), getCtx(), getTable_ID(), getRecord_ID(), "FBR_SUBMIT_BUTTONS",
				"FBR_SUBMIT_BUTTONS_ID", "FBR_PANEL_BUTTONS", "FBR_PANEL_BUTTONS_ID");
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CU_NAMECONTACTS_DETAIL_ID=" + m_int_recID + " user=" + m_User_ID);
		try {
			if (PROCESS_SUBMIT != pid)
				return CSPanelFilterButton.NOT_PORTED;
			if (m_int_recID <= 0)
				throw new AdempiereException("Customer Detail Record Not Found !");
			if (!submit(m_int_recID))
				throw new AdempiereException(m_pvt_str_Errors);
			BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), m_pvt_str_Errors); // Compiere: setCloseWindow + refreshWindow(5)
			return m_pvt_str_Errors;
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	// ---------------------------------------------------------------- Submit (1002305)

	private boolean submit(int int_Ref_ID) {
		pbl_cls_FBRExemptionDocument obj_UserDoc = new pbl_cls_FBRExemptionDocument(m_User_ID);
		obj_UserDoc.pbl_bln_addNewTable("cu_namecontacts_detail", "Select * from cu_namecontacts_detail where cu_namecontacts_detail_id=" + int_Ref_ID);
		obj_UserDoc.pbl_bln_addNewTable("FBR_PANEL_BUTTONS", "Select " + " FBR_BARCODENO, \n " + " FBR_DOC_ID_REF , \n " + " STATUS , \n "
				+ "   FBR_REGISTRATIONNO, \n " + " IT_EXEMPTION_CODE ,  \n " + " FBR_REGISTRATIONDATE, \n " + "   FBR_PERIODFROM, \n "
				+ "   FBR_PERIODTO, \n " + "   TO_CHAR(FBR_PERIODTO,'YYYYMMDD') AS FBR_PERIODTO_YMD , \n "
				+ "   TO_CHAR(FBR_PERIODTO,'YYYY') AS FBR_PERIODTO_Y , \n " + "   TO_CHAR(FBR_PERIODTO,'YYYYMM') AS FBR_PERIODTO_YM , \n "
				+ "   TO_CHAR(FBR_PERIODTO,'MMDD') AS FBR_PERIODTO_MD , \n " + "   TO_CHAR(FBR_PERIODTO,'MM') AS FBR_PERIODTO_M , \n "
				+ "   FBR_VALIDUPTO,  \n " + "   TO_CHAR(FBR_VALIDUPTO,'YYYYMMDD') AS FBR_VALIDUPTO_YMD, \n "
				+ "   TO_CHAR(LAST_DAY(FBR_VALIDUPTO),'YYYYMMDD') AS FBR_VALIDUPTO_LASTDAY, \n "
				+ "   TO_CHAR(FBR_VALIDUPTO,'MMDD') AS FBR_VALIDUPTO_MD, \n " + "   TO_CHAR(FBR_VALIDUPTO,'MM') AS FBR_VALIDUPTO_M, \n "
				+ "   FBR_VUPTOBILLCYC_ID_REF, \n " + "   CU_NAMECONTACTS_DETAIL_ID , \n " + "  FBR_PANEL_BUTTONS_ID , \n "
				+ "  UFBR_REMARKS , TAX_COMPONENTS , FBR_LETTER_NO , FBR_LETTER_DATE , SCC_ID_REF FROM  FBR_PANEL_BUTTONS \n "
				+ " where  ISELECTED = 'Y' and  cu_namecontacts_detail_id=" + int_Ref_ID);
		// kept as in Compiere: the count of Submitted / Editing Allowed FBR documents of this customer was switched off (int_count = 0)

		if (!obj_UserDoc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean bln_InsertResult = this.pbl_bln_submitFBRExemption(obj_UserDoc);
		if (bln_InsertResult) {
			m_pvt_str_Errors = "Submitted successfully..";
			bln_InsertResult = obj_UserDoc.pbl_bln_CommitTransaction();
			if (!bln_InsertResult)
				m_pvt_str_Errors = "Submit could not be committed. Nothing was saved.";
		} else {
			obj_UserDoc.pbl_bln_RollbackTransaction();
			if (m_pvt_str_Errors == null || m_pvt_str_Errors.trim().isEmpty())
				m_pvt_str_Errors = "Submit failed, nothing was saved. Details are in the server log.";
		}
		return bln_InsertResult;
	}

	/** was pbl_bln_submitFBRExemption */
	public boolean pbl_bln_submitFBRExemption(pbl_cls_FBRExemptionDocument p_obj_UserData) {
		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("cu_namecontacts_detail"))) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		} else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("FBR_PANEL_BUTTONS"))) {
			m_pvt_str_Errors = " ** FBR_PANEL_BUTTONS  Record Not Found !";
			return false;
		}
		String custId = p_obj_UserData.pbl_str_getData("cu_namecontacts_detail", "CUSTOMERID");
		p_obj_UserData.pbl_bln_addNewTable("tbl_md_customers", "Select * from tbl_md_customers where cust_id=" + custId);
		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("tbl_md_customers"))) {
			m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID=" + custId;
			return false;
		}
		ArrayList<String> obj_ErrorList = this.pbl_bln_ValidateFBRExemption(p_obj_UserData);
		if (0 == obj_ErrorList.size())
			return p_obj_UserData.pbl_bln_InsertFBRExemption();
		// kept as in Compiere: deletes the window rows inside the transaction that is then rolled back (no effect)
		p_obj_UserData.pbl_bln_DelFromFBRForm(m_int_recID);
		StringBuilder sb = new StringBuilder(); // Compiere: "RtnError: " + the errors
		for (String e : obj_ErrorList)
			sb.append("\n").append(e);
		m_pvt_str_Errors = sb.toString().trim();
		return false;
	}

	/** was pbl_bln_ValidateFBRExemption: the error texts (empty list = valid) */
	public ArrayList<String> pbl_bln_ValidateFBRExemption(pbl_cls_FBRExemptionDocument d) {
		ArrayList<String> al_ErrorList = new ArrayList<>();
		final String PB = "FBR_PANEL_BUTTONS";
		try {
			int int_cust_id_Ref = Integer.parseInt(d.pbl_str_getData("tbl_md_customers", "CUST_ID"));
			int int_ou_id_Ref = Integer.parseInt(d.pbl_str_getData("tbl_md_customers", "CUST_OU_ID_rEF"));
			int int_b_id_Ref = Integer.parseInt(d.pbl_str_getData("tbl_md_customers", "CUST_B_ID_rEF"));
			int int_comp = Integer.parseInt(d.pbl_str_getData(PB, "TAX_COMPONENTS"));

			if (d.pbl_str_getData(PB, "IT_EXEMPTION_CODE") == null)
				al_ErrorList.add("Error:     Exemption Code must be provided ");
			if (int_comp != 34 && int_comp != 35) {
				if (d.pbl_str_getData(PB, "FBR_BARCODENO") == null)
					al_ErrorList.add("Error: BarCode must be provided for this component for this component");
			}
			if (d.pbl_str_getData(PB, "FBR_LETTER_NO") == null)
				al_ErrorList.add("Error:     Letter no must be provided ");
			if (d.pbl_str_getData(PB, "FBR_LETTER_DATE") == null)
				al_ErrorList.add("Error:     Letter Date must be provided ");
			if (d.pbl_str_getData(PB, "SCC_ID_REF") == null)
				al_ErrorList.add("Error:     standard classification code must be provided ");
			if (d.pbl_str_getData(PB, "FBR_REGISTRATIONNO") == null)
				al_ErrorList.add("Error:     registration no  must be provided ");
			if (d.pbl_str_getData(PB, "FBR_REGISTRATIONDATE") == null)
				al_ErrorList.add("Error:     registration Date  must be provided ");
			if (d.pbl_str_getData(PB, "FBR_PERIODFROM") == null)
				al_ErrorList.add("Error:    From Date  must be provided ");
			if (d.pbl_str_getData(PB, "FBR_PERIODTO") == null)
				al_ErrorList.add("Error:    Period up Date  must be provided ");
			if (d.pbl_str_getData(PB, "FBR_VALIDUPTO") == null)
				al_ErrorList.add("Error:     Valid up Date  must be provided ");
			if (d.pbl_str_getData(PB, "FBR_VUPTOBILLCYC_ID_REF") == null)
				al_ErrorList.add("Error:     Valid up Month  must be provided ");
			if (d.pbl_str_getData(PB, "TAX_COMPONENTS") == null) // kept as in Compiere: never true here (parsed above)
				al_ErrorList.add("Error:    Tax component  must be provided ");

			String str_FBR_REGISTRATIONNO = d.pbl_str_getData(PB, "FBR_REGISTRATIONNO");
			String str_FBR_REGISTRATIONDATE = d.pbl_str_getData(PB, "FBR_REGISTRATIONDATE");
			String str_FBR_PERIODFROM = d.pbl_str_getData(PB, "FBR_PERIODFROM");
			String str_FBR_PERIODTO = d.pbl_str_getData(PB, "FBR_PERIODTO");
			String str_FBR_VALIDUPTO = d.pbl_str_getData(PB, "FBR_VALIDUPTO");
			String str_FBR_VUPTOBILLCYC_ID_REF = d.pbl_str_getData(PB, "FBR_VUPTOBILLCYC_ID_REF");

			int int_FBR_VUPTOBILLCYC_ID_REF = Integer.parseInt(str_FBR_VUPTOBILLCYC_ID_REF);
			int int_FBR_PERIODTO_YMD = Integer.parseInt(d.pbl_str_getData(PB, "FBR_PERIODTO_YMD"));
			int int_FBR_PERIODTO_YM = Integer.parseInt(d.pbl_str_getData(PB, "FBR_PERIODTO_YM"));
			int int_FBR_PERIODTO_Y = Integer.parseInt(d.pbl_str_getData(PB, "FBR_PERIODTO_Y"));
			int int_FBR_VALIDUPTO_YMD = Integer.parseInt(d.pbl_str_getData(PB, "FBR_VALIDUPTO_YMD"));
			int int_FBR_VALIDUPTO_LASTDAY = Integer.parseInt(d.pbl_str_getData(PB, "FBR_VALIDUPTO_LASTDAY"));
			Integer.parseInt(d.pbl_str_getData(PB, "FBR_PERIODTO_MD")); // read (and parsed) but not used, as in Compiere
			Integer.parseInt(d.pbl_str_getData(PB, "FBR_VALIDUPTO_MD"));
			int int_FBR_PERIODTO_M = Integer.parseInt(d.pbl_str_getData(PB, "FBR_PERIODTO_M"));
			Integer.parseInt(d.pbl_str_getData(PB, "FBR_VALIDUPTO_M"));
			int int_FBR_tax_comp = Integer.parseInt(d.pbl_str_getData(PB, "TAX_COMPONENTS"));

			String str_currentMonth = " SELECT TO_CHAR(BILLCYC_MONTH,'YYYYMM') CURR_MONTH , BILLCYC_MONTH , TO_CHAR(BILLCYC_MONTH,'YYYY') CURR_MONTH  fROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ";
			d.prt_vid_setQuery(str_currentMonth);
			int currentBillcyc_month = Integer.parseInt(d.pbl_bln_executeQuery(1));
			int currentYear = Integer.parseInt(d.pbl_bln_executeQuery(3));

			String str_billcyc_query = "SELECT BILLCYC_ID , BILLCYC_MONTH ,  TO_CHAR(BILLCYC_MONTH,'MMDD') BILL_MMDD ,"
					+ " TO_CHAR(BILLCYC_MONTH,'YYYYMMDD') BILL_YYMMDD ,  TO_CHAR(BILLCYC_MONTH,'MM') BILL_MM "
					+ " , TO_CHAR(BILLCYC_MONTH,'YYYYMM') BILL_YYMM  FROM TBL_MD_BILLINGCYCLES WHERE to_CHAR(LAST_DAY(BILLCYC_MONTH),'YYYYMMDD')  = "
					+ int_FBR_VALIDUPTO_LASTDAY;
			d.prt_vid_setQuery(str_billcyc_query);
			int int_vilidbillcyc_id = Integer.parseInt(d.pbl_bln_executeQuery(1));
			Integer.parseInt(d.pbl_bln_executeQuery(5)); // BILL_MM: read but not used, as in Compiere

			int FinincialYearViladation = Math.round((int_FBR_PERIODTO_YM - currentBillcyc_month) / 12); // integer division, as in Compiere

			String str_Query = "   SELECT COUNT(*) FROM TBL_BILLING_STATUS "
					+ "  WHERE BILLCYC_ID_REF = (SELECT billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) " + "  AND B_ID_REF = "
					+ int_b_id_Ref + "  AND OU_ID_REF = " + int_ou_id_Ref + "" + "  AND CONNECTIONTYPE = ( select CUST_CONNECTIONTYPE  from tbl_md_customers WHERE CUST_iD = "
					+ int_cust_id_Ref + " ) ";
			d.prt_vid_setQuery(str_Query);
			int count_billstatus = Integer.parseInt(d.pbl_bln_executeQuery(1));
			if (count_billstatus > 0) {
				if (currentBillcyc_month == int_FBR_PERIODTO_YM)
					al_ErrorList.add("Bill of this customer have post so FBR Tax Exemption not applicable in this month ");
			}

			String str_q = "	SELECT COUNT(UFTE_CUST_ID_REF) FROM TBL_DOC_INDEX   \n"
					+ "   INNER JOIN TBL_FBR_TAXEXEMPTION ON UFTE_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UFTE_VERSION   \n"
					+ "   WHERE  doc_doct_id_ref = 164 and UFTE_BC_ID_REF = " + int_FBR_tax_comp + "     \n"
					+ "   AND  DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)   \n"
					+ "   AND  doc_docs_id_ref in (18) AND UFTE_CUST_ID_REF = " + int_cust_id_Ref;
			d.prt_vid_setQuery(str_q);
			int int_ount_bc_id = Integer.parseInt(d.pbl_bln_executeQuery(1));
			if (int_ount_bc_id != 0)
				al_ErrorList.add("Customer already in Queue against this tax Component ");

			String str_q1 = "	SELECT COUNT(UFTE_CUST_ID_REF) FROM TBL_DOC_INDEX   \n"
					+ "   INNER JOIN TBL_FBR_TAXEXEMPTION ON UFTE_DOC_ID_REF = DOC_ID AND DOC_CURRENTVERSION = UFTE_VERSION   \n"
					+ "   WHERE  doc_doct_id_ref = 164 and UFTE_BC_ID_REF = " + int_FBR_tax_comp + "     \n"
					+ "   AND  DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)   \n"
					+ "   AND  doc_docs_id_ref in (10) AND UFTE_CUST_ID_REF = " + int_cust_id_Ref;
			d.prt_vid_setQuery(str_q1);
			Integer.parseInt(d.pbl_bln_executeQuery(1)); // int_ount_bc_id1
			if (int_ount_bc_id != 0) // kept as in Compiere: tests the "in queue" count, not int_ount_bc_id1
				al_ErrorList.add("Customer already processed against this tax Component ");

			if (str_FBR_REGISTRATIONNO == null)
				al_ErrorList.add("REGISTRATIONNO not b null");
			if (str_FBR_REGISTRATIONDATE == null || str_FBR_REGISTRATIONDATE.equals("") || str_FBR_REGISTRATIONDATE.length() == 0)
				al_ErrorList.add("REGISTRATIONDATE not b null");
			if (str_FBR_PERIODFROM == null)
				al_ErrorList.add("PERIOD FROM not b null");
			if (str_FBR_PERIODTO == null)
				al_ErrorList.add("PERIOD TO not b null");
			if (str_FBR_VALIDUPTO == null)
				al_ErrorList.add("VALIDUP TO not b null ");
			if (str_FBR_VUPTOBILLCYC_ID_REF == null || str_FBR_VUPTOBILLCYC_ID_REF.equals("0"))
				al_ErrorList.add("VALID BILL MONTH TO not b null");
			if (int_FBR_PERIODTO_Y > currentYear) {
				if (int_FBR_PERIODTO_M > 6)
					al_ErrorList.add(" Tax Exemption year month must be of current financial year");
			}
			if (FinincialYearViladation > 12 || FinincialYearViladation < 0)
				al_ErrorList.add("  Tax Exemption year month must be of current financial year");
			if (int_FBR_VALIDUPTO_YMD > int_FBR_PERIODTO_YMD)
				al_ErrorList.add("Tax Exemption Date must  be less then or equal to (period to) date");
			if (int_FBR_VUPTOBILLCYC_ID_REF != int_vilidbillcyc_id)
				al_ErrorList.add("Vilid upto Month and Billing Month must be equal");
		} catch (Exception e) {
			// kept as in Compiere: the errors found so far are returned
			log.log(Level.WARNING, "ValidateFBRExemption stopped (errors so far: " + al_ErrorList.size() + ")", e);
		}
		return al_ErrorList;
	}

	// ---------------------------------------------------------------- Panel button 1002303

	/**
	 * Customer Updates Panel button 1002303 "FBR IT Exemption" (Compiere pbl_cls_CUPanelFilter line 663 + pvt_bln_OpenFBRForm line 1482):
	 * fill window 1001087 for the customer and open it. Returns "" (window opened); throws AdempiereException otherwise.
	 *
	 * @param filterId CU_PANEL_FILTER_ID
	 */
	public static String openFBRForm(int filterId) {
		try {
			int custId = DB.getSQLValue(null, "Select CUSTOMERID from cu_panel_detail where CU_PANEL_FILTER_ID = ?", filterId);
			if (custId <= 0) // Compiere: Integer.parseInt failed -> "RtnError : Exception occured" / INVALID Customer ID (no window)
				throw new AdempiereException("Invalid Customer ID in Customer Details. Press Details first.");
			// kept as in Compiere: Check # 1 (another FBR transaction in the queue, error 2188) and Check # 2 (customer already in process)
			// are switched off (their results are overwritten with "" / 0), so they are not run
			pbl_cls_FBRExemptionDocument doc = new pbl_cls_FBRExemptionDocument();
			boolean ok = doc.pbl_bln_StartTransaction();
			if (ok)
				ok = doc.pbl_bln_CopyToFBRFromWCustID(custId);
			if (ok)
				ok = doc.pbl_bln_CommitTransaction();
			else
				doc.pbl_bln_RollbackTransaction();
			if (!ok)
				throw new AdempiereException("Unable to load data");
			// Compiere: "StartWindowFromProcess: 1001087" + pi.setWindowRecID
			BillInstalmentWindow.open(WINDOW, pbl_cls_FBRExemptionDocument.T_DETAIL, "CU_NAMECONTACTS_DETAIL_ID", doc.m_int_recID);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	// ---------------------------------------------------------------- ADD_BTN 1002425 (tab FBR_ADD_NEWTXT)

	/**
	 * Button 1002425 ADD_BTN of tab FBR_ADD_NEWTXT (Compiere pbl_cls_CUPanelFilter line 118): adds an empty FBR_PANEL_BUTTONS row for a
	 * new tax exemption and reloads the window. Returns " Ready for New Txt Exemption "; throws AdempiereException
	 * ("Problem in Adding Txt Exemption") when the insert fails.
	 *
	 * @param pi      process info (window refresh, window context)
	 * @param tableId AD_Table_ID of the button
	 * @param recId   Record_ID of the button (FBR_ADD_NEWTXT_ID)
	 */
	public static String addNewTxtExemptioncode(ProcessInfo pi, int tableId, int recId) {
		int detailId = CmfWindowContext.detailId(pi, Env.getCtx(), tableId, recId, "FBR_ADD_NEWTXT", "FBR_ADD_NEWTXT_ID");
		int correction = pvt_bln_AddNewTxtExemptioncode(detailId);
		if (correction == 2)
			throw new AdempiereException("Problem in Adding Txt Exemption"); // Compiere: " Problem in Adding Txt Exemption " as text
		ProcessWindowRefresh.refreshAllTabs(pi); // Compiere: pi.refreshWindow(3)
		return " Ready for New Txt Exemption ";
	}

	/**
	 * was pvt_bln_AddNewTxtExemptioncode (pbl_cls_CUPanelFilter line 888): 3 = row added, 2 = insert failed. Compiere also counted the
	 * customer's master rows and the window rows, but the checks using them are commented out: those two counts are left out. The insert
	 * is committed at once, as in Compiere (pbl_stc_bln_ExecuteUpdate).
	 */
	static int pvt_bln_AddNewTxtExemptioncode(int p_recID) {
		String str_query2 = "  INSERT INTO  FBR_PANEL_BUTTONS   \n " + "  (  \n " + "   FBR_PANEL_BUTTONS_ID  \n " + "  , CU_NAMECONTACTS_DETAIL_ID   \n "
				+ "   ,  FBR_DOC_ID_rEF  \n " + "   ,  FBR_VERSION  \n " + "  , CREATED  , UPDATED  , ISACTIVE , AD_CLIENT_ID , AD_ORG_ID  , CREATEDBY  , UPDATEDBY   \n "
				+ "  , SUBMIT_FB   \n " + "  , REJECT_FB  \n " + "  , STATUS   \n " + "  )  VALUES   \n " + "  (  \n " + " FBR_PANEL_BUTTONS_seq.nextval ,\n"
				+ p_recID + ", \n" + "  0   ,  \n " + "  0  ,   \n " + "  SYSDATE , SYSDATE , 'Y' ,0 ,0 ,0 ,0 ,  \n " + "  'Y','N',0   \n " + "  )  \n ";
		int n = DB.executeUpdate(str_query2, (String) null);
		if (n < 0) {
			s_log.warning("AddNewTxtExemptioncode failed: " + str_query2);
			return 2;
		}
		return 3;
	}
}
