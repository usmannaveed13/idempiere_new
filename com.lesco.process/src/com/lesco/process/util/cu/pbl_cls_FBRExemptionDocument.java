package com.lesco.process.util.cu;

import java.util.ArrayList;
import java.util.logging.Level;

import org.compiere.util.CLogger;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentApprove;
import com.lesco.process.util.CsSequence;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_FBRExemptionDocument</code> (E:\lesco, 783 lines), window 1001087 "FBR Tax
 * Exemption" (document type 164). Same SQL as Compiere; it extends the ported pbl_cls_Document, so values are read the same way
 * (pbl_str_getData) and all statements of one button run in one transaction.
 * <ul>
 * <li>pbl_bln_CopyToFBRFromWCustID (line 25): panel button 1002303, fills the window (customer details, FBR_PANEL_OLDINFO = the
 * customer's TBL_MD_FBR_TAXEXEMPTION rows, FBR_ADD_NEWTXT, FBR_PANEL_BUTTONS = one empty row or one row per master row,
 * FBR_SUBMIT_BUTTONS)</li>
 * <li>pbl_bln_InsertFBRExemption (line 267): Submit 1002305, fresh document or re-submit of a document with status Editing Allowed</li>
 * <li>pbl_bln_ApproveFBR_IT_Examption (line 544): Approve from the Customer Updates Queue: insert / update TBL_MD_FBR_TAXEXEMPTION of the
 * customer and tax component, Approved + posted</li>
 * <li>pbl_bln_DelFromFBRForm (line 243): delete the window rows</li>
 * </ul>
 * Record IDs as in Compiere: CU_NAMECONTACTS_DETAIL from CU_NAMECONTACTS_DETAIL_SEQ (Compiere DB.getNextID), the empty
 * FBR_PANEL_BUTTONS row from FBR_PANEL_BUTTONS_SEQ (Compiere DB.getNextID); the SQL itself uses the Oracle sequences
 * FBR_PANEL_OLDINFO_ID, FBR_ADD_NEWTXT_ID, FBR_PANEL_BUTTONS_ID and FBR_SUBMIT_BUTTONS_ID. Compiere also took ids for
 * FBR_PANEL_OLDINFO / FBR_PANEL_BUTTONS that it never used: those calls are left out.
 * <p>
 * Kept as in Compiere: a date that is empty in the window makes the TO_DATE('null', ...) of the Submit fail (the Submit is rolled back);
 * the master copy writes into LESCOPROD.FBR_PANEL_BUTTONS / from LESCOPROD.TBL_MD_FBR_TAXEXEMPTION (schema name in the SQL); the Submit
 * does not delete the window rows. Intended differences: text values are quoted with ' doubled and an empty text becomes NULL (Compiere
 * wrote 'null' as text for an empty bar code / registration no / letter no in some statements); the Approve uses the second (final)
 * update text of Compiere, the first one was overwritten and never run.
 */
