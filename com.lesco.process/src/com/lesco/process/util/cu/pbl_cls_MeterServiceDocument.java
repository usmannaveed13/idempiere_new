package com.lesco.process.util.cu;

import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentApprove;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_MeterServiceDocument</code> (E:\lesco, 699 lines), window 1000893 "Change of
 * Meter/Service Rent" (document type 139). Same SQL as Compiere; it extends the ported pbl_cls_Document, so values are read the same
 * way (pbl_str_getData) and all statements of one button run in one transaction.
 * <ul>
 * <li>pbl_bln_CopyMeterServiceRentFromCustID (line 21): panel button 1001829, fills the window</li>
 * <li>pbl_bln_InsertMeterServiceRentData (line 143): Submit, fresh document (version 0 = master data + version 1 with the new meter /
 * service rent) or re-submit of a document with status Editing Allowed (next version)</li>
 * <li>pbl_bln_ApproveMSR (line 612): Approve (window and Customer Updates Queue): TBL_MD_CUSTOMERS meter / service rent, Approved +
 * posted</li>
 * <li>pbl_bln_DelFromMeterServiceRent (line 121): delete the window rows</li>
 * </ul>
 * Kept as in Compiere: UCI_CABLEOPERATOR is always 1 (Compiere compared the quoted text with the char 'N', never equal); to_Date('...')
 * of an empty CUST_DATEOFCONNECTION fails the Submit; the Approve update is "...CUST_SERVICERENT=&lt;number&gt;WHERE CUST_ID=..." without a
 * blank and with the service rent unquoted (valid Oracle for a number).
 * <p>
 * Intended differences: text values are quoted with ' doubled (the meter / service rent of the panel copy were put into the SQL
 * unquoted; they are numbers, the result is the same); the unused reads of TBL_MD_CUSTOMERS (consumer no, batch, OU) are left out.
 * <p>
 * Record IDs: CU_NAMECONTACTS_DETAIL = Oracle sequence CU_NAMECONTACTS_DETAIL_SEQ and cu_meterservicerent_change (26 characters) =
 * CU_METERSERVICERENT_CHANGE_SEQ, as Compiere's DB.getNextID; cu_meterservicerent_buttons has 27 characters, so Compiere's
 * DB.getNextID used AD_Sequence "CU_METERSERVICERENT_BUTTONS" (LESCO CurrentNext 1002325): the same AD_Sequence is used here through
 * iDempiere's DB.getNextID.
 */
