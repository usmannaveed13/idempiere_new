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
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_CCDocument</code> (E:\lesco, 524 lines), window 1000838 "Change of Corporation
 * Info" (document type 131 "Corporate Billing"). Same SQL as Compiere; it extends the ported pbl_cls_Document, so values are read the
 * same way (pbl_str_getData) and all statements of one button run in one transaction.
 * <ul>
 * <li>pbl_bln_Fill (line 445): panel button 1001706, fills the window (customer details + CORPORATE_CUST_ADDITION row)</li>
 * <li>pbl_bln_InsertCCData (line 27): Submit, fresh document (version 0 = master data + version 1) or re-submit of a document with
 * status Editing Allowed (next version)</li>
 * <li>pbl_bln_ApproveCC (line 361): Approve (window and Customer Updates Queue): TBL_MD_CUSTOMERS corporate id / flag, Approved +
 * posted</li>
 * <li>pbl_bln_DelFromCC (line 354): delete the window row of cu_namecontacts_detail</li>
 * </ul>
 * Kept as in Compiere:
 * <ul>
 * <li>pbl_bln_DelFromCC deletes only the cu_namecontacts_detail row (meters / CORPORATE_CUST_ADDITION rows stay)</li>
 * <li>UCUST_ISCORPORATE of the new version is "0" only when the new corporate code is 0 and the customer is corporate today, else "1"
 * (also "1" when both are 0)</li>
 * <li>the Approve history remark is 'Correction of Name/Contacts Approved'</li>
 * <li>to_Date('...') of CUST_DATEOFCONNECTION / CUST_SECURITY_DATE: an empty date gives to_Date('null') and the Submit fails</li>
 * <li>the unused DOC_ID query of the Submit (status 7) is not repeated here (it only printed the value)</li>
 * </ul>
 * Intended differences: text values are quoted with ' doubled; an empty old reference no is stored as NULL (Compiere wrote the text
 * 'null'); "Insert into TBL_DOC_Index VALUES(...)", "Insert into TBL_DOC_HISTORY VALUES (...)" and "INSERT INTO CORPORATE_CUST_ADDITION
 * VALUES(...)" got the column list (same order as the LESCO tables); pbl_bln_Fill: Compiere first added the customer details to a
 * transaction that was not started yet (no effect) - that loop is left out, the real one inside the transaction is kept.
 * <p>
 * Record IDs: Compiere DB.getNextID(ctx, "CU_NAMECONTACTS_DETAIL") = Oracle sequence CU_NAMECONTACTS_DETAIL_SEQ (CsSequence);
 * COR_FILTER_ID = CORPORATION_SEQ.NEXTVAL (as in Compiere); DOC_ID = TBL_DOC_INDEX_DOC_ID (pbl_int_getNextDocID).
 */