public class pbl_cls_FBRExemptionDocument extends pbl_cls_Document {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_FBRExemptionDocument.class);

	public static final String T_DETAIL = "cu_namecontacts_detail";
	public static final int DOCT_FBR = 164;
	/** was DB.getNextID(ctx, "FBR_PANEL_BUTTONS") */
	public static final String SEQ_PANEL_BUTTONS = "FBR_PANEL_BUTTONS_SEQ";
	/** was DB.getNextID(ctx, "FBR_PANEL_OLDINFO") */
	public static final String SEQ_PANEL_OLDINFO = "FBR_PANEL_OLDINFO_SEQ";
	private static final String PB = "FBR_PANEL_BUTTONS";
	private static final String FT = "Tbl_Fbr_Taxexemption";

	public int m_int_recID = 0;
	public int m_int_UserID = -1;
	public String AproveError = "";

	public pbl_cls_FBRExemptionDocument(int user_id) {
		m_int_UserID = user_id;
	}

	public pbl_cls_FBRExemptionDocument() {
	}

	// ---------------------------------------------------------------- Panel copy

	/** was pbl_bln_CopyToFBRFromWCustID (line 25): statements added to this document's transaction; sets m_int_recID */
	public boolean pbl_bln_CopyToFBRFromWCustID(int p_int_CustID) {
		// Compiere read CUST_CONSUMERNO / CUST_B_ID_REF / CUST_OU_ID_REF of TBL_MD_CUSTOMERS into unused variables: left out
		int int_NAME_CONTACTS_DETAIL_ID = m_int_recID = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!pbl_bln_DelFromFBRForm(int_NAME_CONTACTS_DETAIL_ID))
			return false;
		ArrayList<String> al_CustDetails = new pbl_cls_CustomerDetailsForFbr().pbl_bln_LoadCustomerDetails(p_int_CustID,
				int_NAME_CONTACTS_DETAIL_ID, pbl_cls_CustomerDetailsForFbr.PARENT_TAB);
		if (al_CustDetails == null)
			return false;

		String str_query = "  INSERT INTO FBR_PANEL_OLDINFO  \n " + "  ( \n " + "    FBR_PANEL_OLDINFO_ID   \n " + "  , CU_NAMECONTACTS_DETAIL_ID \n "
				+ "  , OFBR_BARCODENO  \n " + "   , OFBR_REGISTRATIONNO  \n " + "  , OFBR_REGISTRATIONDATE  \n " + "  , CUSTID  \n "
				+ "  , IT_exemption_code  \n " + "  , OFBR_PERIODFROM  \n " + "   , OFBR_PERIODTO   \n " + "   , OFBR_VALIDUPTO   \n "
				+ "   , OFBR_VUPTOBILLCYC_ID_REF  \n " + "   , OFBR_REMARKS  \n "
				+ " , ISACTIVE,AD_CLIENT_ID,AD_ORG_ID,CREATED,UPDATED,CREATEDBY,UPDATEDBY , TAX_COMPONENT \n " + "  )  \n " + "  SELECT \n  FBR_PANEL_OLDINFO_ID.nextval,\n"
				+ int_NAME_CONTACTS_DETAIL_ID + ", \n" + "  FTE_BARCODENO, \n " + "  FTE_REGISTRATIONNO, \n " + "  FTE_REGISTRATIONDATE, \n "
				+ "  FTE_CUST_ID_REF, \n " + "  FTE_IT_CODE,  \n " + "  FTE_PERIODFROM, \n " + "  FTE_PERIODTO, \n " + "  FTE_VALIDUPTO, \n "
				+ "  FTE_VUPTOBILLCYC_ID_REF, \n " + "   FTE_REMARKS, \n " + " 'Y' ,0,0  ,SYSDATE ,SYSDATE ," + m_int_UserID + "  ," + m_int_UserID
				+ " , FTE_BC_ID_REF \n " + "  FROM TBL_MD_FBR_TAXEXEMPTION  where  FTE_CUST_ID_REF = " + p_int_CustID;

		String str_queryCount = " SELECT COUNT(*) FROM TBL_MD_FBR_TAXEXEMPTION where  FTE_CUST_ID_REF =  " + p_int_CustID;
		super.prt_vid_setQuery(str_queryCount);
		int int_md_count;
		try {
			int_md_count = Integer.parseInt(super.pbl_bln_executeQuery(1));
		} catch (NumberFormatException e) { // Compiere: uncaught exception, the panel button ended
			log.log(Level.WARNING, str_queryCount, e);
			return false;
		}

		// FBR_ADD_NEWTXT: ADD_BTN 'N' when the customer has no master row, else 'Y'
		String str_query4 = " INSERT \n " + "  INTO FBR_ADD_NEWTXT ( \n " + "    FBR_ADD_NEWTXT_ID, \n " + "   CU_NAMECONTACTS_DETAIL_ID, \n "
				+ "   CREATED ,UPDATED ,ISACTIVE , AD_CLIENT_ID, AD_ORG_ID , CREATEDBY , UPDATEDBY, \n " + "   ADD_BTN, \n " + "    STATUS  ) \n "
				+ "   VALUES ( \n " + "    FBR_ADD_NEWTXT_ID.NEXTVAL, " + int_NAME_CONTACTS_DETAIL_ID + ", \n " + "   SYSDATE , SYSDATE , 'Y' ,0 ,0 ,0 ,0 , \n "
				+ "    '" + (int_md_count == 0 ? "N" : "Y") + "', \n " + "    0 \n " + "   )  ";

		String str_query2;
		if (int_md_count == 0) {
			int FBR_PANEL_BUTTONS_id = CsSequence.nextId(SEQ_PANEL_BUTTONS);
			str_query2 = "  INSERT INTO  FBR_PANEL_BUTTONS   \n " + "  (  \n " + "   FBR_PANEL_BUTTONS_ID  \n " + "  , CU_NAMECONTACTS_DETAIL_ID   \n "
					+ "   ,  FBR_DOC_ID_rEF  \n " + "   ,  FBR_VERSION  \n "
					+ "  , CREATED  , UPDATED  , ISACTIVE , AD_CLIENT_ID , AD_ORG_ID  , CREATEDBY  , UPDATEDBY   \n " + "  , SUBMIT_FB   \n "
					+ "  , REJECT_FB  \n " + "  , STATUS   \n " + "  )  VALUES   \n " + "  (  \n " + FBR_PANEL_BUTTONS_id + ",\n"
					+ int_NAME_CONTACTS_DETAIL_ID + ", \n" + "  0   ,  \n " + "  0  ,   \n " + "  SYSDATE , SYSDATE , 'Y' ,0 ,0 ,0 ,0 ,  \n "
					+ "  'Y','N',0   \n " + "  )  \n ";
		} else {
			str_query2 = " INSERT \n " + " INTO LESCOPROD.FBR_PANEL_BUTTONS \n " + "  ( \n " + "   FBR_PANEL_BUTTONS_ID, \n "
					+ "  CU_NAMECONTACTS_DETAIL_ID, \n " + "  FBR_DOC_ID_REF,   FBR_VERSION,  \n "
					+ "  FBR_BARCODENO,  FBR_REGISTRATIONNO,  FBR_REGISTRATIONDATE, \n " + "  FBR_PERIODFROM, FBR_PERIODTO,  FBR_VALIDUPTO, \n "
					+ "  FBR_VUPTOBILLCYC_ID_REF,   UFBR_REMARKS,     \n "
					+ "   CREATED  , UPDATED  , ISACTIVE , AD_CLIENT_ID , AD_ORG_ID  , CREATEDBY  , UPDATEDBY, \n "
					+ "  CUSTID,   IT_EXEMPTION_CODE,TAX_COMPONENTS,     SUBMIT_FB,    REJECT_FB,      STATUS,"
					+ " FBR_LETTER_NO, FBR_LETTER_DATE,SCC_ID_REF )  \n " + "  SELECT FBR_PANEL_BUTTONS_ID.nextval ," + int_NAME_CONTACTS_DETAIL_ID
					+ ",0,0, \n " + "  FTE_BARCODENO, \n " + "  FTE_REGISTRATIONNO, \n " + "  FTE_REGISTRATIONDATE,  \n " + " FTE_PERIODFROM, \n "
					+ "  FTE_PERIODTO, \n " + "  FTE_VALIDUPTO, \n " + "  FTE_VUPTOBILLCYC_ID_REF, \n " + "  FTE_REMARKS, \n "
					+ "  SYSDATE , SYSDATE , 'Y' ,0 ,0 ,0 ,0 , \n " + "  FTE_CUST_ID_REF, \n " + " FTE_IT_CODE, \n "
					+ "  FTE_BC_ID_REF , 'Y','N',0 , FTE_FBR_LETTER_NO,FTE_FBR_LETTER_DATE,FTE_SCC_ID_REF \n "
					+ " FROM LESCOPROD.TBL_MD_FBR_TAXEXEMPTION  where  FTE_CUST_ID_REF =  " + p_int_CustID;
		}

		String str_query3 = "INSERT   \n " + " INTO FBR_SUBMIT_BUTTONS  (  \n "
				+ "   FBR_SUBMIT_BUTTONS_ID,CU_NAMECONTACTS_DETAIL_ID, FBRS_DOC_ID_REF, FBRS_VERSION,  \n "
				+ "   CREATED  , UPDATED  , ISACTIVE , AD_CLIENT_ID , AD_ORG_ID  , CREATEDBY  , UPDATEDBY ,  \n " + "   CUSTID,  \n " + "  SUBMIT_FB,  \n "
				+ "   REJECT_FB,  \n " + "   CANSUBMIT,  \n " + "   STATUS  \n " + "   )  \n " + "  VALUES (  \n " + "    FBR_SUBMIT_BUTTONS_ID.NEXTVAL, "
				+ int_NAME_CONTACTS_DETAIL_ID + " , 0 , 0,  \n " + "   SYSDATE , SYSDATE , 'Y' ,0 ,0 ,0 ,0 ,     \n " + "   0,  \n " + "   'Y',  \n "
				+ "   'N',  \n " + "   0,  \n " + "   0  \n " + " )  ";

		boolean bln_IsInserted = true;
		for (String sql : al_CustDetails) {
			if (bln_IsInserted)
				bln_IsInserted = super.pbl_bln_AddToTransaction(sql);
		}
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_query);
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_query4);
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_query2);
		if (bln_IsInserted)
			bln_IsInserted = super.pbl_bln_AddToTransaction(str_query3);
		return bln_IsInserted;
	}

	/** was pbl_bln_DelFromFBRForm (line 243) */
	public boolean pbl_bln_DelFromFBRForm(int p_int_NameContacts_id) {
		String str_DelQuery1 = "delete from cu_namecontacts_detail where cu_namecontacts_detail_id=" + p_int_NameContacts_id;
		String str_DelQuery2 = "delete from FBR_PANEL_BUTTONS where cu_namecontacts_detail_id=" + p_int_NameContacts_id;
		String str_DelQuery3 = "delete from FBR_PANEL_OLDINFO where CU_NAMECONTACTS_DETAIL_ID=" + p_int_NameContacts_id;
		boolean bln_IsDeleted = super.pbl_bln_AddToTransaction(str_DelQuery1);
		if (bln_IsDeleted)
			bln_IsDeleted = super.pbl_bln_AddToTransaction(str_DelQuery2);
		if (bln_IsDeleted)
			bln_IsDeleted = super.pbl_bln_AddToTransaction(str_DelQuery3);
		return bln_IsDeleted;
	}

	// ---------------------------------------------------------------- Submit

	private String pb(String col) {
		return super.pbl_str_getData(PB, col);
	}

	/** kept as in Compiere: TO_DATE('&lt;value&gt;') - an empty date gives TO_DATE('null', ...) and the statement fails */
	private static String toDate(String v) {
		return "TO_DATE('" + v + "','YYYY-MM-DD')";
	}

	/** a number of the window as it is; empty -&gt; null */
	private static String num(String v) {
		return (v == null || v.trim().isEmpty()) ? "null" : v.trim();
	}

	/**
	 * was pbl_bln_InsertFBRExemption (line 267). Compiere built the TBL_FBR_TAXEXEMPTION insert twice (the first text, only for a fresh
	 * document, was always overwritten by the second): only the second is kept.
	 */
	public boolean pbl_bln_InsertFBRExemption() {
		int int_DocID = super.pbl_int_getNextDocID();
		int int_Version = 1;
		boolean bln_IsEdited = false;
		int int_NC_DocT_ID = DOCT_FBR;
		int int_Submitted_DocS_ID = 18;
		int int_EA_DocS_ID = 7;
		int int_Submit_Action_ID = 11;

		int int_Curr_DOC_ID = 0;
		int int_Curr_DOCS_ID = 0;
		String str_DOCID = pb("FBR_DOC_ID_REF");
		String str_DOC_STATUS = pb("STATUS"); // the status id (FBR_PANEL_BUTTONS.STATUS)
		try {
			if (null != str_DOCID && !(str_DOCID.trim().equals("")))
				int_Curr_DOC_ID = Integer.parseInt(str_DOCID.trim());
			if (null != str_DOC_STATUS && !(str_DOC_STATUS.trim().equals("")))
				int_Curr_DOCS_ID = Integer.parseInt(str_DOC_STATUS.trim());
		} catch (Exception exp) {
			log.log(Level.WARNING, "FBR_PANEL_BUTTONS doc / status", exp);
		}
		if (int_Curr_DOC_ID > 0 && int_Curr_DOCS_ID == int_EA_DocS_ID) {
			bln_IsEdited = true;
			int_Version = 1 + pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CURRENTVERSION", "doc_id", int_Curr_DOC_ID);
			int_DocID = int_Curr_DOC_ID;
		} else if (int_Curr_DOC_ID == 0 && int_Curr_DOCS_ID == 0) {
			// fresh document
		} else {
			log.warning("Error: Unknown Doc_ID / Status " + str_DOCID + " / " + str_DOC_STATUS);
			return false;
		}

		String md_ou = super.pbl_str_getData("tbl_md_customers", "cust_ou_id_ref");
		String str_InsertDocumentQuery;
		if (!bln_IsEdited) {
			str_InsertDocumentQuery = "Insert into TBL_DOC_INDEX (" + "DOC_ID," + "DOC_DOCT_ID_REF," + "DOC_DOCS_ID_REF," + "DOC_OU_ID_REF,"
					+ "DOC_EXECUTIONDATE," + "DOC_USR_ID_REF," + "DOC_BILLCYC_ID_REF," + "DOC_CURRENTVERSION," + "DOC_LASTACTION_TIMESTAMP,"
					+ "DOC_ISPOSTED) VALUES (" + int_DocID + "," + int_NC_DocT_ID + "," + int_Submitted_DocS_ID + "," + md_ou + "," + "sysdate," + ""
					+ m_int_UserID + "," + "(select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)," + int_Version + ","
					+ "systimestamp," + "0)";
		} else {
			str_InsertDocumentQuery = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Submitted_DocS_ID + "," + "doc_usr_id_ref= "
					+ m_int_UserID + ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_CURRENTVERSION=" + int_Version + " WHERE DOC_ID="
					+ int_DocID;
		}

		String str_FBR_FormTab = " INSERT INTO TBL_FBR_TAXEXEMPTION  \n" + " (  \n" + " UFTE_DOC_ID_REF, \n" + "  UFTE_VERSION, \n"
				+ "  UFTE_CUST_ID_REF, \n" + "  UFTE_IT_CODE, \n" + "  UFTE_BARCODENO, \n" + "  UFTE_REGISTRATIONNO, \n"
				+ "  UFTE_REGISTRATIONDATE, \n" + "  UFTE_PERIODFROM, \n" + "  UFTE_PERIODTO, \n" + "  UFTE_VALIDUPTO, \n"
				+ "  UFTE_VUPTOBILLCYC_ID_REF, \n" + " UFTE_REMARKS , UFTE_BC_ID_REF ," + " UFTE_FBR_LETTER_NO ,UFTE_FBR_LETTER_DATE,UFTE_SCC_ID_REF  \n"
				+ " ) \n" + " VALUES \n" + " ( \n" + int_DocID + "," + int_Version + ","
				+ num(super.pbl_str_getData(T_DETAIL, "CUSTOMERID")) + "," + q(pb("IT_EXEMPTION_CODE")) + "," + q(pb("FBR_BARCODENO")) + ","
				+ q(pb("FBR_REGISTRATIONNO")) + "," + toDate(pb("FBR_REGISTRATIONDATE")) + "    ," + toDate(pb("FBR_PERIODFROM")) + " ,"
				+ toDate(pb("FBR_PERIODTO")) + " ," + toDate(pb("FBR_VALIDUPTO")) + " ," + num(pb("FBR_VUPTOBILLCYC_ID_REF")) + " ,"
				+ q(pb("UFBR_REMARKS")) + " ," + q(pb("TAX_COMPONENTS")) + " ," + q(pb("FBR_LETTER_NO")) + " , " + toDate(pb("FBR_LETTER_DATE"))
				+ " ," + num(pb("SCC_ID_REF")) + " " + " ) ";

		String str_Entities_Query = "Insert into TBL_DOC_ENTITIES (" + "DOCE_DOC_ID_REF," + "DOCE_CUST_ID_REF," + "DOCE_DEF_ID_REF,"
				+ "DOCE_B_ID_REF," + "DOCE_OU_ID_REF," + "DOCE_CONSUMERNO," + "DOCE_F_ID_REF) VALUES (" + int_DocID + ","
				+ super.pbl_str_getData("tbl_md_customers", "cust_id") + "," + "0," + super.pbl_str_getData("tbl_md_customers", "cust_b_id_ref") + ","
				+ md_ou + "," + super.pbl_str_getData("tbl_md_customers", "cust_consumerno") + ","
				+ super.pbl_str_getData("tbl_md_customers", "cust_f_id_ref") + ")";

		String str_History_Query = "Insert into TBL_DOC_HISTORY (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF,"
				+ "DOCH_OU_ID_REF," + "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) VALUES (" + int_DocID + ","
				+ "sysdate," + "" + m_int_UserID + "," + md_ou + "," + int_Version + "," + "'FBR Exemption Submite'," + int_Submitted_DocS_ID + ","
				+ int_Submit_Action_ID + ")";

		boolean bln_IsExecuted = super.pbl_bln_AddToTransaction(str_InsertDocumentQuery);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_FBR_FormTab);
		// do not insert into TBL_DOC_ENTITIES in case of Editing Allowed
		if (bln_IsExecuted && !bln_IsEdited)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_Entities_Query);
		if (bln_IsExecuted)
			bln_IsExecuted = super.pbl_bln_AddToTransaction(str_History_Query);
		return bln_IsExecuted;
	}

	// ---------------------------------------------------------------- Approve

	private String ft(String col) {
		return super.pbl_str_getData(FT, col);
	}

	/** null / empty date -&gt; NULL, else TO_DATE */
	private static String dateOrNull(String v) {
		return (v == null || v.trim().isEmpty()) ? "NULL" : "TO_DATE('" + v + "', 'YYYY-MM-DD')";
	}

	/** was pbl_bln_ApproveFBR_IT_Examption (line 544) */
	public boolean pbl_bln_ApproveFBR_IT_Examption(int p_int_Doc_ID) {
		if (0 == p_int_Doc_ID) {
			log.warning("Document ID is ZERO");
			return false;
		}
		// was pbl_cls_TransactionLockStaus.pbl_stc_isDocumentTransLocked
		if (BillInstalmentApprove.isLocked(p_int_Doc_ID)) {
			AproveError = BillInstalmentApprove.LOCKED;
			return false;
		}
		boolean bln_IsAdded = super.pbl_bln_addNewTable(FT, "SELECT * fROM Tbl_Fbr_Taxexemption WHERE Ufte_Doc_Id_Ref =" + p_int_Doc_ID
				+ " AND Ufte_Version =(select max(Ufte_Version) from Tbl_Fbr_Taxexemption where Ufte_Doc_Id_Ref=" + p_int_Doc_ID + ")");
		if (!bln_IsAdded) {
			log.warning("Error : Tbl_Fbr_Taxexemption Table Not Added in Document!");
			return false;
		}
		bln_IsAdded = super.pbl_bln_isNextRowAvailable(FT);
		if (!bln_IsAdded) {
			log.warning("Error: Tbl_Fbr_Taxexemption Record Not Available for given Document in Form level DB! " + p_int_Doc_ID);
			return false;
		}
		int int_Cust_ID, int_bc_ID_Ref, int_count;
		String str_count_query = null;
		try {
			int_Cust_ID = Integer.parseInt(ft("UFTE_CUST_ID_REF"));
			int_bc_ID_Ref = Integer.parseInt(ft("UFTE_BC_ID_REF"));
			str_count_query = "SELECT COUNT(*) FROM TBL_MD_FBR_TAXEXEMPTION WHERE FTE_CUST_ID_REF = " + int_Cust_ID + " AND FTE_BC_ID_REF = "
					+ int_bc_ID_Ref + "";
			this.prt_vid_setQuery(str_count_query);
			int_count = Integer.parseInt(super.pbl_bln_executeQuery(1));
		} catch (NumberFormatException e) { // Compiere: uncaught exception, the Approve ended
			log.log(Level.WARNING, "customer / tax component / count " + str_count_query, e);
			return false;
		}

		String str_Customer_Query;
		if (int_count == 0) {
			str_Customer_Query = "INSERT INTO TBL_MD_FBR_TAXEXEMPTION \n" + "(\n" + "    FTE_CUST_ID_REF, \n" + "    FTE_IT_CODE, \n"
					+ "    FTE_BARCODENO, \n" + "    FTE_REGISTRATIONNO, \n" + "    FTE_REGISTRATIONDATE, \n" + "    FTE_PERIODFROM, \n"
					+ "    FTE_PERIODTO, \n" + "    FTE_VALIDUPTO, \n" + "    FTE_VUPTOBILLCYC_ID_REF, \n" + "    FTE_REMARKS, \n"
					+ "    FTE_BC_ID_REF, \n" + "    FTE_FBR_LETTER_NO, \n" + "    FTE_FBR_LETTER_DATE, \n" + "    FTE_SCC_ID_REF \n" + ") \n"
					+ "VALUES (\n" + ft("UFTE_CUST_ID_REF") + ", " + ft("UFTE_IT_CODE") + ", " + q(ft("UFTE_BARCODENO")) + ", "
					+ q(ft("UFTE_REGISTRATIONNO")) + ", " + "TO_DATE('" + ft("UFTE_REGISTRATIONDATE") + "', 'YYYY-MM-DD'), " + "TO_DATE('"
					+ ft("UFTE_PERIODFROM") + "', 'YYYY-MM-DD'), " + "TO_DATE('" + ft("UFTE_PERIODTO") + "', 'YYYY-MM-DD'), " + "TO_DATE('"
					+ ft("UFTE_VALIDUPTO") + "', 'YYYY-MM-DD'), " + ft("UFTE_VUPTOBILLCYC_ID_REF") + ", " + q(ft("UFTE_REMARKS")) + ", "
					+ ft("UFTE_BC_ID_REF") + ", " + q(ft("UFTE_FBR_LETTER_NO")) + ", " + dateOrNull(ft("UFTE_FBR_LETTER_DATE")) + ", "
					+ q(ft("UFTE_SCC_ID_REF")) + ")";
		} else {
			// Compiere built this update twice; only the second text was run
			str_Customer_Query = "UPDATE TBL_MD_FBR_TAXEXEMPTION SET \n" + "FTE_CUST_ID_REF = " + ft("UFTE_CUST_ID_REF") + ", \n" + "FTE_IT_CODE = "
					+ ft("UFTE_IT_CODE") + ", \n" + "FTE_BARCODENO = " + q(ft("UFTE_BARCODENO")) + ", \n" + "FTE_REGISTRATIONNO = "
					+ q(ft("UFTE_REGISTRATIONNO")) + ", \n" + "FTE_REGISTRATIONDATE = " + dateOrNull(ft("UFTE_REGISTRATIONDATE")) + ", \n"
					+ "FTE_PERIODFROM = " + dateOrNull(ft("UFTE_PERIODFROM")) + ", \n" + "FTE_PERIODTO = " + dateOrNull(ft("UFTE_PERIODTO")) + ", \n"
					+ "FTE_VALIDUPTO = " + dateOrNull(ft("UFTE_VALIDUPTO")) + ", \n" + "FTE_VUPTOBILLCYC_ID_REF = " + num(ft("UFTE_VUPTOBILLCYC_ID_REF"))
					+ ", \n" + "FTE_REMARKS = " + q(ft("UFTE_REMARKS")) + ", \n" + "FTE_BC_ID_REF = " + num(ft("UFTE_BC_ID_REF")) + ", \n"
					+ "FTE_FBR_LETTER_NO = " + q(ft("UFTE_FBR_LETTER_NO")) + ", \n" + "FTE_FBR_LETTER_DATE = " + dateOrNull(ft("UFTE_FBR_LETTER_DATE"))
					+ ", \n" + "FTE_SCC_ID_REF = " + q(ft("UFTE_SCC_ID_REF")) + " \n" + "WHERE FTE_CUST_ID_REF = " + int_Cust_ID
					+ " AND FTE_BC_ID_REF = " + int_bc_ID_Ref + " ";
		}

		int int_Approved_Status_ID = 10;
		int int_Approve_Action_ID = 10;
		String str_Update1 = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Approved_Status_ID + "," + "doc_usr_id_ref= " + m_int_UserID
				+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_ISPOSTED=1" + " WHERE DOC_ID=" + p_int_Doc_ID;
		int int_ou_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", p_int_Doc_ID);
		int int_CurrrentVersion = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);
		String str_Update2 = "insert into TBL_DOC_history (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF," + "DOCH_OU_ID_REF,"
				+ "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + "," + "sysdate,"
				+ m_int_UserID + "," + int_ou_id + "," + int_CurrrentVersion + "," + "'FBR IT Exemption Approved'," + int_Approved_Status_ID + ","
				+ int_Approve_Action_ID + ")";

		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Customer_Query);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Update1);
		if (bln_IsAdded)
			bln_IsAdded = super.pbl_bln_AddToTransaction(str_Update2);
		return bln_IsAdded;
	}

	/** was pvt_MakeQueryValue: empty -&gt; null, else quoted with ' doubled */
	static String q(String v) {
		return pbl_cls_NameContactsDocument.q(v);
	}
}
