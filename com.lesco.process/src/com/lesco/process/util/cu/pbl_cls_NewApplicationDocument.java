package com.lesco.process.util.cu;

import java.util.ArrayList;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.CsSequence;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_NewApplicationDocument</code> (E:\lesco, 1854 lines; checked against the class
 * deployed in C:\Compiere2\lib\Compiere.jar, decompiled to D:\lesco_fixes\compiere_decompiled\nca_app): the New Connection Application
 * part used by window 1000110 "New Connection Application" (buttons Submit Application 1000055 / Connection Activation 1000057).
 * <ul>
 * <li>constructor(user id), setAppID, pbl_str_getQueryData (lines 26-66)</li>
 * <li>pbl_bln_InsertNewApplicationData (line 73): starts the transaction; TBL_DOC_INDEX (type 2, status 11 Submitted Application),
 * TBL_CUSTOMER, TBL_PERSONALINFO, TBL_CONNECTIONINFO, TBL_MISCINFO, TBL_CUSTOMERTYPEDETAIL, TBL_DOC_ENTITIES, TBL_DOC_HISTORY</li>
 * <li>pbl_bln_DeleteFromAppWindow (line 1183): the 4 window tables of the application</li>
 * <li>pbl_bln_CopyDataToActWindow (line 1202) / pbl_bln_DelActWindow (line 1735): fill window 1000287 "New Connection Activation"</li>
 * </ul>
 * Not ported: the constructor (String[], int), pbl_stc_prepareDoc, pbl_bln_UpdateData and pbl_bln_ClearActWindow (commented out in
 * Compiere, not in the deployed class); the Un-Registered Consumers and Bank Guarantee methods (other menus).
 * <p>
 * Same SQL text as Compiere. Differences: ' in a text value is doubled ({@link #q(String)}); ids come from the same Oracle sequences
 * (Compiere DB.getNextID(ctx, "&lt;table&gt;") = &lt;TABLE&gt;_SEQ.nextval) through CsSequence; the CUS_ATTRIBUTES ids are taken from
 * the sequence for every row (Compiere took one value and counted up with id++, which could collide with later sequence values).
 * <p>
 * Kept as in Compiere: pbl_bln_DelActWindow deletes from NEWACTIVATION_BUTTONS and CopyDataToActWindow inserts into it. That table does
 * not exist on LESCO (checked 09 Dec 2026), so the delete fails and CopyDataToActWindow always returns false: the Connection Activation
 * button 1000057 of window 1000110 never worked in Compiere (everything is rolled back). All 366 NEWACTIVATION rows on LESCO come from
 * the queue button 1000224 (ACR_DOC_ID_REF set). The DELETE of NEWACTIVATION_BUTTONS uses newactivation_buttons_id (sic). ERP_TRACKING_NO
 * is put into TBL_PERSONALINFO without quotes (sic).
 */
public class pbl_cls_NewApplicationDocument extends pbl_cls_Document {

	/** tables of window 1000110 */
	public static final String T_APP = "newapplication", T_ATTR = "new_cus_attributes", T_PERSONAL = "new_personalinfo",
			T_BUTTONS = "new_buttons";
	/** Compiere DB.getNextID(ctx, "...") = Oracle sequence &lt;TABLE&gt;_SEQ */
	public static final String SEQ_NEWAPPLICATION = "NEWAPPLICATION_SEQ", SEQ_NEW_CUS_ATTRIBUTES = "NEW_CUS_ATTRIBUTES_SEQ",
			SEQ_NEW_PERSONALINFO = "NEW_PERSONALINFO_SEQ", SEQ_NEW_BUTTONS = "NEW_BUTTONS_SEQ";
	public static final String SEQ_NEWACTIVATION = "NEWACTIVATION_SEQ", SEQ_CUS_ATTRIBUTES = "CUS_ATTRIBUTES_SEQ",
			SEQ_ACT_CONNECTIONINFO = "ACT_CONNECTIONINFO_SEQ", SEQ_ACT_OTHERCHARGES = "ACT_OTHERCHARGES_SEQ",
			SEQ_ACT_CAPITALCOST = "ACT_CAPITALCOST_SEQ", SEQ_ACT_NOOFMETERS = "ACT_NOOFMETERS_SEQ",
			SEQ_ACT_STREETLIGHTCATEGORY = "ACT_STREETLIGHTCATEGORY_SEQ", SEQ_ACT_PREAPPROVALINFO = "ACT_PREAPPROVALINFO_SEQ",
			SEQ_ACT_BANKGURANTEE = "ACT_BANKGURANTEE_SEQ", SEQ_NEWACTIVATION_BUTTONS = "NEWACTIVATION_BUTTONS_SEQ";

