package com.lesco.process.util.cu;

import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentApprove;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_EdGovDocument</code> (E:\lesco, 1683 lines), document type 129 "Change of ED &amp;
 * Govt. Dept", window 1000825 (tabs CU_NAMECONTACTS_DETAIL, CU_CHNGED_CORRECT, CU_CHNGED_BUTTONS). Same SQL as Compiere; it extends the
 * ported pbl_cls_Document, so all statements of one button run in one transaction.
 * <ul>
 * <li>pbl_bln_CopyEdGovFromCustID (line 60): panel button 1001639, fills the window (customer details, the master electricity duty /
 * government department code, buttons)</li>
 * <li>pbl_bln_InsertEdGovData (line 230): Submit; a fresh document (TBL_DOC_INDEX, TBL_CUSTOMER / CONNECTIONINFO / MISCINFO /
 * PERSONALINFO version 1 = new values and version 0 = master, TBL_DOC_ENTITIES, TBL_DOC_HISTORY) or the re-submit of the customer's
 * Editing Allowed document (next version)</li>
 * <li>pbl_bln_ApproveEdGov (line 1189): status Approved, DOC_ISPOSTED = 0 (TBL_MD_CUSTOMERS is changed by the month end posting, not
 * here)</li>
 * <li>pbl_bln_DelFromEdGov (line 1606)</li>
 * </ul>
 * Not ported: pbl_bln_ApproveEdGovByCuQueue (line 1396) and pbl_bln_ApproveEdGovByCuQueue_Post (line 1484, the month end posting into
 * TBL_MD_CUSTOMERS): nothing in E:\lesco calls them (the Customer Updates Queue calls pbl_bln_ApproveEdGov).
 * <p>
 * Kept as in Compiere: the re-submit writes UCI_CABLEOPERATOR = 1 always (Compiere compared a String with the char 'N', never equal);
 * the electricity duty / department code of the window are written as they are (numbers, not quoted; empty = NULL); a fresh document
 * is only made when the customer has no Editing Allowed type 129 document (any billing cycle), otherwise Submit fails without a text.
 * Intended differences: ' in text values is doubled (pvt_MakeQueryValue); UCUST_OLD_REFNO empty = NULL (Compiere wrote the text
 * 'null'). Record IDs: Compiere DB.getNextID(ctx, "&lt;TABLE&gt;") = Oracle sequence &lt;TABLE&gt;_SEQ through CsSequence.
 */
