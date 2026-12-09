package com.lesco.process.util.cu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentApprove;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_MiscUpdatesDocument</code> (C:\Compiere2\lib\Compiere.jar, decompiled to
 * D:\lesco_fixes\compiere_decompiled\misc\src, 1501 lines; the jar is newer than E:\lesco and was used), window 1000372
 * "Miscellaneous Updates" (document type 13). Same SQL as Compiere; it extends the ported pbl_cls_Document, so values are read the
 * same way (pbl_str_getData) and all statements of one button run in one transaction.
 * <ul>
 * <li>{@link #pbl_bln_InsertMiscUpdatesData()} (jar line 32): Submit; fresh document (version 0 = master data + version 1) or
 * re-submit of a document with status Editing Allowed (next version)</li>
 * <li>{@link #pbl_bln_CopyMiscUpdatesFromCustID(int)} (jar line 718): panel button 1000329, fills the window</li>
 * <li>{@link #pbl_bln_DelFromMiscUpdates(int)} (jar line 1101): delete the window rows</li>
 * <li>{@link #pbl_bln_ApproveMiscUpdates(int)} (jar line 1163): Approve (window button and Customer Updates Queue); the master data is
 * updated at once (DOC_ISPOSTED=1)</li>
 * <li>{@link #openMiscUpdates(int)}: panel button 1000329 (was pbl_cls_CUPanelFilter.doIt branch 1000329 + pvt_bln_OpenMiscUpdates)</li>
 * </ul>
 * Not ported: pbl_bln_ApproveAMI (only in the jar; queue document type "AMI", not Miscellaneous Updates), pbl_stc_prepareDoc and the
 * (String[], int) constructor (no caller), showHistory (cls_UpdateHistory.pbl_al_CreateHistory returns nothing in Compiere: the
 * History tab stays empty; the unused CU_NAMECONTACTS_HISTORY id is not taken).
 * <p>
 * Quirks kept as in Compiere (see the comments "kept as in Compiere"):
 * <ul>
 * <li>Submit: UCI_CABLEOPERATOR is always 1 (the quoted text was compared with the char 'N'); the Editing-Allowed branch never reads
 * the security total / date (it compared the quoted text with "Y"), so UMI_TOTALSECURITY = 0 and UMI_SECURITYDATE = NULL there</li>
 * <li>Submit: the cable operator statements run at once while the statement list is built (before the document statements), their
 * result is ignored; a missing fixture rate / operator type makes the whole Submit fail</li>
 * <li>Copy: attribute and other-charges detail ids are one sequence value + 1 per row; TOTALOTHERCHARGES is written unquoted; the zero
 * rows from <code>tbl_md_othercharge</code> are skipped because that table does not exist in LESCO</li>
 * <li>Approve: the bank guarantee update text has no space before "and"; a BG row with an empty BG_ID updates MBG_ID = 0 (the insert
 * with MBG_ID_SEQ is never reached); the cable detail loop counts the other-charges statements</li>
 * <li>DelFromMiscUpdates does not delete the cable operator rows (CABLE_OPERATOR_HEADER_MISC / _DETAIL_MISC)</li>
 * </ul>
 * Intended differences: text values are quoted with ' doubled; record ids come from the Oracle sequences &lt;TABLE&gt;_SEQ
 * (CsSequence) instead of DB.getNextID; a RuntimeException in Approve (Compiere: uncaught, the process failed) gives false with a text
 * in AproveError; panel messages are AdempiereException texts instead of dialogs.
 */
public class pbl_cls_MiscUpdatesDocument extends pbl_cls_Document {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_MiscUpdatesDocument.class);

	public static final int DOCT_MISC_UPDATES = 13;
	public static final int WINDOW_MISC_UPDATES = 1000372;
	public static final int WINDOW_VIEW_MISC_UPDATES = 1000740;
	public static final String T_DETAIL = "cu_namecontacts_detail";
	public static final String T_BUTTONS = "cu_misc_buttons";
	/** was DB.getNextID(ctx, "&lt;TABLE&gt;") */
	public static final String SEQ_EXECDATE = "CU_MISC_EXECDATE_SEQ", SEQ_ATTRIBUTES = "CU_MISC_CUS_ATTRIBUTES_SEQ",
			SEQ_CONNECTIONINFO = "CU_CONNECTIONINFO_SEQ", SEQ_OTHERCHARGES = "CU_OTHERCHARGES_SEQ",
			SEQ_OTHERCHARGES_DETAIL = "CU_OTHERCHARGES_DETAIL_SEQ", SEQ_CAPITALCOST = "CU_CAPITALCOST_SEQ", SEQ_BG = "CU_BG_SEQ",
			SEQ_BUTTONS = "CU_MISC_BUTTONS_SEQ", SEQ_CABLE_HEADER = "CABLE_OPERATOR_HEADER_MISC_SEQ",
			SEQ_CABLE_DETAIL = "CABLE_OPERATOR_DETAIL_MISC_SEQ";
	/** Compiere prt_vid_ErrorMsg_CU(2188) of the panel */
	public static final String ERROR_2188 = "Error Code(2188): Another Transaction of Customer Updates is already in Queue for this Customer";
	private static final String MD = "tbl_md_customers";

	public int m_int_recID = 0;
	public int m_int_UserID = -1;
	public String AproveError = "";

	public pbl_cls_MiscUpdatesDocument() {
	}

	public pbl_cls_MiscUpdatesDocument(int user_id) {
		m_int_UserID = user_id;
	}

	private String g(String table, String col) {
		return super.pbl_str_getData(table, col);
	}

	private String md(String col) {
		return super.pbl_str_getData(MD, col);
	}

	// ---------------------------------------------------------------- Submit

	/** was pbl_bln_InsertMiscUpdatesData (jar line 32) */
	public boolean pbl_bln_InsertMiscUpdatesData() {
		int int_DocID = super.pbl_int_getNextDocID(); // Compiere: taken also for a re-submit (then not used)
		int int_Version = 1;
		int int_Misc_DocT_ID = DOCT_MISC_UPDATES;
		int int_Submitted_DocS_ID = 18;
		int int_EA_DocS_ID = 7;
		int int_Submit_Action_ID = 11;
		int int_Curr_DOC_ID = 0;
		int int_Curr_DOCS_ID = 0;
		String str_DOCID = g("CU_MISC_BUTTONS", "DOCID");
		String str_DOC_STATUS = g("CU_MISC_BUTTONS", "STATUS");
		try {
			if (str_DOCID != null && !str_DOCID.trim().equals(""))
				int_Curr_DOC_ID = Integer.parseInt(str_DOCID);
			if (str_DOC_STATUS != null && !str_DOC_STATUS.trim().equals(""))
				int_Curr_DOCS_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", str_DOC_STATUS);
		} catch (Exception exp) {
			log.log(Level.WARNING, "buttons", exp);
		}

		String str_CustID = md("CUST_ID");
		int int_IsZirc_md = Integer.parseInt(md("CUST_ISZRIC_MD"));
		String str_EXECUTIONDATE = g("cu_misc_execdate", "EXECUTIONDATE");

		try {
			if (int_Curr_DOC_ID > 0 && int_Curr_DOCS_ID == int_EA_DocS_ID)
				return editedDocument(int_Curr_DOC_ID, str_CustID, int_IsZirc_md, str_EXECUTIONDATE, int_Submitted_DocS_ID,
						int_Submit_Action_ID);
			else if (int_Curr_DOC_ID == 0 && int_Curr_DOCS_ID == 0)
				return freshDocument(int_DocID, int_Version, int_Misc_DocT_ID, str_CustID, int_IsZirc_md, str_EXECUTIONDATE,
						int_Submitted_DocS_ID, int_Submit_Action_ID);
			log.warning("Error: Unknown Doc_ID / Status " + str_DOCID + " / " + str_DOC_STATUS);
			return false;
		} catch (Exception e) {
			log.log(Level.WARNING, "InsertMiscUpdatesData", e);
			return false;
		}
	}

	/** jar lines 63-310: re-submit of a document with status Editing Allowed */
	private boolean editedDocument(int int_Curr_DOC_ID, String str_CustID, int int_IsZirc_md, String str_EXECUTIONDATE,
			int int_Submitted_DocS_ID, int int_Submit_Action_ID) {
		int int_Version = 1 + pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CURRENTVERSION", "doc_id", int_Curr_DOC_ID);
		int int_DocID = int_Curr_DOC_ID;
		super.pbl_bln_addNewTable("TBL_BANKGURANTEE", "select * From TBL_BANKGURANTEE where BG_DOC_ID_REF = " + int_Curr_DOC_ID
				+ "  and BG_VERSION = " + int_Version + "-1 ");
		String str_InsertQuery1 = "Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + int_Submitted_DocS_ID + "," + "DOC_EXECUTIONDATE= to_date('"
				+ str_EXECUTIONDATE + "','YYYY-MM-DD')," + "doc_usr_id_ref= " + m_int_UserID + ",DOC_LASTACTION_TIMESTAMP = systimestamp , "
				+ "DOC_CURRENTVERSION=" + int_Version + " WHERE DOC_ID=" + int_Curr_DOC_ID;
		String str_InsertQuery2 = customer(int_Curr_DOC_ID, str_CustID, q(g("cu_connectioninfo", "RURALURBAN")), "" + int_Version);
		String str_InsertQuery3 = personalInfo(int_Curr_DOC_ID, str_CustID, q(g("cu_connectioninfo", "GSTNO")), q(g("cu_connectioninfo", "NTN")),
				"" + int_Version);
		String str_isAmr = q(g("cu_connectioninfo", "ISAMR"));
		String str_isZIRC = q(g("cu_connectioninfo", "CUST_ISZRIC_CODE"));
		String str_InsertQuery4 = "Insert into tbl_connectioninfo (UCI_DOC_ID_REF,UCI_CUST_ID_REF,UCI_DT_ID_REF,UCI_F_ID_REF,UCI_SUPPLYPOINTS,"
				+ "UCI_SEASONALCODE_REF,UCI_INCOMETAXCODE_REF,UCI_ELECTRICITYDUTY,UCI_VERSION,UCI_DATEOFCONNECTION,UCI_TRF_ID_REF,UCI_LOAD,"
				+ "UCI_SEASONALAGE,UCI_ISSTREETLIGHT,UCI_CABLEOPERATOR,UCI_IS_ETAX_EXMT,UCI_STRN_NO,UCI_APPNO ,UCI_GST_CODE ,UCI_ETAX_CODE ,"
				+ "UCI_FTAX_CODE ,UCI_STAX_CODE ,UCI_ITS_CODE , UCI_RSTAX_CODE , UCI_ASTAX_CODE , UCI_ATAX_CODE ,UCI_ZRIC_CODE ,UCI_ISAMR ) Values("
				+ int_Curr_DOC_ID + "," + str_CustID + "," + q(g("cu_connectioninfo", "TRANSFORMERCODE")) + ","
				+ "(select CUST_F_ID_REF from tbl_md_customers where CUST_ID='" + str_CustID + "') ," + q(g("cu_connectioninfo", "SUPPLYPOINTS"))
				+ "," + q(g("cu_connectioninfo", "SEASONALCODE")) + "," + q(g("cu_connectioninfo", "INCOMETAXCODE")) + ","
				+ q(g("cu_connectioninfo", "ELECTRICITYDUTY")) + "," + int_Version + "," + "to_Date('" + md("CUST_DATEOFCONNECTION")
				+ "','YYYY-MM-DD')," + md("CUST_TRF_ID_REF") + "," + md("CUST_LOAD") + "," + md("CUST_SEASONANAGE") + ","
				+ md("CUST_ISSTREETLIGHT") + "," + cableOperatorFlag() + ","
				+ (q(g("cu_connectioninfo", "ISGSTEXEMPTED")).equalsIgnoreCase("'N'") ? "0" : "1") + "," + q(g("cu_connectioninfo", "STRNO"))
				+ "," + q(g("cu_connectioninfo", "APPNO")) + "," + q(g("cu_connectioninfo", "GST_CODE")) + "," + q(g("cu_connectioninfo", "ETAX_CODE"))
				+ "," + q(g("cu_connectioninfo", "FTAX_CODE")) + "," + q(g("cu_connectioninfo", "STAX_CODE")) + ","
				+ q(g("cu_connectioninfo", "ITS_CODE")) + "  ," + q(g("cu_connectioninfo", "RETAILERSALESTAX")) + ","
				+ q(g("cu_connectioninfo", "ADDITIONALSALESTAX")) + "," + q(g("cu_connectioninfo", "ADVANCEINCOMETAX")) + ", "
				+ zricCase(str_isZIRC, int_IsZirc_md) + "  ," + " " + str_isAmr + " " + ")";

		int BankGuarantee = 0;
		String str_InsertBGQ = "";
		if (super.pbl_bln_isNextRowAvailable("tbl_bankgurantee")) {
			if (g("cu_bg", "BG_INVOLVED") != null && g("cu_bg", "BG_INVOLVED").equalsIgnoreCase("Y")) {
				int int_CU_NAMECONTACTS_DETAIL_ID = Integer.parseInt(g("cu_bg", "CU_NAMECONTACTS_DETAIL_ID"));
				char char_AppNo_Letter = md("CUST_APPLICATIONNO").charAt(0);
				BankGuarantee = 1;
				str_InsertBGQ = "Insert into tbl_BANKGURANTEE (BG_DOC_ID_REF,BG_CUST_ID_REF,BG_APPNO_APLHACHAR_OLD,BG_BANK_NAME,BG_AMOUNT, BG_ID ,"
						+ "BG_STATUS,BG_START_DATE,BG_EXPIRY_DATE,BG_VERSION) select \n " + int_Curr_DOC_ID + "  ,  \n" + " " + str_CustID + "  , \n"
						+ " '" + char_AppNo_Letter + "',  \n" + " BANK_NAME ,  \n" + " AMOUNT ,  \n" + " BG_EXIST , 1 ,  \n"
						+ " case when START_DATE is null then null else  \n" + " START_DATE END , \n"
						+ " case when EXPIRY_DATE is null then null else  \n" + " EXPIRY_DATE  END , \n" + " " + int_Version + "  \n"
						+ " from cu_bg WHERE CU_NAMECONTACTS_DETAIL_ID = " + int_CU_NAMECONTACTS_DETAIL_ID;
			} else if (isBg() == 1) {
				char char_AppNo_Letter = md("CUST_APPLICATIONNO").charAt(0);
				BankGuarantee = 1;
				str_InsertBGQ = "Insert into tbl_BANKGURANTEE (BG_DOC_ID_REF,BG_CUST_ID_REF,BG_APPNO_APLHACHAR_OLD,BG_BANK_NAME,BG_AMOUNT, BG_ID ,"
						+ "BG_STATUS,BG_START_DATE,BG_EXPIRY_DATE,BG_VERSION) Values(" + int_Curr_DOC_ID + "," + str_CustID + ",'" + char_AppNo_Letter
						+ "'," + q(g("cu_bg", "BANK_NAME")) + "," + g("cu_bg", "AMOUNT") + "," + g("cu_bg", "BG_EXIST") + "," + "0,"
						+ bgDates() + int_Version + ")";
			}
		}

		// kept as in Compiere: the quoted text ('Y') is compared with "Y", so the security total / date are never read here
		String str_Total_Sec = "";
		String Sec_date = "";
		String str_Total_CC = q(g("cu_capitalcost", "TOTAL_CC"));
		String str_ifSecurity = q(g("cu_capitalcost", "SECURITYINVOLVED"));
		if (str_ifSecurity != null && str_ifSecurity.equalsIgnoreCase("Y")) {
			str_Total_Sec = q(g("cu_capitalcost", "TOTAL_S"));
			Sec_date = q(g("cu_capitalcost", "DOWNPAYMENTDATE_S"));
		}
		if (str_Total_Sec.equals("null") || str_Total_Sec.equalsIgnoreCase(""))
			str_Total_Sec = "0";
		if (str_Total_CC.equals("null") || str_Total_CC.equalsIgnoreCase(""))
			str_Total_CC = "0";
		String Str_secturity_date = securityDate(BankGuarantee, Sec_date);

		String str_InsertQuery5 = "Insert into tbl_miscinfo (UMI_DOC_ID_REF,UMI_CUST_ID_REF,UMI_PRESENTOCCUPANT,UMI_SCC_ID_REF,UMI_GDC_ID_REF,"
				+ "UMI_CTA_ID_REF,UMI_NOOFTVSETS,UMI_NOOFACS,UMI_METERRENT,UMI_SERVICERENT,UMI_TOTALOTHERCHARGES,UMI_TOTALSECURITY,UMI_SECURITYDATE,"
				+ "UMI_TOTALCAPITALCOST,UMI_FATAPATACODE,UMI_VERSION) Values(" + int_Curr_DOC_ID + "," + str_CustID + ","
				+ q(g("cu_misc_execdate", "PRESENTOCCUPANT")) + "," + q(g("cu_connectioninfo", "STANDARDCLASSIFICATIONCODE")) + ","
				+ q(g("cu_connectioninfo", "GOVTDEPARTMENTCODE")) + "," + q(md("CUST_CTA_ID_REF")) + "," + q(g("cu_connectioninfo", "NOOFTVSETS"))
				+ "," + q(g("cu_connectioninfo", "NOOFACS")) + "," + q(g("cu_connectioninfo", "METERRENT")) + ","
				+ q(g("cu_connectioninfo", "SERVICERENT")) + "," + q(g("cu_othercharges", "TOTALOTHERCHARGES")) + "," + str_Total_Sec + ","
				+ Str_secturity_date + "," + str_Total_CC + "," + q(md("CUST_FATAPATACODE")) + "," + int_Version + ")";

		ArrayList<String> al_CTD_Quries = new ArrayList<>();
		while (super.pbl_bln_isNextRowAvailable("cu_misc_cus_attributes")) {
			// kept as in Compiere: the value is quoted before the "0" check, so a value 0 is not skipped here
			String str_AttrValue = q(g("cu_misc_cus_attributes", "VALUE"));
			if (str_AttrValue != null && !str_AttrValue.trim().equals("") && !str_AttrValue.trim().equals("0"))
				al_CTD_Quries.add("insert into tbl_customertypedetail(UCTD_DOC_ID_REF,UCTD_CUST_ID_REF,UCTD_CTA_ID_REF,UCTD_CAV_ID_REF,UCTD_VERSION) "
						+ "values(" + int_DocID + "," + str_CustID + "," + q(g("cu_misc_cus_attributes", "ATTRIBUTE")) + "," + str_AttrValue + ","
						+ int_Version + ")");
		}

		ArrayList<String> al_OCD_Quries = new ArrayList<>();
		int int_TOC = toc();
		if (int_TOC > 0) {
			while (super.pbl_bln_isNextRowAvailable("cu_othercharges_detail"))
				al_OCD_Quries.add("insert into tbl_otherchargesdetails(UCOCD_DOC_ID_REF,UCOCD_CUST_ID_REF,UCOCD_OC_ID_REF,UCOCD_OTHERCHARGESAMOUNT,"
						+ "UCOCD_VERSION) values(" + int_DocID + "," + str_CustID + "," + q(g("cu_othercharges_detail", "TITLE")) + ","
						+ q(g("cu_othercharges_detail", "AMOUNT")) + "," + int_Version + ")");
		}

		int CapitalCost = 0;
		String str_InsertQuery6 = "";
		if (isY(g("cu_capitalcost", "CAPITALCOSTINVOLVED"))) {
			CapitalCost = 1;
			str_InsertQuery6 = installment(int_DocID, "_CC", 12, str_CustID, int_Version);
		}
		int security = 0;
		String str_InsertQuery7 = "";
		if (isY(g("cu_capitalcost", "SECURITYINVOLVED"))) {
			security = 1;
			str_InsertQuery7 = installment(int_DocID, "_S", 13, str_CustID, int_Version);
		}
		String str_InsertQuery8 = history(int_DocID, int_Version, "Miscellaneous Updates Document Submitted(After Editing Allowed)",
				int_Submitted_DocS_ID, int_Submit_Action_ID);

		// kept as in Compiere: the cable operator statements run now (before the document statements), the results are ignored
		String str_Cable_Operator = g("cu_connectioninfo", "CABLEOPERATOR");
		if (str_Cable_Operator.equals("Y"))
			cableOperator(int_DocID, str_CustID, int_Version, false);

		boolean bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery1);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery2);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery3);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery4);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery5);
		if (CapitalCost == 1 && bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery6);
		if (security == 1 && bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery7);
		if (BankGuarantee == 1 && bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertBGQ);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery8);
		for (String s : al_CTD_Quries) {
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(s);
		}
		for (String s : al_OCD_Quries) {
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(s);
		}
		return bln_IsExecuted;
	}

	/** jar lines 311-638: first Submit, new document */
	private boolean freshDocument(int int_DocID, int int_Version, int int_Misc_DocT_ID, String str_CustID, int int_IsZirc_md,
			String str_EXECUTIONDATE, int int_Submitted_DocS_ID, int int_Submit_Action_ID) {
		String str_InsertQuery1 = customer(int_DocID, str_CustID, q(g("cu_connectioninfo", "RURALURBAN")), "" + int_Version);
		String str_InsertQuery1_MD = customer(int_DocID, str_CustID, q(md("cust_ruralurban")), "0");
		String str_InsertQuery2 = personalInfo(int_DocID, str_CustID, q(g("cu_connectioninfo", "GSTNO")), q(g("cu_connectioninfo", "NTN")),
				"" + int_Version);
		String str_InsertQuery2_MD = personalInfo(int_DocID, str_CustID, q(md("cust_gst")), q(md("cust_ntn")), "0");
		String str_isAmr = q(g("cu_connectioninfo", "ISAMR"));
		String str_isZIRC = q(g("cu_connectioninfo", "CUST_ISZRIC_CODE"));
		String str_InsertQuery3 = "Insert into tbl_connectioninfo (UCI_DOC_ID_REF,UCI_CUST_ID_REF,UCI_DT_ID_REF,UCI_F_ID_REF,UCI_SUPPLYPOINTS,"
				+ "UCI_SEASONALCODE_REF,UCI_INCOMETAXCODE_REF,UCI_ELECTRICITYDUTY,UCI_VERSION,UCI_DATEOFCONNECTION,UCI_TRF_ID_REF,UCI_LOAD,"
				+ "UCI_SEASONALAGE,UCI_ISSTREETLIGHT,UCI_CABLEOPERATOR,UCI_IS_ETAX_EXMT,UCI_STRN_NO,UCI_APPNO ,UCI_GST_CODE,UCI_ETAX_CODE,"
				+ "UCI_FTAX_CODE,UCI_STAX_CODE,UCI_ITS_CODE, UCI_RSTAX_CODE , UCI_ASTAX_CODE , UCI_ATAX_CODE , UCI_ZRIC_CODE ,UCI_ISAMR ) Values("
				+ int_DocID + "," + str_CustID + "," + q(g("cu_connectioninfo", "TRANSFORMERCODE")) + ","
				+ "(select CUST_F_ID_REF from tbl_md_customers where CUST_ID='" + str_CustID + "') ," + q(g("cu_connectioninfo", "SUPPLYPOINTS"))
				+ "," + q(g("cu_connectioninfo", "SEASONALCODE")) + "," + q(g("cu_connectioninfo", "INCOMETAXCODE")) + ","
				+ q(g("cu_connectioninfo", "ELECTRICITYDUTY")) + "," + int_Version + "," + "to_Date('" + md("CUST_DATEOFCONNECTION")
				+ "','YYYY-MM-DD')," + md("CUST_TRF_ID_REF") + "," + md("CUST_LOAD") + "," + md("CUST_SEASONANAGE") + ","
				+ md("CUST_ISSTREETLIGHT") + "," + cableOperatorFlag() + ","
				+ (q(g("cu_connectioninfo", "ISGSTEXEMPTED")).equals("'N'") ? "0" : "1") + "," + q(g("cu_connectioninfo", "STRNO")) + ","
				+ q(g("cu_connectioninfo", "APPNO")) + "," + q(g("cu_connectioninfo", "GST_CODE")) + "," + q(g("cu_connectioninfo", "ETAX_CODE"))
				+ "," + q(g("cu_connectioninfo", "FTAX_CODE")) + "," + q(g("cu_connectioninfo", "STAX_CODE")) + ","
				+ q(g("cu_connectioninfo", "ITS_CODE")) + " ," + q(g("cu_connectioninfo", "RETAILERSALESTAX")) + ","
				+ q(g("cu_connectioninfo", "ADDITIONALSALESTAX")) + "," + q(g("cu_connectioninfo", "ADVANCEINCOMETAX")) + " ,"
				+ zricCase(str_isZIRC, int_IsZirc_md) + "  , " + str_isAmr + " " + ")";
		String appNoChar = String.valueOf(md("CUST_APPLICATIONNO").charAt(0));
		String str_InsertQuery3_MD = "Insert into tbl_connectioninfo (UCI_DOC_ID_REF,UCI_CUST_ID_REF,UCI_DT_ID_REF,UCI_F_ID_REF,UCI_SUPPLYPOINTS,"
				+ "UCI_SEASONALCODE_REF,UCI_INCOMETAXCODE_REF,UCI_ELECTRICITYDUTY,UCI_VERSION,UCI_DATEOFCONNECTION,UCI_TRF_ID_REF,UCI_LOAD,"
				+ "UCI_SEASONALAGE,UCI_ISSTREETLIGHT,UCI_CABLEOPERATOR,UCI_IS_ETAX_EXMT,UCI_STRN_NO,UCI_ZRIC_CODE ,UCI_ISAMR ,UCI_APPNO  ) Values("
				+ int_DocID + "," + str_CustID + "," + q(md("CUST_DT_ID_REF")) + "," + q(md("CUST_F_ID_REF")) + "," + q(md("CUST_SUPPLYPOINTS"))
				+ "," + q(md("CUST_SEASONALCODE")) + "," + q(md("CUST_INCOMETAXCODE")) + "," + q(md("CUST_ELECTRICITYDUTY")) + "," + "0,"
				+ "to_Date('" + md("CUST_DATEOFCONNECTION") + "','YYYY-MM-DD')," + md("CUST_TRF_ID_REF") + "," + md("CUST_LOAD") + ","
				+ md("CUST_SEASONANAGE") + "," + md("CUST_ISSTREETLIGHT") + "," + cableOperatorFlag() + "," + q(md("CUST_IS_ETAX_EXMT")) + ","
				+ q(md("CUST_STRN_NO_STR")) + "," + q(md("CUST_ISZRIC")) + "," + q(md("CUST_ISAMR")) + "," + q(appNoChar) + ")";

		String str_InsertBGQ = "";
		int BankGuarantee = 0;
		if (g("cu_bg", "BG_INVOLVED") != null && g("cu_bg", "BG_INVOLVED").equalsIgnoreCase("Y")) {
			int int_CU_NAMECONTACTS_DETAIL_ID = Integer.parseInt(g("cu_bg", "CU_NAMECONTACTS_DETAIL_ID"));
			char char_AppNo_Letter = md("CUST_APPLICATIONNO").charAt(0);
			BankGuarantee = 1;
			str_InsertBGQ = "Insert into tbl_BANKGURANTEE (BG_DOC_ID_REF,BG_CUST_ID_REF,BG_APPNO_APLHACHAR_OLD,BG_BANK_NAME,BG_AMOUNT, BG_ID ,"
					+ "BG_STATUS,BG_START_DATE,BG_EXPIRY_DATE,BG_VERSION) \n select \n " + int_DocID + "  ,  \n" + " " + str_CustID + "  , \n" + " '"
					+ char_AppNo_Letter + "',  \n" + " BANK_NAME ,  \n" + " AMOUNT ,  \n" + " BG_EXIST , 1 ,  \n"
					+ " case when START_DATE is null then null else  \n" + " START_DATE  END , \n"
					+ " case when EXPIRY_DATE is null then null else  \n" + " EXPIRY_DATE  END , \n" + " " + int_Version + "  \n"
					+ " from cu_bg WHERE CU_NAMECONTACTS_DETAIL_ID = " + int_CU_NAMECONTACTS_DETAIL_ID;
		} else if (isBg() == 1) {
			char char_AppNo_Letter = md("CUST_APPLICATIONNO").charAt(0);
			BankGuarantee = 1;
			// kept as in Compiere: no BG_ID column in this insert
			str_InsertBGQ = "Insert into tbl_BANKGURANTEE (BG_DOC_ID_REF,BG_CUST_ID_REF,BG_APPNO_APLHACHAR_OLD,BG_BANK_NAME,BG_AMOUNT,BG_STATUS,"
					+ "BG_START_DATE,BG_EXPIRY_DATE,BG_VERSION) Values(" + int_DocID + "," + str_CustID + ",'" + char_AppNo_Letter + "',"
					+ q(g("cu_bg", "BANK_NAME")) + "," + g("cu_bg", "AMOUNT") + "," + "0," + bgDates() + int_Version + ")";
		}

		String str_Total_CC = q(g("cu_capitalcost", "TOTAL_CC"));
		String str_Total_Sec = "";
		String Sec_date = "";
		if (isY(g("cu_capitalcost", "SECURITYINVOLVED"))) {
			str_Total_Sec = q(g("cu_capitalcost", "TOTAL_S"));
			Sec_date = q(g("cu_capitalcost", "DOWNPAYMENTDATE_S"));
		}
		if (str_Total_Sec.equals("null") || str_Total_Sec.equalsIgnoreCase(""))
			str_Total_Sec = "0";
		if (str_Total_CC.equals("null") || str_Total_CC.equalsIgnoreCase(""))
			str_Total_CC = "0";
		String Str_secturity_date = securityDate(BankGuarantee, Sec_date);

		String str_InsertQuery4 = "Insert into tbl_miscinfo (UMI_DOC_ID_REF,UMI_CUST_ID_REF,UMI_PRESENTOCCUPANT,UMI_SCC_ID_REF,UMI_GDC_ID_REF,"
				+ "UMI_CTA_ID_REF,UMI_NOOFTVSETS,UMI_NOOFACS,UMI_METERRENT,UMI_SERVICERENT,UMI_TOTALOTHERCHARGES,UMI_TOTALSECURITY,UMI_SECURITYDATE,"
				+ "UMI_TOTALCAPITALCOST,UMI_FATAPATACODE,UMI_VERSION) Values(" + int_DocID + "," + str_CustID + ","
				+ q(g("cu_misc_execdate", "PRESENTOCCUPANT")) + "," + q(g("cu_connectioninfo", "STANDARDCLASSIFICATIONCODE")) + ","
				+ q(g("cu_connectioninfo", "GOVTDEPARTMENTCODE")) + "," + q(g("cu_misc_execdate", "CUSTOMERTYPE")) + ","
				+ q(g("cu_connectioninfo", "NOOFTVSETS")) + "," + q(g("cu_connectioninfo", "NOOFACS")) + "," + q(g("cu_connectioninfo", "METERRENT"))
				+ "," + q(g("cu_connectioninfo", "SERVICERENT")) + "," + q(g("cu_othercharges", "TOTALOTHERCHARGES")) + "," + str_Total_Sec + ","
				+ Str_secturity_date + "," + str_Total_CC + "," + q(md("CUST_FATAPATACODE")) + "," + int_Version + ")";
		String str_InsertQuery4_MD = "Insert into tbl_miscinfo (UMI_DOC_ID_REF,UMI_CUST_ID_REF,UMI_PRESENTOCCUPANT,UMI_SCC_ID_REF,UMI_GDC_ID_REF,"
				+ "UMI_CTA_ID_REF,UMI_NOOFTVSETS,UMI_NOOFACS,UMI_METERRENT,UMI_SERVICERENT,UMI_TOTALOTHERCHARGES,UMI_TOTALSECURITY,UMI_SECURITYDATE,"
				+ "UMI_TOTALCAPITALCOST,UMI_FATAPATACODE,UMI_VERSION) Values(" + int_DocID + "," + str_CustID + "," + q(md("CUST_PRESENTOCCUPANT"))
				+ "," + q(md("CUST_SCC_ID_REF")) + "," + q(md("CUST_GDC_ID_REF")) + "," + q(md("CUST_CTA_ID_REF")) + "," + q(md("CUST_NOOFTVSETS"))
				+ "," + q(md("CUST_NOOFACS")) + "," + q(md("CUST_METERRENT")) + "," + q(md("CUST_SERVICERENT")) + ","
				+ q(md("CUST_TOTALOTHERCHARGES")) + "," + q(md("CUST_TOTALSECURITY")) + "," + "to_date(" + q(md("CUST_SECURITY_DATE"))
				+ ",'YYYY-MM-DD')," + q(md("CUST_TOTALCAPITALCOST")) + "," + q(md("CUST_FATAPATACODE")) + "," + "0" + ")";

		// (Compiere compared the new and the old customer type here; the result was not used)
		ArrayList<String> al_CTD_Quries = new ArrayList<>();
		if (super.pbl_bln_addNewTable("tbl_md_customertypedetails", "select * from tbl_md_customertypedetails where CTD_CUST_ID_REF=" + str_CustID)) {
			while (super.pbl_bln_isNextRowAvailable("tbl_md_customertypedetails")) {
				String str_AttrValue = g("tbl_md_customertypedetails", "CTD_CAV_ID_REF");
				if (str_AttrValue != null && !str_AttrValue.trim().equals("") && !str_AttrValue.trim().equals("0"))
					al_CTD_Quries.add("insert into tbl_customertypedetail(UCTD_DOC_ID_REF,UCTD_CUST_ID_REF,UCTD_CTA_ID_REF,UCTD_CAV_ID_REF,UCTD_VERSION) "
							+ "values(" + int_DocID + "," + str_CustID + "," + q(g("tbl_md_customertypedetails", "CTD_CAV_CTA_ID_REF")) + ","
							+ q(str_AttrValue) + "," + "0" + ")");
			}
		}
		while (super.pbl_bln_isNextRowAvailable("cu_misc_cus_attributes")) {
			String str_AttrValue = g("cu_misc_cus_attributes", "VALUE");
			if (str_AttrValue != null && !str_AttrValue.trim().equals("") && !str_AttrValue.trim().equals("0"))
				al_CTD_Quries.add("insert into tbl_customertypedetail(UCTD_DOC_ID_REF,UCTD_CUST_ID_REF,UCTD_CTA_ID_REF,UCTD_CAV_ID_REF,UCTD_VERSION) "
						+ "values(" + int_DocID + "," + str_CustID + "," + q(g("cu_misc_cus_attributes", "ATTRIBUTE")) + "," + str_AttrValue + ","
						+ int_Version + ")");
		}

		ArrayList<String> al_OCD_Quries = new ArrayList<>();
		if (super.pbl_bln_addNewTable("tbl_md_customerothercharges", "select * from tbl_md_customerothercharges where COC_CUST_ID_REF=" + str_CustID)) {
			while (super.pbl_bln_isNextRowAvailable("tbl_md_customerothercharges")) {
				int int_Amount = parseOr0(g("tbl_md_customerothercharges", "COC_OTHERCHARGESAMOUNT"));
				if (int_Amount > 0)
					al_OCD_Quries.add("insert into tbl_otherchargesdetails(UCOCD_DOC_ID_REF,UCOCD_CUST_ID_REF,UCOCD_OC_ID_REF,UCOCD_OTHERCHARGESAMOUNT,"
							+ "UCOCD_VERSION) values(" + int_DocID + "," + str_CustID + "," + q(g("tbl_md_customerothercharges", "COC_OC_ID_REF")) + ","
							+ int_Amount + "," + "0" + ")");
			}
		}
		int int_TOC = toc();
		if (int_TOC > 0) {
			while (super.pbl_bln_isNextRowAvailable("cu_othercharges_detail")) {
				int int_Amount = parseOr0(g("cu_othercharges_detail", "AMOUNT"));
				if (int_Amount > 0)
					al_OCD_Quries.add("insert into tbl_otherchargesdetails(UCOCD_DOC_ID_REF,UCOCD_CUST_ID_REF,UCOCD_OC_ID_REF,UCOCD_OTHERCHARGESAMOUNT,"
							+ "UCOCD_VERSION) values(" + int_DocID + "," + str_CustID + "," + q(g("cu_othercharges_detail", "TITLE")) + ","
							+ int_Amount + "," + int_Version + ")");
			}
		}

		int CapitalCost = 0;
		String str_InsertQuery5 = "";
		if (isY(g("cu_capitalcost", "CAPITALCOSTINVOLVED"))) {
			CapitalCost = 1;
			str_InsertQuery5 = installment(int_DocID, "_CC", 12, str_CustID, int_Version);
		}
		int security = 0;
		String str_InsertQuery6 = "";
		if (isY(g("cu_capitalcost", "SECURITYINVOLVED"))) {
			security = 1;
			str_InsertQuery6 = installment(int_DocID, "_S", 13, str_CustID, int_Version);
		}

		String str_InsertQuery7 = "Insert into TBL_DOC_INDEX (DOC_ID,DOC_DOCT_ID_REF,DOC_DOCS_ID_REF,DOC_OU_ID_REF,DOC_EXECUTIONDATE,DOC_USR_ID_REF,"
				+ "DOC_BILLCYC_ID_REF,DOC_CURRENTVERSION,DOC_LASTACTION_TIMESTAMP,DOC_ISPOSTED) VALUES (" + int_DocID + "," + int_Misc_DocT_ID + ","
				+ int_Submitted_DocS_ID + "," + md("cust_ou_id_ref") + "," + "to_date('" + str_EXECUTIONDATE + "','YYYY-MM-DD'),"
				+ m_int_UserID + "," + "(select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)," + int_Version + ","
				+ "systimestamp," + "0)";
		String str_InsertQuery8 = "Insert into TBL_DOC_ENTITIES (DOCE_DOC_ID_REF,DOCE_CUST_ID_REF,DOCE_DEF_ID_REF,DOCE_B_ID_REF,DOCE_OU_ID_REF,"
				+ "DOCE_CONSUMERNO,DOCE_F_ID_REF) VALUES (" + int_DocID + "," + md("cust_id") + "," + "0," + md("cust_b_id_ref") + ","
				+ md("cust_ou_id_ref") + "," + md("cust_consumerno") + "," + md("cust_f_id_ref") + ")";
		String str_InsertQuery9 = history(int_DocID, int_Version, "Miscellaneous Updates Submitted", int_Submitted_DocS_ID, int_Submit_Action_ID);

		// kept as in Compiere: the cable operator statements run now (before the document statements), the results are ignored
		String str_Cable_Operator = g("cu_connectioninfo", "CABLEOPERATOR");
		if (str_Cable_Operator.equals("Y"))
			cableOperator(int_DocID, str_CustID, int_Version, true);

		String[] main = { str_InsertQuery1, str_InsertQuery1_MD, str_InsertQuery2, str_InsertQuery2_MD, str_InsertQuery3, str_InsertQuery3_MD,
				str_InsertQuery4, str_InsertQuery4_MD };
		boolean bln_IsExecuted = true;
		for (String s : main) {
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(s);
		}
		if (CapitalCost == 1 && bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery5);
		if (security == 1 && bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery6);
		if (BankGuarantee == 1 && bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertBGQ);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery7);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery8);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertQuery9);
		for (String s : al_CTD_Quries) {
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(s);
		}
		for (String s : al_OCD_Quries) {
			if (bln_IsExecuted)
				bln_IsExecuted = super.pbl_bln_AddToTransaction(s);
		}
		return bln_IsExecuted;
	}

	/**
	 * the cable operator part of the Submit: TBL_CABLEDETAIL rows (fixture rate x quantity) and the TBL_CABLEINFO row, executed at once.
	 * withVersion = fresh document (UCABD_VERSION and a '0' row for an empty fixture); the Editing-Allowed branch has neither.
	 */
	private void cableOperator(int int_DocID, String str_CustID, int int_Version, boolean withVersion) {
		String cableOperatorType = null;
		int noOfPoles = 0;
		String fixture = null;
		int quality = 0;
		int grandTotalFixture = 0;
		int totalFixtureAmount = 0;
		if (super.pbl_bln_isNextRowAvailable("CABLE_OPERATER_HEADER")) {
			if (g("CABLE_OPERATER_HEADER", "CABLEOPERATORTYPE") != null)
				cableOperatorType = g("CABLE_OPERATER_HEADER", "CABLEOPERATORTYPE");
			if (g("CABLE_OPERATER_HEADER", "NOOFPOLES") != null)
				noOfPoles = Integer.parseInt(g("CABLE_OPERATER_HEADER", "NOOFPOLES"));
		}
		while (super.pbl_bln_isNextRowAvailable("CABLE_OPERATER_DETAIL")) {
			fixture = g("CABLE_OPERATER_DETAIL", "FIXTURES");
			quality = g("CABLE_OPERATER_DETAIL", "QUALITY") != null ? Integer.parseInt(g("CABLE_OPERATER_DETAIL", "QUALITY")) : 0;
			int CabFixrateRate = 0;
			if (fixture != null && quality != 0) {
				super.prt_vid_setQuery("select CABFIXR_RATE from TBL_MD_CABLEFIXTURESRATES where CABFIXR_CABOPTYP_ID_REF='" + cableOperatorType
						+ "' and CABFIXR_CABFIX_ID_REF='" + fixture + "'");
				// kept as in Compiere: never null; no rate row ("") throws and the whole Submit fails
				if (super.pbl_bln_executeQuery(1) != null)
					CabFixrateRate = Integer.parseInt(super.pbl_bln_executeQuery(1));
				int result = CabFixrateRate * quality;
				totalFixtureAmount += result;
				grandTotalFixture += totalFixtureAmount;
				super.pbl_bln_AddToTransaction("insert into TBL_CABLEDETAIL(UCABD_DOC_ID_REF,UCABD_CUST_ID_REF,UCABD_CABFIXR_ID_REF,UCABD_FIXTUREQTY,"
						+ "UCABD_TOTALFIXTUREAMOUNT" + (withVersion ? ",UCABD_VERSION" : "") + ")values(" + int_DocID + "," + str_CustID + ",'" + fixture
						+ "'," + quality + "," + totalFixtureAmount + (withVersion ? "," + int_Version : "") + ")");
			} else if (withVersion) {
				super.pbl_bln_AddToTransaction("insert into TBL_CABLEDETAIL(UCABD_DOC_ID_REF,UCABD_CUST_ID_REF,UCABD_CABFIXR_ID_REF,UCABD_FIXTUREQTY,"
						+ "UCABD_TOTALFIXTUREAMOUNT,UCABD_VERSION)values(" + int_DocID + "," + str_CustID + ",'0',0," + totalFixtureAmount + ","
						+ int_Version + ")");
			}
		}
		int perPoleRent = 0;
		super.prt_vid_setQuery("select CABOPTYP_PERPOLERATE from TBL_MD_CABLEOPERATORTYPE where CABOPTYP_ID=" + cableOperatorType);
		if (super.pbl_bln_executeQuery(1) != null)
			perPoleRent = Integer.parseInt(super.pbl_bln_executeQuery(1));
		super.pbl_bln_AddToTransaction("insert into tbl_cableinfo(UCABI_DOC_ID_REF,UCABI_CUST_ID_REF,UCABI_CABOPTYP_ID_REF,UCABI_NUMBEROFPOLES,"
				+ "UCABI_POLERENT,UCABI_GRANDTOTALFIXTURES,UCABI_VERSION)values(" + int_DocID + "," + str_CustID + ",'" + cableOperatorType + "',"
				+ noOfPoles + "," + perPoleRent + "," + grandTotalFixture + "," + int_Version + ")");
	}

	private String customer(int docId, String custId, String ruralUrban, String version) {
		return "Insert into tbl_customer (UCUST_DOC_ID_REF,UCUST_ID,UCUST_RURALURBAN,UCUST_VERSION,UCUST_ISCORPORATE,UCUST_ISGSTEXEMPTED,"
				+ "UCUST_CORPORATE_ID,UCUST_CONNECTIONTYPE_REF,UCUST_CONSUMERNO,UCUST_B_ID_REF,UCUST_OU_ID_REF,UCUST_ISWAPDAEMPLOYEE,UCUST_STATUS) Values("
				+ docId + "," + custId + "," + ruralUrban + "," + version + "," + md("CUST_ISCORPORATE") + "," + md("CUST_ISGSTEXEMPTED") + ","
				+ md("CUST_CORPORATEID") + "," + md("CUST_CONNECTIONTYPE") + "," + md("CUST_CONSUMERNO") + "," + md("CUST_B_ID_REF") + ","
				+ md("CUST_OU_ID_REF") + "," + md("CUST_ISWAPDAEMPLOYEE") + "," + md("CUST_STATUS") + ")";
	}

	private String personalInfo(int docId, String custId, String gst, String ntn, String version) {
		return "Insert into tbl_personalinfo (UPI_DOC_ID_REF,UPI_CUST_ID_REF,UPI_GST,UPI_NTN,UPI_VERSION,UPI_NAME,UPI_RELATIONTYPE_REF,"
				+ "UPI_RELATIONNAME,UPI_PHONE,UPI_FAX,UPI_CELL,UPI_EMAIL,UPI_NIC,UPI_ADDRESS1,UPI_ADDRESS2,UPI_CTY_ID_REF,UPI_AREA_AB_ID_REF,"
				+ "UPI_BLOCK_AB_ID_REF,UPI_NEIGHBOURREFNO,UPI_APPLICATIONDATE,UPI_APPLICATIONNO) Values(" + docId + "," + custId + "," + gst + ","
				+ ntn + "," + version + "," + q(md("CUST_NAME")) + "," + q(md("CUST_RELATIONTYPE")) + "," + q(md("CUST_RELATIONNAME")) + ","
				+ q(md("CUST_PHONE")) + "," + q(md("CUST_FAX")) + "," + q(md("CUST_CELL")) + "," + q(md("CUST_EMAIL")) + "," + q(md("CUST_NIC"))
				+ "," + q(md("CUST_ADDRESS1")) + "," + q(md("CUST_ADDRESS2")) + "," + q(md("CUST_CTY_ID_REF")) + "," + q(md("CUST_AREA_REF")) + ","
				+ q(md("CUST_BLOCK_REF")) + "," + q(md("CUST_NEIGHBOURREFERENCENO")) + "," + "to_Date(" + q(md("CUST_APPLICATIONDATE"))
				+ ",'YYYY-MM-DD')," + q(md("CUST_APPLICATIONNO")) + ")";
	}

	/** kept as in Compiere: the quoted CABLEOPERATOR text was compared with the char 'N' (never equal), so this is always 1 */
	private String cableOperatorFlag() {
		Object quoted = q(g("cu_connectioninfo", "CABLEOPERATOR"));
		return quoted.equals(Character.valueOf('N')) ? "0" : "1";
	}

	private static String zricCase(String str_isZIRC, int int_IsZirc_md) {
		return " CASE WHEN " + str_isZIRC + "='Y' and " + int_IsZirc_md + "  not in (2,3,4) THEN 1    " + " WHEN " + str_isZIRC + "='N' and "
				+ int_IsZirc_md + "  =3 THEN 3   " + " WHEN " + str_isZIRC + "='N' and " + int_IsZirc_md + "  =4 THEN 4   " + " WHEN "
				+ str_isZIRC + "='Y' and " + int_IsZirc_md + " = 2 THEN 2  ELSE 0 END";
	}

	/** CUST_IS_BG of the master (0 when not readable) */
	private int isBg() {
		try {
			return Integer.parseInt(md("CUST_IS_BG"));
		} catch (Exception e) {
			log.log(Level.FINE, "CUST_IS_BG", e);
			return 0;
		}
	}

	/** start / expiry date of cu_bg as Compiere wrote them: "case when 2024-01-01 is null then null else to_date('2024-01-01',...) end," */
	private String bgDates() {
		return " case when " + g("cu_bg", "START_DATE") + " is null then null else to_date('" + g("cu_bg", "START_DATE") + "','YYYY-MM-DD') end,"
				+ " case when " + g("cu_bg", "EXPIRY_DATE") + " is null then null else to_date('" + g("cu_bg", "EXPIRY_DATE")
				+ "','YYYY-MM-DD') end,";
	}

	/** UMI_SECURITYDATE as Compiere built it */
	private static String securityDate(int BankGuarantee, String Sec_date) {
		String Str_secturity_date = "";
		if (BankGuarantee == 1)
			Str_secturity_date = "to_date('" + Sec_date + "','YYYY-MM-DD')";
		if (BankGuarantee != 1 && (Sec_date.equals("null") || Sec_date.equalsIgnoreCase("")))
			Str_secturity_date = "to_date('" + Sec_date + "','YYYY-MM-DD')";
		if (!Sec_date.equals("null") && !Sec_date.equalsIgnoreCase(""))
			Str_secturity_date = "to_date(" + Sec_date + ",'YYYY-MM-DD')";
		return Str_secturity_date;
	}

	private int toc() {
		try {
			return Integer.parseInt(g("cu_othercharges", "TOTALOTHERCHARGES"));
		} catch (Exception e) {
			return 0; // Total Other Charges not Found
		}
	}

	private String installment(int docId, String suffix, int type, String custId, int version) {
		return "insert into TBL_BILLINSTALLMENT(UBI_DOC_ID_REF,UBI_DOWNPAYMENT,UBI_NOOFINSTALLMENT,UBI_AMOUNTPERINSTALLMENTS,UBI_PAYMENTDATE,"
				+ "UBI_BB_ID_REF,UBI_INSTALLMENTTYPE,UBI_CUST_ID_REF,UBI_VERSION) values(" + docId + "," + q(g("cu_capitalcost", "DOWNPAYMENT" + suffix))
				+ "," + q(g("cu_capitalcost", "INSTALLMENT" + suffix)) + "," + q(g("cu_capitalcost", "AMOUNTPERINSTALLMENT" + suffix)) + ","
				+ "to_date(" + q(g("cu_capitalcost", "DOWNPAYMENTDATE" + suffix)) + ",'YYYY-MM-DD')," + q(g("cu_capitalcost", "BANKCODE" + suffix))
				+ "," + type + "," + custId + "," + version + ")";
	}

	private String history(int docId, int version, String remarks, int docs, int action) {
		return "Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,"
				+ "DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + docId + "," + "sysdate," + m_int_UserID + "," + md("cust_ou_id_ref") + ","
				+ version + "," + "'" + remarks + "'," + docs + "," + action + ")";
	}

	private static boolean isY(String v) {
		return v != null && v.equalsIgnoreCase("Y");
	}

	private static int parseOr0(String v) {
		try {
			return Integer.parseInt(v);
		} catch (Exception e) {
			return 0;
		}
	}

	// ---------------------------------------------------------------- Panel button: fill the window

	/**
	 * Panel button 1000329 (was pbl_cls_CUPanelFilter.doIt branch 1000329 + pvt_bln_OpenMiscUpdates): checks, fill window 1000372 for
	 * the customer of the panel and open it on the new record. Errors throw AdempiereException.
	 *
	 * @param filterId CU_PANEL_FILTER_ID
	 */
	public static String openMiscUpdates(int filterId) {
		try {
			String c = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("Select CUSTOMERID from cu_panel_detail where CU_PANEL_FILTER_ID = "
					+ filterId);
			int custID;
			try {
				custID = Integer.parseInt(c);
			} catch (Exception e) { // Compiere: "RtnError : Exception occured"
				throw new AdempiereException("Exception occured: no valid Customer ID in Customer Details. Press Details first.");
			}
			// another Customer Updates transaction of this customer is in the queue (current billing cycle)
			String inQueue = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID,doc_docs_id_ref,doc_isposted FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (9,10,11,12,13,78,129,139) " + " AND doc_docs_id_ref in (18,7,59) AND nvl(DOC_PREAPPROVEDREFNO,0) <> '123' "
					+ "AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) " + " AND UCUST_ID = " + custID);
			if (inQueue != null && !inQueue.equals(""))
				throw new AdempiereException(ERROR_2188);

			// pvt_bln_OpenMiscUpdates
			int int_CustomerID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select customerid from cu_panel_detail where cu_panel_filter_id="
					+ filterId);
			int int_count = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT count(UCUST_ID) FROM tbl_doc_index "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
					+ " doc_doct_id_ref = 13 and " + " DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) AND "
					+ " doc_docs_id_ref in (18,7,59) " + " AND nvl(DOC_PREAPPROVEDREFNO,0) <> '123' AND UCUST_ID = " + int_CustomerID);
			if (int_count != 0)
				throw new AdempiereException("The Customer is Already in Process");
			if (int_CustomerID <= 0)
				throw new AdempiereException("Could Not Open Misc Updates: INVALID Customer ID From Customer Details");

			pbl_cls_MiscUpdatesDocument doc = new pbl_cls_MiscUpdatesDocument();
			boolean ok = doc.pbl_bln_StartTransaction();
			try {
				if (ok)
					ok = doc.pbl_bln_CopyMiscUpdatesFromCustID(int_CustomerID);
			} catch (AdempiereException e) {
				doc.pbl_bln_RollbackTransaction();
				throw e;
			} catch (RuntimeException e) { // Compiere: "RtnError : Exception occured"
				log.log(Level.WARNING, "CopyMiscUpdatesFromCustID " + int_CustomerID, e);
				doc.pbl_bln_RollbackTransaction();
				throw new AdempiereException("Unable to load data: " + e);
			}
			if (ok)
				ok = doc.pbl_bln_CommitTransaction();
			else
				doc.pbl_bln_RollbackTransaction();
			if (!ok)
				throw new AdempiereException("Unable to load data");
			BillInstalmentWindow.open(WINDOW_MISC_UPDATES, T_DETAIL, "CU_NAMECONTACTS_DETAIL_ID", doc.m_int_recID);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	/**
	 * was pbl_bln_CopyMiscUpdatesFromCustID (jar line 718): new CU_NAMECONTACTS_DETAIL id, customer details + meters, execution date,
	 * customer type attributes, connection info, other charges (+ details), capital cost, bank guarantee (copied from
	 * TBL_MD_BANKGURANTEE when the customer has one), approval, buttons and (cable operator) header / detail rows.
	 */
	public boolean pbl_bln_CopyMiscUpdatesFromCustID(int p_int_CustID) {
		String str_CustomerQuery = "select tbl_md_customers.* , CASE WHEN NVL(CUST_ISAMR,0) = 0 THEN 'N' ELSE 'Y' END AS CUST_ISMAR_YN , "
				+ "CASE WHEN NVL(CUST_ISZRIC,0) IN (1,2) THEN 'Y' ELSE 'N' END CUST_ISZRIC_YN  from tbl_md_customers where cust_id=" + p_int_CustID;
		boolean bln_IsAdded = super.pbl_bln_addNewTable("tbl_md_customertypedetails",
				"select * from tbl_md_customertypedetails where CTD_CUST_ID_REF=" + p_int_CustID);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_addNewTable("tbl_md_customerothercharges",
					"select * from tbl_md_customerothercharges where COC_CUST_ID_REF=" + p_int_CustID);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_addNewTable("tbl_md_CustomerCableInfo", "select * from tbl_md_CustomerCableInfo where CCABI_CUST_ID_REF="
					+ p_int_CustID);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_addNewTable("tbl_md_CustomerCableDetails",
					"select * from tbl_md_CustomerCableDetails where CCABD_CUST_ID_REF=" + p_int_CustID);
		if (!bln_IsAdded) {
			log.warning("CopyMiscUpdatesFromCustID: could not add a table in the document");
			return false;
		}

		String str_PO = "", str_CustomerType = "", str_CONNECTIONTYPE = "", str_TARIFF = "", str_GSTNO = "", str_NTN = "";
		String str_GOVTDEPARTMENTCODE = "", str_STANDARDCLASSIFICATIONCODE = "", str_RURALURBAN = "", str_ELECTRICITYDUTY = "";
		String str_SEASONALCODE = "", str_INCOMETAXCODE = "", str_METERRENT = "", str_SERVICERENT = "", str_TRANSFORMERCODE = "";
		String str_SUPPLYPOINTS = "", str_NOOFTVSETS = "", str_NOOFACS = "", str_STRNO = "", str_APPNO = "";
		String str_GST_CODE = "", str_ETAX_CODE = "", str_FTAX_CODE = "", str_STAX_CODE = "", str_ITS_CODE = "";
		String str_RETAILERSALESTAX = "", str_ADDITIONALSALESTAX = "", str_ADVANCEINCOMETAX = "", str_CUST_ZRIC_CODE = "", str_CUST_ISAMR = "";
		int int_ISETEXEMPTED = 0;
		String str_TOTALOTHERCHARGES = "";
		PreparedStatement ps = null;
		ResultSet rst_RS = null;
		try {
			ps = DB.prepareStatement(str_CustomerQuery, null);
			rst_RS = ps.executeQuery();
			if (rst_RS.next()) {
				rst_RS.getDate("CUST_DATEOFCONNECTION").toString(); // Compiere: an empty connection date fails the copy
				str_PO = rst_RS.getString("CUST_PRESENTOCCUPANT");
				str_CustomerType = rst_RS.getString("CUST_CTA_ID_REF");
				str_CONNECTIONTYPE = rst_RS.getString("CUST_CONNECTIONTYPE");
				str_TARIFF = rst_RS.getString("CUST_TRF_ID_REF");
				str_GSTNO = rst_RS.getString("CUST_GST");
				str_NTN = rst_RS.getString("CUST_NTN");
				str_GOVTDEPARTMENTCODE = rst_RS.getString("CUST_GDC_ID_REF");
				str_STANDARDCLASSIFICATIONCODE = rst_RS.getString("CUST_SCC_ID_REF");
				str_RURALURBAN = rst_RS.getString("CUST_RURALURBAN");
				str_ELECTRICITYDUTY = rst_RS.getString("CUST_ELECTRICITYDUTY");
				str_SEASONALCODE = rst_RS.getString("CUST_SEASONALCODE");
				str_METERRENT = rst_RS.getString("CUST_METERRENT");
				str_SERVICERENT = rst_RS.getString("CUST_SERVICERENT");
				str_TRANSFORMERCODE = rst_RS.getString("CUST_DT_ID_REF");
				str_SUPPLYPOINTS = rst_RS.getString("CUST_SUPPLYPOINTS");
				str_NOOFTVSETS = rst_RS.getString("CUST_NOOFTVSETS");
				str_NOOFACS = rst_RS.getString("CUST_NOOFACS");
				str_TOTALOTHERCHARGES = rst_RS.getString("CUST_TOTALOTHERCHARGES");
				str_GST_CODE = rst_RS.getString("CUST_GST_CODE");
				str_ETAX_CODE = rst_RS.getString("CUST_ETAX_CODE");
				str_FTAX_CODE = rst_RS.getString("CUST_FTAX_CODE");
				str_STAX_CODE = rst_RS.getString("CUST_STAX_CODE");
				str_ITS_CODE = rst_RS.getString("CUST_ITS_CODE");
				str_INCOMETAXCODE = rst_RS.getString("CUST_INCOMETAXCODE");
				str_RETAILERSALESTAX = rst_RS.getString("CUST_RSTAX_CODE");
				str_ADDITIONALSALESTAX = rst_RS.getString("CUST_ASTAX_CODE");
				str_ADVANCEINCOMETAX = rst_RS.getString("CUST_ATAX_CODE");
				str_STRNO = rst_RS.getString("CUST_STRN_NO");
				int_ISETEXEMPTED = rst_RS.getInt("CUST_IS_ETAX_EXMT");
				str_APPNO = "" + rst_RS.getString("CUST_APPLICATIONNO").charAt(0);
				str_CUST_ZRIC_CODE = rst_RS.getString("CUST_ISZRIC_YN");
				str_CUST_ISAMR = rst_RS.getString("CUST_ISAMR"); // kept as in Compiere: the raw value, not CUST_ISMAR_YN
				if (str_FTAX_CODE == null)
					str_FTAX_CODE = "0";
				if (str_ETAX_CODE == null)
					str_ETAX_CODE = "0";
				if (str_GST_CODE == null)
					str_GST_CODE = "0";
				if (str_ITS_CODE == null)
					str_ITS_CODE = "0";
				if (str_STAX_CODE == null)
					str_STAX_CODE = "0";
				if (str_RETAILERSALESTAX == null)
					str_RETAILERSALESTAX = "0";
				if (str_ADDITIONALSALESTAX == null)
					str_ADDITIONALSALESTAX = "0";
				if (str_ADVANCEINCOMETAX == null)
					str_ADVANCEINCOMETAX = "0";
			} else {
				log.warning("No customer row: " + str_CustomerQuery);
			}
		} catch (Exception p_obj_ex) {
			log.log(Level.WARNING, "CopyMiscUpdatesFromCustID " + p_int_CustID, p_obj_ex);
			return false;
		} finally {
			DB.close(rst_RS, ps);
		}

		int int_tariff = 0;
		int int_SCC = 0;
		String Query = "SELECT TRF_CODE,SCC_CODE FROM TBL_MD_CUSTOMERS inner join TBL_MD_TARIFFS on TRF_ID = CUST_TRF_ID_REF "
				+ "inner join TBL_MD_STANDARDCLASSCODES on SCC_ID = CUST_SCC_ID_REF  WHERE CUST_ID = " + p_int_CustID;
		try {
			ps = DB.prepareStatement(Query, null);
			rst_RS = ps.executeQuery();
			if (rst_RS.next()) {
				int_tariff = rst_RS.getInt("TRF_CODE");
				int_SCC = rst_RS.getInt("SCC_CODE");
			}
		} catch (Exception e) {
			log.log(Level.WARNING, Query, e);
			return false;
		} finally {
			DB.close(rst_RS, ps);
		}
		boolean isCableOperator = (int_tariff == 4 || int_tariff == 5 || int_tariff == 6) && int_SCC == 3207;

		int cableOperatorType = 0, fixture = 0, noOfPoles = 0, quantity = 0;
		if (super.pbl_bln_isNextRowAvailable("tbl_md_CustomerCableInfo")) {
			cableOperatorType = Integer.parseInt(g("tbl_md_CustomerCableInfo", "CCABI_CABOPTYP_ID_REF"));
			noOfPoles = Integer.parseInt(g("tbl_md_CustomerCableInfo", "CCABI_NUMBEROFPOLES"));
		}
		if (super.pbl_bln_isNextRowAvailable("tbl_md_CustomerCableDetails")) {
			fixture = Integer.parseInt(g("tbl_md_CustomerCableDetails", "CCABD_CABFIXR_ID_REF"));
			quantity = Integer.parseInt(g("tbl_md_CustomerCableDetails", "CCABD_FIXTUREQTY"));
		}
		String cableOperator = (cableOperatorType == 0 && !isCableOperator) ? "N" : "Y";

		int int_NAME_CONTACTS_DETAIL_ID = m_int_recID = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!pbl_bln_DelFromMiscUpdates(int_NAME_CONTACTS_DETAIL_ID))
			return false;
		ArrayList<String> al_CustDetails;
		try {
			al_CustDetails = Cp52CustomerDetails.loadCustomerDetails(p_int_CustID, int_NAME_CONTACTS_DETAIL_ID);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + p_int_CustID, e);
			return false;
		}
		// (showHistory: empty in Compiere, see class comment)

		int int_CU_MISC_EXECDATE_ID = CsSequence.nextId(SEQ_EXECDATE);
		String str_InsertQuery2 = "insert into CU_MISC_EXECDATE(CU_NAMECONTACTS_DETAIL_ID,CU_MISC_EXECDATE_ID,EXECUTIONDATE,PRESENTOCCUPANT,"
				+ "CUSTOMERTYPE,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + ","
				+ int_CU_MISC_EXECDATE_ID + "," + "sysdate," + q(str_PO) + "," + q(str_CustomerType) + "," + "0,0,'Y',sysdate,sysdate,0,0)";

		ArrayList<String> al_CTD_Quries = new ArrayList<>();
		// kept as in Compiere: one sequence value, then +1 per row
		int cus_attributes_id = CsSequence.nextId(SEQ_ATTRIBUTES);
		while (super.pbl_bln_isNextRowAvailable("tbl_md_customertypedetails"))
			al_CTD_Quries.add("insert into cu_misc_cus_attributes(CU_NAMECONTACTS_DETAIL_ID,CU_MISC_CUS_ATTRIBUTES_ID,CUSTOMERTYPE,ATTRIBUTE,VALUE,"
					+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + ","
					+ cus_attributes_id++ + "," + q(str_CustomerType) + "," + q(g("tbl_md_customertypedetails", "CTD_CAV_CTA_ID_REF")) + ","
					+ q(g("tbl_md_customertypedetails", "CTD_CAV_ID_REF")) + "," + "0,0,'Y',sysdate,sysdate,0,0)");

		int int_CU_CONNECTIONINFO_ID = CsSequence.nextId(SEQ_CONNECTIONINFO);
		String str_ISETEXEMPTED = int_ISETEXEMPTED != 0 ? "Y" : "N";
		String str_InsertQuery3 = "insert into CU_CONNECTIONINFO(CU_NAMECONTACTS_DETAIL_ID,CU_CONNECTIONINFO_ID,CONNECTIONTYPE,TARIFF,GSTNO,NTN,"
				+ "APPNO,ISGSTEXEMPTED,STRNO,GOVTDEPARTMENTCODE,STANDARDCLASSIFICATIONCODE,RURALURBAN,ELECTRICITYDUTY,SEASONALCODE,INCOMETAXCODE,"
				+ "METERRENT,SERVICERENT,TRANSFORMERCODE,SUPPLYPOINTS,NOOFTVSETS,NOOFACS,CABLEOPERATOR,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,"
				+ "UPDATED,CREATEDBY,UPDATEDBY , GST_CODE , ETAX_CODE , FTAX_CODE , STAX_CODE ,ITS_CODE , RETAILERSALESTAX , ADDITIONALSALESTAX , "
				+ "ADVANCEINCOMETAX , CUST_ISZRIC_CODE , ISAMR ) values(" + int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_CONNECTIONINFO_ID + ","
				+ q(str_CONNECTIONTYPE) + "," + q(str_TARIFF) + "," + q(str_GSTNO) + "," + q(str_NTN) + "," + q(str_APPNO) + ","
				+ q(str_ISETEXEMPTED) + "," + q(str_STRNO) + "," + q(str_GOVTDEPARTMENTCODE) + "," + q(str_STANDARDCLASSIFICATIONCODE) + ","
				+ q(str_RURALURBAN) + "," + q(str_ELECTRICITYDUTY) + "," + q(str_SEASONALCODE) + "," + q(str_INCOMETAXCODE) + ","
				+ q(str_METERRENT) + "," + q(str_SERVICERENT) + "," + q(str_TRANSFORMERCODE) + "," + q(str_SUPPLYPOINTS) + "," + q(str_NOOFTVSETS)
				+ "," + q(str_NOOFACS) + ",'" + cableOperator + "'," + "0,0,'Y',sysdate,sysdate,0,0 ," + q(str_GST_CODE) + "," + q(str_ETAX_CODE)
				+ "," + q(str_FTAX_CODE) + "," + q(str_STAX_CODE) + "," + q(str_ITS_CODE) + "  , " + q(str_RETAILERSALESTAX) + ","
				+ q(str_ADDITIONALSALESTAX) + "," + q(str_ADVANCEINCOMETAX) + ", " + q(str_CUST_ZRIC_CODE) + "," + q(str_CUST_ISAMR) + " " + ")";

		int int_CU_OTHERCHARGES_ID = CsSequence.nextId(SEQ_OTHERCHARGES);
		String str_OC = "'N'";
		try {
			if (Integer.parseInt(str_TOTALOTHERCHARGES) > 0)
				str_OC = "'Y'";
		} catch (Exception p_obj_ex) {
			log.fine("TotalOtherCharges: " + p_obj_ex);
		}
		// kept as in Compiere: TOTALOTHERCHARGES unquoted (null gives NULL; an empty value would be an SQL error)
		String str_InsertQuery4 = "insert into CU_OTHERCHARGES(CU_NAMECONTACTS_DETAIL_ID,CU_OTHERCHARGES_ID,OTHERCHARGES,TOTALOTHERCHARGES,AD_CLIENT_ID,"
				+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_OTHERCHARGES_ID + ","
				+ str_OC + "," + str_TOTALOTHERCHARGES + "," + "0,0,'Y',sysdate,sysdate,0,0)";
		ArrayList<String> al_OCD_Queries = new ArrayList<>();
		ArrayList<String> al_OC_IDs = new ArrayList<>();
		// kept as in Compiere: one sequence value, then +1 per row
		int int_CU_OCD_ID = CsSequence.nextId(SEQ_OTHERCHARGES_DETAIL);
		while (super.pbl_bln_isNextRowAvailable("tbl_md_customerothercharges")) {
			al_OC_IDs.add(g("tbl_md_customerothercharges", "COC_OC_ID_REF"));
			al_OCD_Queries.add("insert into cu_othercharges_detail(CU_NAMECONTACTS_DETAIL_ID,CU_OTHERCHARGES_DETAIL_ID,AMOUNT,TITLE,AD_CLIENT_ID,"
					+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_OCD_ID++ + ","
					+ q(g("tbl_md_customerothercharges", "COC_OTHERCHARGESAMOUNT")) + "," + q(g("tbl_md_customerothercharges", "COC_OC_ID_REF")) + ","
					+ "0,0,'Y',sysdate,sysdate,0,0)");
		}
		// kept as in Compiere: tbl_md_othercharge does not exist in LESCO (TBL_MD_OTHERCHARGES does), so this step is skipped there
		if (super.pbl_bln_addNewTable("OtherCharges", "select OC_ID from tbl_md_othercharge")) {
			while (super.pbl_bln_isNextRowAvailable("OtherCharges")) {
				String str_OC_ID = g("OtherCharges", "OC_ID");
				boolean bln_IsMatched = false;
				for (String id : al_OC_IDs) {
					if (str_OC_ID.equals(String.valueOf(id)))
						bln_IsMatched = true;
				}
				if (!bln_IsMatched)
					al_OCD_Queries.add("Insert Into cu_othercharges_detail(CU_NAMECONTACTS_DETAIL_ID,CU_OTHERCHARGES_DETAIL_ID,AMOUNT,TITLE,"
							+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + ","
							+ int_CU_OCD_ID++ + "," + "0," + str_OC_ID + "," + "0,0,'Y',sysdate,sysdate,0,0)");
			}
		}

		int int_CU_CAPITALCOST_ID = CsSequence.nextId(SEQ_CAPITALCOST);
		String str_InsertQuery5 = "Insert into CU_CAPITALCOST (CU_NAMECONTACTS_DETAIL_ID,CU_CAPITALCOST_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,"
				+ "UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_CAPITALCOST_ID + "," + "0,0,'Y',sysdate,sysdate,0,0)";
		int int_CU_BG_ID = CsSequence.nextId(SEQ_BG);
		String str_BGQuery = "Insert into CU_BG (CU_BG_ID,CU_NAMECONTACTS_DETAIL_ID,APPNO,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,"
				+ "UPDATEDBY) values(" + int_CU_BG_ID + "," + int_NAME_CONTACTS_DETAIL_ID + ",'" + str_APPNO + "'," + "0,0,'Y',sysdate,sysdate,0,0)";
		super.prt_vid_setQuery(" select count(*) from TBL_MD_BANKGURANTEE where MBG_CUST_ID_REF = " + p_int_CustID + " ");
		int int_bg_count = Integer.parseInt(super.pbl_bln_executeQuery(1));
		if (int_bg_count > 0)
			str_BGQuery = "  INSERT INTO CU_BG ( \n   BANK_NAME, \n   AMOUNT, \n   START_DATE, \n   EXPIRY_DATE, \n    BG_EXIST , \n"
					+ "   CU_NAMECONTACTS_DETAIL_ID, \n   CU_BG_ID, \n   APPNO , \n   BG_INVOLVED, \n"
					+ "   AD_CLIENT_ID, AD_ORG_ID,ISACTIVE,CREATED, UPDATED, CREATEDBY,UPDATEDBY  )  \n  SELECT \n  MBG_BANK_NAME, \n   MBG_AMOUNT, \n"
					+ "   MBG_START_DATE, \n   MBG_EXPIRY_DATE,    \n   MBG_ID  , \n" + int_NAME_CONTACTS_DETAIL_ID + "," + "   IND_CU_BG_ID.NEXTVAL  , \n"
					+ " '" + str_APPNO + "'," + "   'Y' , \n" + "   0,0,'Y',sysdate,sysdate,0,0 \n" + "  FROM \n"
					+ "   TBL_MD_BANKGURANTEE where MBG_cust_id_Ref = " + p_int_CustID + "  ";

		int int_CU_NAMECONTACTS_APPROVAL_ID = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_APPROVAL);
		String str_InsertQuery6 = "Insert into CU_NAMECONTACTS_APPROVAL (CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_APPROVAL_ID,AD_CLIENT_ID,AD_ORG_ID,"
				+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_NAMECONTACTS_APPROVAL_ID + ","
				+ "0,0,'Y',sysdate,sysdate,0,0)";
		int int_CU_MISC_BUTTONS_ID = CsSequence.nextId(SEQ_BUTTONS);
		String str_InsertQuery7 = "Insert into CU_MISC_BUTTONS (CU_NAMECONTACTS_DETAIL_ID,CU_MISC_BUTTONS_ID,DOCID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,"
				+ "CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_MISC_BUTTONS_ID + ","
				+ "0,0,0,'Y',sysdate,sysdate,0,0)";
		int int_CABLE_OPERATER_HEADER_ID = CsSequence.nextId(SEQ_CABLE_HEADER);
		int int_CABLE_OPERATER_DETAIL_ID = CsSequence.nextId(SEQ_CABLE_DETAIL);
		String str_InsertQuery8 = "";
		String str_InsertQuery9 = "";
		if (cableOperator.equals("Y")) {
			str_InsertQuery8 = "Insert into CABLE_OPERATOR_HEADER_MISC (CU_NAMECONTACTS_DETAIL_ID,CABLE_OPERATER_HEADER_ID,CABLEOPERATORTYPE,NOOFPOLES,"
					+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + ","
					+ int_CABLE_OPERATER_HEADER_ID + "," + cableOperatorType + "," + noOfPoles + "," + "0,0,'Y',sysdate,sysdate,0,0)";
			str_InsertQuery9 = "Insert into CABLE_OPERATOR_DETAIL_MISC (CU_NAMECONTACTS_DETAIL_ID,CABLE_OPERATER_DETAIL_ID,FIXTURES,QUALITY,"
					+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + ","
					+ int_CABLE_OPERATER_DETAIL_ID + "," + fixture + "," + quantity + "," + "0,0,'Y',sysdate,sysdate,0,0)";
		}

		// Compiere order: (history: empty), customer details, execution date, connection info, other charges, capital cost, bank
		// guarantee, approval, buttons, [cable header, detail], customer type attributes, other charges details
		boolean bln_IsInserted = true;
		ArrayList<String> all = new ArrayList<>();
		if (al_CustDetails != null)
			all.addAll(al_CustDetails);
		all.add(str_InsertQuery2);
		all.add(str_InsertQuery3);
		all.add(str_InsertQuery4);
		all.add(str_InsertQuery5);
		all.add(str_BGQuery);
		all.add(str_InsertQuery6);
		all.add(str_InsertQuery7);
		if (cableOperator.equals("Y")) {
			all.add(str_InsertQuery8);
			all.add(str_InsertQuery9);
		}
		all.addAll(al_CTD_Quries);
		all.addAll(al_OCD_Queries);
		for (String s : all) {
			if (bln_IsInserted)
				bln_IsInserted = super.pbl_bln_AddToTransaction(s);
		}
		return bln_IsInserted;
	}

	/**
	 * was pbl_bln_DelFromMiscUpdates (window rows, after Submit / Approve / Reject / Allow Edit and before a copy). Kept as in Compiere:
	 * CABLE_OPERATOR_HEADER_MISC / CABLE_OPERATOR_DETAIL_MISC rows are not deleted.
	 */
	public boolean pbl_bln_DelFromMiscUpdates(int p_int_MiscUpdates_id) {
		String[] tables = { "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history", "cu_misc_execdate",
				"cu_misc_cus_attributes", "cu_connectioninfo", "cu_othercharges", "cu_othercharges_detail", "cu_capitalcost",
				"cu_namecontacts_approval", "cu_misc_buttons", "cu_bg" };
		boolean bln_IsDeleted = true;
		for (String t : tables) {
			if (bln_IsDeleted)
				bln_IsDeleted = super.pbl_bln_AddToTransaction("delete from " + t + " where cu_namecontacts_detail_id=" + p_int_MiscUpdates_id);
		}
		return bln_IsDeleted;
	}

	// ---------------------------------------------------------------- Approve

	/**
	 * was pbl_bln_ApproveMiscUpdates(docId) (jar line 1163): master data of the customer from the current version of the document
	 * (TBL_MD_CUSTOMERS, customer type details, other charges, installments, bank guarantee, cable info), document Approved and posted.
	 * Used by the window button 1000319 and by the Customer Updates Queue (document type 13). The caller owns the transaction.
	 */
	public boolean pbl_bln_ApproveMiscUpdates(int p_int_Doc_ID) {
		try {
			return approve(p_int_Doc_ID);
		} catch (RuntimeException e) { // Compiere: uncaught, the process failed and nothing was committed
			log.log(Level.WARNING, "ApproveMiscUpdates " + p_int_Doc_ID, e);
			AproveError = "Approve of Miscellaneous Updates document " + p_int_Doc_ID + " failed: " + e;
			return false;
		}
	}

	private boolean approve(int p_int_Doc_ID) {
		if (p_int_Doc_ID == 0)
			return false; // Document ID is ZERO (Invalid)
		if (BillInstalmentApprove.isLocked(p_int_Doc_ID)) {
			AproveError = "The transaction(s) cannot be approved at this time because Billing and Updation is under process for customer(s) "
					+ "involved in the transaction(s). Please try after some time.";
			return false;
		}
		int int_Approved_Status_ID = 10;
		int int_Approve_Action_ID = 10;
		int int_ou_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", p_int_Doc_ID);
		int v = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);
		super.pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + p_int_Doc_ID + " AND ucust_version=" + v);
		super.pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + p_int_Doc_ID + " AND upi_version=" + v);
		super.pbl_bln_addNewTable("tbl_connectioninfo", "select TBL_CONNECTIONINFO.*,to_char(UCI_STRN_NO) UCI_STRN_NO_STR from tbl_connectioninfo "
				+ "where uci_doc_id_ref=" + p_int_Doc_ID + " AND uci_version=" + v);
		super.pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where umi_doc_id_ref=" + p_int_Doc_ID + " AND umi_version=" + v);
		super.pbl_bln_addNewTable("tbl_miscinfo_old", "select * from tbl_miscinfo where umi_doc_id_ref=" + p_int_Doc_ID + " AND umi_version=0");
		super.pbl_bln_addNewTable("tbl_customertypedetail", "select * from tbl_customertypedetail where uctd_doc_id_ref=" + p_int_Doc_ID
				+ " AND uctd_version=" + v);
		super.pbl_bln_addNewTable("tbl_otherchargesdetails", "select * from tbl_otherchargesdetails where ucocd_doc_id_ref=" + p_int_Doc_ID
				+ " AND ucocd_version=" + v);
		super.pbl_bln_addNewTable("tbl_cableInfo", "select * from tbl_cableInfo where UCABI_DOC_ID_REF=" + p_int_Doc_ID + " AND UCABI_VERSION=" + v);
		super.pbl_bln_addNewTable("tbl_cabledetail", "select * from tbl_cabledetail where UCABD_DOC_ID_REF=" + p_int_Doc_ID);
		super.pbl_bln_addNewTable("tbl_capitalcost", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_Doc_ID
				+ " and UBI_INSTALLMENTTYPE=12 and UBI_VERSION=" + v);
		super.pbl_bln_addNewTable("tbl_security", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_Doc_ID
				+ " and UBI_INSTALLMENTTYPE=13 and UBI_VERSION=" + v);
		boolean bln_IsAdded = super.pbl_bln_addNewTable("tbl_bankgurantee", "select * from TBL_BANKGURANTEE where BG_DOC_ID_REF=" + p_int_Doc_ID
				+ " and BG_VERSION=" + v);
		if (!bln_IsAdded)
			return false; // One of Form_DB Tables is Not Added in Document
		bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_customer");
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_personalinfo");
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_connectioninfo");
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_miscinfo");
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_isNextRowAvailable("tbl_miscinfo_old");
		if (!bln_IsAdded)
			return false; // Records Not Available for given Document in Form level DB
		String str_Cust_ID = g("tbl_customer", "ucust_id");
		if (!super.pbl_bln_addNewTable("tbl_md_bankgurantee", "select * from TBL_MD_BANKGURANTEE where MBG_CUST_ID_REF=" + str_Cust_ID))
			return false;
		if (!super.pbl_bln_addNewTable("tbl_md_customers", "select * from TBL_MD_CUSTOMERS where CUST_ID=" + str_Cust_ID))
			return false;

		int int_isetexempted = 0;
		String str_isgstexempt = g("tbl_connectioninfo", "UCI_IS_ETAX_EXMT");
		if (str_isgstexempt != null && str_isgstexempt.equals("1"))
			int_isetexempted = 1;
		String str_ApproveQuery1 = "update tbl_md_customers set CUST_GST=" + q(nvl(g("tbl_personalinfo", "upi_gst"), "0")) + "," + "CUST_NTN="
				+ q(nvl(g("tbl_personalinfo", "upi_ntn"), "0")) + "," + "CUST_IS_ETAX_EXMT=" + int_isetexempted + "," + "CUST_STRN_NO="
				+ q(nvl(g("tbl_connectioninfo", "UCI_STRN_NO_STR"), "")) + "," + "CUST_F_ID_REF=" + q(g("tbl_connectioninfo", "uci_f_id_ref")) + ","
				+ "CUST_DT_ID_REF=" + q(g("tbl_connectioninfo", "uci_dt_id_ref")) + "," + "CUST_SUPPLYPOINTS="
				+ q(nvl(g("tbl_connectioninfo", "uci_supplypoints"), "0")) + "," + "CUST_SEASONALCODE=" + q(g("tbl_connectioninfo", "uci_seasonalcode_ref"))
				+ "," + "CUST_INCOMETAXCODE=" + q(g("tbl_connectioninfo", "uci_incometaxcode_ref")) + "," + "CUST_ELECTRICITYDUTY="
				+ q(g("tbl_connectioninfo", "uci_electricityduty")) + "," + "CUST_APPLICATIONNO=" + q(g("tbl_connectioninfo", "uci_appno"))
				+ "||substr(CUST_APPLICATIONNO,2)," + "CUST_SCC_ID_REF=" + q(nvl(g("tbl_miscinfo", "umi_scc_id_ref"), "0")) + "," + "CUST_GDC_ID_REF="
				+ q(nvl(g("tbl_miscinfo", "umi_gdc_id_ref"), "0")) + "," + "CUST_NOOFTVSETS=" + q(nvl(g("tbl_miscinfo", "umi_nooftvsets"), "0")) + ","
				+ "CUST_NOOFACS=" + q(nvl(g("tbl_miscinfo", "umi_noofacs"), "0")) + "," + "CUST_RURALURBAN=" + q(g("tbl_customer", "ucust_ruralurban"))
				+ "," + "CUST_METERRENT=" + q(g("tbl_miscinfo", "umi_meterrent")) + "," + "CUST_SERVICERENT=" + q(g("tbl_miscinfo", "umi_servicerent"))
				+ "," + "CUST_TOTALOTHERCHARGES=" + q(g("tbl_miscinfo", "umi_totalothercharges")) + "," + "CUST_GST_CODE="
				+ q(g("tbl_connectioninfo", "UCI_GST_CODE")) + "," + "CUST_ETAX_CODE=" + q(g("tbl_connectioninfo", "UCI_ETAX_CODE")) + ","
				+ "CUST_FTAX_CODE=" + q(g("tbl_connectioninfo", "UCI_FTAX_CODE")) + "," + "CUST_ITS_CODE=" + q(g("tbl_connectioninfo", "UCI_ITS_CODE"))
				+ "," + "CUST_STAX_CODE=" + q(g("tbl_connectioninfo", "UCI_STAX_CODE")) + "," + "CUST_RSTAX_CODE="
				+ q(g("tbl_connectioninfo", "UCI_RSTAX_CODE")) + "," + "CUST_ASTAX_CODE=" + q(g("tbl_connectioninfo", "UCI_ASTAX_CODE")) + ","
				+ "CUST_ATAX_CODE=" + q(g("tbl_connectioninfo", "UCI_ATAX_CODE")) + "," + "CUST_ISAMR = " + q(g("tbl_connectioninfo", "UCI_ISAMR"))
				+ "," + "CUST_ISZRIC  = " + q(g("tbl_connectioninfo", "UCI_ZRIC_CODE")) + "," + "CUST_TOTALCAPITALCOST="
				+ q(g("tbl_miscinfo", "umi_totalcapitalcost")) + " WHERE CUST_ID=" + str_Cust_ID;

		ArrayList<String> al_CTD_Quries = new ArrayList<>();
		al_CTD_Quries.add("delete from tbl_md_customertypedetails where CTD_CUST_ID_REF=" + str_Cust_ID);
		while (super.pbl_bln_isNextRowAvailable("tbl_customertypedetail"))
			al_CTD_Quries.add("insert into tbl_md_customertypedetails(CTD_CUST_ID_REF,CTD_CTA_ID_Ref,CTD_CAV_CTA_ID_Ref,CTD_CAV_ID_Ref) values("
					+ str_Cust_ID + "," + g("tbl_miscinfo", "umi_cta_id_ref") + "," + g("tbl_customertypedetail", "uctd_cta_id_ref") + ","
					+ g("tbl_customertypedetail", "uctd_cav_id_ref") + ")");

		boolean bln_IsSelectedCO = false;
		if (super.pbl_bln_isNextRowAvailable("tbl_cableInfo")) {
			try {
				if (Integer.parseInt(g("tbl_cableInfo", "UCABI_NUMBEROFPOLES")) >= 0)
					bln_IsSelectedCO = true;
			} catch (Exception exp) {
				log.log(Level.FINE, "UCABI_NUMBEROFPOLES", exp);
			}
		}
		String str_cab_Query = "";
		String str_cab_Query_del = "";
		ArrayList<String> al_cab_Quries = new ArrayList<>();
		if (bln_IsSelectedCO) {
			str_cab_Query_del = "DELETE FROM TBL_MD_CUSTOMERCABLEINFO WHERE CCABI_CUST_ID_REF =" + str_Cust_ID + " ";
			str_cab_Query = "insert into TBL_MD_CUSTOMERCABLEINFO(CCABI_CUST_ID_REF,CCABI_CABOPTYP_ID_REF,CCABI_NUMBEROFPOLES,CCABI_POLERENT,"
					+ "CCABI_GRANDTOTALFIXTURES) values(" + str_Cust_ID + "," + g("tbl_cableInfo", "UCABI_CABOPTYP_ID_REF") + ","
					+ g("tbl_cableInfo", "UCABI_NUMBEROFPOLES") + "," + g("tbl_cableInfo", "UCABI_POLERENT") + ","
					+ g("tbl_cableInfo", "UCABI_GRANDTOTALFIXTURES") + ")";
			if (super.pbl_bln_isNextRowAvailable("tbl_cabledetail")) {
				al_cab_Quries.add("DELETE FROM TBL_MD_CUSTOMERCABLEDETAILS WHERE CCABD_CUST_ID_REF = " + str_Cust_ID);
				al_cab_Quries.add(cableDetail(str_Cust_ID));
			}
			while (super.pbl_bln_isNextRowAvailable("tbl_cabledetail"))
				al_cab_Quries.add(cableDetail(str_Cust_ID));
		}

		ArrayList<String> al_OC_Quries = new ArrayList<>();
		boolean bln_IsOtherCharges = false;
		try {
			int int_TOC = Integer.parseInt(g("tbl_miscinfo", "umi_totalothercharges"));
			Integer.parseInt(g("tbl_miscinfo_old", "umi_totalothercharges")); // (bln_IsAlreadyOC: not used in Compiere)
			if (int_TOC > 0)
				bln_IsOtherCharges = true;
		} catch (Exception exp) {
			log.log(Level.FINE, "umi_totalothercharges", exp);
		}
		if (bln_IsOtherCharges) {
			al_OC_Quries.add("delete from tbl_md_customerothercharges where coc_cust_id_ref=" + str_Cust_ID);
			while (super.pbl_bln_isNextRowAvailable("tbl_otherchargesdetails"))
				al_OC_Quries.add("insert into tbl_md_customerothercharges(COC_CUST_ID_REF,COC_OTHERCHARGESAMOUNT,COC_OC_ID_REF) values(" + str_Cust_ID
						+ "," + q(g("tbl_otherchargesdetails", "UCOCD_OTHERCHARGESAMOUNT")) + "," + q(g("tbl_otherchargesdetails", "UCOCD_OC_ID_REF"))
						+ ")");
		} else {
			al_OC_Quries.add("delete from tbl_md_customerothercharges where COC_CUST_ID_REF=" + str_Cust_ID);
		}

		String str_customerInstallment = "";
		if (super.pbl_bln_isNextRowAvailable("tbl_capitalcost"))
			str_customerInstallment = "insert into tbl_md_customerinstallments(CI_CUST_ID_REF,CI_INSTALLMENTTYPE,CI_TOTALINSTALLMENTS,"
					+ "CI_REMAININGINSTALLMENTS,CI_INSTALLMENTMONTH) values(" + str_Cust_ID + "," + "12," + g("tbl_capitalcost", "UBI_NOOFINSTALLMENT")
					+ "," + g("tbl_capitalcost", "UBI_NOOFINSTALLMENT") + "," + "to_date('" + g("tbl_capitalcost", "UBI_PAYMENTDATE") + "','YYYY-MM-DD'))";
		String str_customerInstallment1 = "";
		String str_customerInstallment_md = "";
		if (super.pbl_bln_isNextRowAvailable("tbl_security")) {
			String n = g("tbl_security", "UBI_NOOFINSTALLMENT"), a = g("tbl_security", "UBI_AMOUNTPERINSTALLMENTS");
			str_customerInstallment1 = "insert into tbl_md_customerinstallments(CI_CUST_ID_REF,CI_INSTALLMENTTYPE,CI_TOTALINSTALLMENTS,"
					+ "CI_REMAININGINSTALLMENTS,CI_INSTALLMENTMONTH,CI_INSTALLMENT_TOT_AMT,CI_INSTALLMENT_REM_AMT,CI_INSTALLMENT_BAL_AMT) values("
					+ str_Cust_ID + "," + "13," + n + "," + n + "," + "to_date('" + g("tbl_security", "UBI_PAYMENTDATE") + "','YYYY-MM-DD')," + "(" + n
					+ ") * (" + a + ")," + "(" + n + ") * (" + a + ")," + "0)";
			str_customerInstallment_md = "update tbl_md_customers set cust_totalsecurity= (" + n + ") * (" + a + ") where cust_id=" + str_Cust_ID;
		}

		ArrayList<String> al_BG_Quries = new ArrayList<>();
		boolean bol_bg_flag = false;
		while (super.pbl_bln_isNextRowAvailable("tbl_bankgurantee")) {
			bol_bg_flag = true;
			int int_bg_status = Integer.parseInt(g("tbl_bankgurantee", "BG_STATUS"));
			String bg_Id = g("tbl_bankgurantee", "BG_ID");
			String start = g("tbl_bankgurantee", "BG_START_DATE"), expiry = g("tbl_bankgurantee", "BG_EXPIRY_DATE");
			// kept as in Compiere: a numeric BG_ID is never null ("0"), so this update always runs (and the insert below never)
			if (int_bg_status == 1 && bg_Id != null || !bg_Id.equalsIgnoreCase("")) {
				// kept as in Compiere: no space before "and MBG_ID" (Oracle accepts it)
				al_BG_Quries.add("update TBL_MD_BANKGURANTEE set MBG_BANK_NAME = '" + g("tbl_bankgurantee", "BG_BANK_NAME") + "'," + "MBG_AMOUNT = "
						+ g("tbl_bankgurantee", "BG_AMOUNT") + "," + "MBG_START_DATE = " + " case when " + start
						+ " is null then null else to_date('" + start + "','YYYY-MM-DD') end," + "MBG_EXPIRY_DATE = " + " case when " + expiry
						+ " is null then null else to_date('" + expiry + "','YYYY-MM-DD') end," + "MBG_STATUS = " + "1," + "MBG_TIMESTAMP = "
						+ "sysdate " + "where MBG_CUST_ID_REF=" + str_Cust_ID + "and MBG_ID = " + bg_Id + "  ");
				al_BG_Quries.add("update tbl_md_customers set CUST_IS_BG=1  where CUST_IS_BG =0  and  cust_id=" + str_Cust_ID);
			}
			if (bg_Id == null || bg_Id.equalsIgnoreCase("")) {
				int int_MBG_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select MBG_ID_SEQ.NEXTVAL from dual");
				al_BG_Quries.add("insert into TBL_MD_BANKGURANTEE(MBG_ID,MBG_BANK_NAME,MBG_AMOUNT,MBG_START_DATE,MBG_EXPIRY_DATE,MBG_CUST_ID_REF,"
						+ "MBG_STATUS,MBG_TIMESTAMP) values(" + int_MBG_ID + ",'" + g("tbl_bankgurantee", "BG_BANK_NAME") + "',"
						+ g("tbl_bankgurantee", "BG_AMOUNT") + "," + " case when " + start + " is null then null else to_date('" + start
						+ "','YYYY-MM-DD') end," + " case when " + expiry + " is null then null else to_date('" + expiry + "','YYYY-MM-DD') end,"
						+ str_Cust_ID + " ," + "1," + "sysdate" + ")");
				al_BG_Quries.add("update tbl_md_customers set CUST_IS_BG=1  where CUST_IS_BG =0 and cust_id=" + str_Cust_ID);
			}
			if (int_bg_status == 0) {
				al_BG_Quries.add("update TBL_MD_BANKGURANTEE set MBG_STATUS = 0,MBG_TIMESTAMP = sysdate where MBG_CUST_ID_REF=" + str_Cust_ID);
				al_BG_Quries.add("update tbl_md_customers set CUST_IS_BG = 0 where cust_id=" + str_Cust_ID);
			}
		}

		String str_ApproveQuery2 = "Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + int_Approved_Status_ID + "," + "doc_usr_id_ref= " + m_int_UserID
				+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_ISPOSTED=1" + " WHERE DOC_ID=" + p_int_Doc_ID;
		String str_ApproveQuery3 = "insert into TBL_DOC_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,"
				+ "DOCH_REMARKS,DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + "," + "sysdate," + m_int_UserID + "," + int_ou_id + ","
				+ v + "," + "'Misc Updates Approved'," + int_Approved_Status_ID + "," + int_Approve_Action_ID + ")";

		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_ApproveQuery1);
		for (String s : al_CTD_Quries) {
			if (bln_IsAdded)
				bln_IsAdded = super.pbl_bln_AddToTransaction(s);
		}
		for (String s : al_OC_Quries) {
			if (bln_IsAdded)
				bln_IsAdded = super.pbl_bln_AddToTransaction(s);
		}
		if (bln_IsAdded && !str_customerInstallment.equals(""))
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_customerInstallment);
		if (bln_IsAdded && !str_customerInstallment1.equals(""))
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_customerInstallment1);
		if (bln_IsAdded && !str_customerInstallment_md.equals(""))
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_customerInstallment_md);
		if (bol_bg_flag) {
			for (String s : al_BG_Quries) {
				if (bln_IsAdded)
					bln_IsAdded = super.pbl_bln_AddToTransaction(s);
			}
		}
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_ApproveQuery2);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_ApproveQuery3);
		if (bln_IsSelectedCO) {
			if (bln_IsAdded)
				bln_IsAdded = super.pbl_bln_AddToTransaction(str_cab_Query_del);
			if (bln_IsAdded)
				bln_IsAdded = super.pbl_bln_AddToTransaction(str_cab_Query);
			if (al_cab_Quries.size() != 0) {
				// kept as in Compiere: the loop runs over the size of the other-charges list (an index past the end throws -> false)
				for (int i = 0; i <= al_OC_Quries.size(); ++i) {
					if (bln_IsAdded)
						bln_IsAdded = super.pbl_bln_AddToTransaction(al_cab_Quries.get(i));
				}
			}
		}
		return bln_IsAdded;
	}

	private String cableDetail(String custId) {
		return "insert into TBL_MD_CUSTOMERCABLEDETAILS(CCABD_CUST_ID_REF,CCABD_CABFIXR_ID_REF,CCABD_FIXTUREQTY,CCABD_TOTALFIXTURESAMOUNT) values("
				+ custId + "," + g("tbl_cabledetail", "UCABD_CABFIXR_ID_REF") + "," + g("tbl_cabledetail", "UCABD_FIXTUREQTY") + ","
				+ g("tbl_cabledetail", "UCABD_TOTALFIXTUREAMOUNT") + ")";
	}

	private static String nvl(String v, String def) {
		return v == null ? def : v;
	}

	/** was pvt_MakeQueryValue: null / blank -&gt; null, else quoted (iDempiere: ' doubled) */
	public static String q(String v) {
		return pbl_cls_NameContactsDocument.q(v);
	}
}
