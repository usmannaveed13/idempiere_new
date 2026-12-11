package com.lesco.process.util.cu;

import org.compiere.util.CLogger;

import com.lesco.process.process.cm.pbl_cls_Document;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_OccupantDocument</code> (Compiere.jar, decompiled; same as E:\lesco), document
 * "Occupant CNIC" (TBL_DOC_TYPES 170). Unlike the other Customer Updates its document lives in the data entry tables
 * (TBL_DOC_INDEX_cu_dataentry, TBL_DOC_ENTITIES_cu_dataentry, TBL_DOC_HISTORY_cu_dataentry, tbl_personalinfo_cu_dataentry,
 * tbl_customer_cu_dataentry, tbl_connectioninfo_cudataentry, tbl_miscinfo_cu_dataentry) plus tbl_occupant_nic; Approve copies it into the
 * normal tables and writes the new occupant CNIC into TBL_MD_CUSTOMERS.
 * <ul>
 * <li>{@link #pbl_bln_InsertInOccupant()}: Submit of window 1001118 (Occupant CNIC Entry Form); the document tables cu_panel_filter,
 * CU_occupantCNIC, cu_panel_detail and tbl_md_customers must be added by the caller</li>
 * <li>{@link #pbl_bln_Clear(int)}: clears the entry form after the Submit</li>
 * <li>{@link #pbl_bln_ApproveOccupantCNIC(int)}: Approve of the Customer Updates Queue (window 1000304)</li>
 * </ul>
 * Not ported (no caller in the ported windows): showHistory, pbl_bln_CopyOccupantDetail / pbl_bln_clearOccupant (tables
 * CU_OCCUPANTCNICPunching / cu_occupant_button, not used by any LESCO window), pbl_bln_ClearOnfilter, pbl_stc_prepareDoc.
 * <p>
 * Quirks kept as in Compiere: the first Submit also writes a version 0 copy of the master data (UPI_CELL4 gets CUST_CELL3, the
 * tbl_occupant_nic version 0 row reads the non-existing column CUST_OCCUPANT_NIC = null); UCI_CABLEOPERATOR is always 1 (the quoted text
 * was compared with the char 'N'); UCI_SEASONALAGE reads the misspelled column CUST_SEASONANAGE = null; the version 1 personal info row
 * keeps only the new NIC (UPI_NIC = occupant CNIC) and empty name / address fields; TBL_DOC_INDEX_cu_dataentry is posted (ISPOSTED = 1)
 * at Approve. Differences: none in the SQL; println is the server log.
 */
public class pbl_cls_OccupantDocument extends pbl_cls_Document {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_OccupantDocument.class);

	/** TBL_DOC_TYPES "Occupant CNIC" */
	public static final int DOCT_OCCUPANT_CNIC = 170;
	public static final int WINDOW_OCCUPANT = 1001118;
	public static final String T_OCCUPANT = "CU_occupantCNIC";

	public int m_int_UserID = -1;
	public String AproveError = "";
	public int m_int_recID = 0;

	public pbl_cls_OccupantDocument(int user_id) {
		this.m_int_UserID = user_id;
	}

	public pbl_cls_OccupantDocument() {
	}

	/** was pbl_bln_InsertInOccupant: new document (status Submitted) or the next version of an Editing Allowed one */
	public boolean pbl_bln_InsertInOccupant() {
		int int_DocID = super.pbl_int_getNextDocID();
		String str_PersonalInfoQuery1 = null, str_CustomerQuery1 = null, str_ConnectioninfoQuery1 = null, str_MiscinfoQuery1 = null;
		String str_Occupant_1 = null;
		int int_Version = 1;
		boolean bln_IsEdited = false;
		int int_NC_DocT_ID = DOCT_OCCUPANT_CNIC;
		int int_Submitted_DocS_ID = 18;
		int int_EA_DocS_ID = 7;
		int int_Submit_Action_ID = 11;
		int int_Curr_DOC_ID = 0;
		int int_Curr_DOCS_ID = 0;
		String str_DOCID = super.pbl_str_getData(T_OCCUPANT, "DOCID");
		String str_DOC_STATUS = super.pbl_str_getData(T_OCCUPANT, "STATUS");
		try {
			if (str_DOCID != null && !str_DOCID.trim().equals(""))
				int_Curr_DOC_ID = Integer.parseInt(str_DOCID);
			if (str_DOC_STATUS != null && !str_DOC_STATUS.trim().equals(""))
				int_Curr_DOCS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", str_DOC_STATUS);
		} catch (Exception exp) {
			log.warning("DOCID / STATUS: " + exp);
		}

		String MD = "tbl_md_customers";
		if (int_Curr_DOC_ID > 0 && int_Curr_DOCS_ID == int_EA_DocS_ID) {
			bln_IsEdited = true;
			int_Version = 1 + pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index_cu_dataentry", "DOC_CURRENTVERSION", "doc_id", int_Curr_DOC_ID);
			int_DocID = int_Curr_DOC_ID;
		} else {
			if (int_Curr_DOC_ID != 0 || int_Curr_DOCS_ID != 0) {
				log.warning("Error: Unknown Doc_ID / Status " + str_DOCID + " / " + str_DOC_STATUS);
				return false;
			}
			String custId = super.pbl_str_getData(MD, "cust_id");
			// version 0: the master data before the change
			str_PersonalInfoQuery1 = "Insert into tbl_personalinfo_cu_dataentry (UPI_DOC_ID_REF,UPI_CUST_ID_REF,UPI_NAME,UPI_RELATIONTYPE_REF,"
					+ "UPI_RELATIONNAME,UPI_ADDRESS1,UPI_ADDRESS2,UPI_CTY_ID_REF,UPI_AREA_AB_ID_REF,UPI_BLOCK_AB_ID_REF,UPI_PHONE,UPI_FAX,UPI_CELL,"
					+ "UPI_CELL1,UPI_CELL2,UPI_CELL3,UPI_CELL4,UPI_EMAIL,UPI_NIC,UPI_VERSION,UPI_GST,UPI_NTN,UPI_NEIGHBOURREFNO,UPI_APPLICATIONDATE,"
					+ "UPI_APPLICATIONNO) Values(" + int_DocID + "," + custId + "," + q(md("CUST_NAME")) + "," + q(md("CUST_RELATIONTYPE")) + ","
					+ q(md("CUST_RELATIONNAME")) + "," + q(md("CUST_ADDRESS1")) + "," + q(md("CUST_ADDRESS2")) + "," + q(md("CUST_CTY_ID_REF")) + ","
					+ q(md("CUST_AREA_REF")) + "," + q(md("CUST_BLOCK_REF")) + "," + q(md("CUST_PHONE")) + "," + q(md("CUST_FAX")) + ","
					+ q(md("CUST_CELL")) + "," + q(md("CUST_CELL1")) + "," + q(md("CUST_CELL2")) + "," + q(md("CUST_CELL3")) + ","
					+ q(md("CUST_CELL3")) /* kept as in Compiere: CELL3 for UPI_CELL4 */ + "," + q(md("CUST_EMAIL")) + "," + q(md("CUST_NIC")) + ","
					+ "0," + q(md("CUST_GST")) + "," + q(md("CUST_NTN")) + "," + q(md("CUST_NEIGHBOURREFERENCENO")) + "," + "to_Date("
					+ q(md("CUST_APPLICATIONDATE")) + ",'YYYY-MM-DD')," + q(md("CUST_APPLICATIONNO")) + ")";
			str_CustomerQuery1 = customerInsert(int_DocID, custId, 0);
			str_ConnectioninfoQuery1 = connectionInsert(int_DocID, custId, 0);
			str_MiscinfoQuery1 = miscInsert(int_DocID, custId, 0);
			// kept as in Compiere: CUST_OCCUPANT_NIC is not a column of TBL_MD_CUSTOMERS (null)
			str_Occupant_1 = " INSERT INTO tbl_occupant_nic (  \n onc_customer_id,  \n onc_occupant_cnic,  \n onc_olc_cnic,  \n onc_submitedby,  \n "
					+ "onc_doc_id_ref, \n onc_version,  \n onc_timestamp  \n ) VALUES (   \n " + custId + "," + q(md("CUST_OCCUPANT_NIC")) + ","
					+ q(md("CUST_NIC")) + ", " + this.m_int_UserID + "," + int_DocID + ",0 ,sysdate" + ")";
		}

		String str_InsertDocumentQuery;
		if (!bln_IsEdited)
			str_InsertDocumentQuery = "Insert into TBL_DOC_INDEX_cu_dataentry (DOC_ID,DOC_DOCT_ID_REF,DOC_DOCS_ID_REF,DOC_OU_ID_REF,DOC_EXECUTIONDATE,"
					+ "DOC_USR_ID_REF,DOC_BILLCYC_ID_REF,DOC_CURRENTVERSION,DOC_LASTACTION_TIMESTAMP,DOC_ISPOSTED) VALUES (" + int_DocID + ","
					+ int_NC_DocT_ID + "," + int_Submitted_DocS_ID + "," + md("cust_ou_id_ref") + "," + "sysdate," + this.m_int_UserID + ","
					+ "(select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)," + int_Version + "," + "systimestamp," + "0)";
		else
			str_InsertDocumentQuery = "Update TBL_DOC_INDEX_cu_dataentry Set DOC_DOCS_ID_REF=" + int_Submitted_DocS_ID + "," + "doc_usr_id_ref= "
					+ this.m_int_UserID + ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_CURRENTVERSION=" + int_Version + " WHERE DOC_ID="
					+ int_DocID;

		String custId = md("cust_id");
		String str_occupant_NIC = super.pbl_str_getData(T_OCCUPANT, "OCCUPANT_NIC");
		int int_NIC_code = Integer.parseInt(super.pbl_str_getData(T_OCCUPANT, "CNIC_CODE"));
		// the new version: empty name / address fields, UPI_NIC = the occupant CNIC (as in Compiere)
		String str_PersonalInfoQuery = "Insert into tbl_personalinfo_cu_dataentry (UPI_DOC_ID_REF,UPI_CUST_ID_REF,UPI_NAME,UPI_RELATIONTYPE_REF,"
				+ "UPI_RELATIONNAME,UPI_ADDRESS1,UPI_ADDRESS2,UPI_CTY_ID_REF,UPI_AREA_AB_ID_REF,UPI_BLOCK_AB_ID_REF,UPI_PHONE,UPI_FAX,UPI_CELL,UPI_CELL1,"
				+ "UPI_CELL2,UPI_CELL3,UPI_CELL4,UPI_EMAIL,UPI_NIC,UPI_VERSION,UPI_GST,UPI_NTN,UPI_NEIGHBOURREFNO,UPI_APPLICATIONDATE,UPI_APPLICATIONNO) "
				+ "Values(" + int_DocID + "," + custId + ",null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,null,"
				+ q(str_occupant_NIC) + "," + int_Version + "," + q(md("CUST_GST")) + "," + q(md("CUST_NTN")) + "," + q(md("CUST_NEIGHBOURREFERENCENO"))
				+ "," + "to_Date(" + q(md("CUST_APPLICATIONDATE")) + ",'YYYY-MM-DD')," + q(md("CUST_APPLICATIONNO")) + ")";
		String str_CustomerQuery = customerInsert(int_DocID, custId, int_Version);
		String str_ConnectioninfoQuery = connectionInsert(int_DocID, custId, int_Version);
		String str_MiscinfoQuery = miscInsert(int_DocID, custId, int_Version);
		String str_Occupant = " INSERT INTO tbl_occupant_nic (  \n onc_customer_id,  \n onc_occupant_cnic,  \n onc_olc_cnic,  \n ONC_CNIC_CODE , \n  "
				+ "onc_submitedby,  \n onc_doc_id_ref, \n onc_version,  \n onc_timestamp  \n ) VALUES (   \n " + custId + "," + q(str_occupant_NIC) + ","
				+ q(md("CUST_NIC")) + ", " + int_NIC_code + "," + this.m_int_UserID + "," + int_DocID + "," + int_Version + "," + " sysdate" + ")";
		String str_Entities_Query = "Insert into TBL_DOC_ENTITIES_cu_dataentry (DOCE_DOC_ID_REF,DOCE_CUST_ID_REF,DOCE_DEF_ID_REF,DOCE_B_ID_REF,"
				+ "DOCE_OU_ID_REF,DOCE_CONSUMERNO,DOCE_F_ID_REF) VALUES (" + int_DocID + "," + custId + "," + "0," + md("cust_b_id_ref") + ","
				+ md("cust_ou_id_ref") + "," + md("cust_consumerno") + "," + md("cust_f_id_ref") + ")";
		String str_History_Query = "Insert into TBL_DOC_HISTORY_cu_dataentry (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,"
				+ "DOCH_VERSION,DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + int_DocID + "," + "sysdate," + this.m_int_UserID + ","
				+ md("cust_ou_id_ref") + "," + int_Version + "," + "' Record for Occupant submitted '," + int_Submitted_DocS_ID + ","
				+ int_Submit_Action_ID + ")";

		boolean ok = super.pbl_bln_AddToTransaction(str_InsertDocumentQuery);
		for (String sql : new String[] { str_PersonalInfoQuery1, str_CustomerQuery1, str_ConnectioninfoQuery1, str_MiscinfoQuery1, str_Occupant_1,
				str_PersonalInfoQuery, str_CustomerQuery, str_ConnectioninfoQuery, str_MiscinfoQuery, str_Occupant }) {
			if (ok && sql != null)
				ok = super.pbl_bln_AddToTransaction(sql);
		}
		if (ok && !bln_IsEdited)
			ok = super.pbl_bln_AddToTransaction(str_Entities_Query);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(str_History_Query);
		return ok;
	}

	private String md(String col) {
		return super.pbl_str_getData("tbl_md_customers", col);
	}

	private String customerInsert(int docId, String custId, int version) {
		return "Insert into tbl_customer_cu_dataentry (UCUST_DOC_ID_REF,UCUST_ID,UCUST_CONNECTIONTYPE_REF,UCUST_B_ID_REF,UCUST_OU_ID_REF,"
				+ "UCUST_CONSUMERNO,UCUST_VERSION,UCUST_ISCORPORATE,UCUST_ISGSTEXEMPTED,UCUST_CORPORATE_ID,UCUST_ISWAPDAEMPLOYEE,UCUST_RURALURBAN,"
				+ "UCUST_STATUS) Values(" + docId + "," + custId + "," + md("CUST_CONNECTIONTYPE") + "," + md("CUST_B_ID_REF") + ","
				+ md("CUST_OU_ID_REF") + "," + md("CUST_CONSUMERNO") + "," + version + "," + md("CUST_ISCORPORATE") + "," + md("CUST_ISGSTEXEMPTED")
				+ "," + md("CUST_CORPORATEID") + "," + md("CUST_ISWAPDAEMPLOYEE") + "," + md("CUST_RURALURBAN") + "," + md("CUST_STATUS") + ")";
	}

	private String connectionInsert(int docId, String custId, int version) {
		return "Insert into tbl_connectioninfo_cudataentry (UCI_DOC_ID_REF,UCI_CUST_ID_REF,UCI_TRF_ID_REF,UCI_LOAD,UCI_F_ID_REF,UCI_DT_ID_REF,"
				+ "UCI_SUPPLYPOINTS,UCI_SEASONALCODE_REF,UCI_INCOMETAXCODE_REF,UCI_ELECTRICITYDUTY,UCI_ISSTREETLIGHT,UCI_VERSION,UCI_DATEOFCONNECTION,"
				+ "UCI_SEASONALAGE,UCI_CABLEOPERATOR) Values(" + docId + "," + custId + "," + q(md("CUST_TRF_ID_REF")) + "," + q(md("CUST_LOAD")) + ","
				+ q(md("CUST_F_ID_REF")) + "," + q(md("CUST_DT_ID_REF")) + "," + q(md("CUST_SUPPLYPOINTS")) + "," + q(md("CUST_SEASONALCODE")) + ","
				+ q(md("CUST_INCOMETAXCODE")) + "," + q(md("CUST_ELECTRICITYDUTY")) + "," + q(md("CUST_ISSTREETLIGHT")) + "," + version + ","
				+ "to_Date('" + md("CUST_DATEOFCONNECTION") + "','YYYY-MM-DD')," + md("CUST_SEASONANAGE") /* kept: misspelled, null */ + ","
				+ "1" /* kept as in Compiere: always 1 */ + ")";
	}

	private String miscInsert(int docId, String custId, int version) {
		return "Insert into tbl_miscinfo_cu_dataentry (UMI_DOC_ID_REF,UMI_CUST_ID_REF,UMI_METERRENT,UMI_SERVICERENT,UMI_TOTALOTHERCHARGES,"
				+ "UMI_TOTALSECURITY,UMI_TOTALCAPITALCOST,UMI_VERSION,UMI_PRESENTOCCUPANT,UMI_SCC_ID_REF,UMI_GDC_ID_REF,UMI_CTA_ID_REF,UMI_NOOFTVSETS,"
				+ "UMI_NOOFACS,UMI_FATAPATACODE) Values(" + docId + "," + custId + "," + q(md("CUST_METERRENT")) + "," + q(md("CUST_SERVICERENT")) + ","
				+ q(md("CUST_TOTALOTHERCHARGES")) + "," + q(md("CUST_TOTALSECURITY")) + "," + q(md("CUST_TOTALCAPITALCOST")) + "," + version + ","
				+ q(md("CUST_PRESENTOCCUPANT")) + "," + md("CUST_SCC_ID_REF") + "," + md("CUST_GDC_ID_REF") + "," + md("CUST_CTA_ID_REF") + ","
				+ md("CUST_NOOFTVSETS") + "," + md("CUST_NOOFACS") + "," + md("CUST_FATAPATACODE") + ")";
	}

	/** was pbl_bln_Clear: empties the entry form (filter values, customer details, occupant NIC / code, Submit off) */
	public boolean pbl_bln_Clear(int p_int_recID) {
		boolean ok = super.pbl_bln_AddToTransaction(
				" update cu_panel_filter set REFERENCENO = NULL , CUSTOMERID = NULL WHERE CU_PANEL_FILTER_ID = " + p_int_recID);
		if (ok)
			ok = super.pbl_bln_AddToTransaction("delete from cu_panel_detail where CU_PANEL_FILTER_ID=" + p_int_recID);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(
					"UPDATE CU_occupantCNIC SET OCCUPANT_NIC = NULL , submit = 'N' , CNIC_CODE  = NULL WHERE  CU_PANEL_FILTER_ID =" + p_int_recID);
		return ok;
	}

	/** was pbl_bln_ApproveOccupantCNIC: new CNIC into TBL_MD_CUSTOMERS, document Approved, copied from the data entry tables */
	public boolean pbl_bln_ApproveOccupantCNIC(int p_int_Doc_ID) {
		if (p_int_Doc_ID == 0) {
			log.warning("Document ID is ZERO");
			return false;
		}
		boolean ok = super.pbl_bln_addNewTable("tbl_occupant_nic", "select * from tbl_occupant_nic where onc_doc_id_ref=" + p_int_Doc_ID
				+ " AND onc_version=(select max(onc_version) from tbl_occupant_nic where onc_doc_id_ref=" + p_int_Doc_ID + ")");
		if (!ok) {
			log.warning("Error : tbl_occupant_nic Table Not Added in Document!");
			return false;
		}
		if (!super.pbl_bln_isNextRowAvailable("tbl_occupant_nic")) {
			log.warning("Error: tbl_occupant_nic Record Not Available for given Document " + p_int_Doc_ID);
			return false;
		}
		// kept as in Compiere: no space before WHERE (valid SQL after a quoted value)
		String str_Customer_Query = "update tbl_md_customers set CUST_OCCUPANT_CNIC=" + q(super.pbl_str_getData("tbl_occupant_nic", "onc_occupant_cnic"))
				+ " , CUST_OCCUPANT_CNIC_CODE=" + q(super.pbl_str_getData("tbl_occupant_nic", "ONC_CNIC_CODE")) + "WHERE CUST_ID="
				+ super.pbl_str_getData("tbl_occupant_nic", "onc_customer_id");
		int int_Approved_Status_ID = 10;
		int int_Approve_Action_ID = 10;
		String str_Update1 = "Update TBL_DOC_INDEX_cu_dataentry Set DOC_DOCS_ID_REF=" + int_Approved_Status_ID + "," + "doc_usr_id_ref= "
				+ this.m_int_UserID + ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_ISPOSTED=1" + " WHERE DOC_ID=" + p_int_Doc_ID;
		int int_ou_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index_cu_dataentry", "DOC_OU_ID_REF", "doc_id", p_int_Doc_ID);
		int int_CurrrentVersion = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index_cu_dataentry", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);
		String str_Update2 = "insert into TBL_DOC_history_cu_dataentry (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,"
				+ "DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + "," + "sysdate," + this.m_int_UserID + "," + int_ou_id + ","
				+ int_CurrrentVersion + "," + "'Occupant CNIC Approved'," + int_Approved_Status_ID + "," + int_Approve_Action_ID + ")";
		String insertIntoindex = " Insert into TBL_DOC_INDEX select * from TBL_DOC_INDEX_cu_dataentry where doc_id = " + p_int_Doc_ID;
		String insertIntoHistory = " Insert into TBL_DOC_history select * from TBL_DOC_history_cu_dataentry where DOCH_DOC_ID_REF = " + p_int_Doc_ID;
		String insertIntoENTITIES = " Insert into TBL_DOC_ENTITIES select * from TBL_DOC_ENTITIES_cu_dataentry where DOCE_DOC_ID_REF = " + p_int_Doc_ID;
		String insertMisc = " INSERT INTO tbl_miscinfo ( umi_doc_id_ref, umi_cust_id_ref, umi_presentoccupant, umi_scc_id_ref,\n umi_gdc_id_ref,  "
				+ "umi_cta_id_ref,umi_nooftvsets, umi_noofacs,  umi_fatapatacode, umi_meterrent, umi_servicerent, umi_totalothercharges,\n  "
				+ "umi_totalsecurity,  umi_totalcapitalcost, umi_version, umi_securitydate, umi_totalbg, umi_ispartailbg, umi_isamr, umi_iszric, "
				+ "umi_securitymode)\n SELECT \n  umi_doc_id_ref, umi_cust_id_ref, umi_presentoccupant, umi_scc_id_ref,\n  umi_gdc_id_ref,  "
				+ "umi_cta_id_ref,umi_nooftvsets, umi_noofacs,  umi_fatapatacode, umi_meterrent, umi_servicerent, umi_totalothercharges,\n  "
				+ "umi_totalsecurity,  umi_totalcapitalcost, umi_version, umi_securitydate, umi_totalbg, umi_ispartailbg,   umi_isamr, umi_iszric, "
				+ "umi_securitymode FROM tbl_miscinfo_cu_dataentry where umi_doc_id_ref  = " + p_int_Doc_ID;
		String insertTbl_connectioninfo = " insert into tbl_connectioninfo ( \nuci_doc_id_ref,uci_cust_id_ref,uci_dateofconnection, uci_trf_id_ref, "
				+ "uci_load, uci_f_id_ref,uci_dt_id_ref, uci_supplypoints,\n uci_seasonalcode_ref, uci_seasonalage, uci_incometaxcode_ref, "
				+ "uci_electricityduty, uci_isstreetlight, uci_version,\n uci_cableoperator, uci_is_etax_exmt, uci_strn_no, uci_appno,  uci_gst_code,  "
				+ "uci_etax_code, uci_ftax_code,\n uci_stax_code, uci_its_code, uci_rstax_code, uci_astax_code, uci_atax_code, uci_zric_code,  uci_isamr \n )\n"
				+ " select \n uci_doc_id_ref,uci_cust_id_ref,uci_dateofconnection, uci_trf_id_ref, uci_load, uci_f_id_ref,uci_dt_id_ref, "
				+ "uci_supplypoints,\n uci_seasonalcode_ref, uci_seasonalage, uci_incometaxcode_ref, uci_electricityduty, uci_isstreetlight, uci_version,\n"
				+ " uci_cableoperator, uci_is_etax_exmt, uci_strn_no, uci_appno,  uci_gst_code,  uci_etax_code, uci_ftax_code,\n uci_stax_code, "
				+ "uci_its_code, uci_rstax_code, uci_astax_code, uci_atax_code, uci_zric_code,  uci_isamr \n from tbl_connectioninfo_cudataentry  "
				+ "where uci_doc_id_ref  = " + p_int_Doc_ID;
		String insertInotTbl_customer = " INSERT INTO tbl_customer ( \n ucust_id, ucust_doc_id_ref, ucust_iscorporate, ucust_isgstexempted,"
				+ "ucust_corporate_id, ucust_connectiontype_ref,\n  ucust_consumerno, ucust_b_id_ref, ucust_ou_id_ref, ucust_ruralurban,  "
				+ "ucust_iswapdaemployee,\n ucust_status,ucust_version, ucust_old_refno) \n select \n ucust_id, ucust_doc_id_ref, ucust_iscorporate, "
				+ "ucust_isgstexempted,ucust_corporate_id, ucust_connectiontype_ref,\n ucust_consumerno, ucust_b_id_ref, ucust_ou_id_ref, "
				+ "ucust_ruralurban,  ucust_iswapdaemployee,\n  ucust_status,ucust_version, ucust_old_refno from tbl_customer_cu_dataentry where "
				+ "ucust_doc_id_ref  = " + p_int_Doc_ID;
		String insertIntotbl_personalinfo = " INSERT INTO tbl_personalinfo ( \n upi_doc_id_ref, upi_cust_id_ref,  upi_name, upi_relationtype_ref, "
				+ "upi_relationname, upi_address1, \n  upi_address2,upi_cty_id_ref, upi_area_ab_id_ref, upi_block_ab_id_ref, upi_phone, upi_fax, \n  "
				+ "upi_cell, upi_email, upi_nic, upi_gst,upi_ntn, upi_neighbourrefno, upi_applicationdate, upi_applicationno, \n  upi_version, "
				+ "upi_cell1, upi_cell2, upi_cell3, upi_cell4 ) \n select  \n upi_doc_id_ref, upi_cust_id_ref,  upi_name, upi_relationtype_ref, "
				+ "upi_relationname, upi_address1, \n  upi_address2,upi_cty_id_ref, upi_area_ab_id_ref, upi_block_ab_id_ref, upi_phone, upi_fax, \n  "
				+ "upi_cell, upi_email, upi_nic, upi_gst,upi_ntn, upi_neighbourrefno, upi_applicationdate, upi_applicationno, \n  upi_version, "
				+ "upi_cell1, upi_cell2, upi_cell3, upi_cell4  \n  from tbl_personalinfo_cu_dataentry where upi_doc_id_ref  = " + p_int_Doc_ID;
		for (String sql : new String[] { str_Customer_Query, str_Update1, str_Update2, insertIntoindex, insertIntoHistory, insertIntoENTITIES, insertMisc,
				insertTbl_connectioninfo, insertInotTbl_customer, insertIntotbl_personalinfo }) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(sql);
		}
		return ok;
	}

	/** was pvt_MakeQueryValue (no quote escaping, as in Compiere) */
	private static String q(String p_str_Val) {
		return p_str_Val != null && !p_str_Val.trim().equals("") ? "'" + p_str_Val + "'" : "null";
	}
}