public class pbl_cls_CCDocument extends pbl_cls_Document {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_CCDocument.class);

	public static final String T_DETAIL = "cu_namecontacts_detail";
	public static final String T_CC = "CORPORATE_CUST_AddITION";
	public static final int DOCT_CC = 131;
	/** was DB.getNextID(ctx, "CU_NAMECONTACTS_DETAIL") */
	public static final String SEQ_DETAIL = pbl_cls_NameContactsDocument.SEQ_DETAIL;
	private static final String MD = "tbl_md_customers";

	public int m_int_recID = 0;
	public int m_int_UserID = -1;
	public String AproveError = "";
	public String m_str_rtnValue = "";

	public pbl_cls_CCDocument(int user_id) {
		this.m_int_UserID = user_id;
	}

	public pbl_cls_CCDocument() {
	}

	private String md(String col) {
		return super.pbl_str_getData(MD, col);
	}

	// ---------------------------------------------------------------- Submit

	/** was pbl_bln_InsertCCData (line 27) */
	public boolean pbl_bln_InsertCCData() {
		int int_Doc_ID = 0;
		int int_Version = 1; // document version
		int int_Doc_DocT_ID_Ref = DOCT_CC;
		int int_Doc_DocS_ID_Ref_Submit = 18; // Submit status ID
		int int_DocA_ID_Submit = 11; // submitted application
		int int_Doc_DocS_ID_Ref_Edit = 7;
		int int_tbl_Doc_ID = 0;
		int int_tbl_Doc_DocS_ID_Ref = 0;
		// Check # 5: this customer already has a Corporate Billing document in status Editing Allowed
		Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT doc_id, doc_docs_id_ref FROM tbl_doc_index "
				+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version  " + " WHERE "
				+ "doc_doct_id_ref = 131 and " + " doc_docs_id_ref in (7) " + " AND UCUST_ID = " + md("cust_id"));
		if (idx != null) {
			int_tbl_Doc_ID = pbl_cls_DBChecks.getInt(idx, "DOC_ID");
			int_tbl_Doc_DocS_ID_Ref = pbl_cls_DBChecks.getInt(idx, "DOC_DOCS_ID_REF");
		}
		if (log.isLoggable(Level.FINE))
			log.fine("DOCUMENT ID " + int_tbl_Doc_ID + " STATUS ID " + int_tbl_Doc_DocS_ID_Ref);

		String UCUST_ID = md("cust_id") + ",";
		String UCUST_ISCORPORATE = md("CUST_ISCORPORATE");
		String UCUST_ISGSTEXEMPTED = md("CUST_ISGSTEXEMPTED") + ",";
		String UCUST_CORPORATE_ID = md("CUST_CORPORATEID");
		String UCUST_CONNECTIONTYPE_REF = md("CUST_CONNECTIONTYPE") + ",";
		String UCUST_CONSUMERNO = md("cust_consumerno") + ",";
		String UCUST_B_ID_REF = md("cust_b_id_ref") + ",";
		String UCUST_OU_ID_REF = md("cust_ou_id_ref") + ",";
		String UCUST_RURALURBAN = md("CUST_RURALURBAN") + ",";
		String CUST_ISWAPDAEMPLOYEE = md("CUST_ISWAPDAEMPLOYEE") + ",";
		String UCUST_STATUS = md("CUST_STATUS") + ",";
		String UCUST_OLD_REFNO = q(md("CUST_OLD_REFNO")); // Compiere: "'" + value + "'" ('null' text when empty)

		String tbl_customer = "Insert into tbl_customer (" + "  UCUST_ID,   \n " + "   UCUST_DOC_ID_REF,  \n " + " UCUST_ISCORPORATE,  \n "
				+ "     UCUST_ISGSTEXEMPTED,  \n " + "    UCUST_CORPORATE_ID,  \n " + "     UCUST_CONNECTIONTYPE_REF,  \n "
				+ "     UCUST_CONSUMERNO,  \n " + "     UCUST_B_ID_REF,  \n " + "     UCUST_OU_ID_REF,  \n " + "     UCUST_RURALURBAN,  \n "
				+ "      UCUST_ISWAPDAEMPLOYEE,  \n " + "     UCUST_STATUS,  \n " + "     UCUST_VERSION,  \n " + "     UCUST_OLD_REFNO  \n "
				+ ")  Values(" + UCUST_ID + "?," + "?," + UCUST_ISGSTEXEMPTED + "?," + UCUST_CONNECTIONTYPE_REF + UCUST_CONSUMERNO + UCUST_B_ID_REF
				+ UCUST_OU_ID_REF + UCUST_RURALURBAN + CUST_ISWAPDAEMPLOYEE + UCUST_STATUS + "?," + UCUST_OLD_REFNO + ")";

		// TBL PersonalInfo
		String UPI_CUST_ID_REF = UCUST_ID;
		String UPI_NAME = q(md("CUST_NAME")) + ",";
		String UPI_RELATIONTYPE_REF = md("CUST_RELATIONTYPE") + ",";
		String UPI_RELATIONNAME = q(md("CUST_RELATIONNAME")) + ",";
		String UPI_ADDRESS1 = q(md("CUST_ADDRESS1")) + ",";
		String UPI_ADDRESS2 = q(md("CUST_ADDRESS2")) + ",";
		String UPI_CTY_ID_REF = q(md("CUST_CTY_ID_REF")) + ",";
		String UPI_AREA_AB_ID_REF = q(md("CUST_AREA_REF")) + ",";
		String UPI_BLOCK_AB_ID_REF = q(md("CUST_BLOCK_REF")) + ",";
		String UPI_PHONE = q(md("CUST_PHONE")) + ",";
		String UPI_FAX = q(md("CUST_FAX")) + ",";
		String UPI_CELL = q(md("CUST_CELL")) + ",";
		String UPI_EMAIL = q(md("CUST_EMAIL")) + ",";
		String UPI_NIC = q(md("CUST_NIC")) + ",";
		String UPI_GST = q(md("CUST_GST")) + ",";
		String UPI_NTN = q(md("CUST_NTN")) + ",";
		String UPI_NEIGHBOURREFNO = q(md("CUST_NEIGHBOURREFERENCENO")) + ",";
		String UPI_APPLICATIONDATE = "to_Date(" + q(md("CUST_APPLICATIONDATE")) + ",'YYYY-MM-DD'),";
		String UPI_APPLICATIONNO = q(md("CUST_APPLICATIONNO")) + ",";

		String tbl_personalinfo = "Insert into tbl_personalinfo (" + " UPI_DOC_ID_REF, \n " + "  UPI_CUST_ID_REF, \n " + "  UPI_NAME, \n "
				+ "  UPI_RELATIONTYPE_REF, \n " + "  UPI_RELATIONNAME, \n " + "  UPI_ADDRESS1, \n " + " UPI_ADDRESS2, \n " + " UPI_CTY_ID_REF, \n "
				+ "  UPI_AREA_AB_ID_REF, \n " + "  UPI_BLOCK_AB_ID_REF, \n " + "  UPI_PHONE, \n " + "  UPI_FAX, \n " + "  UPI_CELL, \n "
				+ "  UPI_EMAIL, \n " + "  UPI_NIC, \n " + " UPI_GST, \n " + "  UPI_NTN, \n " + "  UPI_NEIGHBOURREFNO, \n "
				+ "  UPI_APPLICATIONDATE, \n " + "  UPI_APPLICATIONNO, \n " + "  UPI_VERSION \n " + ") Values(" + "?," + UPI_CUST_ID_REF + UPI_NAME
				+ UPI_RELATIONTYPE_REF + UPI_RELATIONNAME + UPI_ADDRESS1 + UPI_ADDRESS2 + UPI_CTY_ID_REF + UPI_AREA_AB_ID_REF + UPI_BLOCK_AB_ID_REF
				+ UPI_PHONE + UPI_FAX + UPI_CELL + UPI_EMAIL + UPI_NIC + UPI_GST + UPI_NTN + UPI_NEIGHBOURREFNO + UPI_APPLICATIONDATE
				+ UPI_APPLICATIONNO + "?" + ")";

		// TBL_ConnectionInfo
		String UCI_CUST_ID_REF = UCUST_ID;
		String UCI_DATEOFCONNECTION = "to_Date('" + md("CUST_DATEOFCONNECTION") + "','YYYY-MM-DD'),"; // kept as in Compiere
		String UCI_TRF_ID_REF = md("CUST_TRF_ID_REF") + ",";
		String UCI_LOAD = md("CUST_LOAD") + ",";
		String UCI_F_ID_REF = md("cust_f_id_ref") + ",";
		String UCI_DT_ID_REF = md("cust_dt_id_ref") + ",";
		String UCI_SUPPLYPOINTS = md("CUST_SUPPLYPOINTS") + ",";
		String UCI_SEASONALCODE_REF = md("CUST_SEASONALCODE") + ",";
		String UCI_SEASONALAGE = md("CUST_SEASONANAGE") + ",";
		String UCI_INCOMETAXCODE_REF = md("CUST_INCOMETAXCODE") + ",";
		String UCI_ELECTRICITYDUTY = md("CUST_ELECTRICITYDUTY") + ",";
		String UCI_ISSTREETLIGHT = md("CUST_ISSTREETLIGHT") + ",";
		String UCI_CABLEOPERATOR = 0 + ",";

		String tbl_ConnectionInfo = "Insert into tbl_ConnectionInfo(  \n"
				+ " UCI_DOC_ID_REF, UCI_CUST_ID_REF, UCI_DATEOFCONNECTION, UCI_TRF_ID_REF, UCI_LOAD, UCI_F_ID_REF, UCI_DT_ID_REF, UCI_SUPPLYPOINTS, UCI_SEASONALCODE_REF,  \n"
				+ " UCI_SEASONALAGE, UCI_INCOMETAXCODE_REF, UCI_ELECTRICITYDUTY, UCI_ISSTREETLIGHT, UCI_VERSION, UCI_CABLEOPERATOR, UCI_IS_ETAX_EXMT, UCI_STRN_NO, UCI_APPNO)  Values("
				+ "?," + UCI_CUST_ID_REF + UCI_DATEOFCONNECTION + UCI_TRF_ID_REF + UCI_LOAD + UCI_F_ID_REF + UCI_DT_ID_REF + UCI_SUPPLYPOINTS
				+ UCI_SEASONALCODE_REF + UCI_SEASONALAGE + UCI_INCOMETAXCODE_REF + UCI_ELECTRICITYDUTY + UCI_ISSTREETLIGHT + "?," + UCI_CABLEOPERATOR
				+ "null,null,null)";

		// TBL_MiscInfo
		String UMI_CUST_ID_REF = UCUST_ID;
		String UMI_PRESENTOCCUPANT = q(md("CUST_PRESENTOCCUPANT")) + ",";
		String UMI_SCC_ID_REF = md("CUST_SCC_ID_REF") + ",";
		String UMI_GDC_ID_REF = md("CUST_GDC_ID_REF") + ",";
		String UMI_CTA_ID_REF = md("CUST_CTA_ID_REF") + ",";
		String UMI_NOOFTVSETS = md("CUST_NOOFTVSETS") + ",";
		String UMI_NOOFACS = md("CUST_NOOFACS") + ",";
		String UMI_FATAPATACODE = md("CUST_FATAPATACODE") + ",";
		String UMI_METERRENT = q(md("CUST_METERRENT")) + ",";
		String UMI_SERVICERENT = q(md("CUST_SERVICERENT")) + ",";
		String UMI_TOTALOTHERCHARGES = q(md("CUST_TOTALOTHERCHARGES")) + ",";
		String UMI_TOTALSECURITY = q(md("CUST_TOTALSECURITY")) + ",";
		String UMI_TOTALCAPITALCOST = q(md("CUST_TOTALCAPITALCOST")) + ",";
		String UMI_SECURITYDATE = "to_Date('" + md("CUST_SECURITY_DATE") + "','YYYY-MM-DD')"; // kept as in Compiere
		String tbl_miscinfo = "Insert into tbl_miscinfo (" + "    UMI_DOC_ID_REF, \n " + "    UMI_CUST_ID_REF, \n " + "   UMI_PRESENTOCCUPANT, \n "
				+ "   UMI_SCC_ID_REF, \n " + "    UMI_GDC_ID_REF, \n " + "   UMI_CTA_ID_REF, \n " + "    UMI_NOOFTVSETS, \n " + "    UMI_NOOFACS, \n "
				+ "   UMI_FATAPATACODE, \n " + "    UMI_METERRENT, \n " + "    UMI_SERVICERENT, \n " + "    UMI_TOTALOTHERCHARGES, \n "
				+ "    UMI_TOTALSECURITY, \n " + "    UMI_TOTALCAPITALCOST, \n " + "   UMI_VERSION, \n " + "   UMI_SECURITYDATE, \n "
				+ "    UMI_TOTALBG, \n " + "    UMI_ISPARTAILBG ,\n " + " UMI_ISAMR,\n " + "  UMI_ISZRIC\n " + ") Values(" + "?," + UMI_CUST_ID_REF
				+ UMI_PRESENTOCCUPANT + UMI_SCC_ID_REF + UMI_GDC_ID_REF + UMI_CTA_ID_REF + UMI_NOOFTVSETS + UMI_NOOFACS + UMI_FATAPATACODE
				+ UMI_METERRENT + UMI_SERVICERENT + UMI_TOTALOTHERCHARGES + UMI_TOTALSECURITY + UMI_TOTALCAPITALCOST + "?," + UMI_SECURITYDATE
				+ ",0,0,0,0)";

		ArrayList<Object> arr = new ArrayList<>();
		if (int_tbl_Doc_ID == 0 && int_tbl_Doc_DocS_ID_Ref == 0) {
			int_Doc_ID = super.pbl_int_getNextDocID(); // next unique document id
			String Doc_OU_ID_Ref = md("cust_ou_id_ref");
			// Compiere: "Insert into TBL_DOC_Index VALUES(...)" without column list
			String TBL_DOC_Index = "Insert into TBL_DOC_Index (DOC_ID,DOC_DOCT_ID_REF,DOC_DOCS_ID_REF,DOC_OU_ID_REF,DOC_EXECUTIONDATE,"
					+ "DOC_PREAPPROVEDREFNO,DOC_USR_ID_REF,DOC_PREAPPROVEDDATE,DOC_BILLCYC_ID_REF,DOC_CURRENTVERSION,DOC_ISPOSTED,"
					+ "DOC_LASTACTION_TIMESTAMP) VALUES(" + int_Doc_ID + "," + int_Doc_DocT_ID_Ref + "," + int_Doc_DocS_ID_Ref_Submit + ","
					+ Doc_OU_ID_Ref + "," + "sysdate," + "null," + m_int_UserID + "," + "sysdate,"
					+ "(SELECT BILLCYC_ID FROM tbl_md_billingcycles WHERE BILLCYC_ISCURRENT = 1)," + int_Version + "," + "0," + "systimestamp )";

			String str_Entities_Query = "Insert into TBL_DOC_ENTITIES (" + "DOCE_DOC_ID_REF," + "DOCE_CUST_ID_REF," + "DOCE_DEF_ID_REF,"
					+ "DOCE_B_ID_REF," + "DOCE_OU_ID_REF," + "DOCE_CONSUMERNO," + "DOCE_F_ID_REF) VALUES (" + int_Doc_ID + "," + md("cust_id") + ","
					+ "0," + md("cust_b_id_ref") + "," + md("cust_ou_id_ref") + "," + md("cust_consumerno") + "," + md("cust_f_id_ref") + " )";

			int corporateId;
			try {
				corporateId = Integer.parseInt(UCUST_CORPORATE_ID);
			} catch (Exception e) {
				log.log(Level.WARNING, "CUST_CORPORATEID " + UCUST_CORPORATE_ID, e);
				return false; // Compiere: NumberFormatException, the Submit failed
			}
			arr.add(int_Doc_ID);
			arr.add(1, UCUST_ISCORPORATE);
			arr.add(2, corporateId);
			arr.add(0);
			boolean bln_IsExecuted = super.pbl_bln_AddToTransaction(tbl_customer, arr); // insert with version 0
			arr.clear();
			arr.add(int_Doc_ID);
			arr.add(0);
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(tbl_personalinfo, arr);
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(tbl_ConnectionInfo, arr);
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(tbl_miscinfo, arr);
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(TBL_DOC_Index);
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(str_Entities_Query);
			// Compiere went on even when a version-0 statement failed; the result was overwritten below. Kept as in Compiere (a failed
			// statement leaves the Oracle transaction usable; the rows of the later statements are still written).
			int_Version = 1;
		} else if (int_tbl_Doc_ID > 0 && int_tbl_Doc_DocS_ID_Ref == int_Doc_DocS_ID_Ref_Edit) {
			// re-submit of a document with status Editing Allowed
			int_Version = 1 + pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CURRENTVERSION", "doc_id", int_tbl_Doc_ID);
			int_Doc_ID = int_tbl_Doc_ID;
			String TBL_DOC_Index = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Doc_DocS_ID_Ref_Submit + "," + "doc_usr_id_ref= "
					+ m_int_UserID + "," + "DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_CURRENTVERSION=" + int_Version + " WHERE DOC_ID="
					+ int_Doc_ID;
			if (!super.pbl_bln_AddToTransaction(TBL_DOC_Index))
				return false;
		} else {
			log.warning("Error: Unknown Doc_ID / Status " + int_tbl_Doc_ID + " / " + int_tbl_Doc_DocS_ID_Ref);
			return false;
		}

		arr.clear();
		UCUST_CORPORATE_ID = super.pbl_str_getData(T_CC, "COR_CODE"); // here the new corporation code is taken
		if (UCUST_CORPORATE_ID == null)
			UCUST_CORPORATE_ID = "0";
		int corCode, mdIsCorporate;
		try {
			corCode = Integer.parseInt(UCUST_CORPORATE_ID);
			mdIsCorporate = Integer.parseInt(UCUST_ISCORPORATE);
		} catch (Exception e) {
			log.log(Level.WARNING, "COR_CODE " + UCUST_CORPORATE_ID, e);
			return false; // Compiere: NumberFormatException, the Submit failed
		}
		if (corCode == 0 && mdIsCorporate != 0)
			UCUST_ISCORPORATE = "0";
		else
			UCUST_ISCORPORATE = "1"; // kept as in Compiere (also when both are 0)
		arr.add(int_Doc_ID);
		arr.add(1, UCUST_ISCORPORATE);
		arr.add(2, corCode);
		arr.add(int_Version);

		// Compiere: "Insert into TBL_DOC_HISTORY VALUES (...,0)" without column list (9th column DOCH_BCH_ID_REF = 0)
		String str_History_Query = "Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,"
				+ "DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF,DOCH_BCH_ID_REF) VALUES (" + int_Doc_ID + "," + "sysdate," + m_int_UserID + ","
				+ md("cust_ou_id_ref") + "," + int_Version + "," + "'Change of Corporation Customer Code'," + int_Doc_DocS_ID_Ref_Submit + ","
				+ int_DocA_ID_Submit + ",0)";

		boolean bln_IsExecuted = super.pbl_bln_AddToTransaction(tbl_customer, arr);
		arr.clear();
		arr.add(int_Doc_ID);
		arr.add(int_Version);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(tbl_personalinfo, arr);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(tbl_ConnectionInfo, arr);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(tbl_miscinfo, arr);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_History_Query);
		return bln_IsExecuted;
	}

	// ---------------------------------------------------------------- Delete window row

	/** was pbl_bln_DelFromCC(int) (line 354): only the cu_namecontacts_detail row (kept as in Compiere) */
	public boolean pbl_bln_DelFromCC(int m_int_recID2) {
		String str_DelQuery1 = "delete from cu_namecontacts_detail where CU_NAMECONTACTS_DETAIL_ID=" + m_int_recID2;
		return super.pbl_bln_AddToTransaction(str_DelQuery1);
	}

	// ---------------------------------------------------------------- Approve

	/** was pbl_bln_ApproveCC (line 361) */
	public boolean pbl_bln_ApproveCC(int p_int_Doc_ID) {
		if (0 == p_int_Doc_ID) {
			log.warning("Document ID is ZERO");
			return false;
		}
		// was pbl_cls_TransactionLockStaus.pbl_stc_isDocumentTransLocked
		if (BillInstalmentApprove.isLocked(p_int_Doc_ID)) {
			AproveError = BillInstalmentApprove.LOCKED;
			return false;
		}
		boolean bln_IsAdded = super.pbl_bln_addNewTable("tbl_Customer",
				"select ucust_corporate_id,ucust_iscorporate from tbl_Customer where ucust_doc_id_ref=" + p_int_Doc_ID
						+ " AND ucust_version=(select max(ucust_version) from tbl_Customer where ucust_doc_id_ref=" + p_int_Doc_ID + ")");
		if (!bln_IsAdded) {
			log.warning("Error : tbl_Customer Table Not Added in Document!");
			return false;
		}
		bln_IsAdded = super.pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + p_int_Doc_ID
				+ " AND upi_version=(select max(upi_version) from tbl_personalinfo where upi_doc_id_ref=" + p_int_Doc_ID + ")");
		if (!bln_IsAdded) {
			log.warning("Error : PersonalInfo Table Not Added in Document!");
			return false;
		}
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_personalinfo");
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_Customer");
		if (!bln_IsAdded) {
			log.warning("Error: PersonalInfo Record Not Available for given Document in Form level DB! " + p_int_Doc_ID);
			return false;
		}

		String str_Customer_Query = "update tbl_md_customers set " + "CUST_CORPORATEID=" + super.pbl_str_getData("tbl_Customer", "ucust_corporate_id")
				+ "," + "CUST_ISCORPORATE=" + super.pbl_str_getData("tbl_Customer", "ucust_iscorporate") + " WHERE CUST_ID="
				+ super.pbl_str_getData("tbl_personalinfo", "upi_cust_id_ref");

		int int_Approved_Status_ID = 10;
		int int_Approve_Action_ID = 10;
		String str_Update1 = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Approved_Status_ID + "," + "doc_usr_id_ref= " + m_int_UserID
				+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_ISPOSTED=1" + " WHERE DOC_ID=" + p_int_Doc_ID;

		int int_ou_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", p_int_Doc_ID);
		int int_CurrrentVersion = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);

		String str_Update2 = "insert into TBL_DOC_history (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF," + "DOCH_OU_ID_REF,"
				+ "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + "," + "sysdate,"
				+ m_int_UserID + "," + int_ou_id + "," + int_CurrrentVersion + ","
				+ "'Correction of Name/Contacts Approved'," // kept as in Compiere
				+ int_Approved_Status_ID + "," + int_Approve_Action_ID + ")";

		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Customer_Query);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Update1);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Update2);
		return bln_IsAdded;
	}

	// ---------------------------------------------------------------- Panel copy

	/**
	 * was pbl_bln_Fill(custid) (line 445): new cu_namecontacts_detail (customer details + meters) and CORPORATE_CUST_ADDITION row of the
	 * customer, in its own transaction (committed here, as in Compiere). Sets m_int_recID.
	 */
	public boolean pbl_bln_Fill(int custid) {
		int cust_id = custid;
		int bId = 0, ouId = 0, cNo = 0, cor_code = 0;
		pbl_cls_Document userData = new pbl_cls_Document();
		String Query = "Select Cust_b_id_ref,cust_ou_id_ref,cust_consumerNo,cust_corporateid from tbl_md_Customers where cust_id=" + cust_id;
		userData.pbl_bln_addNewTable("Batch_OU_Cons", Query);
		if (userData.pbl_bln_isNextRowAvailable("Batch_OU_Cons")) {
			try {
				bId = Integer.parseInt(userData.pbl_str_getData("Batch_OU_Cons", 1));
				ouId = Integer.parseInt(userData.pbl_str_getData("Batch_OU_Cons", 2));
				cNo = Integer.parseInt(userData.pbl_str_getData("Batch_OU_Cons", 3));
				cor_code = Integer.parseInt(userData.pbl_str_getData("Batch_OU_Cons", 4));
			} catch (Exception e) {
				log.log(Level.WARNING, "Fill " + cust_id, e);
				return false;
			} finally {
				userData.pbl_vid_removeTable("Batch_OU_Cons");
			}
		} else
			return false;

		// new record id
		userData.pbl_bln_addNewTable("COR_SEQ", "SELECT CORPORATION_SEQ.NEXTVAL  REC_ID  FROM DUAL");
		if (!(userData.pbl_bln_isNextRowAvailable("COR_SEQ"))) {
			m_str_rtnValue = "Customer Information Record Not Found !";
			log.warning(m_str_rtnValue);
			return false;
		}
		int PLValue = Integer.parseInt(userData.pbl_str_getData("COR_SEQ", "REC_ID"));
		userData.pbl_vid_removeTable("COR_SEQ");

		// customer details
		int int_NAME_CONTACTS_DETAIL_ID = m_int_recID = CsSequence.nextId(SEQ_DETAIL);
		ArrayList<String> al_CustDetails;
		try {
			al_CustDetails = Cp52CustomerDetails.loadCustomerDetails(cust_id, int_NAME_CONTACTS_DETAIL_ID);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + cust_id, e);
			return false;
		}
		String str_DelQuery1 = "delete from cu_namecontacts_detail where cu_namecontacts_detail_id=" + int_NAME_CONTACTS_DETAIL_ID;
		String str_DelQuery2 = "delete from cu_namecontacts_meters where cu_namecontacts_detail_id=" + int_NAME_CONTACTS_DETAIL_ID;

		// Compiere: INSERT INTO CORPORATE_CUST_ADDITION VALUES(...) without column list
		Query = "INSERT INTO CORPORATE_CUST_ADDITION (" + CC_COLUMNS + ") VALUES(" + PLValue + "," + cust_id + "," + bId + "||'-'||" + ouId
				+ "||'-'||" + cNo + ",";
		if (cor_code > 0)
			Query += cor_code + ",";
		else
			Query += "null,";
		Query += "'Y',sysdate,sysdate,'Y',0,0,0,0,null,null,null,null,'N','N','N',null," + int_NAME_CONTACTS_DETAIL_ID + ")";

		boolean flag = userData.pbl_bln_StartTransaction();
		if (flag)
			flag = userData.pbl_bln_AddToTransaction(str_DelQuery1);
		if (flag)
			flag = userData.pbl_bln_AddToTransaction(str_DelQuery2);
		if (flag && al_CustDetails != null) {
			for (int i = 0; i < al_CustDetails.size(); i++)
				if (flag)
					flag = userData.pbl_bln_AddToTransaction(al_CustDetails.get(i));
		}
		if (flag)
			flag = userData.pbl_bln_AddToTransaction(Query);
		if (!flag) {
			userData.pbl_bln_RollbackTransaction();
			return false;
		}
		return userData.pbl_bln_CommitTransaction();
	}

	/** columns of CORPORATE_CUST_ADDITION in the order of the LESCO table (Compiere inserted without column list) */
	public static final String CC_COLUMNS = "COR_FILTER_ID,COR_CUST_ID_REF,COR_REFNO,COR_CODE,SUBMIT,CREATED,UPDATED,ISACTIVE,AD_CLIENT_ID,"
			+ "AD_ORG_ID,CREATEDBY,UPDATEDBY,OU_NO,B_NO,CONS_NO,COR_EDIT,APPROVE,REJECT,ALLOW_EDIT,DOC_ID,CU_NAMECONTACTS_DETAIL_ID";

	/** was pvt_MakeQueryValue: empty -&gt; null, else quoted with ' doubled */
	public static String q(String v) {
		return pbl_cls_NameContactsDocument.q(v);
	}
}
