package com.lesco.process.util.cu;

import java.util.ArrayList;
import java.util.Map;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentApprove;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_NameContactsDocument</code> (E:\lesco), window 1000341 "Correction of
 * Name/Contacts". Same SQL as Compiere; it extends the ported pbl_cls_Document, so values are read the same way (pbl_str_getData) and all
 * statements of one button run in one transaction.
 * <p>
 * Intended differences (documented in CU_CHANGES.txt):
 * <ul>
 * <li>text values are quoted with ' doubled (pvt_MakeQueryValue), so a name like D'SOUZA no longer breaks the SQL</li>
 * <li>m_int_recID is set by the copy (Compiere left it 0), so the panel opens the window on the new record</li>
 * <li>Approve: a space before WHERE in the customer update (Compiere: "...'x'WHERE", which fails when the NIC is empty)</li>
 * <li>the History tab stays empty: cls_UpdateHistory.pbl_al_CreateHistory returns nothing in Compiere (switched off)</li>
 * </ul>
 * Record IDs: Compiere's DB.getNextID(ctx, "&lt;TABLE&gt;", null) is the Oracle sequence &lt;TABLE&gt;_SEQ for these tables (see
 * D:\lesco_fixes\cp52_step2a_ids.md); the same sequences are used through CsSequence.
 */
public class pbl_cls_NameContactsDocument extends pbl_cls_Document {

	public static final String T_DETAIL = "cu_namecontacts_detail";
	public static final String T_CORRECTION = "cu_namecontacts_correction";
	public static final String T_BUTTONS = "cu_namecontacts_buttons";
	/** was DB.getNextID(ctx, "CU_NAMECONTACTS_DETAIL") (also used by CP-52) */
	public static final String SEQ_DETAIL = "CU_NAMECONTACTS_DETAIL_SEQ";
	/** was DB.getNextID(ctx, "CU_NAMECONTACTS_CORRECTION") */
	public static final String SEQ_CORRECTION = "CU_NAMECONTACTS_CORRECTION_SEQ";
	/** was DB.getNextID(ctx, "CU_NAMECONTACTS_APPROVAL") */
	public static final String SEQ_APPROVAL = "CU_NAMECONTACTS_APPROVAL_SEQ";
	/** was DB.getNextID(ctx, "CU_NAMECONTACTS_BUTTONS") */
	public static final String SEQ_BUTTONS = "CU_NAMECONTACTS_BUTTONS_SEQ";
	private static final String MD = "tbl_md_customers";

	public int m_int_UserID = -1;
	public int m_int_recID = 0;
	public String AproveError = "";

	public pbl_cls_NameContactsDocument(int userId) {
		m_int_UserID = userId;
	}

	public pbl_cls_NameContactsDocument() {
	}

	private String md(String col) {
		return super.pbl_str_getData(MD, col);
	}

	private String cor(String col) {
		return super.pbl_str_getData(T_CORRECTION, col);
	}

	// ---------------------------------------------------------------- Submit