public class pbl_cls_EdGovDocument extends pbl_cls_Document {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_EdGovDocument.class);

	public static final String T_DETAIL = "cu_namecontacts_detail";
	public static final String T_CORRECT = "CU_CHNGED_CORRECT";
	public static final String T_BUTTONS = "CU_CHNGED_BUTTONS";
	/** was DB.getNextID(ctx, "Cu_ChngEd_Correct") */
	public static final String SEQ_CORRECT = "CU_CHNGED_CORRECT_SEQ";
	/** was DB.getNextID(ctx, "Cu_ChngEd_Buttons") */
	public static final String SEQ_BUTTONS = "CU_CHNGED_BUTTONS_SEQ";
	public static final int DOCT_ED_GOV = 129;

	public int m_int_recID = 0;
	public int m_int_UserID = -1;
	public String AproveError = "";

	public pbl_cls_EdGovDocument(int user_id) {
		m_int_UserID = user_id;
	}

	public pbl_cls_EdGovDocument() {
	}

	private String md(String col) {
		return super.pbl_str_getData("tbl_md_customers", col);
	}

	private String cor(String col) {
		return super.pbl_str_getData("CU_CHNGED_CORRECT", col);
	}

	// ---------------------------------------------------------------- Panel button: fill the window

	/**
	 * was pbl_bln_CopyEdGovFromCustID. Compiere read the master row into variables of which only the electricity duty and the department
	 * code are used; an empty connection date failed (rs.getDate(..).toString() threw). No row: Compiere went on with empty values and
	 * the insert failed.
	 */
	public boolean pbl_bln_CopyEdGovFromCustID(int p_int_CustID) {
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from tbl_md_customers where cust_id = " + p_int_CustID);
		String str_GOVTDEPARTMENTCODE = "";
		String str_ELECTRICITYDUTY = "";
		if (c != null) {
			if (c.get("CUST_DATEOFCONNECTION") == null)
				return false;
			str_GOVTDEPARTMENTCODE = s(c.get("CUST_GDC_ID_REF"));
			str_ELECTRICITYDUTY = s(c.get("CUST_ELECTRICITYDUTY"));
		} else {
			log.warning("select * from tbl_md_customers where cust_id = " + p_int_CustID + ": No Rows");
		}

		int int_NAME_CONTACTS_DETAIL_ID = m_int_recID = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!pbl_bln_DelFromEdGov(int_NAME_CONTACTS_DETAIL_ID))
			return false;
		ArrayList<String> al_CustDetails = customerDetails(p_int_CustID, int_NAME_CONTACTS_DETAIL_ID);

		String insertQuery1 = "insert into Cu_ChngEd_Correct (AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED,"
				+ "CREATEDBY," + "UPDATEDBY, " + "CU_CHNGED_CORRECT_ID," + "CU_NAMECONTACTS_DETAIL_ID, " + "ELECTRICITYDUTY,"
				+ "GOVTDEPARTMENTCODE,FLAG) " + "values(0, 0, 'Y', sysdate, sysdate, 0, 0," + CsSequence.nextId(SEQ_CORRECT) + ", "
				+ int_NAME_CONTACTS_DETAIL_ID + "," + str_ELECTRICITYDUTY + "," + str_GOVTDEPARTMENTCODE + ",'Y')";
		String insertQuery2 = "insert into Cu_ChngEd_Buttons ( CU_NAMECONTACTS_DETAIL_ID, CU_CHNGED_BUTTONS_ID, " + "SUBMIT, APPROVE, REJECT, "
				+ "ALLOWEDIT, CREATED, UPDATED, " + "ISACTIVE, AD_CLIENT_ID, AD_ORG_ID, " + "CREATEDBY, UPDATEDBY)" + "values("
				+ int_NAME_CONTACTS_DETAIL_ID + ", " + CsSequence.nextId(SEQ_BUTTONS) + ", 'Y', 'N', 'N', 'N', sysdate, sysdate, 'Y',"
				+ "0, 0, 0, 0)";

		boolean bln_IsInserted = true;
		if (al_CustDetails != null) {
			for (String sql : al_CustDetails) {
				if (bln_IsInserted)
					bln_IsInserted = super.pbl_bln_AddToTransaction(sql);
			}
		}
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(insertQuery1);
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(insertQuery2);
		return bln_IsInserted;
	}

	/** was new pbl_cls_CustomerDetailsLoader().pbl_bln_LoadCustomerDetails(custId, detailId, PARENT_TAB); null = nothing to insert */
	static ArrayList<String> customerDetails(int custId, int detailId) {
		try {
			return Cp52CustomerDetails.loadCustomerDetails(custId, detailId);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + custId, e);
			return null;
		}
	}

	// ---------------------------------------------------------------- Submit

	/**
	 * was pbl_bln_InsertEdGovData. Needs the tables tbl_md_customers and CU_CHNGED_CORRECT (positioned on their row). An Editing Allowed
	 * type 129 document of the customer (any billing cycle) gets the next version, else a new document is made.
	 */
	public boolean pbl_bln_InsertEdGovData() {
		int int_DocID = 0;
		int int_Version = 1;
		int int_NC_DocT_ID = DOCT_ED_GOV;
		int int_Submitted_DocS_ID = 18;
		int int_EA_DocS_ID = 7;
		int int_Submit_Action_ID = 11;
		int int_Curr_DOC_ID = 0;
		int int_Curr_DOCS_ID = 0;

		// Check # 5: Editing Allowed document of this customer
		Map<String, Object> ea = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT doc_id, doc_docs_id_ref FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
				+ "doc_doct_id_ref = 129 and " + " doc_docs_id_ref in (7) " + " AND UCUST_ID = " + md("cust_id"));
		if (ea != null) {
			try {
				String str_DOCID = s(ea.get("DOC_ID"));
				String str_DOC_STATUS = s(ea.get("DOC_DOCS_ID_REF"));
				if (null != str_DOCID && !(str_DOCID.trim().equals("")))
					int_Curr_DOC_ID = Integer.parseInt(str_DOCID);
				if (null != str_DOC_STATUS && !(str_DOC_STATUS.trim().equals("")))
					int_Curr_DOCS_ID = Integer.parseInt(str_DOC_STATUS);
			} catch (Exception exp) {
				log.log(Level.WARNING, "Editing Allowed document", exp);
			}
		}

		ArrayList<String> sql = new ArrayList<>();
		if (int_Curr_DOC_ID > 0 && int_Curr_DOCS_ID == int_EA_DocS_ID) {
			// ---------------- re-submit of the Editing Allowed document: next version
			int_Version = 1 + pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CURRENTVERSION", "doc_id", int_Curr_DOC_ID);
			int_DocID = int_Curr_DOC_ID;
			sql.add("Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Submitted_DocS_ID + "," + "doc_usr_id_ref= " + m_int_UserID + ","
					+ "DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_CURRENTVERSION=" + int_Version + " WHERE DOC_ID=" + int_DocID);
			sql.add("Insert into tbl_customer (" + "UCUST_DOC_ID_REF," + "UCUST_ID," + "UCUST_VERSION," + "UCUST_CONNECTIONTYPE_REF,"
					+ "UCUST_ISCORPORATE," + "UCUST_ISGSTEXEMPTED," + "UCUST_CORPORATE_ID," + "UCUST_ISWAPDAEMPLOYEE," + "UCUST_RURALURBAN,"
					+ "UCUST_STATUS, UCUST_B_ID_REF, UCUST_OU_ID_REF, UCUST_CONSUMERNO ," + "UCUST_OLD_REFNO " + ") Values(" + int_DocID + ","
					+ md("cust_id") + "," + int_Version + "," + md("CUST_CONNECTIONTYPE") + "," + md("CUST_ISCORPORATE") + ","
					+ md("CUST_ISGSTEXEMPTED") + "," + md("CUST_CORPORATEID") + "," + md("CUST_ISWAPDAEMPLOYEE") + "," + md("CUST_RURALURBAN") + ","
					+ md("CUST_STATUS") + "," + md("CUST_B_ID_REF") + "," + md("CUST_OU_ID_REF") + "," + md("CUST_CONSUMERNO") + ", "
					+ q(md("CUST_OLD_REFNO")) + " " + ")");
			// kept as in Compiere: pvt_MakeQueryValue(..).equals('N') is never true, so UCI_CABLEOPERATOR is always 1
			sql.add(connectionInfo(int_DocID, int_Version, cor("ELECTRICITYDUTY"), "1"));
			sql.add(miscInfo(int_DocID, int_Version, cor("GOVTDEPARTMENTCODE")));
			sql.add(personalInfo(int_DocID, int_Version));
			sql.add(history(int_DocID, int_Version, int_Submitted_DocS_ID, int_Submit_Action_ID));
		} else if (int_Curr_DOC_ID == 0 && int_Curr_DOCS_ID == 0) {
			// ---------------- newly submitted
			int_DocID = super.pbl_int_getNextDocID();
			sql.add("Insert into TBL_DOC_INDEX (" + "DOC_ID," + "DOC_DOCT_ID_REF," + "DOC_DOCS_ID_REF," + "DOC_OU_ID_REF," + "DOC_EXECUTIONDATE,"
					+ "DOC_USR_ID_REF," + "DOC_BILLCYC_ID_REF," + "DOC_CURRENTVERSION," + "DOC_LASTACTION_TIMESTAMP, " + "DOC_ISPOSTED) VALUES ("
					+ int_DocID + "," + int_NC_DocT_ID + "," + int_Submitted_DocS_ID + "," + md("cust_ou_id_ref") + "," + "sysdate," + m_int_UserID
					+ "," + "(SELECT BILLCYC_ID FROM tbl_md_billingcycles WHERE BILLCYC_ISCURRENT = 1)," + int_Version + "," + "systimestamp,"
					+ "0)");
			sql.add(customer(int_DocID, String.valueOf(int_Version)));
			sql.add(customer(int_DocID, "0")); // master data (version 0)
			sql.add(connectionInfo(int_DocID, int_Version, cor("ELECTRICITYDUTY"), "0"));
			sql.add(connectionInfo(int_DocID, 0, md("CUST_ELECTRICITYDUTY"), "0"));
			sql.add(miscInfo(int_DocID, int_Version, cor("GOVTDEPARTMENTCODE")));
			sql.add(miscInfo(int_DocID, 0, md("CUST_GDC_ID_REF")));
			sql.add(personalInfo(int_DocID, int_Version));
			sql.add(personalInfo(int_DocID, 0));
			sql.add("Insert into TBL_DOC_ENTITIES (" + "DOCE_DOC_ID_REF," + "DOCE_CUST_ID_REF," + "DOCE_DEF_ID_REF," + "DOCE_B_ID_REF,"
					+ "DOCE_OU_ID_REF," + "DOCE_CONSUMERNO," + "DOCE_F_ID_REF) VALUES (" + int_DocID + "," + md("cust_id") + "," + "0,"
					+ md("cust_b_id_ref") + "," + md("cust_ou_id_ref") + "," + md("cust_consumerno") + "," + md("cust_f_id_ref") + " )");
			sql.add(history(int_DocID, int_Version, int_Submitted_DocS_ID, int_Submit_Action_ID));
		} else {
			log.warning("Error: Unknown Doc_ID / Status " + int_Curr_DOC_ID + " / " + int_Curr_DOCS_ID);
			return false;
		}
		boolean bln_IsExecuted = true;
		for (String s : sql) {
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(s);
		}
		return bln_IsExecuted;
	}

	/** tbl_customer row of a new document (version 1 / 0) */
	private String customer(int docId, String version) {
		return "Insert into tbl_customer (" + "UCUST_DOC_ID_REF," + "UCUST_ID," + "UCUST_B_ID_REF," + "UCUST_OU_ID_REF," + "UCUST_CONSUMERNO,"
				+ "UCUST_VERSION," + "UCUST_CONNECTIONTYPE_REF," + "UCUST_ISCORPORATE," + "UCUST_ISGSTEXEMPTED," + "UCUST_CORPORATE_ID,"
				+ "UCUST_ISWAPDAEMPLOYEE," + "UCUST_RURALURBAN," + "UCUST_STATUS," + "UCUST_OLD_REFNO" + ") Values(" + docId + "," + md("cust_id")
				+ "," + md("cust_b_id_ref") + "," + md("cust_ou_id_ref") + "," + md("cust_consumerno") + "," + version + ","
				+ md("CUST_CONNECTIONTYPE") + "," + md("CUST_ISCORPORATE") + "," + md("CUST_ISGSTEXEMPTED") + "," + md("CUST_CORPORATEID") + ","
				+ md("CUST_ISWAPDAEMPLOYEE") + "," + md("CUST_RURALURBAN") + "," + md("CUST_STATUS") + ", " + q(md("CUST_OLD_REFNO")) + " " + ")";
	}

	/** tbl_ConnectionInfo row; the electricity duty is written as it is (a number or NULL) */
	private String connectionInfo(int docId, int version, String electricityDuty, String cableOperator) {
		return "Insert into tbl_ConnectionInfo ( " + "UCI_DOC_ID_REF," + "UCI_CUST_ID_REF," + "UCI_F_ID_REF," + "UCI_DT_ID_REF," + "UCI_VERSION,"
				+ "UCI_TRF_ID_REF," + "UCI_LOAD," + "UCI_SUPPLYPOINTS," + "UCI_SEASONALCODE_REF," + "UCI_INCOMETAXCODE_REF,"
				+ "UCI_ELECTRICITYDUTY," + "UCI_ISSTREETLIGHT," + "UCI_DATEOFCONNECTION," + "UCI_SEASONALAGE," + "UCI_CABLEOPERATOR"
				+ ") Values(" + docId + "," + md("cust_id") + "," + md("CUST_F_ID_REF") + "," + md("CUST_DT_ID_REF") + "," + version + ","
				+ md("CUST_TRF_ID_REF") + "," + md("CUST_LOAD") + "," + md("CUST_SUPPLYPOINTS") + "," + md("CUST_SEASONALCODE") + ","
				+ md("CUST_INCOMETAXCODE") + "," + electricityDuty + "," + md("CUST_ISSTREETLIGHT") + "," + "to_Date('"
				+ md("CUST_DATEOFCONNECTION") + "','YYYY-MM-DD')," + md("CUST_SEASONANAGE") + "," + cableOperator + ")";
	}

	/** tbl_miscinfo row; the department code is written as it is (a number or NULL) */
	private String miscInfo(int docId, int version, String gdc) {
		return "Insert into tbl_miscinfo (" + "UMI_DOC_ID_REF," + "UMI_CUST_ID_REF," + "UMI_METERRENT," + "UMI_SERVICERENT,"
				+ "UMI_TOTALOTHERCHARGES," + "UMI_TOTALSECURITY," + "UMI_TOTALCAPITALCOST," + "UMI_VERSION," + "UMI_PRESENTOCCUPANT,"
				+ "UMI_SCC_ID_REF," + "UMI_GDC_ID_REF," + "UMI_CTA_ID_REF," + "UMI_NOOFTVSETS," + "UMI_NOOFACS," + "UMI_FATAPATACODE"
				+ ") Values(" + docId + "," + md("cust_id") + "," + q(md("CUST_METERRENT")) + "," + q(md("CUST_SERVICERENT")) + ","
				+ q(md("CUST_TOTALOTHERCHARGES")) + "," + q(md("CUST_TOTALSECURITY")) + "," + q(md("CUST_TOTALCAPITALCOST")) + "," + version
				+ "," + q(md("CUST_PRESENTOCCUPANT")) + "," + md("CUST_SCC_ID_REF") + "," + gdc + "," + md("CUST_CTA_ID_REF") + ","
				+ md("CUST_NOOFTVSETS") + "," + md("CUST_NOOFACS") + "," + md("CUST_FATAPATACODE") + "" + ")";
	}

	private String personalInfo(int docId, int version) {
		return "Insert into tbl_personalinfo (" + "UPI_DOC_ID_REF," + "UPI_CUST_ID_REF," + "UPI_NAME," + "UPI_RELATIONTYPE_REF,"
				+ "UPI_RELATIONNAME," + "UPI_PHONE," + "UPI_FAX," + "UPI_CELL," + "UPI_EMAIL," + "UPI_NIC," + "UPI_GST," + "UPI_NTN,"
				+ "UPI_VERSION," + "UPI_ADDRESS1," + "UPI_ADDRESS2," + "UPI_CTY_ID_REF," + "UPI_AREA_AB_ID_REF," + "UPI_BLOCK_AB_ID_REF,"
				+ "UPI_NEIGHBOURREFNO," + "UPI_APPLICATIONDATE," + "UPI_APPLICATIONNO" + ") Values(" + docId + "," + md("cust_id") + ","
				+ q(md("CUST_NAME")) + "," + md("CUST_RELATIONTYPE") + "," + q(md("CUST_RELATIONNAME")) + "," + q(md("CUST_PHONE")) + ","
				+ q(md("CUST_FAX")) + "," + q(md("CUST_CELL")) + "," + q(md("CUST_EMAIL")) + "," + q(md("CUST_NIC")) + "," + q(md("CUST_GST"))
				+ "," + q(md("CUST_NTN")) + "," + version + "," + q(md("CUST_ADDRESS1")) + "," + q(md("CUST_ADDRESS2")) + ","
				+ q(md("CUST_CTY_ID_REF")) + "," + q(md("CUST_AREA_REF")) + "," + q(md("CUST_BLOCK_REF")) + ","
				+ q(md("CUST_NEIGHBOURREFERENCENO")) + "," + "to_Date(" + q(md("CUST_APPLICATIONDATE")) + ",'YYYY-MM-DD'),"
				+ q(md("CUST_APPLICATIONNO")) + ")";
	}

	private String history(int docId, int version, int status, int action) {
		return "Insert into TBL_DOC_HISTORY (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF," + "DOCH_OU_ID_REF," + "DOCH_VERSION,"
				+ "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) VALUES (" + docId + "," + "sysdate," + "" + m_int_UserID + ","
				+ md("cust_ou_id_ref") + "," + version + "," + "'Change of ED & Gov Code'," + status + "," + action + ")";
	}

	// ---------------------------------------------------------------- Approve

	/** was pbl_bln_ApproveEdGov: Approved (10), not posted (DOC_ISPOSTED = 0; the master data changes at month end) */
	public boolean pbl_bln_ApproveEdGov(int p_int_Doc_ID) {
		if (0 == p_int_Doc_ID)
			return false; // Document ID is ZERO
		if (BillInstalmentApprove.isLocked(p_int_Doc_ID)) {
			AproveError = "The transaction(s) cannot be approved at this time because Billing and Updation is under process for customer(s) "
					+ "involved in the transaction(s). Please try after some time.";
			return false;
		}
		int int_Approved_Status_ID = 10;
		int int_Approve_Action_ID = 10;
		int int_ou_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", p_int_Doc_ID);
		int int_CurrrentVersion = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);
		pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_usr_ID_REF", "doc_id", p_int_Doc_ID); // read, not used

		String str_Update1 = "Update TBL_DOC_INDEX set " + "DOC_DOCS_ID_REF = " + int_Approved_Status_ID + "," + "doc_usr_id_ref= " + m_int_UserID
				+ "," + "DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_ISPOSTED = 0" + " WHERE DOC_ID = " + p_int_Doc_ID;
		String str_Update2 = "insert into TBL_DOC_history (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF," + "DOCH_OU_ID_REF,"
				+ "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + "," + "sysdate ,"
				+ m_int_UserID + "," + int_ou_id + "," + int_CurrrentVersion + "," + "'Change of ED & GOV Approved'," + int_Approved_Status_ID
				+ "," + int_Approve_Action_ID + ")";
		boolean bln_IsAdded = super.pbl_bln_AddToTransaction(str_Update1);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Update2);
		return bln_IsAdded;
	}

	// ---------------------------------------------------------------- Delete

	/** was pbl_bln_DelFromEdGov: the window rows of one id */
	public boolean pbl_bln_DelFromEdGov(int p_int_NameContacts_id) {
		return pbl_bln_DelFromEdGov(this, p_int_NameContacts_id);
	}

	/** the same on another document's transaction (was pbl_cls_CU_ViewDetails.pbl_bln_DelFromEdGov, line 7828) */
	public static boolean pbl_bln_DelFromEdGov(pbl_cls_Document p_Doc, int p_int_NameContacts_id) {
		boolean bln_IsDeleted = p_Doc.pbl_bln_AddToTransaction("delete from cu_namecontacts_detail where CU_NAMECONTACTS_DETAIL_ID="
				+ p_int_NameContacts_id);
		if (bln_IsDeleted)
			bln_IsDeleted = p_Doc.pbl_bln_AddToTransaction("delete from cu_chngED_Correct where CU_NAMECONTACTS_DETAIL_ID=" + p_int_NameContacts_id);
		if (bln_IsDeleted)
			bln_IsDeleted = p_Doc.pbl_bln_AddToTransaction("delete from cu_chngED_Buttons where CU_NAMECONTACTS_DETAIL_ID=" + p_int_NameContacts_id);
		return bln_IsDeleted;
	}

	// ---------------------------------------------------------------- helpers

	/** rs.getString of a value read with pbl_cls_DBChecks.pbl_stc_map_firstRow (null stays null) */
	static String s(Object o) {
		return pbl_cls_MutiplyingFactorDocument.s(o);
	}

	/** was pvt_MakeQueryValue: null / blank -&gt; null, else quoted (iDempiere: ' doubled) */
	static String q(String v) {
		return pbl_cls_NameContactsDocument.q(v);
	}
}