public class pbl_cls_MeterServiceDocument extends pbl_cls_Document {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_MeterServiceDocument.class);

	public static final String T_DETAIL = "cu_namecontacts_detail";
	public static final String T_CHANGE = "cu_meterservicerent_change";
	public static final String T_BUTTONS = "cu_meterservicerent_buttons";
	public static final int DOCT_MSR = 139;
	/** was DB.getNextID(ctx, "cu_meterservicerent_change") */
	public static final String SEQ_CHANGE = "CU_METERSERVICERENT_CHANGE_SEQ";
	/** was DB.getNextID(ctx, "cu_meterservicerent_buttons"): AD_Sequence name (more than 26 characters) */
	public static final String ADSEQ_BUTTONS = "CU_METERSERVICERENT_BUTTONS";
	private static final String MD = "tbl_md_customers";

	public int m_int_recID = 0;
	public int m_int_UserID = -1;
	public String AproveError = "";

	public pbl_cls_MeterServiceDocument(int user_id) {
		m_int_UserID = user_id;
	}

	public pbl_cls_MeterServiceDocument() {
	}

	private String md(String col) {
		return super.pbl_str_getData(MD, col);
	}

	/** was DB.getNextID(ctx, "cu_meterservicerent_buttons", null) */
	public static int nextButtonsId() {
		int id = DB.getNextID(Env.getCtx(), ADSEQ_BUTTONS, null);
		if (id <= 0)
			throw new AdempiereException("No ID for CU_METERSERVICERENT_BUTTONS (AD_Sequence " + ADSEQ_BUTTONS + ")");
		return id;
	}

	// ---------------------------------------------------------------- Panel copy

	/** was pbl_bln_CopyMeterServiceRentFromCustID (line 21): statements added to this document's transaction; sets m_int_recID */
	public boolean pbl_bln_CopyMeterServiceRentFromCustID(int p_int_CustID) {
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from tbl_md_customers where cust_id=" + p_int_CustID);
		// no row: Compiere put "" into the SQL (insert failed); here the customer details load fails first (customer not found)
		String int_cust_mr = null, int_cust_sr = null;
		if (c != null) {
			int_cust_mr = s(c, "CUST_METERRENT");
			int_cust_sr = s(c, "CUST_SERVICERENT");
		} else {
			log.warning("No Rows: select * from tbl_md_customers where cust_id=" + p_int_CustID);
		}
		int int_NAME_CONTACTS_DETAIL_ID = m_int_recID = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!pbl_bln_DelFromMeterServiceRent(int_NAME_CONTACTS_DETAIL_ID))
			return false;
		ArrayList<String> al_CustDetails;
		try {
			al_CustDetails = Cp52CustomerDetails.loadCustomerDetails(p_int_CustID, int_NAME_CONTACTS_DETAIL_ID);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + p_int_CustID, e);
			return false;
		}
		int cu_meterservicerent_change_id = CsSequence.nextId(SEQ_CHANGE);
		String str_query = "insert into cu_meterservicerent_change ( " + " CU_NAMECONTACTS_DETAIL_ID , " + " CU_METERSERVICERENT_CHANGE_ID ,"
				+ " SERVICERENT , " + " METERRENT , " + " CREATED , " + " UPDATED , " + " ISACTIVE , " + " AD_CLIENT_ID , " + " AD_ORG_ID ,"
				+ " CREATEDBY , " + " UPDATEDBY ) Values (" + int_NAME_CONTACTS_DETAIL_ID + " , " + cu_meterservicerent_change_id + " , "
				+ q(int_cust_sr) + " , " + q(int_cust_mr) + " , " + "sysdate ,sysdate,'Y',0, " + 0 + " , 0 , 0 )";
		int cu_meterservicerent_buttons_ID = nextButtonsId();
		String str_query2 = "Insert into cu_meterservicerent_buttons (" + "CU_NAMECONTACTS_DETAIL_ID," + "cu_meterservicerent_buttons_ID,"
				+ "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values("
				+ int_NAME_CONTACTS_DETAIL_ID + "," + cu_meterservicerent_buttons_ID + "," + "0," + 0 + ",'Y',sysdate,sysdate,0,0)";

		boolean bln_IsInserted = true;
		if (al_CustDetails != null) {
			for (String sql : al_CustDetails) {
				if (bln_IsInserted)
					bln_IsInserted = super.pbl_bln_AddToTransaction(sql);
			}
		}
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_query);
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_query2);
		return bln_IsInserted;
	}

	/** was pbl_bln_DelFromMeterServiceRent (line 121) */
	public boolean pbl_bln_DelFromMeterServiceRent(int p_int_NameContacts_id) {
		String str_DelQuery1 = "delete from cu_namecontacts_detail where cu_namecontacts_detail_id=" + p_int_NameContacts_id;
		String str_DelQuery2 = "delete from cu_namecontacts_meters where cu_namecontacts_detail_id=" + p_int_NameContacts_id;
		String str_DelQuery3 = "delete from cu_meterservicerent_change where CU_NAMECONTACTS_DETAIL_ID=" + p_int_NameContacts_id;
		String str_DelQuery4 = "delete from cu_meterservicerent_buttons where CU_NAMECONTACTS_DETAIL_ID=" + p_int_NameContacts_id;
		boolean bln_IsDeleted = super.pbl_bln_AddToTransaction(str_DelQuery1);
		if (bln_IsDeleted)
			bln_IsDeleted = super.pbl_bln_AddToTransaction(str_DelQuery2);
		if (bln_IsDeleted)
			bln_IsDeleted = super.pbl_bln_AddToTransaction(str_DelQuery3);
		if (bln_IsDeleted)
			bln_IsDeleted = super.pbl_bln_AddToTransaction(str_DelQuery4);
		return bln_IsDeleted;
	}

	// ---------------------------------------------------------------- Submit

	private String personalInfo(int docId, int version) {
		return "Insert into tbl_personalinfo (" + "UPI_DOC_ID_REF," + "UPI_CUST_ID_REF," + "UPI_NAME," + "UPI_RELATIONTYPE_REF,"
				+ "UPI_RELATIONNAME," + "UPI_ADDRESS1," + "UPI_ADDRESS2," + "UPI_CTY_ID_REF," + "UPI_AREA_AB_ID_REF," + "UPI_BLOCK_AB_ID_REF,"
				+ "UPI_PHONE," + "UPI_FAX," + "UPI_CELL," + "UPI_EMAIL," + "UPI_NIC," + "UPI_VERSION," + "UPI_GST," + "UPI_NTN,"
				+ "UPI_NEIGHBOURREFNO," + "UPI_APPLICATIONDATE," + "UPI_APPLICATIONNO" + ") Values(" + docId + "," + md("cust_id") + ","
				+ q(md("CUST_NAME")) + "," + q(md("CUST_RELATIONTYPE")) + "," + q(md("CUST_RELATIONNAME")) + "," + q(md("CUST_ADDRESS1")) + ","
				+ q(md("CUST_ADDRESS2")) + "," + q(md("CUST_CTY_ID_REF")) + "," + q(md("CUST_AREA_REF")) + "," + q(md("CUST_BLOCK_REF")) + ","
				+ q(md("CUST_PHONE")) + "," + q(md("CUST_FAX")) + "," + q(md("CUST_CELL")) + "," + q(md("CUST_EMAIL")) + "," + q(md("CUST_NIC"))
				+ "," + version + "," + q(md("CUST_GST")) + "," + q(md("CUST_NTN")) + "," + q(md("CUST_NEIGHBOURREFERENCENO")) + ","
				+ "to_Date(" + q(md("CUST_APPLICATIONDATE")) + ",'YYYY-MM-DD')," + q(md("CUST_APPLICATIONNO")) + ")";
	}

	private String customer(int docId, int version) {
		return "Insert into tbl_customer (" + "UCUST_DOC_ID_REF," + "UCUST_ID," + "UCUST_CONNECTIONTYPE_REF," + "UCUST_B_ID_REF,"
				+ "UCUST_OU_ID_REF," + "UCUST_CONSUMERNO," + "UCUST_VERSION," + "UCUST_ISCORPORATE," + "UCUST_ISGSTEXEMPTED,"
				+ "UCUST_CORPORATE_ID," + "UCUST_ISWAPDAEMPLOYEE," + "UCUST_RURALURBAN," + "UCUST_STATUS" + ") Values(" + docId + ","
				+ md("cust_id") + "," + md("CUST_CONNECTIONTYPE") + "," + md("CUST_B_ID_REF") + "," + md("CUST_OU_ID_REF") + ","
				+ md("CUST_CONSUMERNO") + "," + version + "," + md("CUST_ISCORPORATE") + "," + md("CUST_ISGSTEXEMPTED") + ","
				+ md("CUST_CORPORATEID") + "," + md("CUST_ISWAPDAEMPLOYEE") + "," + md("CUST_RURALURBAN") + "," + md("CUST_STATUS") + "" + ")";
	}

	/** UCI_CABLEOPERATOR is always 1: Compiere compared the quoted text of cu_connectioninfo.CABLEOPERATOR with the char 'N' */
	private String connectionInfo(int docId, int version) {
		return "Insert into tbl_connectioninfo (" + "UCI_DOC_ID_REF," + "UCI_CUST_ID_REF," + "UCI_TRF_ID_REF," + "UCI_LOAD," + "UCI_F_ID_REF,"
				+ "UCI_DT_ID_REF," + "UCI_SUPPLYPOINTS," + "UCI_SEASONALCODE_REF," + "UCI_INCOMETAXCODE_REF," + "UCI_ELECTRICITYDUTY,"
				+ "UCI_ISSTREETLIGHT," + "UCI_VERSION," + "UCI_DATEOFCONNECTION," + "UCI_SEASONALAGE," + "UCI_CABLEOPERATOR" + ") Values(" + docId
				+ "," + md("cust_id") + "," + q(md("CUST_TRF_ID_REF")) + "," + q(md("CUST_LOAD")) + "," + q(md("CUST_F_ID_REF")) + ","
				+ q(md("CUST_DT_ID_REF")) + "," + q(md("CUST_SUPPLYPOINTS")) + "," + q(md("CUST_SEASONALCODE")) + "," + q(md("CUST_INCOMETAXCODE"))
				+ "," + q(md("CUST_ELECTRICITYDUTY")) + "," + q(md("CUST_ISSTREETLIGHT")) + "," + version + "," + "to_Date('"
				+ md("CUST_DATEOFCONNECTION") + "','YYYY-MM-DD')," + md("CUST_SEASONANAGE") + "," + "1" + ")";
	}

	private String miscInfo(int docId, int version, String meterRent, String serviceRent) {
		return "Insert into tbl_miscinfo (" + "UMI_DOC_ID_REF," + "UMI_CUST_ID_REF," + "UMI_METERRENT," + "UMI_SERVICERENT,"
				+ "UMI_TOTALOTHERCHARGES," + "UMI_TOTALSECURITY," + "UMI_TOTALCAPITALCOST," + "UMI_VERSION," + "UMI_PRESENTOCCUPANT,"
				+ "UMI_SCC_ID_REF," + "UMI_GDC_ID_REF," + "UMI_CTA_ID_REF," + "UMI_NOOFTVSETS," + "UMI_NOOFACS," + "UMI_FATAPATACODE" + ") Values("
				+ docId + "," + md("cust_id") + "," + q(meterRent) + "," + q(serviceRent) + "," + q(md("CUST_TOTALOTHERCHARGES")) + ","
				+ q(md("CUST_TOTALSECURITY")) + "," + q(md("CUST_TOTALCAPITALCOST")) + "," + version + "," + q(md("CUST_PRESENTOCCUPANT")) + ","
				+ md("CUST_SCC_ID_REF") + "," + md("CUST_GDC_ID_REF") + "," + md("CUST_CTA_ID_REF") + "," + md("CUST_NOOFTVSETS") + ","
				+ md("CUST_NOOFACS") + "," + md("CUST_FATAPATACODE") + "" + ")";
	}

	/** was pbl_bln_InsertMeterServiceRentData (line 143) */
	public boolean pbl_bln_InsertMeterServiceRentData() {
		int int_DocID = super.pbl_int_getNextDocID();
		String str_PersonalInfoQuery1 = null, str_CustomerQuery1 = null, str_ConnectioninfoQuery1 = null, str_MiscinfoQuery1 = null;

		int int_Version = 1;
		boolean bln_IsEdited = false;
		int int_NC_DocT_ID = DOCT_MSR;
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
			log.log(Level.WARNING, "buttons", exp);
		}
		if (int_Curr_DOC_ID > 0 && int_Curr_DOCS_ID == int_EA_DocS_ID) {
			bln_IsEdited = true;
			int_Version = 1 + pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CURRENTVERSION", "doc_id", int_Curr_DOC_ID);
			int_DocID = int_Curr_DOC_ID;
		} else if (int_Curr_DOC_ID == 0 && int_Curr_DOCS_ID == 0) {
			// version 0 = master data as it is now
			str_PersonalInfoQuery1 = personalInfo(int_DocID, 0);
			str_CustomerQuery1 = customer(int_DocID, 0);
			str_ConnectioninfoQuery1 = connectionInfo(int_DocID, 0);
			str_MiscinfoQuery1 = miscInfo(int_DocID, 0, md("CUST_METERRENT"), md("CUST_SERVICERENT"));
		} else {
			log.warning("Error: Unknown Doc_ID / Status " + str_DOCID + " / " + str_DOC_STATUS);
			return false;
		}

		String str_InsertDocumentQuery;
		if (!bln_IsEdited) {
			str_InsertDocumentQuery = "Insert into TBL_DOC_INDEX (" + "DOC_ID," + "DOC_DOCT_ID_REF," + "DOC_DOCS_ID_REF," + "DOC_OU_ID_REF,"
					+ "DOC_EXECUTIONDATE," + "DOC_USR_ID_REF," + "DOC_BILLCYC_ID_REF," + "DOC_CURRENTVERSION," + "DOC_LASTACTION_TIMESTAMP,"
					+ "DOC_ISPOSTED) VALUES (" + int_DocID + "," + int_NC_DocT_ID + "," + int_Submitted_DocS_ID + "," + md("cust_ou_id_ref") + ","
					+ "sysdate," + "" + m_int_UserID + "," + "(select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1),"
					+ int_Version + "," + "systimestamp," + "0)";
		} else {
			str_InsertDocumentQuery = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Submitted_DocS_ID + "," + "doc_usr_id_ref= "
					+ m_int_UserID + ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_CURRENTVERSION=" + int_Version + " WHERE DOC_ID="
					+ int_DocID;
		}

		// new values with the new version: the meter / service rent of the window
		String str_ServiceRent = super.pbl_str_getData(T_CHANGE, "SERVICERENT");
		String str_MeterRent = super.pbl_str_getData(T_CHANGE, "METERRENT");
		String str_PersonalInfoQuery = personalInfo(int_DocID, int_Version);
		String str_CustomerQuery = customer(int_DocID, int_Version);
		String str_ConnectioninfoQuery = connectionInfo(int_DocID, int_Version);
		String str_MiscinfoQuery = miscInfo(int_DocID, int_Version, str_MeterRent, str_ServiceRent);

		String str_Entities_Query = "Insert into TBL_DOC_ENTITIES (" + "DOCE_DOC_ID_REF," + "DOCE_CUST_ID_REF," + "DOCE_DEF_ID_REF,"
				+ "DOCE_B_ID_REF," + "DOCE_OU_ID_REF," + "DOCE_CONSUMERNO," + "DOCE_F_ID_REF) VALUES (" + int_DocID + "," + md("cust_id") + ","
				+ "0," + md("cust_b_id_ref") + "," + md("cust_ou_id_ref") + "," + md("cust_consumerno") + "," + md("cust_f_id_ref") + ")";
		String str_History_Query = "Insert into TBL_DOC_HISTORY (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF,"
				+ "DOCH_OU_ID_REF," + "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) VALUES (" + int_DocID + ","
				+ "sysdate," + "" + m_int_UserID + "," + md("cust_ou_id_ref") + "," + int_Version + "," + "'Change of Meter/Service Rent Submitted',"
				+ int_Submitted_DocS_ID + "," + int_Submit_Action_ID + ")";

		boolean bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertDocumentQuery);
		if (bln_IsExecuted && null != str_PersonalInfoQuery1)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_PersonalInfoQuery1);
		if (bln_IsExecuted && null != str_CustomerQuery1)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_CustomerQuery1);
		if (bln_IsExecuted && null != str_ConnectioninfoQuery1)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_ConnectioninfoQuery1);
		if (bln_IsExecuted && null != str_MiscinfoQuery1)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_MiscinfoQuery1);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_PersonalInfoQuery);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_CustomerQuery);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_ConnectioninfoQuery);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_MiscinfoQuery);
		// do not insert into TBL_DOC_ENTITIES in case of Editing Allowed
		if (bln_IsExecuted && !bln_IsEdited)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_Entities_Query);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_History_Query);
		return bln_IsExecuted;
	}

	// ---------------------------------------------------------------- Approve

	/** was pbl_bln_ApproveMSR (line 612) */
	public boolean pbl_bln_ApproveMSR(int p_int_Doc_ID) {
		if (0 == p_int_Doc_ID) {
			log.warning("Document ID is ZERO");
			return false;
		}
		// was pbl_cls_TransactionLockStaus.pbl_stc_isDocumentTransLocked
		if (BillInstalmentApprove.isLocked(p_int_Doc_ID)) {
			AproveError = BillInstalmentApprove.LOCKED;
			return false;
		}
		boolean bln_IsAdded = super.pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where umi_doc_id_ref=" + p_int_Doc_ID
				+ " AND umi_version=(select max(umi_version) from tbl_miscinfo where umi_doc_id_ref=" + p_int_Doc_ID + ")");
		if (!bln_IsAdded) {
			log.warning("Error : tbl_miscinfo Table Not Added in Document!");
			return false;
		}
		bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_miscinfo");
		if (!bln_IsAdded) {
			log.warning("Error: tbl_miscinfo Record Not Available for given Document in Form level DB! " + p_int_Doc_ID);
			return false;
		}
		// kept as in Compiere: no blank before WHERE and the service rent unquoted (a number: "...=50WHERE CUST_ID=..." is valid Oracle)
		String str_Customer_Query = "update tbl_md_customers set " + "CUST_METERRENT=" + q(super.pbl_str_getData("tbl_miscinfo", "UMI_METERRENT"))
				+ "," + "CUST_SERVICERENT=" + super.pbl_str_getData("tbl_miscinfo", "UMI_SERVICERENT") + "WHERE CUST_ID="
				+ super.pbl_str_getData("tbl_miscinfo", "UMI_CUST_ID_REF");

		int int_Approved_Status_ID = 10;
		int int_Approve_Action_ID = 10;
		String str_Update1 = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Approved_Status_ID + "," + "doc_usr_id_ref= " + m_int_UserID
				+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_ISPOSTED=1" + " WHERE DOC_ID=" + p_int_Doc_ID;
		int int_ou_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", p_int_Doc_ID);
		int int_CurrrentVersion = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);
		String str_Update2 = "insert into TBL_DOC_history (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF," + "DOCH_OU_ID_REF,"
				+ "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + "," + "sysdate,"
				+ m_int_UserID + "," + int_ou_id + "," + int_CurrrentVersion + "," + "'Change of Meter/Service Rent Approved',"
				+ int_Approved_Status_ID + "," + int_Approve_Action_ID + ")";

		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Customer_Query);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Update1);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Update2);
		return bln_IsAdded;
	}

	// ---------------------------------------------------------------- helpers

	/** was pvt_MakeQueryValue: empty -&gt; null, else quoted with ' doubled */
	static String q(String v) {
		return pbl_cls_NameContactsDocument.q(v);
	}

	/** rs.getString of a column of a row read by pbl_cls_DBChecks.pbl_stc_map_firstRow (numbers without ".0"; null stays null) */
	private static String s(Map<String, Object> row, String col) {
		Object o = row.get(col);
		if (o == null)
			return null;
		if (o instanceof java.math.BigDecimal)
			return ((java.math.BigDecimal) o).toPlainString();
		return o.toString();
	}
}
