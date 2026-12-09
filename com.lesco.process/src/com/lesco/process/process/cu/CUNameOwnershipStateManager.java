package com.lesco.process.process.cu;

import java.util.ArrayList;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.ProcessInfo;
import org.compiere.process.SvrProcess;
import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.pbl_cls_CustomerUpdatesDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_NameOwnershipDocument;
import com.lesco.process.util.cu.ownership.ValidateDate;
import com.lesco.process.util.cu.ownership.cls_BankGaurentee;
import com.lesco.process.util.cu.ownership.pbl_cls_SecurityAmount_NameOwnership;

/**
 * Port of Compiere <code>org.compiere.lesco.CUNameOwnershipStateManager</code> (E:\lesco, 1559 lines), buttons of window 1000355
 * "Change of Name (Ownership)", document type 11:
 * <ul>
 * <li>1000301 Submit: checks (queue, cell, CNIC, name, relation, NIC, bank guarantees, security against the security logic of
 * pbl_cls_SecurityAmount_NameOwnership, at least one value changed), then document type 11 Submitted; window rows deleted, window
 * closed</li>
 * <li>1000302 Approve: new owner, security and bank guarantees into the master data, document Approved and posted</li>
 * <li>1000303 Reject / 1000304 Allow Edit: status Rejected / Editing Allowed</li>
 * </ul>
 * Also the two panel buttons of this tab (Compiere pbl_cls_CUPanelFilter, called from the ported CUPanelFilter):
 * {@link #openNameOwnership(int)} = process 1000298 + pvt_bln_OpenNameOwnership (line 329 / 1869) and
 * {@link #addBankGuaranteeNameOwnership(ProcessInfo)} = process 1002431 ADD_BANKGRUANTEENAME on the Capital Cost and Security tab +
 * pvt_bln_AddBankgruantee_name_ownership (line 96 / 835).
 * <p>
 * Record_ID: Compiere (Consolidated View) got the CU_NAMECONTACTS_DETAIL_ID; in iDempiere a button of the Buttons tab gives the
 * CU_OWNERSHIP_BUTTONS_ID (the Add Bank Guarantee button the CU_CAPITALCOST_ID), mapped to its CU_NAMECONTACTS_DETAIL_ID.
 * Messages: Compiere returned them as process text; here an error is raised (nothing is saved) and a success is shown before the
 * window is closed. JOptionPane texts are raised as errors.
 * <p>
 * Not ported: the commented-out checks of Compiere (2245 before the security branch, 2313 security adjustment dialog, 2328 BG
 * customer); pvt_MakeQueryValue / pvt_NullToZero are commented out in Compiere.
 * <p>
 * Kept as in Compiere: "Rejected successfully" without dot; a missing Capital Cost row reports "Buttons Record Not Found !"; Submit
 * needs at least one CU_BG row ("Bank Guarantee Record Not Found !"); in-process check #4 of Submit has no billing-cycle filter; the
 * cell check only tests the first 3 characters ("923"); the CNIC text (also "null") is put into the FNC_GET_VALIDATED_CNIC SQL; a
 * SECURITY_MODE that is empty reads 0, so 2245 is reported; a parse error in the security calculation (customer without meter,
 * decimal bank guarantee sum ...) gives 2556.
 */
public class CUNameOwnershipStateManager extends SvrProcess {

	private static final CLogger s_log = CLogger.getCLogger(CUNameOwnershipStateManager.class);

	public static final int PROCESS_SUBMIT = 1000301;
	public static final int PROCESS_APPROVE = 1000302;
	public static final int PROCESS_REJECT = 1000303;
	public static final int PROCESS_ALLOW_EDIT = 1000304;
	/** panel button "Change of Name (Ownership)" (pbl_cls_CUPanelFilter) */
	public static final int PROCESS_PANEL = 1000298;
	/** button ADD_BANKGRUANTEENAME on the Capital Cost and Security tab (pbl_cls_CUPanelFilter; 1002333 on the Compiere test system) */
	public static final int PROCESS_ADD_BG_NAME = 1002431;
	public static final int DOCT_NAME_OWNERSHIP = 11;
	public static final int WINDOW_EDIT = 1000355;
	public static final int WINDOW_VIEW = 1000738;