	private int m_int_NewApplication_ID = 0;
	public int m_int_Doc_ID = 0;
	public int m_int_RegOffice = 0;
	public int m_int_UserID = -1;
	public int m_int_recid;
	/** the new NEWACTIVATION_ID of CopyDataToActWindow (window record to open) */
	public int m_int_recID = 0;

	public pbl_cls_NewApplicationDocument(int user_id) {
		m_int_UserID = user_id;
	}

	public void setAppID(int p_int_AppID) {
		m_int_NewApplication_ID = p_int_AppID;
	}

	public int getAppID() {
		return m_int_NewApplication_ID;
	}

	@Override
	public String[] pbl_str_getQueryData(String p_str_table, String[] p_arr_cols) {
		String arr_values[] = new String[p_arr_cols.length];
		for (int i = 0; i < p_arr_cols.length; i++)
			arr_values[i] = pbl_str_getData(p_str_table, p_arr_cols[i]);
		return arr_values;
	}

	// ---------------------------------------------------------------- Submit Application

	/** was pbl_bln_InsertNewApplicationData(Ad_Org_ID): Ad_Org_ID is the login org (= OU_CODE) */
	public boolean pbl_bln_InsertNewApplicationData(int Ad_Org_ID) {
		super.pbl_bln_StartTransaction();
		int int_DocID = super.pbl_int_getNextDocID();
		m_int_Doc_ID = int_DocID;
		int int_DocType_ID = 2; // New Connection Application
		int int_DocStatus_ID = 11; // Submitted Application
		int int_Action_ID = 11;

		String str_InsertDocumentQuery = "Insert into TBL_DOC_INDEX (DOC_ID,DOC_DOCT_ID_REF,DOC_DOCS_ID_REF,DOC_OU_ID_REF,DOC_EXECUTIONDATE,"
				+ "DOC_USR_ID_REF,DOC_BILLCYC_ID_REF,DOC_CURRENTVERSION,DOC_LASTACTION_TIMESTAMP,DOC_ISPOSTED) VALUES (" + int_DocID + ","
				+ int_DocType_ID + "," + int_DocStatus_ID + "," + "NVL((SELECT OU_ID From tbl_md_operationunits where ou_code = " + Ad_Org_ID
				+ "),2)," + "sysdate," + m_int_UserID + "," + "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ),"
				+ "1," + "systimestamp," + "0)";

		String p = T_PERSONAL, a = T_APP;
		String str_PersonalInfoQuery = "Insert into tbl_personalinfo (UPI_DOC_ID_REF,UPI_CUST_ID_REF,UPI_NAME,UPI_RELATIONTYPE_REF,"
				+ "UPI_RELATIONNAME,UPI_ADDRESS1,UPI_ADDRESS2,UPI_CTY_ID_REF,UPI_AREA_AB_ID_REF,UPI_BLOCK_AB_ID_REF,UPI_PHONE,UPI_FAX,UPI_CELL,"
				+ "UPI_EMAIL,UPI_NIC,UPI_GST,UPI_NTN,UPI_APPLICATIONDATE,UPI_APPLICATIONNO,UPI_VERSION ,UPI_ERP_TRACKING_NO) Values("
				+ int_DocID + "," + "0," + q(d(p, "NAME")) + "," + d(p, "RELATIONTYPE") + "," + q(d(p, "RELATIONNAME")) + ","
				+ q(d(p, "ADDRESSLINE1")) + "," + q(d(p, "ADDRESSLINE2")) + "," + d(p, "CITY") + "," + d(p, "AREA") + "," + d(p, "BLOCK") + ","
				+ q(d(p, "PHONE")) + "," + q(d(p, "FAX")) + "," + q(d(p, "CELL")) + "," + q(d(p, "EMAIL")) + "," + q(d(p, "NIC")) + ","
				+ q(d(p, "GSTNO")) + "," + q(d(p, "NTN")) + "," + "to_date('" + d(a, "APPLICATIONDATE") + "','YYYY-MM-DD'),"
				+ q(d(a, "APPLICATIONNO")) + ",1," + d(a, "ERP_TRACKING_NO") + ")"; // sic: no quotes

		int int_IsCorporate = 0;
		String str_CorporateID = d(a, "CORPORATEID");
		if (null != str_CorporateID && !(str_CorporateID.trim().equals("")) && !(str_CorporateID.trim().equals("0")))
			int_IsCorporate = 1;
		int connectionType_New = Integer.parseInt(d(a, "CONNECTIONTYPE"));
		double load_New = Double.parseDouble(d(a, "LOAD"));
		if (connectionType_New == 2 && load_New > 500)
			connectionType_New = 3;
		String str_CustomerQuery = "insert into tbl_customer (UCUST_ID,UCUST_DOC_ID_REF,UCUST_ISCORPORATE,UCUST_CORPORATE_ID,"
				+ "UCUST_CONNECTIONTYPE_REF,UCUST_VERSION) values(" + "0," + int_DocID + "," + int_IsCorporate + "," + str_CorporateID + ","
				+ connectionType_New + "," + "1)";

		String str_ConnectionInfoQuery = "insert into tbl_connectioninfo (UCI_DOC_ID_REF,UCI_CUST_ID_REF,UCI_TRF_ID_REF,UCI_LOAD,UCI_VERSION ) "
				+ "values(" + int_DocID + "," + "0," + d(a, "TARIFF") + "," + d(a, "LOAD") + "," + "1)";

		String str_MiscInfoQuery = "insert into tbl_miscinfo (UMI_DOC_ID_REF,UMI_CUST_ID_REF,UMI_PRESENTOCCUPANT,UMI_NOOFTVSETS,UMI_NOOFACS,"
				+ "UMI_VERSION) values(" + int_DocID + "," + "0," + q(d(p, "PRESENTOCCUPANT")) + "," + d(a, "NOOFTVSETS") + ","
				+ d(a, "NOOFACS") + "," + "1)";

		boolean bln_IsInserted = super.pbl_bln_AddToTransaction(str_InsertDocumentQuery);
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_CustomerQuery);
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_PersonalInfoQuery);
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_ConnectionInfoQuery);
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_MiscInfoQuery);

		// customer attributes (value empty / 0 is skipped)
		if (bln_IsInserted) {
			while (super.pbl_bln_isNextRowAvailable(T_ATTR) && bln_IsInserted) {
				String str_AttrValue = d(T_ATTR, "VALUE");
				if ((str_AttrValue != null) && !(str_AttrValue.trim().equals("")) && !(str_AttrValue.trim().equals("0"))) {
					String str_CT_Detail_Query = "insert into tbl_customertypedetail (UCTD_DOC_ID_REF,UCTD_CUST_ID_REF,UCTD_CTA_ID_REF,"
							+ "UCTD_CAV_ID_REF,UCTD_VERSION) values(" + int_DocID + "," + "0," + d(T_ATTR, "ATTRIBUTE") + "," + str_AttrValue + ","
							+ "1)";
					bln_IsInserted = super.pbl_bln_AddToTransaction(str_CT_Detail_Query);
				}
			}
		}

		if (bln_IsInserted) {
			String str_Entities_Query = "Insert into TBL_DOC_ENTITIES (DOCE_DOC_ID_REF,DOCE_CUST_ID_REF,DOCE_DEF_ID_REF,DOCE_B_ID_REF,"
					+ "DOCE_OU_ID_REF,DOCE_CONSUMERNO,DOCE_F_ID_REF) VALUES (" + int_DocID + "," + "0," + "0," + "0," + "0," + "0," + "0)";
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_Entities_Query);
		}

		if (bln_IsInserted) {
			String str_History_Query = "Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,"
					+ "DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + int_DocID + "," + "sysdate," + m_int_UserID + "," + "0,"
					+ "1," + "'New Connection Application Submitted'," + int_DocStatus_ID + "," + int_Action_ID + ")";
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_History_Query);
		}
		return bln_IsInserted;
	}

	/** was pbl_bln_DeleteFromAppWindow(): the rows of window 1000110 of this application */
	public boolean pbl_bln_DeleteFromAppWindow() {
		String str_DelQuery1 = "delete from newapplication where newapplication_id=" + m_int_NewApplication_ID;
		String str_DelQuery2 = "delete from new_cus_attributes where newapplication_id=" + m_int_NewApplication_ID;
		String str_DelQuery3 = "delete from new_personalinfo where newapplication_id=" + m_int_NewApplication_ID;
		String str_DelQuery4 = "delete from new_buttons where newapplication_id=" + m_int_NewApplication_ID;
		boolean bln_IsDeleted = super.pbl_bln_AddToTransaction(str_DelQuery1);
		if (bln_IsDeleted)
			bln_IsDeleted = super.pbl_bln_AddToTransaction(str_DelQuery2);
		if (bln_IsDeleted)
			bln_IsDeleted = super.pbl_bln_AddToTransaction(str_DelQuery3);
		if (bln_IsDeleted)
			bln_IsDeleted = super.pbl_bln_AddToTransaction(str_DelQuery4);
		return bln_IsDeleted;
	}

	// ---------------------------------------------------------------- Connection Activation (window 1000287)

	/**
	 * was pbl_bln_CopyDataToActWindow(): new NEWACTIVATION_ID (m_int_recID), old rows of that id deleted, then the application copied into
	 * the tables of window 1000287. Needs the result set "new_cus_attributes1". Always false on LESCO (see class comment).
	 */
	public boolean pbl_bln_CopyDataToActWindow() {
		int int_NewActivation_ID = m_int_recID = CsSequence.nextId(SEQ_NEWACTIVATION);
		if (!pbl_bln_DelActWindow(int_NewActivation_ID))
			return false;
		String a = T_APP, p = T_PERSONAL;
		String str_CONNECTIONTYPE = d(a, "CONNECTIONTYPE");
		if ("3".equals(str_CONNECTIONTYPE))
			str_CONNECTIONTYPE = "2";
		String str_CopyQuery1 = "Insert into newactivation (NEWACTIVATION_ID,DOC_ID,DOCSTATUS,CANSUBMIT,APPLICATIONNO,APPLICATIONDATE,"
				+ "CONNECTIONTYPE,CORPORATEID,CUSTOMERTYPE,TARIFF,LOAD,NOOFTVSETS,NOOFACS,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,"
				+ "CREATEDBY,UPDATEDBY) values(" + int_NewActivation_ID + "," + m_int_Doc_ID + "," + "'Submitted Application'," + "1,"
				+ q(d(a, "APPLICATIONNO")) + "," + "to_date('" + d(a, "APPLICATIONDATE") + "','YYYY-MM-DD')," + str_CONNECTIONTYPE + ","
				+ d(a, "CORPORATEID") + "," + d(a, "CUSTOMERTYPE") + "," + d(a, "TARIFF") + "," + d(a, "LOAD") + "," + d(a, "NOOFTVSETS") + ","
				+ d(a, "NOOFACS") + "," + "0,0,'Y',sysdate,sysdate,0,0)";

		ArrayList<String> al_CTD_Quries = new ArrayList<>();
		while (super.pbl_bln_isNextRowAvailable("new_cus_attributes1")) {
			int cus_attributes_id = CsSequence.nextId(SEQ_CUS_ATTRIBUTES); // Compiere: one getNextID, then id++
			al_CTD_Quries.add("insert into cus_attributes(cus_attributes_id,NEWACTIVATION_ID,Attribute,Value,CUSTOMERTYPE,AD_CLIENT_ID,"
					+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + cus_attributes_id + "," + int_NewActivation_ID + ","
					+ d("new_cus_attributes1", "ATTRIBUTE") + "," + d("new_cus_attributes1", "VALUE") + ","
					+ d("new_cus_attributes1", "CUSTOMERTYPE") + "," + "0,0,'Y',sysdate,sysdate,0,0)");
		}

		int int_ACT_CONNECTIONINFO_ID = CsSequence.nextId(SEQ_ACT_CONNECTIONINFO);
		String str_CopyQuery2 = "Insert into act_connectioninfo (ACT_CONNECTIONINFO_ID,NEWACTIVATION_ID,NAME,RELATIONTYPE,RELATIONNAME,"
				+ "PRESENTOCCUPANT,ADDRESSLINE1,ADDRESSLINE2,CITY,AREA,BLOCK,PHONE,CELL,FAX,EMAIL,NIC,GSTNO,NTN,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,"
				+ "CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_ACT_CONNECTIONINFO_ID + "," + int_NewActivation_ID + ","
				+ q(d(p, "NAME")) + "," + d(p, "RELATIONTYPE") + "," + q(d(p, "RELATIONNAME")) + "," + q(d(p, "PRESENTOCCUPANT")) + ","
				+ q(d(p, "ADDRESSLINE1")) + "," + q(d(p, "ADDRESSLINE2")) + "," + d(p, "CITY") + "," + d(p, "AREA") + "," + d(p, "BLOCK") + ","
				+ q(d(p, "PHONE")) + "," + q(d(p, "CELL")) + "," + q(d(p, "FAX")) + "," + q(d(p, "EMAIL")) + "," + q(d(p, "NIC")) + ","
				+ q(d(p, "GSTNO")) + "," + q(d(p, "NTN")) + "," + "0,0,'Y',sysdate,sysdate,0,0)";
		String str_CopyQuery3 = emptyRow("act_othercharges", "ACT_OTHERCHARGES_ID", CsSequence.nextId(SEQ_ACT_OTHERCHARGES), int_NewActivation_ID);
		String str_CopyQuery4 = emptyRow("act_capitalcost", "ACT_CAPITALCOST_ID", CsSequence.nextId(SEQ_ACT_CAPITALCOST), int_NewActivation_ID);
		String str_CopyQuery5 = emptyRow("ACT_NOOFMETERS", "ACT_NOOFMETERS_ID", CsSequence.nextId(SEQ_ACT_NOOFMETERS), int_NewActivation_ID);
		String str_CopyQuery6 = emptyRow("ACT_STREETLIGHTCATEGORY", "ACT_STREETLIGHTCATEGORY_ID", CsSequence.nextId(SEQ_ACT_STREETLIGHTCATEGORY),
				int_NewActivation_ID);
		String str_CopyQuery7 = emptyRow("act_preapprovalinfo", "ACT_PREAPPROVAL_ID", CsSequence.nextId(SEQ_ACT_PREAPPROVALINFO),
				int_NewActivation_ID);
		int int_newactivation_buttons_ID = CsSequence.nextId(SEQ_NEWACTIVATION_BUTTONS);
		String str_CopyQuery8 = "Insert into newactivation_buttons (NEWACTIVATION_ID,NEWACTIVATION_BUTTONS_ID,DOC_ID,DOCSTATUS,CANSUBMIT,"
				+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NewActivation_ID + ","
				+ int_newactivation_buttons_ID + "," + m_int_Doc_ID + "," + "'Submitted Application'," + "1," + "0,0,'Y',sysdate,sysdate,0,0)";

		boolean bln_IsCopied = super.pbl_bln_AddToTransaction(str_CopyQuery1);
		for (String sql : al_CTD_Quries) {
			if (bln_IsCopied)
				bln_IsCopied = super.pbl_bln_AddToTransaction(sql);
		}
		for (String sql : new String[] { str_CopyQuery2, str_CopyQuery3, str_CopyQuery4, str_CopyQuery5, str_CopyQuery6, str_CopyQuery7,
				str_CopyQuery8 }) {
			if (bln_IsCopied)
				bln_IsCopied = super.pbl_bln_AddToTransaction(sql);
		}
		return bln_IsCopied;
	}

	/** row of a tab of window 1000287 with only its id and NEWACTIVATION_ID (Compiere str_CopyQuery3..7) */
	private static String emptyRow(String table, String keyCol, int id, int actId) {
		return "Insert into " + table + " (" + keyCol + ",NEWACTIVATION_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY)"
				+ " values(" + id + "," + actId + "," + "0,0,'Y',sysdate,sysdate,0,0)";
	}

	/** was pbl_bln_DelActWindow(p_int_recID): the rows of window 1000287 of one NEWACTIVATION_ID (13 statements, Compiere text) */
	public boolean pbl_bln_DelActWindow(int p_int_recID) {
		String[] tables = { "newactivation", "act_connectioninfo", "act_othercharges", "othercharges", "act_capitalcost", "act_noofmeters",
				"generalmeters", "industrialmeters", "act_streetlightcategory", "streetlightfixtures", "act_preapprovalinfo", "cus_attributes" };
		boolean bln_IsDeleted = true;
		for (String t : tables) {
			if (bln_IsDeleted)
				bln_IsDeleted = super.pbl_bln_AddToTransaction("delete from " + t + " where NEWACTIVATION_ID = " + p_int_recID);
		}
		if (bln_IsDeleted) // sic: key column of the buttons table; the table does not exist on LESCO, so this fails
			bln_IsDeleted = super.pbl_bln_AddToTransaction("delete from newactivation_buttons where newactivation_buttons_id = " + p_int_recID);
		return bln_IsDeleted;
	}

	// ---------------------------------------------------------------- helpers

	private String d(String table, String col) {
		return super.pbl_str_getData(table, col);
	}

	/** was pvt_MakeQueryValue (instance method in Compiere) */
	@SuppressWarnings("unused")
	private String pvt_MakeQueryValue(String p_str_Val) {
		return q(p_str_Val);
	}

	/** Compiere pvt_MakeQueryValue: empty -&gt; null, else 'value' (iDempiere: ' doubled) */
	public static String q(String v) {
		if (null == v || v.trim().equals(""))
			return "null";
		return "'" + v.replace("'", "''") + "'";
	}
}