	/** was pbl_bln_InsertNameContactsData: TBL_DOC_INDEX + versioned copies of personal / customer / connection / misc info */
	public boolean pbl_bln_InsertNameContactsData() {
		int int_DocID = super.pbl_int_getNextDocID();
		String piQuery1 = null, custQuery1 = null, ciQuery1 = null, miQuery1 = null;
		int int_Version = 1;
		boolean bln_IsEdited = false;

		int int_NC_DocT_ID = 9;
		int int_Submitted_DocS_ID = 18;
		int int_EA_DocS_ID = 7;
		int int_Submit_Action_ID = 11;

		int int_Curr_DOC_ID = 0;
		int int_Curr_DOCS_ID = 0;
		String str_DOCID = super.pbl_str_getData(T_BUTTONS, "DOCID");
		String str_DOC_STATUS = super.pbl_str_getData(T_BUTTONS, "STATUS");
		try {
			if (null != str_DOCID && !(str_DOCID.trim().equals("")))
				int_Curr_DOC_ID = Integer.parseInt(str_DOCID);
			if (null != str_DOC_STATUS && !(str_DOC_STATUS.trim().equals("")))
				int_Curr_DOCS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", str_DOC_STATUS);
		} catch (Exception exp) {
			exp.printStackTrace();
		}

		if (int_Curr_DOC_ID > 0 && int_Curr_DOCS_ID == int_EA_DocS_ID) {
			// re-submit of a document with status Editing Allowed: next version of the same document
			bln_IsEdited = true;
			int_Version = 1 + pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CURRENTVERSION", "doc_id", int_Curr_DOC_ID);
			int_DocID = int_Curr_DOC_ID;
		} else if (int_Curr_DOC_ID == 0 && int_Curr_DOCS_ID == 0) {
			// fresh document: version 0 = master data as it is now
			piQuery1 = personalInfo(int_DocID, 0, md("CUST_NAME"), md("CUST_RELATIONTYPE"), md("CUST_RELATIONNAME"), md("CUST_ADDRESS1"),
					md("CUST_ADDRESS2"), md("CUST_CTY_ID_REF"), md("CUST_AREA_REF"), md("CUST_BLOCK_REF"), md("CUST_PHONE"), md("CUST_FAX"),
					md("CUST_CELL"), md("CUST_CELL1"), md("CUST_CELL2"), md("CUST_CELL3"),
					md("CUST_CELL3"), // sic: Compiere writes CELL3 into UPI_CELL4 of version 0
					md("CUST_EMAIL"), md("CUST_NIC"), md("CUST_OCCUPANT_CNIC"));
			custQuery1 = customer(int_DocID, 0);
			ciQuery1 = connectionInfo(int_DocID, 0);
			miQuery1 = miscInfo(int_DocID, 0);
		} else {
			return false; // Error: Unknown Doc_ID / Status
		}

		String str_InsertDocumentQuery;
		if (!bln_IsEdited) {
			str_InsertDocumentQuery = "Insert into TBL_DOC_INDEX (DOC_ID,DOC_DOCT_ID_REF,DOC_DOCS_ID_REF,DOC_OU_ID_REF,DOC_EXECUTIONDATE,"
					+ "DOC_USR_ID_REF,DOC_BILLCYC_ID_REF,DOC_CURRENTVERSION,DOC_LASTACTION_TIMESTAMP,DOC_ISPOSTED) VALUES (" + int_DocID + ","
					+ int_NC_DocT_ID + "," + int_Submitted_DocS_ID + "," + md("cust_ou_id_ref") + ",sysdate," + m_int_UserID + ","
					+ "(select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)," + int_Version + ",systimestamp,0)";
		} else {
			str_InsertDocumentQuery = "Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + int_Submitted_DocS_ID + ",doc_usr_id_ref= " + m_int_UserID
					+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , DOC_CURRENTVERSION=" + int_Version + " WHERE DOC_ID=" + int_DocID;
		}

		// the corrected values
		String piQuery = personalInfo(int_DocID, int_Version, cor("NAME"), cor("RELATIONTYPE"), cor("RELATIONNAME"), cor("ADDRESSLINE1"),
				cor("ADDRESSLINE2"), cor("CITY"), cor("AREA"), cor("BLOCK"), cor("PHONE"), cor("FAX"), cor("CELL"), cor("CELL1"), cor("CELL2"),
				cor("CELL3"), cor("CELL4"), cor("EMAIL"), cor("NIC"), cor("OCCUPANT_CNIC"));
		String custQuery = customer(int_DocID, int_Version);
		String ciQuery = connectionInfo(int_DocID, int_Version);
		String miQuery = miscInfo(int_DocID, int_Version);

		String str_Entities_Query = "Insert into TBL_DOC_ENTITIES (DOCE_DOC_ID_REF,DOCE_CUST_ID_REF,DOCE_DEF_ID_REF,DOCE_B_ID_REF,"
				+ "DOCE_OU_ID_REF,DOCE_CONSUMERNO,DOCE_F_ID_REF) VALUES (" + int_DocID + "," + md("cust_id") + ",0," + md("cust_b_id_ref") + ","
				+ md("cust_ou_id_ref") + "," + md("cust_consumerno") + "," + md("cust_f_id_ref") + ")";
		String str_History_Query = "Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,"
				+ "DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + int_DocID + ",sysdate," + m_int_UserID + ","
				+ md("cust_ou_id_ref") + "," + int_Version + ",'Correction of Name/Contacts Submitted'," + int_Submitted_DocS_ID + ","
				+ int_Submit_Action_ID + ")";

		boolean ok = super.pbl_bln_AddToTransaction(str_InsertDocumentQuery);
		for (String sql : new String[] { piQuery1, custQuery1, ciQuery1, miQuery1, piQuery, custQuery, ciQuery, miQuery }) {
			if (ok && null != sql)
				ok = super.pbl_bln_AddToTransaction(sql);
		}
		if (ok && !bln_IsEdited) // no new TBL_DOC_ENTITIES row for a re-submit (Editing Allowed)
			ok = super.pbl_bln_AddToTransaction(str_Entities_Query);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(str_History_Query);
		return ok;
	}

