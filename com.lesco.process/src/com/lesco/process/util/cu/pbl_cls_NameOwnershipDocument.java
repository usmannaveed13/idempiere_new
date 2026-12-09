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
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_NameOwnershipDocument</code> (E:\lesco, 1827 lines), window 1000355 "Change of
 * Name (Ownership)", document type 11. Same SQL as Compiere; it extends the ported pbl_cls_Document, so values are read the same way
 * (pbl_str_getData) and all statements of one button run in one transaction.
 * <ul>
 * <li>pbl_bln_CopyNameOwnershipFromCustID (line 1048): panel button 1000298, fills the window (customer details + meters, correction
 * row with the current owner, capital cost row, approval row, buttons row, CU_BG row: the customer's bank guarantees from
 * TBL_MD_BANKGURANTEE when CUST_IS_BG = 1, else an empty row)</li>
 * <li>pbl_bln_InsertNameOwnershipData (line 34): Submit; fresh document (version 0 = master data + version 1) or re-submit of a
 * document with status Editing Allowed (next version); security as TBL_BILLINSTALLMENT type 13, bank guarantees as TBL_BANKGURANTEE</li>
 * <li>pbl_bln_ApproveNameOwnership (line 1454): Approve, new owner / security / bank guarantees into the master data, document
 * Approved and posted</li>
 * <li>pbl_bln_DelFromNameOwnership (line 1389): delete the window rows (CU_BG rows stay, as in Compiere)</li>
 * </ul>
 * Not ported: pbl_stc_prepareDoc and the (String[], int) constructor (no caller), the commented-out pbl_bln_ClearNameOwnershipWindow,
 * showHistory (cls_UpdateHistory.pbl_al_CreateHistory returns nothing in Compiere, so the History tab stays empty; the history id
 * Compiere took from CU_NAMECONTACTS_HISTORY is not taken).
 * <p>
 * Kept as in Compiere:
 * <ul>
 * <li>UCI_CABLEOPERATOR is always 1 (Compiere compared the quoted text with the char 'N', never equal)</li>
 * <li>Approve: the billing-status check (TBL_BILLING_STATUS) reads UPI_CUST_ID_REF before TBL_PERSONALINFO is loaded, so the customer
 * id is null and the check never stops an approval</li>
 * <li>Approve: when the customer already has master bank guarantees and the first one has the BG_ID of the document row, Compiere
 * updates all TBL_MD_BANKGURANTEE rows of the customer with that row's values; else a new master row is inserted</li>
 * <li>the version-0 TBL_PERSONALINFO / TBL_MISCINFO rows and the "case when &lt;date&gt; is null" texts of the BG inserts</li>
 * </ul>
 * Intended differences (documented in CU_CHANGES.txt): text values are quoted with ' doubled (pvt_MakeQueryValue / raw '...' texts);
 * a Java exception in Submit / Approve (Compiere: the process run ended, nothing committed) returns false, so the transaction is
 * rolled back and, in the queue, the next document is still processed; m_int_recID is the new window record.
 * Record IDs: Compiere's DB.getNextID(ctx, "&lt;TABLE&gt;", null) = Oracle sequence &lt;TABLE&gt;_SEQ, used through CsSequence; the
 * Oracle sequences IND_CU_BG_ID and MBG_ID are used in the SQL as in Compiere.
 */
