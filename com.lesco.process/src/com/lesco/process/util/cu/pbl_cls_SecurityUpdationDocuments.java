package com.lesco.process.util.cu;

import java.util.ArrayList;
import java.util.Map;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_SecurityUpdationDocuments</code> (Compiere.jar, decompiled): Customer Security
 * Update. Used by the panel button "Update Security" (window 1001149, AD_Process 1002623) and by the approve of the Customer Security
 * Update Queue (window 1001153, AD_Process 1002629).
 * <p>
 * Record IDs: Compiere's DB.getNextID(ctx, "&lt;TABLE&gt;", null) is the Oracle sequence &lt;TABLE&gt;_SEQ (as for the other CU windows);
 * the same sequences are used through CsSequence. The document itself (TBL_DOC_INDEX etc.) is created by the DB function
 * FNC_SUBMIT_SECURITY_UPDATE (Submit, Pbl_cls_SecurityUpdate_StateManager).
 */
public class pbl_cls_SecurityUpdationDocuments extends pbl_cls_Document {

	/** window 1001151 "Security Update" */
	public static final int WINDOW_SECURITY_UPDATE = 1001151;
	public static final String T_DETAIL = "cu_namecontacts_detail";
	public static final String T_BUTTONS = "SECURITY_UPDATE_BUTTONS";
	/** was DB.getNextID(ctx, "SECURITY_UPDATE_BUTTONS") */
	public static final String SEQ_BUTTONS = "SECURITY_UPDATE_BUTTONS_SEQ";

	public int m_int_recID = 0;
	public int m_int_UserID = -1;
	public String AproveError = "";

	public pbl_cls_SecurityUpdationDocuments(int user_id) {
		this.m_int_UserID = user_id;
	}

	public pbl_cls_SecurityUpdationDocuments() {
	}