	private String personalInfo(int docId, int version, String name, String relType, String relName, String address1, String address2,
			String city, String area, String block, String phone, String fax, String cell, String cell1, String cell2, String cell3,
			String cell4, String email, String nic, String occupantCnic) {
		return "Insert into tbl_personalinfo (UPI_DOC_ID_REF,UPI_CUST_ID_REF,UPI_NAME,UPI_RELATIONTYPE_REF,UPI_RELATIONNAME,UPI_ADDRESS1,"
				+ "UPI_ADDRESS2,UPI_CTY_ID_REF,UPI_AREA_AB_ID_REF,UPI_BLOCK_AB_ID_REF,UPI_PHONE,UPI_FAX,UPI_CELL,UPI_CELL1,UPI_CELL2,UPI_CELL3,"
				+ "UPI_CELL4,UPI_EMAIL,UPI_NIC,UPI_VERSION,UPI_GST,UPI_NTN,UPI_NEIGHBOURREFNO,UPI_APPLICATIONDATE,UPI_APPLICATIONNO ,"
				+ "UPI_OCCUPANT_CNIC) Values(" + docId + "," + md("cust_id") + "," + q(name) + "," + q(relType) + "," + q(relName) + ","
				+ q(address1) + "," + q(address2) + "," + q(city) + "," + q(area) + "," + q(block) + "," + q(phone) + "," + q(fax) + ","
				+ q(cell) + "," + q(cell1) + "," + q(cell2) + "," + q(cell3) + "," + q(cell4) + "," + q(email) + "," + q(nic) + ","
				+ version + "," + q(md("CUST_GST")) + "," + q(md("CUST_NTN")) + "," + q(md("CUST_NEIGHBOURREFERENCENO")) + ",to_Date("
				+ q(md("CUST_APPLICATIONDATE")) + ",'YYYY-MM-DD')," + q(md("CUST_APPLICATIONNO")) + "," + q(occupantCnic) + ")";
	}

	private String customer(int docId, int version) {
		return "Insert into tbl_customer (UCUST_DOC_ID_REF,UCUST_ID,UCUST_CONNECTIONTYPE_REF,UCUST_B_ID_REF,UCUST_OU_ID_REF,"
				+ "UCUST_CONSUMERNO,UCUST_VERSION,UCUST_ISCORPORATE,UCUST_ISGSTEXEMPTED,UCUST_CORPORATE_ID,UCUST_ISWAPDAEMPLOYEE,"
				+ "UCUST_RURALURBAN,UCUST_STATUS) Values(" + docId + "," + md("cust_id") + "," + md("CUST_CONNECTIONTYPE") + ","
				+ md("CUST_B_ID_REF") + "," + md("CUST_OU_ID_REF") + "," + md("CUST_CONSUMERNO") + "," + version + ","
				+ md("CUST_ISCORPORATE") + "," + md("CUST_ISGSTEXEMPTED") + "," + md("CUST_CORPORATEID") + "," + md("CUST_ISWAPDAEMPLOYEE")
				+ "," + md("CUST_RURALURBAN") + "," + md("CUST_STATUS") + ")";
	}