public class pbl_cls_NameOwnershipDocument extends pbl_cls_Document {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_NameOwnershipDocument.class);

	public static final String T_DETAIL = "cu_namecontacts_detail";
	public static final String T_CORRECTION = "cu_namecontacts_correction";
	public static final String T_CAPITALCOST = "cu_capitalcost";
	public static final String T_BUTTONS = "cu_ownership_buttons";
	/** was DB.getNextID(ctx, "CU_CAPITALCOST") */
	public static final String SEQ_CAPITALCOST = "CU_CAPITALCOST_SEQ";
	/** was DB.getNextID(ctx, "CU_BG") */
	public static final String SEQ_BG = "CU_BG_SEQ";
	/** was DB.getNextID(ctx, "CU_OWNERSHIP_BUTTONS") */
	public static final String SEQ_BUTTONS = "CU_OWNERSHIP_BUTTONS_SEQ";
	private static final String MD = "tbl_md_customers";

	public int m_int_recid;
	public int m_int_recID = 0;
	public int m_int_UserID = -1;
	public String AproveError = "";

	public pbl_cls_NameOwnershipDocument(int user_id) {
		m_int_UserID = user_id;
	}

	public pbl_cls_NameOwnershipDocument() {
	}

	private String md(String col) {
		return super.pbl_str_getData(MD, col);
	}

	private String cor(String col) {
		return super.pbl_str_getData(T_CORRECTION, col);
	}

	private String cc(String col) {
		return super.pbl_str_getData(T_CAPITALCOST, col);
	}

	// ---------------------------------------------------------------- Submit

	/** was pbl_bln_InsertNameOwnershipData (line 34) */
	public boolean pbl_bln_InsertNameOwnershipData() {
		try {
			return insert();
		} catch (RuntimeException e) {
			log.log(Level.WARNING, "InsertNameOwnershipData", e); // Compiere: exception, nothing committed
			return false;
		}
	}

	private boolean insert() {
		int int_DocID = super.pbl_int_getNextDocID();
		int int_Version = 1;
		int int_NO_DocT_ID = 11;
		int int_Submitted_DocS_ID = 18;
		int int_EA_DocS_ID = 7;
		int int_Submit_Action_ID = 11;

		int int_Curr_DOC_ID = 0;
		int int_Curr_DOCS_ID = 0;
		String str_DOCID = super.pbl_str_getData("CU_OWNERSHIP_BUTTONS", "DOCID");
		String str_DOC_STATUS = super.pbl_str_getData("CU_OWNERSHIP_BUTTONS", "STATUS");
		try {
			if (null != str_DOCID && !(str_DOCID.trim().equals("")))
				int_Curr_DOC_ID = Integer.parseInt(str_DOCID);
			if (null != str_DOC_STATUS && !(str_DOC_STATUS.trim().equals("")))
				int_Curr_DOCS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", str_DOC_STATUS);
		} catch (Exception exp) {
			log.log(Level.WARNING, "buttons", exp);
		}

		boolean edited = int_Curr_DOC_ID > 0 && int_Curr_DOCS_ID == int_EA_DocS_ID;
		if (!edited && !(int_Curr_DOC_ID == 0 && int_Curr_DOCS_ID == 0)) {
			log.warning("Error: Unknown Doc_ID / Status " + str_DOCID + " / " + str_DOC_STATUS);
			return false;
		}
		if (edited) {
			int_Version = 1 + pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CURRENTVERSION", "doc_id", int_Curr_DOC_ID);
			int_DocID = int_Curr_DOC_ID;
		}
		String custId = md("cust_id");
		boolean bgFirstRow = "Y".equalsIgnoreCase(super.pbl_str_getData("cu_bg", "BG_INVOLVED"));

		// TBL_DOC_INDEX
		String str_InsertDocumentQuery;
		if (edited)
			str_InsertDocumentQuery = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Submitted_DocS_ID + "," + "doc_usr_id_ref= "
					+ m_int_UserID + ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_CURRENTVERSION=" + int_Version + " WHERE DOC_ID="
					+ int_DocID;
		else
			str_InsertDocumentQuery = "Insert into TBL_DOC_INDEX (" + "DOC_ID," + "DOC_DOCT_ID_REF," + "DOC_DOCS_ID_REF," + "DOC_OU_ID_REF,"
					+ "DOC_EXECUTIONDATE," + "DOC_USR_ID_REF," + "DOC_BILLCYC_ID_REF," + "DOC_CURRENTVERSION," + "DOC_LASTACTION_TIMESTAMP,"
					+ "DOC_ISPOSTED) VALUES (" + int_DocID + "," + int_NO_DocT_ID + "," + int_Submitted_DocS_ID + "," + md("cust_ou_id_ref")
					+ "," + "sysdate," + "" + m_int_UserID + "," + "(select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1),"
					+ int_Version + "," + "systimestamp ," + "0)";

		// the new owner (edit: NIC through FNC_GET_VALIDATED_CNIC, as in Compiere)
		String nic = edited ? "FNC_GET_VALIDATED_CNIC(REGEXP_REPLACE(" + q(cor("NIC")) + " , '\\D', '')) " : q(cor("NIC"));
		String str_PersonalInfoQuery = personalInfo(int_DocID, int_Version, q(cor("NAME")), cor("RELATIONTYPE"), q(cor("RELATIONNAME")),
				q(cor("PHONE")), q(cor("FAX")), q(cor("CELL")), q(cor("EMAIL")), nic, q(cor("GSTNO")), q(cor("NTN")));
		// version 0 = the master data as it is now (fresh document only)
		String str_PersonalInfoQuery1 = personalInfo(int_DocID, 0, q(md("CUST_NAME")), md("CUST_RELATIONTYPE"), q(md("CUST_RELATIONNAME")),
				q(md("CUST_PHONE")), q(md("CUST_FAX")), q(md("CUST_CELL")), q(md("CUST_EMAIL")), q(md("CUST_NIC")), q(md("CUST_GST")),
				q(md("CUST_NTN")));
		String str_CustomerQuery = customer(int_DocID, "" + int_Version);
		String str_CustomerQuery1 = customer(int_DocID, "0");
		// UCI_APPNO 'G' when the first bank guarantee row is involved, else the application letter of the correction
		String str_ConnectioninfoQuery = connectionInfo(int_DocID, "" + int_Version) + "," + (bgFirstRow ? "'G'" : q(cor("APPNO"))) + ")";
		String str_ConnectioninfoQuery1 = connectionInfo(int_DocID, "0").replace(",UCI_APPNO)", ")") + ")";

		// security (installment type 13)
		String str_InsertQuery = "";
		int security = 0;
		int int_totalSecurity = 0;
		int int_securityMOde = 0;
		String Sec_date = null;
		if (cc("SECURITYINVOLVED") != null && cc("SECURITYINVOLVED").equalsIgnoreCase("Y")) {
			security = 1;
			str_InsertQuery = "insert into TBL_BILLINSTALLMENT(" + "UBI_DOC_ID_REF," + "UBI_DOWNPAYMENT," + "UBI_NOOFINSTALLMENT,"
					+ "UBI_AMOUNTPERINSTALLMENTS," + "UBI_PAYMENTDATE," + "UBI_BB_ID_REF," + "UBI_INSTALLMENTTYPE," + "UBI_CUST_ID_REF,"
					+ "UBI_VERSION) values(" + int_DocID + "," + cc("DOWNPAYMENT_S") + "," + cc("INSTALLMENT_S") + ","
					+ cc("AMOUNTPERINSTALLMENT_S") + "," + "to_date(" + q(cc("DOWNPAYMENTDATE_S")) + ",'YYYY-MM-DD')," + q(cc("BANKCODE_S"))
					+ "," + "13," + custId + "," + int_Version + ")";
			Sec_date = q(cc("DOWNPAYMENTDATE_S"));
			int_totalSecurity = Integer.parseInt(cc("TOTAL_S"));
			int_securityMOde = Integer.parseInt(cc("SECURITY_MODE"));
		}

		// bank guarantees: every involved CU_BG row
		ArrayList<String> al_CMD_Quries = new ArrayList<>();
		boolean bol_bg = false;
		while (super.pbl_bln_isNextRowAvailable("cu_bg_Save")) {
			if (super.pbl_str_getData("cu_bg_Save", "BG_INVOLVED") != null
					&& super.pbl_str_getData("cu_bg_Save", "BG_INVOLVED").equalsIgnoreCase("Y")) {
				bol_bg = true;
				String str_appNo = md("CUST_APPLICATIONNO");
				char char_AppNo_Letter = str_appNo.charAt(0);
				String start = super.pbl_str_getData("cu_bg_Save", "START_DATE"), expiry = super.pbl_str_getData("cu_bg_Save", "EXPIRY_DATE");
				al_CMD_Quries.add("Insert into tbl_BANKGURANTEE (" + "BG_DOC_ID_REF," + "BG_CUST_ID_REF," + "BG_APPNO_APLHACHAR_OLD,"
						+ "BG_BANK_NAME," + "BG_AMOUNT," + "BG_STATUS," + "BG_START_DATE," + (edited ? "BG_EXPIRY_DATE, BG_ID ," : "BG_EXPIRY_DATE,")
						+ (edited ? "BG_VERSION " : "BG_VERSION") + ") Values(" + int_DocID + "," + custId + "," + text("" + char_AppNo_Letter) + ","
						+ q(super.pbl_str_getData("cu_bg_Save", "BANK_NAME")) + "," + super.pbl_str_getData("cu_bg_Save", "AMOUNT") + "," + "1,"
						+ " case when " + start + " is null then null else to_date('" + start + "','YYYY-MM-DD') end," + " case when " + expiry
						+ " is null then null else to_date('" + expiry + "','YYYY-MM-DD') end,"
						+ (edited ? super.pbl_str_getData("cu_bg_Save", "BG_EXIST") + "," : "") + int_Version + ")");
				Integer.parseInt(super.pbl_str_getData("cu_bg", "AMOUNT")); // Compiere: int_totalSecurity_bg (not used)
			}
		}

		String str_MiscinfoQuery = "Insert into tbl_miscinfo (" + "UMI_DOC_ID_REF," + "UMI_CUST_ID_REF," + "UMI_METERRENT," + "UMI_SERVICERENT,"
				+ "UMI_TOTALOTHERCHARGES," + "UMI_TOTALSECURITY," + "UMI_SECURITYMODE," + "UMI_SECURITYDATE," + "UMI_TOTALCAPITALCOST,"
				+ "UMI_VERSION," + "UMI_PRESENTOCCUPANT," + "UMI_SCC_ID_REF," + "UMI_GDC_ID_REF," + "UMI_CTA_ID_REF," + "UMI_NOOFTVSETS,"
				+ "UMI_NOOFACS," + "UMI_FATAPATACODE" + ") Values(" + int_DocID + "," + custId + "," + q(md("CUST_METERRENT")) + ","
				+ q(md("CUST_SERVICERENT")) + "," + q(md("CUST_TOTALOTHERCHARGES")) + "," + int_totalSecurity + "," + int_securityMOde + ","
				+ "to_date(" + Sec_date + ",'YYYY-MM-DD')," + q(md("CUST_TOTALCAPITALCOST")) + "," + int_Version + ","
				+ q(md("CUST_PRESENTOCCUPANT")) + "," + md("CUST_SCC_ID_REF") + "," + md("CUST_GDC_ID_REF") + "," + md("CUST_CTA_ID_REF") + ","
				+ md("CUST_NOOFTVSETS") + "," + md("CUST_NOOFACS") + "," + md("CUST_FATAPATACODE") + "" + ")";
		String str_MiscinfoQuery1 = "Insert into tbl_miscinfo (" + "UMI_DOC_ID_REF," + "UMI_CUST_ID_REF," + "UMI_METERRENT," + "UMI_SERVICERENT,"
				+ "UMI_TOTALOTHERCHARGES," + "UMI_TOTALSECURITY," + "UMI_SECURITYDATE," + "UMI_TOTALCAPITALCOST," + "UMI_VERSION,"
				+ "UMI_PRESENTOCCUPANT," + "UMI_SCC_ID_REF," + "UMI_GDC_ID_REF," + "UMI_CTA_ID_REF," + "UMI_NOOFTVSETS," + "UMI_NOOFACS,"
				+ "UMI_FATAPATACODE" + ") Values(" + int_DocID + "," + custId + "," + q(md("CUST_METERRENT")) + "," + q(md("CUST_SERVICERENT"))
				+ "," + q(md("CUST_TOTALOTHERCHARGES")) + "," + q(md("CUST_TOTALSECURITY")) + "," + "to_date(" + q(md("CUST_SECURITY_DATE"))
				+ ",'YYYY-MM-DD')," + q(md("CUST_TOTALCAPITALCOST")) + "," + "0," + q(md("CUST_PRESENTOCCUPANT")) + "," + md("CUST_SCC_ID_REF")
				+ "," + md("CUST_GDC_ID_REF") + "," + md("CUST_CTA_ID_REF") + "," + md("CUST_NOOFTVSETS") + "," + md("CUST_NOOFACS") + ","
				+ md("CUST_FATAPATACODE") + "" + ")";
		String str_Entities_Query = "Insert into TBL_DOC_ENTITIES (" + "DOCE_DOC_ID_REF," + "DOCE_CUST_ID_REF," + "DOCE_DEF_ID_REF,"
				+ "DOCE_B_ID_REF," + "DOCE_OU_ID_REF," + "DOCE_CONSUMERNO," + "DOCE_F_ID_REF) VALUES (" + int_DocID + "," + custId + "," + "0,"
				+ md("cust_b_id_ref") + "," + md("cust_ou_id_ref") + "," + md("cust_consumerno") + "," + md("cust_f_id_ref") + ")";
		String str_History_Query = "Insert into TBL_DOC_HISTORY (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF,"
				+ "DOCH_OU_ID_REF," + "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) VALUES (" + int_DocID + ","
				+ "sysdate," + "" + m_int_UserID + "," + md("cust_ou_id_ref") + "," + int_Version + "," + "'Change of Name (Ownership) Submitted',"
				+ int_Submitted_DocS_ID + "," + int_Submit_Action_ID + ")";

		// Compiere order; the edit path writes no version-0 rows and no TBL_DOC_ENTITIES row
		ArrayList<String> sql = new ArrayList<>();
		sql.add(str_InsertDocumentQuery);
		sql.add(str_PersonalInfoQuery);
		if (!edited)
			sql.add(str_PersonalInfoQuery1);
		sql.add(str_CustomerQuery);
		if (!edited)
			sql.add(str_CustomerQuery1);
		sql.add(str_ConnectioninfoQuery);
		if (!edited)
			sql.add(str_ConnectioninfoQuery1);
		if (security == 1)
			sql.add(str_InsertQuery);
		if (bol_bg)
			sql.addAll(al_CMD_Quries);
		sql.add(str_MiscinfoQuery);
		if (!edited) {
			sql.add(str_MiscinfoQuery1);
			sql.add(str_Entities_Query);
		}
		sql.add(str_History_Query);
		boolean ok = true;
		for (String s : sql) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(s);
		}
		return ok;
	}

	/** TBL_PERSONALINFO row; name ... ntn are SQL values already (quoted / null), the address part comes from the master data */
	private String personalInfo(int docId, int version, String name, String relType, String relName, String phone, String fax, String cell,
			String email, String nic, String gst, String ntn) {
		return "Insert into tbl_personalinfo (" + "UPI_DOC_ID_REF," + "UPI_CUST_ID_REF," + "UPI_NAME," + "UPI_RELATIONTYPE_REF,"
				+ "UPI_RELATIONNAME," + "UPI_PHONE," + "UPI_FAX," + "UPI_CELL," + "UPI_EMAIL," + "UPI_NIC," + "UPI_GST," + "UPI_NTN,"
				+ "UPI_VERSION," + "UPI_ADDRESS1," + "UPI_ADDRESS2," + "UPI_CTY_ID_REF," + "UPI_AREA_AB_ID_REF," + "UPI_BLOCK_AB_ID_REF,"
				+ "UPI_NEIGHBOURREFNO," + "UPI_APPLICATIONDATE," + "UPI_APPLICATIONNO" + ") Values(" + docId + "," + md("cust_id") + "," + name
				+ "," + relType + "," + relName + "," + phone + "," + fax + "," + cell + "," + email + "," + nic + "," + gst + "," + ntn + ","
				+ version + "," + q(md("CUST_ADDRESS1")) + "," + q(md("CUST_ADDRESS2")) + "," + q(md("CUST_CTY_ID_REF")) + ","
				+ q(md("CUST_AREA_REF")) + "," + q(md("CUST_BLOCK_REF")) + "," + q(md("CUST_NEIGHBOURREFERENCENO")) + "," + "to_Date("
				+ q(md("CUST_APPLICATIONDATE")) + ",'YYYY-MM-DD')," + q(md("CUST_APPLICATIONNO")) + ")";
	}

	private String customer(int docId, String version) {
		return "Insert into tbl_customer (" + "UCUST_DOC_ID_REF," + "UCUST_ID," + "UCUST_CONNECTIONTYPE_REF," + "UCUST_B_ID_REF,"
				+ "UCUST_OU_ID_REF," + "UCUST_CONSUMERNO," + "UCUST_VERSION," + "UCUST_ISCORPORATE," + "UCUST_ISGSTEXEMPTED,"
				+ "UCUST_CORPORATE_ID," + "UCUST_ISWAPDAEMPLOYEE," + "UCUST_RURALURBAN," + "UCUST_STATUS" + ") Values(" + docId + ","
				+ md("cust_id") + "," + md("CUST_CONNECTIONTYPE") + "," + md("CUST_B_ID_REF") + "," + md("CUST_OU_ID_REF") + ","
				+ md("CUST_CONSUMERNO") + "," + version + "," + md("CUST_ISCORPORATE") + "," + md("CUST_ISGSTEXEMPTED") + ","
				+ md("CUST_CORPORATEID") + "," + md("CUST_ISWAPDAEMPLOYEE") + "," + md("CUST_RURALURBAN") + "," + md("CUST_STATUS") + "" + ")";
	}

	/**
	 * TBL_CONNECTIONINFO row from the master data up to UCI_CABLEOPERATOR (always 1, see class comment); the caller adds ",UCI_APPNO value)"
	 * or, for version 0 (no UCI_APPNO), removes the column and closes the values.
	 */
	private String connectionInfo(int docId, String version) {
		return "Insert into tbl_connectioninfo (" + "UCI_DOC_ID_REF," + "UCI_CUST_ID_REF," + "UCI_TRF_ID_REF," + "UCI_LOAD," + "UCI_F_ID_REF,"
				+ "UCI_DT_ID_REF," + "UCI_SUPPLYPOINTS," + "UCI_SEASONALCODE_REF," + "UCI_INCOMETAXCODE_REF," + "UCI_ELECTRICITYDUTY,"
				+ "UCI_ISSTREETLIGHT," + "UCI_VERSION," + "UCI_DATEOFCONNECTION," + "UCI_SEASONALAGE," + "UCI_CABLEOPERATOR," + "UCI_APPNO"
				+ ") Values(" + docId + "," + md("cust_id") + "," + q(md("CUST_TRF_ID_REF")) + "," + q(md("CUST_LOAD")) + ","
				+ q(md("CUST_F_ID_REF")) + "," + q(md("CUST_DT_ID_REF")) + "," + q(md("CUST_SUPPLYPOINTS")) + "," + q(md("CUST_SEASONALCODE"))
				+ "," + q(md("CUST_INCOMETAXCODE")) + "," + q(md("CUST_ELECTRICITYDUTY")) + "," + q(md("CUST_ISSTREETLIGHT")) + "," + version
				+ "," + "to_Date('" + md("CUST_DATEOFCONNECTION") + "','YYYY-MM-DD')," + md("CUST_SEASONANAGE") + "," + "1";
	}

	// ---------------------------------------------------------------- Panel button: fill the window

	/** was pbl_bln_CopyNameOwnershipFromCustID (line 1048) */
	public boolean pbl_bln_CopyNameOwnershipFromCustID(int p_int_CustID) {
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from tbl_md_customers where cust_id=" + p_int_CustID);
		String str_Name = "", str_RelType = "", str_RelName = "", str_Phone = "", str_Cell = "", str_Fax = "", str_Email = "", str_NIC = "",
				str_GST = "", str_NTN = "", str_APPNO = "", str_isBG = "";
		if (c != null) {
			// Compiere: rs.getDate(..).toString() / getString(..).charAt(0) threw on an empty value -> return false
			String appNo = s(c, "CUST_APPLICATIONNO");
			if (c.get("CUST_DATEOFCONNECTION") == null || appNo == null || appNo.isEmpty()) {
				log.warning("CopyNameOwnershipFromCustID: connection date / application no empty for customer " + p_int_CustID);
				return false;
			}
			str_Name = s(c, "CUST_NAME");
			str_RelType = s(c, "CUST_RELATIONTYPE");
			str_RelName = s(c, "CUST_RELATIONNAME");
			str_Phone = s(c, "CUST_PHONE");
			str_Cell = s(c, "CUST_CELL");
			str_Fax = s(c, "CUST_FAX");
			str_Email = s(c, "CUST_EMAIL");
			str_NIC = s(c, "CUST_NIC");
			str_GST = s(c, "CUST_GST");
			str_NTN = s(c, "CUST_NTN");
			str_APPNO = "" + appNo.charAt(0);
			str_isBG = s(c, "CUST_IS_BG");
		} else {
			log.warning("GetData-- select * from tbl_md_customers where cust_id=" + p_int_CustID + " No Rows");
		}

		int detailId = m_int_recID = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!pbl_bln_DelFromNameOwnership(detailId))
			return false;

		ArrayList<String> al_CustDetails;
		try {
			al_CustDetails = Cp52CustomerDetails.loadCustomerDetails(p_int_CustID, detailId);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + p_int_CustID, e);
			return false;
		}

		int correctionId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_CORRECTION);
		String str_InsertQuery2 = "insert into CU_NAMECONTACTS_CORRECTION( \n " + "CU_NAMECONTACTS_DETAIL_ID, \n " + "CU_NAMECONTACTS_CORRECTION_ID, \n "
				+ "NAME," + "RELATIONTYPE, \n " + "RELATIONNAME, \n " + "PHONE," + "CELL," + "FAX," + "EMAIL," + "NIC," + "GSTNO," + "NTN," + "APPNO,"
				+ "AD_CLIENT_ID, \n " + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) \n  values( \n "
				+ detailId + "," + correctionId + "," + q(str_Name) + "," + str_RelType + "," + q(str_RelName) + "," + q(str_Phone) + ","
				+ q(str_Cell) + ", \n " + q(str_Fax) + "," + q(str_Email) + "," + q(str_NIC) + ", \n " + q(str_GST) + "," + q(str_NTN) + ","
				+ q(str_APPNO) + ", \n " + "0,0,'Y',sysdate,sysdate,0,0)";

		int capitalCostId = CsSequence.nextId(SEQ_CAPITALCOST);
		String str_InsertQuery3 = "Insert into CU_CAPITALCOST ( \n" + "CU_NAMECONTACTS_DETAIL_ID,  \n" + "CU_CAPITALCOST_ID, \n" + "AD_CLIENT_ID, \n"
				+ "AD_ORG_ID, \n" + "ISACTIVE, \n" + "CREATED, \n" + "UPDATED,  \n" + "CREATEDBY, \n" + "UPDATEDBY,  \n"
				+ " ADD_BANDKGRUANTEE,ADD_BANKGRUANTEENAME \n" + ") values  \n(" + detailId + ",  \n" + capitalCostId + ", \n"
				+ "0,0,'Y',sysdate,sysdate,0,0 , \n" + "'Y','Y'" + ")";

		String str_BGQuery;
		if (str_isBG != null && str_isBG.equals("1")) {
			// the customer's bank guarantees (BG_EXIST = MBG_ID), not yet involved
			str_BGQuery = "Insert into CU_BG (" + "BG_EXIST," + "CU_BG_ID," + "CU_NAMECONTACTS_DETAIL_ID," + "APPNO," + "BG_INVOLVED," + "BANK_NAME,"
					+ "AMOUNT," + "START_DATE," + "EXPIRY_DATE," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED,"
					+ "CREATEDBY," + "UPDATEDBY) " + " select MBG_ID, " + "IND_CU_BG_ID.NEXTVAL ," + "" + detailId + "," + "'G'," + "'N',"
					+ "MBG_BANK_NAME," + "MBG_AMOUNT," + "MBG_START_DATE," + "MBG_EXPIRY_DATE," + "0,0,'Y',sysdate,sysdate,0,0 "
					+ " from TBL_MD_BANKGURANTEE where MBG_CUST_ID_REF = " + p_int_CustID;
		} else {
			int bgId = CsSequence.nextId(SEQ_BG);
			str_BGQuery = "Insert into CU_BG (" + "CU_BG_ID," + "CU_NAMECONTACTS_DETAIL_ID," + "APPNO," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE,"
					+ "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + bgId + "," + detailId + "," + text(str_APPNO) + ","
					+ "0,0,'Y',sysdate,sysdate,0,0)";
		}
		int approvalId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_APPROVAL);
		String str_InsertQuery4 = "Insert into CU_NAMECONTACTS_APPROVAL (" + "CU_NAMECONTACTS_DETAIL_ID," + "CU_NAMECONTACTS_APPROVAL_ID,"
				+ "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + detailId + ","
				+ approvalId + "," + "0,0,'Y',sysdate,sysdate,0,0)";
		int buttonsId = CsSequence.nextId(SEQ_BUTTONS);
		String str_InsertQuery5 = "Insert into CU_OWNERSHIP_BUTTONS (" + "CU_NAMECONTACTS_DETAIL_ID," + "CU_OWNERSHIP_BUTTONS_ID," + "AD_CLIENT_ID,"
				+ "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + detailId + "," + buttonsId + ","
				+ "0,0,'Y',sysdate,sysdate,0,0)";

		// Compiere order: customer details, (history: empty), correction, capital cost, approval, buttons, bank guarantee
		boolean ok = true;
		for (String s : al_CustDetails) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(s);
		}
		for (String s : new String[] { str_InsertQuery2, str_InsertQuery3, str_InsertQuery4, str_InsertQuery5, str_BGQuery }) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(s);
		}
		return ok;
	}

	// ---------------------------------------------------------------- delete the window rows

	/** was pbl_bln_DelFromNameOwnership (after Submit / Approve / Reject / Allow Edit and before a copy) */
	public boolean pbl_bln_DelFromNameOwnership(int p_int_NameOwnership_id) {
		String[] tables = { "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history", "cu_namecontacts_correction",
				"cu_capitalcost", "cu_namecontacts_approval", "cu_ownership_buttons" };
		boolean ok = true;
		for (String t : tables) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction("delete from " + t + " where cu_namecontacts_detail_id=" + p_int_NameOwnership_id);
		}
		return ok;
	}

	// ---------------------------------------------------------------- Approve

	/** was pbl_bln_ApproveNameOwnership(docId) (line 1454) */
	public boolean pbl_bln_ApproveNameOwnership(int p_int_Doc_ID) {
		try {
			return approve(p_int_Doc_ID);
		} catch (RuntimeException e) {
			log.log(Level.WARNING, "ApproveNameOwnership " + p_int_Doc_ID, e); // Compiere: exception, nothing committed
			return false;
		}
	}

	private boolean approve(int p_int_Doc_ID) {
		if (0 == p_int_Doc_ID)
			return false;
		// Check # 7 billing status (month end). Kept as in Compiere: tbl_personalinfo is not loaded yet, so the customer id is null and
		// the count is always 0
		String str_query = "SELECT " + " COUNT(*) counter  " + " FROM TBL_BILLING_STATUS "
				+ " WHERE BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ) "
				+ " AND (B_ID_REF,OU_ID_REF) IN (SELECT DOCE_B_ID_REF,DOCE_OU_ID_REF FROM TBL_DOC_ENTITIES WHERE DOCE_DOC_ID_REF = " + p_int_Doc_ID
				+ ") " + " AND CONNECTIONTYPE = ( select  CUST_CONNECTIONTYPE  from tbl_md_customers WHERE CUST_iD = "
				+ super.pbl_str_getData("tbl_personalinfo", "UPI_CUST_ID_REF") + " ) ";
		super.prt_vid_setQuery(str_query);
		int counter;
		try {
			counter = Integer.parseInt(super.pbl_bln_executeQuery(1));
		} catch (Exception ex) {
			counter = 0;
		}
		if (counter > 0) {
			AproveError = "The transaction(s) cannot be approved at this time because Billing is under process/Posted for customer(s) involved "
					+ "in the transaction(s). Please try after in next Billing Cycle.";
			return false;
		}
		// CheckLocked: batch, customer or document is locked
		if (BillInstalmentApprove.isLocked(p_int_Doc_ID)) {
			AproveError = "The transaction(s) cannot be approved at this time because Billing and Updation is under process for customer(s) "
					+ "involved in the transaction(s). Please try after some time.";
			return false;
		}

		int int_Approved_Status_ID = 10;
		int int_Approve_Action_ID = 10;
		int int_ou_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", p_int_Doc_ID);
		int int_CurrrentVersion = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);

		boolean bln_IsAdded = super.pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + p_int_Doc_ID
				+ " AND upi_version=(select max(upi_version) from tbl_personalinfo where upi_doc_id_ref=" + p_int_Doc_ID + ")");
		bln_IsAdded = super.pbl_bln_addNewTable("tbl_security", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_Doc_ID
				+ " and UBI_INSTALLMENTTYPE=13 and UBI_VERSION=" + int_CurrrentVersion);
		bln_IsAdded = super.pbl_bln_addNewTable("tbl_bankgurantee",
				"select * from TBL_BANKGURANTEE where BG_DOC_ID_REF=" + p_int_Doc_ID + " and BG_VERSION=" + int_CurrrentVersion);
		if (!bln_IsAdded)
			return false; // PersonalInfo Table Not Added in Document
		if (!super.pbl_bln_isNextRowAvailable("tbl_personalinfo"))
			return false; // PersonalInfo Record Not Available for given Document
		bln_IsAdded = super.pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where umi_doc_id_ref=" + p_int_Doc_ID
				+ " AND umi_version=(select max(umi_version) from tbl_miscinfo where umi_doc_id_ref=" + p_int_Doc_ID + ")");
		if (!bln_IsAdded)
			return false;
		bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_miscinfo");
		if (!bln_IsAdded)
			return false; // tbl_miscinfo Record Not Available for given Document

		String str_Cust_ID = super.pbl_str_getData("tbl_personalinfo", "UPI_CUST_ID_REF");
		Double.parseDouble(super.pbl_str_getData("tbl_miscinfo", "UMI_TOTALSECURITY")); // Compiere: "security", only printed

		String str_Update1 = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Approved_Status_ID + "," + "doc_usr_id_ref= " + m_int_UserID
				+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_ISPOSTED=1" + " WHERE DOC_ID=" + p_int_Doc_ID;
		String str_Update2 = "insert into TBL_DOC_history (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF," + "DOCH_OU_ID_REF,"
				+ "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + "," + "sysdate,"
				+ m_int_UserID + "," + int_ou_id + "," + int_CurrrentVersion + "," + "'Correction of Name(Ownership) Approved',"
				+ int_Approved_Status_ID + "," + int_Approve_Action_ID + ")";

		// bank guarantees of the document -> TBL_MD_BANKGURANTEE
		String str_BankGuaranteeQuery2 = "";
		boolean isbg = false;
		double dbl_totalBankGurantee = 0;
		ArrayList<String> al_CustbankGurantee = new ArrayList<>();
		String bg = "tbl_bankgurantee";
		while (super.pbl_bln_isNextRowAvailable(bg)) {
			isbg = true;
			dbl_totalBankGurantee = dbl_totalBankGurantee + Double.parseDouble(super.pbl_str_getData(bg, "BG_AMOUNT"));
			super.pbl_bln_addNewTable("tbl_md_bankgurantee", "select * from TBL_MD_BANKGURANTEE where  MBG_ID >0  AND MBG_CUST_ID_REF=" + str_Cust_ID);
			String start = super.pbl_str_getData(bg, "BG_START_DATE"), expiry = super.pbl_str_getData(bg, "BG_EXPIRY_DATE");
			String insertMd = "insert into TBL_MD_BANKGURANTEE(" + "MBG_ID," + "MBG_BANK_NAME," + "MBG_AMOUNT," + "MBG_START_DATE,"
					+ "MBG_EXPIRY_DATE," + "MBG_CUST_ID_REF," + "MBG_STATUS," + "MBG_TIMESTAMP" + ") values(" + " MBG_ID.nextval,"
					+ text(super.pbl_str_getData(bg, "BG_BANK_NAME")) + "," + super.pbl_str_getData(bg, "BG_AMOUNT") + "," + " case when " + start
					+ " is null then null else to_date('" + start + "','YYYY-MM-DD') end," + " case when " + expiry
					+ " is null then null else to_date('" + expiry + "','YYYY-MM-DD') end," + str_Cust_ID + " ," + "1," + "sysdate" + ")";
			if (super.pbl_bln_isNextRowAvailable("tbl_md_bankgurantee")) {
				if (Integer.parseInt(super.pbl_str_getData("tbl_md_bankgurantee", "MBG_ID")) == Integer.parseInt(super.pbl_str_getData(bg, "BG_ID"))) {
					// kept as in Compiere: updates every master bank guarantee of the customer
					al_CustbankGurantee.add("update TBL_MD_BANKGURANTEE set " + "MBG_BANK_NAME = " + text(super.pbl_str_getData(bg, "BG_BANK_NAME"))
							+ "," + "MBG_AMOUNT = " + super.pbl_str_getData(bg, "BG_AMOUNT") + "," + "MBG_START_DATE = " + " case when " + start
							+ " is null then null else to_date('" + start + "','YYYY-MM-DD') end," + "MBG_EXPIRY_DATE = " + " case when " + expiry
							+ " is null then null else to_date('" + expiry + "','YYYY-MM-DD') end," + "MBG_STATUS = " + "1," + "MBG_TIMESTAMP = "
							+ "sysdate " + "where MBG_CUST_ID_REF=" + str_Cust_ID);
				} else {
					al_CustbankGurantee.add(insertMd);
				}
				str_BankGuaranteeQuery2 = "update tbl_md_customers set CUST_IS_BG = 1  where cust_id=" + str_Cust_ID;
			} else {
				al_CustbankGurantee.add(insertMd);
				str_BankGuaranteeQuery2 = "update tbl_md_customers set CUST_IS_BG=1, " + "CUST_APPLICATIONNO='G'||substr(CUST_APPLICATIONNO,2)"
						+ " where cust_id=" + str_Cust_ID;
			}
		}

		String pi = "tbl_personalinfo";
		String str_Customer_Query = "update tbl_md_customers set " + "CUST_NAME=" + q(super.pbl_str_getData(pi, "upi_name")) + ","
				+ "CUST_RELATIONTYPE=" + super.pbl_str_getData(pi, "upi_relationtype_ref") + "," + "CUST_RELATIONNAME="
				+ q(super.pbl_str_getData(pi, "upi_relationname")) + "," + "CUST_PHONE=" + q(super.pbl_str_getData(pi, "upi_phone")) + ","
				+ "CUST_FAX=" + q(super.pbl_str_getData(pi, "upi_fax")) + "," + "CUST_CELL=" + q(super.pbl_str_getData(pi, "upi_cell")) + ","
				+ "CUST_EMAIL=" + q(super.pbl_str_getData(pi, "upi_email")) + "," + (isbg ? "CUST_NIC= " : "CUST_NIC=")
				+ q(super.pbl_str_getData(pi, "upi_nic")) + "," + "CUST_OCCUPANT_CNIC =  FNC_GET_VALIDATED_CNIC(REGEXP_REPLACE("
				+ q(super.pbl_str_getData(pi, "upi_nic")) + ", '\\D', ''))," + "CUST_GST=" + q(super.pbl_str_getData(pi, "upi_gst")) + ","
				+ "CUST_NTN=" + q(super.pbl_str_getData(pi, "upi_ntn")) + ","
				+ (isbg ? "CUST_TOTALBANKGUARANTEE =NVL(CUST_TOTALBANKGUARANTEE,0)+" + dbl_totalBankGurantee + "," : "")
				// required security is added to the old security (Compiere change 2018-10-25)
				+ "CUST_TOTALSECURITY= CUST_TOTALSECURITY+" + q(super.pbl_str_getData("tbl_miscinfo", "UMI_TOTALSECURITY")) + " WHERE CUST_ID="
				+ super.pbl_str_getData(pi, "upi_cust_id_ref");

		if (isbg) {
			for (String s : al_CustbankGurantee) {
				if (bln_IsAdded)
					bln_IsAdded = super.pbl_bln_AddToTransaction(s);
			}
			if (bln_IsAdded)
				bln_IsAdded = super.pbl_bln_AddToTransaction(str_BankGuaranteeQuery2);
		}
		if (super.pbl_bln_isNextRowAvailable("tbl_security")) {
			String sec = "tbl_security";
			String n = super.pbl_str_getData(sec, "UBI_NOOFINSTALLMENT"), amt = super.pbl_str_getData(sec, "UBI_AMOUNTPERINSTALLMENTS");
			String str_customerInstallment1 = "insert into tbl_md_customerinstallments(" + "CI_CUST_ID_REF," + "CI_INSTALLMENTTYPE,"
					+ "CI_TOTALINSTALLMENTS," + "CI_REMAININGINSTALLMENTS," + "CI_INSTALLMENTMONTH," + "CI_INSTALLMENT_TOT_AMT,"
					+ "CI_INSTALLMENT_REM_AMT," + "CI_INSTALLMENT_BAL_AMT) values(" + str_Cust_ID + "," + "13," + n + "," + n + "," + "to_date('"
					+ super.pbl_str_getData(sec, "UBI_PAYMENTDATE") + "','YYYY-MM-DD')," + "(" + n + ") * (" + amt + ")," + "(" + n + ") * (" + amt
					+ ")," + "0)";
			if (bln_IsAdded)
				bln_IsAdded = super.pbl_bln_AddToTransaction(str_customerInstallment1);
		}
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Customer_Query);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Update1);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Update2);
		return bln_IsAdded;
	}

	// ---------------------------------------------------------------- helpers

	/** was pbl_bln_IsSameString: equal after trim, null = "" */
	public static boolean pbl_bln_IsSameString(String str_Str1, String str_Str2) {
		return pbl_cls_NameContactsDocument.pbl_bln_IsSameString(str_Str1, str_Str2);
	}

	/** was pvt_MakeQueryValue: null / blank -&gt; null, else quoted (iDempiere: ' doubled) */
	public static String q(String v) {
		return pbl_cls_NameContactsDocument.q(v);
	}

	/** Compiere's '" + value + "' (always quoted, null gives 'null' as in Compiere), ' doubled */
	public static String text(String v) {
		return "'" + String.valueOf(v).replace("'", "''") + "'";
	}

	/** a column of a row read by pbl_cls_DBChecks.pbl_stc_map_firstRow as Compiere's rs.getString (null stays null) */
	private static String s(Map<String, Object> row, String col) {
		Object o = row.get(col);
		if (o == null)
			return null;
		if (o instanceof java.math.BigDecimal)
			return ((java.math.BigDecimal) o).toPlainString();
		return o.toString();
	}
}