	/**
	 * was pbl_bln_CopyToSecurityUpdateFromWCustID: new CU_NAMECONTACTS_DETAIL id, customer details + meters (PARENT_TAB loader) and the
	 * SECURITY_UPDATE_BUTTONS row (SUBMIT_B 'Y', STATUS 0). Runs in the transaction of this document.
	 */
	public boolean pbl_bln_CopyToSecurityUpdateFromWCustID(int p_int_CustID) {
		// Compiere read CUST_CONSUMERNO / CUST_B_ID_REF / CUST_OU_ID_REF here but did not use them
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select tbl_md_customers.* from tbl_md_customers where cust_id=" + p_int_CustID);
		if (c == null)
			System.out.println("GetData-- customer " + p_int_CustID + " No Rows"); // Compiere: printed and went on
		int int_NAME_CONTACTS_DETAIL_ID = this.m_int_recID = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!this.pbl_bln_DelFrom(int_NAME_CONTACTS_DETAIL_ID))
			return false;
		ArrayList<String> al_CustDetails;
		try {
			al_CustDetails = Cp52CustomerDetails.loadCustomerDetails(p_int_CustID, int_NAME_CONTACTS_DETAIL_ID);
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}
		int SECURITY_UPDATE_BUTTONS_ID = CsSequence.nextId(SEQ_BUTTONS);
		// Compiere: "INSERT INTO LESCOPROD.SECURITY_UPDATE_BUTTONS" - schema prefix removed (the local schema has another name)
		String str_query2 = "INSERT INTO SECURITY_UPDATE_BUTTONS ( \n   SECURITY_UPDATE_BUTTONS_ID, \n   CU_NAMECONTACTS_DETAIL_ID, \n   SUB_DOC_ID_REF, \n"
				+ "   CUSTID, \n   SUBMIT_B, \n   STATUS, CREATED  , UPDATED  , ISACTIVE , AD_CLIENT_ID , AD_ORG_ID  , CREATEDBY  , UPDATEDBY  \n"
				+ "   ) VALUES (  \n " + SECURITY_UPDATE_BUTTONS_ID + ",\n" + int_NAME_CONTACTS_DETAIL_ID + " , \n   0, \n  " + p_int_CustID
				+ " , 'Y' ,0,  \n  SYSDATE , SYSDATE , 'Y' ,0 ,0 ,0 ,0   \n )  \n ";
		boolean bln_IsInserted = true;
		if (al_CustDetails != null)
			for (int i = 0; i < al_CustDetails.size(); ++i)
				if (bln_IsInserted)
					bln_IsInserted = super.pbl_bln_AddToTransaction(al_CustDetails.get(i));
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_query2);
		return bln_IsInserted;
	}

	/** was pbl_bln_DelFrom */
	public boolean pbl_bln_DelFrom(int p_int_NameContacts_id) {
		boolean bln_IsDeleted = super.pbl_bln_AddToTransaction("delete from cu_namecontacts_detail where cu_namecontacts_detail_id=" + p_int_NameContacts_id);
		if (bln_IsDeleted)
			bln_IsDeleted = super.pbl_bln_AddToTransaction("delete from SECURITY_UPDATE_BUTTONS where cu_namecontacts_detail_id=" + p_int_NameContacts_id);
		return bln_IsDeleted;
	}

	/**
	 * was pbl_bln_ApproveMiscUpdates_forSecurityUPdation: CUST_TOTALSECURITY += the entered security, the installment row (when the
	 * document has a TBL_BILLINSTALLMENT row of type 13), TBL_DOC_INDEX Approved + posted, history. Runs in the transaction of this
	 * document (started by the caller).
	 */
	public boolean pbl_bln_ApproveMiscUpdates_forSecurityUPdation(int p_int_Doc_ID) {
		if (p_int_Doc_ID == 0) {
			System.out.println("Document ID is ZERO (Invalid)...........");
			return false;
		}
		int int_Approved_Status_ID = 10;
		int int_Approve_Action_ID = 10;
		int int_ou_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", p_int_Doc_ID);
		int int_CurrrentVersion = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);
		super.pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + p_int_Doc_ID + " AND ucust_version=" + int_CurrrentVersion);
		super.pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + p_int_Doc_ID + " AND upi_version=" + int_CurrrentVersion);
		super.pbl_bln_addNewTable("tbl_connectioninfo", "select TBL_CONNECTIONINFO.*,to_char(UCI_STRN_NO) UCI_STRN_NO_STR from tbl_connectioninfo where uci_doc_id_ref="
				+ p_int_Doc_ID + " AND uci_version=" + int_CurrrentVersion);
		super.pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where umi_doc_id_ref=" + p_int_Doc_ID + " AND umi_version=" + int_CurrrentVersion);
		super.pbl_bln_addNewTable("tbl_miscinfo_old", "select * from tbl_miscinfo where umi_doc_id_ref=" + p_int_Doc_ID + " AND umi_version=0");
		boolean bln_IsAdded = super.pbl_bln_addNewTable("tbl_security", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_Doc_ID
				+ " and UBI_INSTALLMENTTYPE=13 and UBI_VERSION=" + int_CurrrentVersion);
		if (!bln_IsAdded) {
			System.out.println("****************** Error : One of Form_DB Tables is Not Added in Document!");
			return false;
		}
		bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_customer");
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_personalinfo");
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_connectioninfo");
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_miscinfo");
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_miscinfo_old");
		if (!bln_IsAdded) {
			System.out.println("****Error: Records Not Available for given Document in Form level DB!");
			return false;
		}
		String str_Cust_ID = super.pbl_str_getData("tbl_customer", "ucust_id");
		bln_IsAdded = super.pbl_bln_addNewTable("tbl_md_customers", "select * from TBL_MD_CUSTOMERS where CUST_ID=" + str_Cust_ID);
		if (!bln_IsAdded) {
			System.out.println("*****Error: Customer Master Record Not found");
			return false;
		}
		String str_ApproveQuery1 = "update tbl_md_customers set CUST_TOTALSECURITY= CUST_TOTALSECURITY + "
				+ this.pvt_MakeQueryValue(super.pbl_str_getData("tbl_miscinfo", "umi_totalsecurity")) + " WHERE CUST_ID=" + str_Cust_ID;
		String str_customerInstallment1 = "";
		if (super.pbl_bln_isNextRowAvailable("tbl_security")) {
			String n = super.pbl_str_getData("tbl_security", "UBI_NOOFINSTALLMENT");
			String a = super.pbl_str_getData("tbl_security", "UBI_AMOUNTPERINSTALLMENTS");
			str_customerInstallment1 = "insert into tbl_md_customerinstallments(CI_CUST_ID_REF,CI_INSTALLMENTTYPE,CI_TOTALINSTALLMENTS,CI_REMAININGINSTALLMENTS,"
					+ "CI_INSTALLMENTMONTH,CI_INSTALLMENT_TOT_AMT,CI_INSTALLMENT_REM_AMT,CI_INSTALLMENT_BAL_AMT) values(" + str_Cust_ID + ",13," + n + "," + n
					+ ",to_date('" + super.pbl_str_getData("tbl_security", "UBI_PAYMENTDATE") + "','YYYY-MM-DD'),(" + n + ") * (" + a + "),(" + n + ") * (" + a
					+ "),0)";
		}
		String str_ApproveQuery2 = "Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + int_Approved_Status_ID + ",doc_usr_id_ref= " + this.m_int_UserID
				+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , DOC_ISPOSTED=1 WHERE DOC_ID=" + p_int_Doc_ID;
		String str_ApproveQuery3 = "insert into TBL_DOC_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,"
				+ "DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + ",sysdate," + this.m_int_UserID + "," + int_ou_id + "," + int_CurrrentVersion
				+ ",'Misc Updates For security updation Approved'," + int_Approved_Status_ID + "," + int_Approve_Action_ID + ")";
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_ApproveQuery1);
		if (bln_IsAdded && !str_customerInstallment1.equals(""))
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_customerInstallment1);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_ApproveQuery2);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_ApproveQuery3);
		return bln_IsAdded;
	}

	private String pvt_MakeQueryValue(String p_str_Val) {
		return p_str_Val != null && !p_str_Val.trim().equals("") ? "'" + p_str_Val + "'" : "null";
	}
}