	/** was prt_vid_ErrorMsg_CU(2188) */
	private static final String ERROR_2188 = "Error Code(2188): Another Transaction of Customer Updates is already in Queue for this Customer";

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
		int noId = detailId(getTable_ID(), getRecord_ID(), pbl_cls_NameOwnershipDocument.T_BUTTONS, "CU_OWNERSHIP_BUTTONS_ID");
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CU_NAMECONTACTS_DETAIL_ID=" + noId + " user=" + m_User_ID);
		try {
			boolean ok;
			if (PROCESS_SUBMIT == pid)
				ok = submit(noId);
			else if (PROCESS_REJECT == pid)
				ok = action(noId, "Rejected successfully", "Reject");
			else if (PROCESS_APPROVE == pid)
				ok = action(noId, "Approved successfully.", "Approve");
			else if (PROCESS_ALLOW_EDIT == pid)
				ok = action(noId, "Allow Edit done successfully.", "Allow Edit");
			else
				return CSPanelFilterButton.NOT_PORTED;
			if (!ok)
				throw new AdempiereException(m_pvt_str_Errors);
			BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), m_pvt_str_Errors); // Compiere: setCloseWindow + refreshWindow(6)
			return m_pvt_str_Errors;
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	// ---------------------------------------------------------------- Submit (1000301)

	private boolean submit(int noId) {
		pbl_cls_NameOwnershipDocument doc = new pbl_cls_NameOwnershipDocument(m_User_ID);
		doc.pbl_bln_addNewTable("cu_namecontacts_detail", "Select * from cu_namecontacts_detail where cu_namecontacts_detail_id=" + noId);
		doc.pbl_bln_addNewTable("cu_namecontacts_correction", "Select * from cu_namecontacts_correction where cu_namecontacts_detail_id=" + noId);
		doc.pbl_bln_addNewTable("cu_capitalcost", "Select * from cu_capitalcost where cu_namecontacts_detail_id=" + noId);
		doc.pbl_bln_addNewTable("cu_ownership_buttons", "Select * from cu_ownership_buttons where cu_namecontacts_detail_id=" + noId);
		// the involved bank guarantees, or all CU_BG rows when none is involved; CResult = 1 when the expiry is start + 36 months - 1 day
		int bgCount = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(
				" select count(*) from cu_bg where BG_INVOLVED = 'Y' and cu_namecontacts_detail_id=" + noId);
		String str_BG_QUERY;
		if (bgCount > 0)
			str_BG_QUERY = "Select cu_bg.*, CASE WHEN EXPIRY_DATE = (ADD_MONTHS(START_DATE,36)-1) "
					+ "Then 1 else 0 end CResult  from cu_bg where  BG_INVOLVED = 'Y' AND  cu_namecontacts_detail_id=" + noId;
		else
			str_BG_QUERY = "Select cu_bg.*, CASE WHEN EXPIRY_DATE = (ADD_MONTHS(START_DATE,36)-1) "
					+ "Then 1 else 0 end CResult  from cu_bg where    cu_namecontacts_detail_id=" + noId;
		doc.pbl_bln_addNewTable("cu_bg", str_BG_QUERY);
		doc.pbl_bln_addNewTable("cu_bg_Save", str_BG_QUERY);
		doc.pbl_bln_addNewTable("cu_bg_Save1", str_BG_QUERY);

		String custId = pbl_cls_DBChecks
				.pbl_stc_str_getStringFromSelectQuery("Select CUSTOMERID from cu_namecontacts_detail where cu_namecontacts_detail_id=" + noId);
		if (custId == null || custId.trim().isEmpty()) { // Compiere: SQL error -> parse exception
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		// Check # 4: a Change of Name (Ownership) of this customer is already submitted (any billing cycle, as in Compiere)
		int count = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT count(doce_cust_id_ref) FROM tbl_doc_index "
				+ "inner join tbl_doc_entities on doc_id = doce_doc_id_ref " + "WHERE " + "doc_doct_id_ref = 11 and " + "doc_docs_id_ref in (18,59) "
				+ "AND doce_cust_id_ref = " + custId);
		if (count != 0) {
			m_pvt_str_Errors = "The Customer is already in Process";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok = pbl_bln_submitNameOwnership(doc);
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

	/** was pbl_bln_submitNameOwnership (line 390) */
	public boolean pbl_bln_submitNameOwnership(pbl_cls_NameOwnershipDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_namecontacts_detail")) {
			m_pvt_str_Errors = "Customer Detail Record Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_namecontacts_correction")) {
			m_pvt_str_Errors = "Correction Information Record Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_ownership_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_capitalcost")) {
			m_pvt_str_Errors = "Buttons Record Not Found !"; // sic, kept as in Compiere
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_bg")) {
			m_pvt_str_Errors = "Bank Guarantee Record Not Found !";
			return false;
		}
		String custId = d.pbl_str_getData("cu_namecontacts_detail", "CUSTOMERID");
		d.pbl_bln_addNewTable("tbl_md_customers", "Select * from tbl_md_customers where cust_id=" + custId);
		if (!d.pbl_bln_isNextRowAvailable("tbl_md_customers")) {
			m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID=" + custId;
			return false;
		}
		if (0 != pbl_bln_ValidateNameOwnership(d).size())
			return false;
		boolean ok = d.pbl_bln_InsertNameOwnershipData();
		if (ok) {
			int noId = 0;
			try {
				noId = Integer.parseInt(d.pbl_str_getData("cu_namecontacts_detail", "cu_namecontacts_detail_id"));
			} catch (Exception ex) {
				log.log(Level.WARNING, "detail id", ex);
			}
			ok = d.pbl_bln_DelFromNameOwnership(noId);
		}
		return ok;
	}

	/**
	 * was pbl_bln_ValidateNameOwnership (line 450): all checks of Change of Name (Ownership). The error text is collected as in Compiere
	 * (also the texts of cls_BankGaurentee and the user-defined 2118 / 2236 / 2239 / 2240 / 2304 texts) and put into m_pvt_str_Errors.
	 */
	public ArrayList<Integer> pbl_bln_ValidateNameOwnership(pbl_cls_NameOwnershipDocument d) {
		ArrayList<Integer> al = new ArrayList<>();
		String err = "";
		int int_securityMode = 0;
		try {
			String c = "cu_namecontacts_correction", m = "tbl_md_customers", cc = "cu_capitalcost", bg = "cu_bg";
			String str_Name = d.pbl_str_getData(c, "NAME"), str_RelType = d.pbl_str_getData(c, "RELATIONTYPE"),
					str_RelName = d.pbl_str_getData(c, "RELATIONNAME"), str_Phone = d.pbl_str_getData(c, "PHONE"),
					str_Cell = d.pbl_str_getData(c, "CELL"), str_Fax = d.pbl_str_getData(c, "FAX"), str_Email = d.pbl_str_getData(c, "EMAIL"),
					str_NIC = d.pbl_str_getData(c, "NIC"), str_GST = d.pbl_str_getData(c, "GSTNO"), str_NTN = d.pbl_str_getData(c, "NTN"),
					str_APPNO_CHANGED = d.pbl_str_getData(c, "APPNO");
			String str_MD_CUST_ID = d.pbl_str_getData(m, "CUST_ID");
			int int_cust_security = 0;
			int int_TrfID = -1;
			try {
				int_TrfID = Integer.parseInt(d.pbl_str_getData(m, "CUST_TRF_ID_REF"));
				int_cust_security = Integer.parseInt(d.pbl_str_getData(m, "CUST_TOTALSECURITY"));
			} catch (Exception e) {
				log.log(Level.FINE, "tariff / security", e);
			}

			String str_IsSecurity = d.pbl_str_getData(cc, "SECURITYINVOLVED");
			String str_Sec_Total = d.pbl_str_getData(cc, "TOTAL_S");
			String str_Sec_DP = d.pbl_str_getData(cc, "DOWNPAYMENT_S");
			String str_Sec_DP_Date = d.pbl_str_getData(cc, "DOWNPAYMENTDATE_S");
			String str_Sec_Bank = d.pbl_str_getData(cc, "BANKCODE_S");
			String str_Sec_Inst = d.pbl_str_getData(cc, "INSTALLMENT_S");
			String str_Sec_AmountInst = d.pbl_str_getData(cc, "AMOUNTPERINSTALLMENT_S");
			String str_SECURITY_MODE = d.pbl_str_getData(cc, "SECURITY_MODE");

			// first CU_BG row
			String str_IsBankGuarantee = d.pbl_str_getData(bg, "BG_INVOLVED");
			int int_Record_id = Integer.parseInt(d.pbl_str_getData(bg, "CU_NAMECONTACTS_DETAIL_ID"));
			String str_BG_Amount = d.pbl_str_getData(bg, "AMOUNT");
			boolean isBG = str_IsBankGuarantee != null && str_IsBankGuarantee.equalsIgnoreCase("Y");

			// Check # 5: another Customer Updates transaction of this customer is in the queue
			String v = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT DOCE_CUST_ID_REF FROM TBL_DOC_INDEX "
					+ " inner join tbl_doc_entities on doc_id = doce_doc_id_ref " + " WHERE doc_doct_id_ref in (9,10,12,13,78) "
					+ " AND doc_docs_id_ref in (18,7,59) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND DOCE_CUST_ID_REF = '" + sqlText(str_MD_CUST_ID) + "'");
			if (v != null && !v.equals(""))
				err = add(al, err, 2188);
			if (str_Cell != null && !str_Cell.equals("0")) {
				if (!str_Cell.substring(0, 3).equals("923"))
					err = add(al, err, 2238);
			}
			v = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
					"SELECT NVL(FNC_GET_VALIDATED_CNIC(REGEXP_REPLACE('" + sqlText(str_NIC) + "', '\\D', '')),0) FROM DUAL");
			if (v.equals("0"))
				err = add(al, err, 2251);

			if (null == str_Name || str_Name.trim().equals(""))
				err = add(al, err, 2019);
			if (null != str_RelType && !(str_RelType.trim().equals("")) && (null == str_RelName || str_RelName.trim().equals("")))
				err = add(al, err, 2123);
			int nicResult = CuChecks.nicCheck(str_NIC);
			if (0 != nicResult)
				err = add(al, err, nicResult);

			// ---- bank guarantee / security
			if (isBG)
				str_APPNO_CHANGED = "G";
			cls_BankGaurentee obj_BG = new cls_BankGaurentee(err, al);
			while (d.pbl_bln_isNextRowAvailable("cu_bg_Save1")) {
				String s1 = "cu_bg_Save1";
				if (isBG)
					err = obj_BG.pbl_str_ValidateBankGaurentee(int_TrfID, str_APPNO_CHANGED, d.pbl_str_getData(s1, "BG_INVOLVED"),
							d.pbl_str_getData(s1, "BANK_NAME"), d.pbl_str_getData(s1, "AMOUNT"), d.pbl_str_getData(s1, "START_DATE"),
							d.pbl_str_getData(s1, "EXPIRY_DATE"), d.pbl_str_getData(s1, "CResult"));
			}
			boolean isSecurity = null != str_IsSecurity && str_IsSecurity.equalsIgnoreCase("Y");

			if (isBG && isSecurity) {
				// both a bank guarantee and a security are given
				int int_bankgurantee = Integer.parseInt(executeQuery(
						"\tselect SUM(NVL(AMOUNT,0)) from CU_BG   where BG_INVOLVED = 'Y' and CU_NAMECONTACTS_DETAIL_ID = " + int_Record_id, 1));
				int int_BankGaurentee = 0;
				if (null == str_BG_Amount || str_BG_Amount.trim().equals("") || str_BG_Amount.equals("0"))
					err = add(al, err, 2303);
				else
					int_BankGaurentee = int_bankgurantee;
				int[] sec = new int[1];
				err = securityEntries(al, err, str_Sec_Total, str_Sec_DP, str_Sec_Inst, str_Sec_AmountInst, str_Sec_DP_Date, str_Sec_Bank, sec);
				int int_Sec_Total = sec[0];

				Object[] bl = securityLogic(str_MD_CUST_ID, false);
				String str_Output_BL = (String) bl[0];
				if (!str_Output_BL.equals("NP")) {
					Integer.parseInt(str_Sec_Total); // Compiere: int_new_security (only printed)
					double dbl_CalculatedSec = (Double) bl[1];
					if (dbl_CalculatedSec == -1) {
						err = add(al, err, 2319);
					} else if (dbl_CalculatedSec == -2) {
						err = add(al, err, 2320);
					} else if (dbl_CalculatedSec == -3) {
						err = add(al, err, 2309); // bank guarantee given (always here)
					} else {
						int int_totalPuched = int_BankGaurentee + int_Sec_Total + int_cust_security;
						if (dbl_CalculatedSec != int_totalPuched) {
							if (int_cust_security < dbl_CalculatedSec) {
								err += "\nError Code (2240) : Total of bank gurantee and security must be Equal to  "
										+ ((long) dbl_CalculatedSec - int_cust_security);
								al.add(2240);
							}
							if (int_cust_security >= dbl_CalculatedSec) {
								err += "\nError Code (2239) : Existance Security already exceeding the range so no need of any security or bank gruantee ";
								al.add(2239);
							}
						}
					}
				}
			} else if (isBG) {
				// only a bank guarantee (amount of the first row)
				int int_BankGaurentee = 0;
				if (null == str_BG_Amount || str_BG_Amount.trim().equals("") || str_BG_Amount.equals("0")) {
					err = add(al, err, 2303);
				} else {
					try {
						int_BankGaurentee = Integer.parseInt(str_BG_Amount);
					} catch (Exception e) {
						log.log(Level.FINE, "BG amount", e);
					}
				}
				Object[] bl = securityLogic(str_MD_CUST_ID, false);
				String str_Output_BL = (String) bl[0];
				if (!str_Output_BL.equals("NP")) {
					Integer.parseInt(str_Sec_Total); // Compiere: int_new_security (only printed)
					double dbl_CalculatedSec = (Double) bl[1];
					if (dbl_CalculatedSec == -1) {
						err = add(al, err, 2319);
					} else if (dbl_CalculatedSec == -2) {
						err = add(al, err, 2320);
					} else if (dbl_CalculatedSec == -3) {
						err = add(al, err, 2309);
					} else {
						double security_ent = int_cust_security + int_BankGaurentee;
						double security_req = dbl_CalculatedSec - int_cust_security;
						if ((security_ent - (int) dbl_CalculatedSec) != 0) {
							if ((((int) dbl_CalculatedSec) - (int_BankGaurentee + int_cust_security)) > 0) {
								err += "\nError Code (2304) : Total Bank Gurantee Amount must be equal to " + (int) security_req;
								al.add(2304);
							}
							if ((((int) dbl_CalculatedSec) - (int_BankGaurentee + int_cust_security)) < 0 && int_BankGaurentee != 0) {
								err += "\nError Code (2236) : Sceurity already Exceeding range so no need of Bank Gurantee ";
								al.add(2236);
							}
						}
					}
				}
			} else if (null == str_IsSecurity || str_IsSecurity.equalsIgnoreCase("N")) {
				// no security given: the existing security of the customer must already be enough
				if (prv_ExistanceSecurity(str_MD_CUST_ID))
					err = add(al, err, 2176);
			} else if (isSecurity) {
				// only a security
				if (str_SECURITY_MODE == null)
					err = add(al, err, 2245);
				if (str_SECURITY_MODE != null)
					int_securityMode = Integer.parseInt(str_SECURITY_MODE);
				if (int_securityMode == 0)
					err = add(al, err, 2245);
				int[] sec = new int[1];
				err = securityEntries(al, err, str_Sec_Total, str_Sec_DP, str_Sec_Inst, str_Sec_AmountInst, str_Sec_DP_Date, str_Sec_Bank, sec);
				int int_Sec_Total = sec[0];

				Object[] bl = securityLogic(str_MD_CUST_ID, false);
				String str_Output_BL = (String) bl[0];
				if (!str_Output_BL.equals("NP")) {
					double dbl_CalculatedSec = (Double) bl[1];
					if (dbl_CalculatedSec == -1 || dbl_CalculatedSec == -2) {
						// Compiere: only printed
					} else if (dbl_CalculatedSec == -3) {
						err = add(al, err, 2117); // security given (always here)
					} else {
						double security_ent = int_Sec_Total;
						double security_req = dbl_CalculatedSec - int_cust_security;
						if (int_securityMode == 1)
							security_req = dbl_CalculatedSec - int_cust_security;
						if (int_securityMode == 2)
							security_req = dbl_CalculatedSec;
						int int_securityLogic = (int) (security_req - security_ent);
						if (int_securityMode == 1) {
							if (security_req < 0 && security_ent != 0) {
								err += "\nError Code (2236) : Sceurity already Exceeding range so no need of more security ";
								al.add(2236);
							}
							if (security_req > 0 && int_securityLogic != 0) {
								err += "\nError Code (2118) :- Total Security Amount must be equal to " + (int) security_req;
								al.add(2118);
							}
						}
						if (int_securityMode == 2 && int_securityLogic != 0) {
							err += "\nError Code (2118) : Total Security Amount must be equal to " + (int) security_req;
							al.add(2118);
						}
					}
				}
			}

			// Check # 6: at least one value must be changed
			if (err == null || err.trim().equals("")) {
				boolean same = pbl_cls_NameOwnershipDocument.pbl_bln_IsSameString(str_Name, d.pbl_str_getData(m, "CUST_NAME"))
						&& pbl_cls_NameOwnershipDocument.pbl_bln_IsSameString(str_RelType, d.pbl_str_getData(m, "CUST_RELATIONTYPE"))
						&& pbl_cls_NameOwnershipDocument.pbl_bln_IsSameString(str_RelName, d.pbl_str_getData(m, "CUST_RELATIONNAME"))
						&& pbl_cls_NameOwnershipDocument.pbl_bln_IsSameString(str_Phone, d.pbl_str_getData(m, "CUST_PHONE"))
						&& pbl_cls_NameOwnershipDocument.pbl_bln_IsSameString(str_Cell, d.pbl_str_getData(m, "CUST_CELL"))
						&& pbl_cls_NameOwnershipDocument.pbl_bln_IsSameString(str_Fax, d.pbl_str_getData(m, "CUST_FAX"))
						&& pbl_cls_NameOwnershipDocument.pbl_bln_IsSameString(str_Email, d.pbl_str_getData(m, "CUST_EMAIL"))
						&& pbl_cls_NameOwnershipDocument.pbl_bln_IsSameString(str_NIC, d.pbl_str_getData(m, "CUST_NIC"))
						&& pbl_cls_NameOwnershipDocument.pbl_bln_IsSameString(str_GST, d.pbl_str_getData(m, "CUST_GST"))
						&& pbl_cls_NameOwnershipDocument.pbl_bln_IsSameString(str_NTN, d.pbl_str_getData(m, "CUST_NTN"));
				if (same)
					err = add(al, err, 2136);
			}
		} catch (Exception ex) {
			log.log(Level.WARNING, "ValidateNameOwnership", ex);
			err = add(al, err, 2556);
		}
		if (null == err || err.trim().equals("")) {
			m_pvt_str_Errors = "Valid User Information";
		} else {
			flag = false;
			m_pvt_str_Errors = err.trim();
		}
		return al;
	}

	/**
	 * The security entries of the Capital Cost tab (same in the "BG + security" and "security only" branches): total (2064), down payment
	 * + installments * amount = total (2121), down payment date (2049, not in the future 2167), bank (2132). out[0] = the total.
	 */
	private static String securityEntries(ArrayList<Integer> al, String err, String total, String dp, String inst, String amountInst,
			String date, String bank, int[] out) {
		if (null == total || total.trim().equals("") || total.equals("0")) {
			err = add(al, err, 2064);
		} else {
			int int_Sec_Total = 0, int_Sec_DownPayment = 0, int_Sec_NoOfInstallments = 0;
			double dbl_Sec_AmountPerInstallment = 0.0;
			try {
				int_Sec_Total = Integer.parseInt(total);
			} catch (Exception e) {
				// Compiere: printStackTrace, value stays 0
			}
			try {
				int_Sec_DownPayment = Integer.parseInt(dp == null ? "0" : dp);
			} catch (Exception e) {
				// idem
			}
			try {
				int_Sec_NoOfInstallments = Integer.parseInt(inst == null ? "0" : inst);
			} catch (Exception e) {
				// idem
			}
			try {
				dbl_Sec_AmountPerInstallment = Double.parseDouble(amountInst == null ? "0" : amountInst);
			} catch (Exception e) {
				// idem
			}
			out[0] = int_Sec_Total;
			double dbl_Sec_CalTotalSec = int_Sec_DownPayment + (int_Sec_NoOfInstallments * dbl_Sec_AmountPerInstallment);
			if ((int_Sec_Total - dbl_Sec_CalTotalSec) >= 1 || (dbl_Sec_CalTotalSec - int_Sec_Total) >= 1)
				err = add(al, err, 2121);
		}
		if (null == date || date.trim().equals("")) {
			err = add(al, err, 2049);
		} else if (!ValidateDate.isDateLessThanSystem(date)) {
			err = add(al, err, 2167);
		}
		if (null == bank || bank.trim().equals(""))
			err = add(al, err, 2132);
		return err;
	}

	/**
	 * The security logic of the customer (same code in every branch of Compiere): current billing cycle, tariff / load / meter type /
	 * seasonal / rural-urban of the latest meter, application letter fixed 2 ('A'), BL code of pbl_cls_SecurityAmount_NameOwnership and,
	 * when it is not "NP", the required security. Returns { BL, calculated security (Double, -1 when NP), CUST_TOTALSECURITY (Integer,
	 * only with withSecurity) }. Parse errors (no meter row ...) throw, the caller adds 2556 as Compiere did.
	 */
	private static Object[] securityLogic(String custId, boolean withSecurity) {
		int BillCyc_ID = Integer.parseInt(executeQuery("SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ", 1));
		String str_q = "SELECT CUST_TRF_ID_REF,CUST_LOAD,CMD_MT_ID_REF,CUST_SEASONALCODE,CUST_RURALURBAN,CUST_APPLICATIONNO "
				+ (withSecurity ? ", CUST_TOTALSECURITY " : "") + " FROM tbl_md_customers "
				+ " inner join TBL_MD_CUSTOMERMETERDETAILS on CMD_CUST_ID_REF = CUST_ID " + " WHERE CUST_ID = '" + sqlText(custId)
				+ "' AND  CMD_METER_ID in ( select max(CMD_METER_ID) from TBL_MD_CUSTOMERMETERDETAILS where cmd_setno = 1 and cmd_metercategory = 1 and cmd_cust_id_Ref =  '"
				+ sqlText(custId) + "') ";
		pbl_cls_Document q = new pbl_cls_Document();
		q.prt_vid_setQuery(str_q);
		int int_TrfCode = Integer.parseInt(q.pbl_bln_executeQuery(1));
		double int_Load_Option = Double.parseDouble(q.pbl_bln_executeQuery(2));
		int int_MT_ID = Integer.parseInt(q.pbl_bln_executeQuery(3));
		int int_SeasonCode = Integer.parseInt(q.pbl_bln_executeQuery(4));
		int int_RUCode = Integer.parseInt(q.pbl_bln_executeQuery(5));
		Integer custSecurity = withSecurity ? Integer.valueOf(Integer.parseInt(q.pbl_bln_executeQuery(7))) : null;
		int int_AppNo_Alpha = 2; // 'A'
		int int_Meter_Type = 0;
		int Meter_phase = Integer.parseInt(executeQuery("SELECT MT_VOLTSPHASEWIRES from TBL_MD_METERTYPES WHERE MT_ID = " + int_MT_ID + " ", 1));
		if (Meter_phase == 1 || Meter_phase == 2)
			int_Meter_Type = 1;
		pbl_cls_SecurityAmount_NameOwnership obj_SecCheck = new pbl_cls_SecurityAmount_NameOwnership();
		String str_Output_BL = obj_SecCheck.pbl_str_GetSecurityBL(int_TrfCode, int_Load_Option, int_Meter_Type, int_SeasonCode, int_RUCode,
				int_AppNo_Alpha);
		double calc = -1;
		if (!str_Output_BL.equals("NP"))
			calc = obj_SecCheck.pbl_str_GetSecurityAmount(str_Output_BL, int_Load_Option, BillCyc_ID);
		return new Object[] { str_Output_BL, Double.valueOf(calc), custSecurity };
	}

	/** was prv_ExistanceSecurity (line 1445): true when the customer's existing security is less than the required security */
	private boolean prv_ExistanceSecurity(String str_MD_CUST_ID) {
		Object[] bl = securityLogic(str_MD_CUST_ID, true);
		if (((String) bl[0]).equals("NP"))
			return false;
		double dbl_CalculatedSec = (Double) bl[1];
		int int_cust_security = (Integer) bl[2];
		if (dbl_CalculatedSec == -1 || dbl_CalculatedSec == -2 || dbl_CalculatedSec == -3)
			return false;
		boolean isTrue = false;
		if (dbl_CalculatedSec > 0) {
			if (int_cust_security < dbl_CalculatedSec)
				isTrue = true;
			if (int_cust_security > dbl_CalculatedSec)
				isTrue = false;
		}
		return isTrue;
	}

	/** Compiere's obj_UserDoc.prt_vid_setQuery(sql) + pbl_bln_executeQuery(col) on a new document ("" when no row) */
	private static String executeQuery(String sql, int col) {
		pbl_cls_Document q = new pbl_cls_Document();
		q.prt_vid_setQuery(sql);
		return q.pbl_bln_executeQuery(col);
	}

	private static String add(ArrayList<Integer> al, String err, int code) {
		al.add(code);
		return err + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(code);
	}

	/** the value as Compiere put it between quotes (null -&gt; "null"), ' doubled */
	private static String sqlText(String v) {
		return String.valueOf(v).replace("'", "''");
	}

	// ---------------------------------------------------------------- Approve / Reject / Allow Edit

	private boolean action(int noId, String success, String actionName) {
		pbl_cls_NameOwnershipDocument doc = new pbl_cls_NameOwnershipDocument(m_User_ID);
		if (!doc.pbl_bln_addNewTable("cu_ownership_buttons", "Select * from cu_ownership_buttons where cu_namecontacts_detail_id=" + noId)) {
			m_pvt_str_Errors = "Records Missing";
			return false;
		}
		if (!doc.pbl_bln_StartTransaction()) {
			m_pvt_str_Errors = "Transaction Could Not be Started";
			return false;
		}
		boolean ok;
		if ("Approve".equals(actionName))
			ok = pbl_bln_ApproveNameOwnership(doc);
		else if ("Reject".equals(actionName))
			ok = pbl_bln_rejectNameOwnership(doc);
		else
			ok = pbl_bln_AllowEditNameOwnership(doc);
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
				m_pvt_str_Errors = actionName + " failed, nothing was changed. Details are in the server log.";
		}
		return ok;
	}

	/** reads DOCID and the parent id of the buttons row; null = error set */
	private int[] buttons(pbl_cls_NameOwnershipDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_ownership_buttons")) {
			m_pvt_str_Errors = "Buttons Record Not Found !";
			return null;
		}
		int docId = 0, parentId = 0;
		try {
			docId = Integer.parseInt(d.pbl_str_getData("cu_ownership_buttons", "DOCID"));
			parentId = Integer.parseInt(d.pbl_str_getData("cu_ownership_buttons", "cu_namecontacts_detail_id"));
		} catch (Exception ex) {
			// Compiere: parsing exception, the id stays 0
		}
		if (0 == docId) {
			m_pvt_str_Errors = "Document ID Not Found !";
			return null;
		}
		return new int[] { docId, parentId };
	}

	/** was pbl_bln_ApproveNameOwnership(doc) (line 257) */
	public boolean pbl_bln_ApproveNameOwnership(pbl_cls_NameOwnershipDocument d) {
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
		boolean ok = d.pbl_bln_ApproveNameOwnership(ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromNameOwnership(ids[1]);
		return ok;
	}

	/** was pbl_bln_AllowEditNameOwnership(doc) (line 319) */
	public boolean pbl_bln_AllowEditNameOwnership(pbl_cls_NameOwnershipDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_AllowEditCUFromDOCID(d, ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromNameOwnership(ids[1]);
		return ok;
	}

	/** was pbl_bln_rejectNameOwnership(doc) (line 354) */
	public boolean pbl_bln_rejectNameOwnership(pbl_cls_NameOwnershipDocument d) {
		int[] ids = buttons(d);
		if (ids == null)
			return false;
		boolean ok = pbl_cls_CustomerUpdatesDocument.pbl_stc_bln_RejectCUFromDOCID(d, ids[0]);
		if (ok)
			ok = d.pbl_bln_DelFromNameOwnership(ids[1]);
		return ok;
	}

	// ---------------------------------------------------------------- panel button 1000298 (pbl_cls_CUPanelFilter)

	/**
	 * was pbl_cls_CUPanelFilter doIt branch 1000298 + pvt_bln_OpenNameOwnership: fill window 1000355 for the customer of the panel and
	 * open it. Called by CUPanelFilter with the CU_PANEL_FILTER_ID; returns "" (the window is opened).
	 */
	public static String openNameOwnership(int filterId) {
		try {
			int custId = DB.getSQLValue(null, "Select CUSTOMERID from cu_panel_detail where CU_PANEL_FILTER_ID = ?", filterId);
			// Check # 1: another Customer Updates transaction of this customer is in the queue (current billing cycle)
			int inQueue = DB.getSQLValue(null, "SELECT COUNT(*) FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (9,10,11,12,13,78,129,135,139) " + " AND doc_docs_id_ref in (18,7 ,59) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND UCUST_ID = ?", custId);
			if (inQueue > 0)
				throw new AdempiereException(ERROR_2188);
			// Check # 2: a Change of Name (Ownership) of this customer is already in process in this billing cycle
			int count = DB.getSQLValue(null, "SELECT count(UCUST_ID) FROM tbl_doc_index "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
					+ " doc_doct_id_ref = 11 and " + " DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
					+ " doc_docs_id_ref in (18,7,59) " + " AND UCUST_ID = ?", custId);
			if (count != 0)
				throw new AdempiereException("The Customer is Already in Process"); // Compiere: JOptionPane
			if (custId <= 0) // Compiere: only a log line, the window was not opened
				throw new AdempiereException("Invalid Customer ID in Customer Details. Press Details first.");

			pbl_cls_NameOwnershipDocument doc = new pbl_cls_NameOwnershipDocument();
			boolean ok = doc.pbl_bln_StartTransaction();
			if (ok)
				ok = doc.pbl_bln_CopyNameOwnershipFromCustID(custId);
			if (ok)
				ok = doc.pbl_bln_CommitTransaction();
			else
				doc.pbl_bln_RollbackTransaction();
			if (!ok)
				throw new AdempiereException("Unable to load data");
			// Compiere: "StartWindowFromProcess: 1000355" + pi.setWindowRecID
			BillInstalmentWindow.open(WINDOW_EDIT, pbl_cls_NameOwnershipDocument.T_DETAIL, "CU_NAMECONTACTS_DETAIL_ID", doc.m_int_recID);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	// ---------------------------------------------------------------- button 1002431 ADD_BANKGRUANTEENAME (pbl_cls_CUPanelFilter)

	/**
	 * was pbl_cls_CUPanelFilter doIt branch 1002431 + pvt_bln_AddBankgruantee_name_ownership (line 835): adds an empty CU_BG row (id from
	 * the Oracle sequence IND_CU_BG_ID, application letter of the correction row) to the window, at most two new and two existing bank
	 * guarantees. Called by CUPanelFilter with its ProcessInfo (Record_ID = CU_CAPITALCOST_ID, mapped to the CU_NAMECONTACTS_DETAIL_ID).
	 * Kept as in Compiere: the insert runs on its own (auto commit); an empty APPNO goes in as the text 'null', which does not fit
	 * CU_BG.APPNO (1 character), so the insert fails with "Problem in Adding Bank gurantee".
	 */
	public static String addBankGuaranteeNameOwnership(ProcessInfo pi) {
		int recID = detailId(pi.getTable_ID(), pi.getRecord_ID(), pbl_cls_NameOwnershipDocument.T_CAPITALCOST, "CU_CAPITALCOST_ID");
		int int_count = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery(" select count(*) from CU_BG   where NVL(BG_EXIST,0) = 0 and CU_NAMECONTACTS_DETAIL_ID = " + recID);
		String str_APPNO = executeQuery(" select APPNO from cu_namecontacts_correction where CU_NAMECONTACTS_DETAIL_ID = " + recID, 1);
		int int_count1 = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery(" select count(*) from CU_BG   where NVL(BG_EXIST,0) <> 0 and CU_NAMECONTACTS_DETAIL_ID = " + recID);
		if (int_count >= 2)
			throw new AdempiereException(" System allow only two Bank gurantee at a time ");
		if (int_count1 >= 2)
			throw new AdempiereException(" System only allow two bank gurantee  ");
		String str_BGQuery = "Insert into CU_BG (" + "CU_BG_ID," + "CU_NAMECONTACTS_DETAIL_ID," + "APPNO," + "AD_CLIENT_ID," + "AD_ORG_ID,"
				+ "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY ) values(" + "IND_CU_BG_ID.NEXTVAL ," + recID + ","
				+ pbl_cls_NameOwnershipDocument.text(str_APPNO) + "," + "0,0,'Y',sysdate,sysdate,0,0)";
		if (DB.executeUpdate(str_BGQuery, (String) null) < 0) {
			s_log.warning("Add bank guarantee failed: " + str_BGQuery);
			throw new AdempiereException(" Problem in Adding Bank gurantee ");
		}
		ProcessWindowRefresh.refreshAllTabs(pi); // Compiere: pi.refreshWindow(5)
		return " Ready for Bank Gurantee ";
	}

	/** Record_ID of a button -&gt; CU_NAMECONTACTS_DETAIL_ID (see CUNameContactsStateManager.detailId) */
	private static int detailId(int tableId, int recId, String table, String key) {
		return CUNameContactsStateManager.detailId(tableId, recId, table, key);
	}
}