	/** UCI_CABLEOPERATOR is always 1: Compiere compared the quoted text with the char 'N' (never equal; cu_connectioninfo is not read) */
	private String connectionInfo(int docId, int version) {
		return "Insert into tbl_connectioninfo (UCI_DOC_ID_REF,UCI_CUST_ID_REF,UCI_TRF_ID_REF,UCI_LOAD,UCI_F_ID_REF,UCI_DT_ID_REF,"
				+ "UCI_SUPPLYPOINTS,UCI_SEASONALCODE_REF,UCI_INCOMETAXCODE_REF,UCI_ELECTRICITYDUTY,UCI_ISSTREETLIGHT,UCI_VERSION,"
				+ "UCI_DATEOFCONNECTION,UCI_SEASONALAGE,UCI_CABLEOPERATOR) Values(" + docId + "," + md("cust_id") + ","
				+ q(md("CUST_TRF_ID_REF")) + "," + q(md("CUST_LOAD")) + "," + q(md("CUST_F_ID_REF")) + "," + q(md("CUST_DT_ID_REF")) + ","
				+ q(md("CUST_SUPPLYPOINTS")) + "," + q(md("CUST_SEASONALCODE")) + "," + q(md("CUST_INCOMETAXCODE")) + ","
				+ q(md("CUST_ELECTRICITYDUTY")) + "," + q(md("CUST_ISSTREETLIGHT")) + "," + version + ",to_Date('"
				+ md("CUST_DATEOFCONNECTION") + "','YYYY-MM-DD')," + md("CUST_SEASONANAGE") + ",1)";
	}

	private String miscInfo(int docId, int version) {
		return "Insert into tbl_miscinfo (UMI_DOC_ID_REF,UMI_CUST_ID_REF,UMI_METERRENT,UMI_SERVICERENT,UMI_TOTALOTHERCHARGES,"
				+ "UMI_TOTALSECURITY,UMI_TOTALCAPITALCOST,UMI_VERSION,UMI_PRESENTOCCUPANT,UMI_SCC_ID_REF,UMI_GDC_ID_REF,UMI_CTA_ID_REF,"
				+ "UMI_NOOFTVSETS,UMI_NOOFACS,UMI_FATAPATACODE) Values(" + docId + "," + md("cust_id") + "," + q(md("CUST_METERRENT")) + ","
				+ q(md("CUST_SERVICERENT")) + "," + q(md("CUST_TOTALOTHERCHARGES")) + "," + q(md("CUST_TOTALSECURITY")) + ","
				+ q(md("CUST_TOTALCAPITALCOST")) + "," + version + "," + q(md("CUST_PRESENTOCCUPANT")) + "," + md("CUST_SCC_ID_REF") + ","
				+ md("CUST_GDC_ID_REF") + "," + md("CUST_CTA_ID_REF") + "," + md("CUST_NOOFTVSETS") + "," + md("CUST_NOOFACS") + ","
				+ md("CUST_FATAPATACODE") + ")";
	}

	// ---------------------------------------------------------------- Panel button: fill the window

	/**
	 * was pbl_bln_CopyNameContactsFromCustID: new CU_NAMECONTACTS_DETAIL id, customer details + meters (PARENT_TAB loader), the
	 * correction row with the current master values, the approval row and the buttons row.
	 */
	public boolean pbl_bln_CopyNameContactsFromCustID(int custId) {
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from tbl_md_customers where cust_id=" + custId);
		if (c == null)
			c = new java.util.HashMap<>(); // Compiere: "No Rows", every value stays empty
		int detailId = CsSequence.nextId(SEQ_DETAIL);
		m_int_recID = detailId;
		if (!pbl_bln_DelNameContactsWindow(detailId))
			return false;

		ArrayList<String> custDetails;
		try {
			custDetails = Cp52CustomerDetails.loadCustomerDetails(custId, detailId);
		} catch (Exception e) {
			e.printStackTrace();
			return false;
		}

		int correctionId = CsSequence.nextId(SEQ_CORRECTION);
		String insCorrection = "insert into CU_NAMECONTACTS_CORRECTION(CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_CORRECTION_ID,NAME,"
				+ "RELATIONTYPE,RELATIONNAME,ADDRESSLINE1,ADDRESSLINE2,CITY,AREA,BLOCK,PHONE,CELL,CELL1,CELL2,CELL3,CELL4,FAX,EMAIL,NIC,"
				+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY , OCCUPANT_CNIC) values(" + detailId + ","
				+ correctionId + "," + q(s(c, "CUST_NAME")) + "," + s(c, "CUST_RELATIONTYPE") + "," + q(s(c, "CUST_RELATIONNAME")) + ","
				+ q(s(c, "CUST_ADDRESS1")) + "," + q(s(c, "CUST_ADDRESS2")) + "," + s(c, "CUST_CTY_ID_REF") + "," + s(c, "CUST_AREA_REF") + ","
				+ s(c, "CUST_BLOCK_REF") + "," + q(s(c, "CUST_PHONE")) + "," + q(s(c, "CUST_CELL")) + "," + q(s(c, "CUST_CELL1")) + ","
				+ q(s(c, "CUST_CELL2")) + "," + q(s(c, "CUST_CELL3")) + "," + q(s(c, "CUST_CELL4")) + "," + q(s(c, "CUST_FAX")) + ","
				+ q(s(c, "CUST_EMAIL")) + "," + q(s(c, "CUST_NIC")) + ",0,0,'Y',sysdate,sysdate,0,0 , " + q(s(c, "CUST_OCCUPANT_CNIC")) + ")";
		int approvalId = CsSequence.nextId(SEQ_APPROVAL);
		String insApproval = "Insert into CU_NAMECONTACTS_APPROVAL (CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_APPROVAL_ID,AD_CLIENT_ID,"
				+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + approvalId + ",0,0,'Y',sysdate,sysdate,0,0)";
		int buttonsId = CsSequence.nextId(SEQ_BUTTONS);
		String insButtons = "Insert into CU_NAMECONTACTS_BUTTONS (CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_BUTTONS_ID,AD_CLIENT_ID,"
				+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + buttonsId + ",0,0,'Y',sysdate,sysdate,0,0)";

		boolean ok = super.pbl_bln_AddToTransaction(insCorrection);
		for (String sql : custDetails) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(sql);
		}
		if (ok)
			ok = super.pbl_bln_AddToTransaction(insApproval);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(insButtons);
		return ok;
	}

	/** a column of the master row as Compiere's rs.getString (null stays null; numbers without ".0") */
	private static String s(Map<String, Object> row, String col) {
		Object o = row.get(col);
		if (o == null)
			return null;
		if (o instanceof java.math.BigDecimal)
			return ((java.math.BigDecimal) o).toPlainString();
		return o.toString();
	}

	// ---------------------------------------------------------------- delete the window rows

	/** was pbl_bln_DelFromNameContacts (after Submit / Approve / Reject / Allow Edit) */
	public boolean pbl_bln_DelFromNameContacts(int detailId) {
		return pbl_bln_DelNameContactsWindow(detailId);
	}

	/** was pbl_bln_DelNameContactsWindow */
	public boolean pbl_bln_DelNameContactsWindow(int detailId) {
		String[] tables = { "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history", "cu_namecontacts_correction",
				"cu_namecontacts_approval", "cu_namecontacts_buttons" };
		boolean ok = true;
		for (String t : tables) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction("delete from " + t + " where CU_NAMECONTACTS_DETAIL_ID=" + detailId);
		}
		return ok;
	}

	// ---------------------------------------------------------------- Approve

	/** was pbl_bln_ApproveNameContacts(docId): latest TBL_PERSONALINFO version into TBL_MD_CUSTOMERS, document Approved and posted */
	public boolean pbl_bln_ApproveNameContacts(int docId) {
		if (0 == docId)
			return false;
		// Compiere: the billing-status check is switched off here ("remove restriction in change of name and contact")
		if (BillInstalmentApprove.isLocked(docId)) {
			AproveError = "The transaction(s) cannot be approved at this time because Billing and Updation is under process for customer(s) "
					+ "involved in the transaction(s). Please try after some time.";
			return false;
		}
		boolean ok = super.pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + docId
				+ " AND upi_version=(select max(upi_version) from tbl_personalinfo where upi_doc_id_ref=" + docId + ")");
		if (!ok)
			return false;
		ok = super.pbl_bln_isNextRowAvailable("tbl_personalinfo");
		if (!ok)
			return false;

		String pi = "tbl_personalinfo";
		String custUpdate = "update tbl_md_customers set CUST_NAME=" + q(pbl_str_getData(pi, "upi_name")) + ",CUST_RELATIONTYPE="
				+ pbl_str_getData(pi, "upi_relationtype_ref") + ",CUST_RELATIONNAME=" + q(pbl_str_getData(pi, "upi_relationname"))
				+ ",CUST_ADDRESS1=" + q(pbl_str_getData(pi, "upi_address1")) + ",CUST_ADDRESS2=" + q(pbl_str_getData(pi, "upi_address2"))
				+ ",CUST_CTY_ID_REF=" + pbl_str_getData(pi, "upi_cty_id_ref") + ",CUST_AREA_REF=" + pbl_str_getData(pi, "upi_area_ab_id_ref")
				+ ",CUST_BLOCK_REF=" + pbl_str_getData(pi, "upi_block_ab_id_ref") + ",CUST_PHONE=" + q(pbl_str_getData(pi, "upi_phone"))
				+ ",CUST_FAX=" + q(pbl_str_getData(pi, "upi_fax")) + ",CUST_CELL=" + q(pbl_str_getData(pi, "upi_cell")) + ",CUST_CELL1="
				+ q(pbl_str_getData(pi, "upi_cell1")) + ",CUST_CELL2=" + q(pbl_str_getData(pi, "upi_cell2")) + ",CUST_CELL3="
				+ q(pbl_str_getData(pi, "upi_cell3")) + ",CUST_CELL4=" + q(pbl_str_getData(pi, "upi_cell4")) + ",CUST_EMAIL="
				+ q(pbl_str_getData(pi, "upi_email")) + ",CUST_OCCUPANT_CNIC =  FNC_GET_VALIDATED_CNIC(REGEXP_REPLACE("
				+ q(pbl_str_getData(pi, "UPI_OCCUPANT_CNIC")) + ", '\\D', '')),CUST_NIC=" + q(pbl_str_getData(pi, "upi_nic"))
				+ " WHERE CUST_ID=" + pbl_str_getData(pi, "upi_cust_id_ref");

		int approved = 10, approveAction = 10;
		String docUpdate = "Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + approved + ",doc_usr_id_ref= " + m_int_UserID
				+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , DOC_ISPOSTED=1 WHERE DOC_ID=" + docId;
		int ouId = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", docId);
		int version = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", docId);
		String history = "insert into TBL_DOC_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,"
				+ "DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values(" + docId + ",sysdate," + m_int_UserID + "," + ouId + "," + version
				+ ",'Correction of Name/Contacts Approved'," + approved + "," + approveAction + ")";

		ok = super.pbl_bln_AddToTransaction(custUpdate);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(docUpdate);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(history);
		return ok;
	}

	/** was pbl_bln_IsSameString: equal after trim, null = "" */
	public static boolean pbl_bln_IsSameString(String a, String b) {
		return (a == null ? "" : a).trim().equals((b == null ? "" : b).trim());
	}

	/** was pvt_MakeQueryValue: null / blank -&gt; null, else quoted (iDempiere: ' doubled) */
	static String q(String v) {
		if (null == v || v.trim().equals(""))
			return "null";
		return "'" + v.replace("'", "''") + "'";
	}
}
