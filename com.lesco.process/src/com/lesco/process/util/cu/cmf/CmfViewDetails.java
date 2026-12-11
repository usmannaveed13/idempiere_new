package com.lesco.process.util.cu.cmf;

import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;
import com.lesco.process.util.cu.pbl_cls_CCDocument;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_FBRExemptionDocument;
import com.lesco.process.util.cu.pbl_cls_MeterServiceDocument;
import com.lesco.process.util.cu.pbl_cls_NameContactsDocument;

/**
 * Port of three parts of Compiere <code>org.compiere.lesco.pbl_cls_CU_ViewDetails</code> (E:\lesco, 8527 lines): they load a saved
 * Customer Updates document back into its window for Edit / View Details of the Customer Updates Queue (CustomerUpdatesFilter
 * 1000227 / 1000238). Kept in its own class so the shared ported pbl_cls_CU_ViewDetails is not changed.
 * <ul>
 * <li>Change of Corporation Info (type 131, window 1000838): pbl_bln_DelFromCC (line 8359), pbl_bln_LoadCC (line 8373, Edit),
 * pbl_bln_LoadCCViewDetails (line 8234, View Details)</li>
 * <li>Change of Meter/Service Rent (type 139, window 1000893): pbl_bln_DelFromMeterServiceRentWindow (line 7699),
 * pbl_bln_LoadMeterServiceRent (line 3463)</li>
 * <li>FBR Tax Exemption (type 164, window 1001087): pbl_bln_DelFromFBRWindw (line 7718), pbl_bln_LoadFBR_ITExemption (line 3789);
 * pbl_bln_LoadFBR_ITExemptionFinaled (line 4315, View Details of "Finalized Customer Updates")</li>
 * </ul>
 * Same SQL as Compiere. Differences:
 * <ul>
 * <li>Corporation Info: Compiere took the customer id from the "cuqueue" / "finalized_detail" table of the caller's document; when the
 * caller has no such table the customer of the document (TBL_DOC_ENTITIES) is used. Compiere ran the inserts one by one with auto-commit
 * (and the deletes in a transaction that was never committed); here deletes and inserts run in the caller's transaction and are committed
 * together (rollback on error). CORPORATE_CUST_ADDITION is inserted with a column list (same order as the LESCO table).</li>
 * <li>The unused reads of TBL_MD_CUSTOMERS (consumer no, batch, OU, rents) are left out; Compiere took FBR_PANEL_BUTTONS ids it never used:
 * left out.</li>
 * <li>Text values are quoted with ' doubled (the bar code and the meter / service rent were put into the SQL unquoted).</li>
 * </ul>
 * Kept as in Compiere: FBR_PANEL_OLDINFO gets one id for all rows of the INSERT ... SELECT (a customer with more than one master row gets
 * the same id twice); an empty date of the saved FBR document makes TO_DATE('null', ...) fail (the load is rolled back).
 * <p>
 * Record IDs: CU_NAMECONTACTS_DETAIL_SEQ, CORPORATION_SEQ, CU_METERSERVICERENT_CHANGE_SEQ, AD_Sequence CU_METERSERVICERENT_BUTTONS,
 * FBR_PANEL_BUTTONS_SEQ, FBR_PANEL_OLDINFO_SEQ and (in the SQL) FBR_SUBMIT_BUTTONS_ID.NEXTVAL, as Compiere.
 */
public class CmfViewDetails {

	private static final CLogger log = CLogger.getCLogger(CmfViewDetails.class);

	/** the new CU_NAMECONTACTS_DETAIL_ID (window record to open) */
	public int m_int_recid = 0;

	// ================================================================ Change of Corporation Info (131)

	/** was pbl_bln_DelFromCC (line 8359) */
	public boolean pbl_bln_DelFromCC(pbl_cls_Document p_Doc, int p_int_recID) {
		return delete(p_Doc, p_int_recID, "cu_namecontacts_detail", "cu_namecontacts_meters", "CORPORATE_CUST_ADDITION");
	}

	/** was pbl_bln_LoadCC (line 8373): Edit, the buttons follow the document status */
	public boolean pbl_bln_LoadCC(pbl_cls_Document d, int docId, int canSubmit) {
		int documentStatusId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_docs_id_ref from tbl_doc_index where doc_id = " + docId);
		char approved = 'Y', reject = 'Y', allowEdit = 'Y', submit = 'Y';
		switch (documentStatusId) {
		case 10:
		case 9:
			approved = 'N';
			reject = 'N';
			allowEdit = 'N';
			submit = 'N';
			break;
		case 18:
			approved = 'Y';
			reject = 'Y';
			allowEdit = 'Y';
			submit = 'N';
			break;
		case 7:
			approved = 'N';
			reject = 'N';
			allowEdit = 'N';
			submit = 'Y';
			break;
		default:
			break;
		}
		return loadCC(d, docId, approved, reject, allowEdit, submit);
	}

	/** was pbl_bln_LoadCCViewDetails (line 8234): View Details, all buttons off */
	public boolean pbl_bln_LoadCCViewDetails(pbl_cls_Document d, int docId, int canSubmit) {
		return loadCC(d, docId, 'N', 'N', 'N', 'N');
	}

	private boolean loadCC(pbl_cls_Document d, int docId, char approved, char reject, char allowEdit, char submit) {
		String customerId = d.pbl_str_getData("cuqueue", "CUSTOMERID");
		if (customerId == null)
			customerId = d.pbl_str_getData("finalized_detail", "CUSTOMERID");
		int custId;
		if (customerId != null && !customerId.trim().isEmpty()) {
			try {
				custId = Integer.parseInt(customerId.trim());
			} catch (NumberFormatException e) { // Compiere: uncaught exception
				log.warning("LoadCC: invalid customer id " + customerId);
				return false;
			}
		} else {
			custId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref=" + docId);
		}
		if (custId <= 0) {
			log.warning("LoadCC: no customer for document " + docId);
			return false;
		}

		int detailId = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!pbl_bln_DelFromCC(d, detailId))
			return commit(d, false);
		ArrayList<String> custDetails = customerDetails(custId, detailId);
		if (custDetails == null)
			return commit(d, false);
		int cc_filter_id = CsSequence.nextId("CORPORATION_SEQ"); // was SELECT CORPORATION_SEQ.NEXTVAL FROM DUAL

		Map<String, Object> cor = pbl_cls_DBChecks.pbl_stc_map_firstRow(" SELECT UCust_Corporate_ID,UCust_IsCorporate" + " FROM tbl_Customer "
				+ " WHERE  UCust_VERSION = (select max(UCust_VERSION) FROM tbl_Customer WHERE UCUST_DOC_ID_REF =" + docId + " )"
				+ " AND UCUST_DOC_ID_REF = " + docId);
		int corporate_id = pbl_cls_DBChecks.getInt(cor, "UCUST_CORPORATE_ID");
		int isCorporate = pbl_cls_DBChecks.getInt(cor, "UCUST_ISCORPORATE");

		Map<String, Object> md = pbl_cls_DBChecks.pbl_stc_map_firstRow(
				"Select Cust_b_id_ref,cust_ou_id_ref,cust_consumerNo,cust_iscorporate from tbl_md_Customers where cust_id=" + custId);
		if (md == null)
			return commit(d, false);
		int bId = pbl_cls_DBChecks.getInt(md, "CUST_B_ID_REF");
		int ouId = pbl_cls_DBChecks.getInt(md, "CUST_OU_ID_REF");
		int cNo = pbl_cls_DBChecks.getInt(md, "CUST_CONSUMERNO");
		int md_iscorporate = pbl_cls_DBChecks.getInt(md, "CUST_ISCORPORATE");
		int action;
		if (md_iscorporate == 0)
			action = 0;
		else if (isCorporate == 0)
			action = 2;
		else
			action = 1;

		// Compiere: INSERT INTO CORPORATE_CUST_ADDITION VALUES(...) without column list
		String query = "INSERT INTO CORPORATE_CUST_ADDITION (" + pbl_cls_CCDocument.CC_COLUMNS + ") VALUES(" + cc_filter_id + "," + custId + ","
				+ bId + "||'-'||" + ouId + "||'-'||" + cNo + "," + corporate_id + "," + "'" + submit + "',sysdate,sysdate,'Y',0,0,0,0,null,null,null,"
				+ action + ",'" + approved + "','" + reject + "','" + allowEdit + "',null," + detailId + ")";

		boolean ok = true;
		for (String sql : custDetails) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction(sql);
		}
		if (ok)
			ok = d.pbl_bln_AddToTransaction(query);
		return commit(d, ok);
	}

	// ================================================================ Change of Meter/Service Rent (139)

	/** was pbl_bln_DelFromMeterServiceRentWindow (line 7699) */
	public boolean pbl_bln_DelFromMeterServiceRentWindow(pbl_cls_Document p_Doc, int p_int_recID) {
		return delete(p_Doc, p_int_recID, "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_meterservicerent_change",
				"cu_meterservicerent_buttons");
	}

	/** was pbl_bln_LoadMeterServiceRent (line 3463) */
	public boolean pbl_bln_LoadMeterServiceRent(pbl_cls_Document d, int docId, int canSubmit) {
		int version = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + docId);
		String status = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select docs_name from tbl_doc_status where docs_id=(select doc_docs_id_ref from tbl_doc_index where doc_id=" + docId + ")");
		int custId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref=" + docId);

		if (!d.pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where UMI_DOC_ID_REF=" + docId + " and UMI_VERSION=" + version))
			return commit(d, false); // table could not be added
		if (!d.pbl_bln_isNextRowAvailable("tbl_miscinfo"))
			return commit(d, false); // record Not Found in DataBase

		int detailId = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		ArrayList<String> custDetails = customerDetails(custId, detailId);
		if (custDetails == null)
			return commit(d, false);
		custDetails.add("UPDATE CU_NAMECONTACTS_DETAIL  SET  ACR_DOC_ID_REF =" + docId + " WHERE CU_NAMECONTACTS_DETAIL_ID = " + detailId);

		int changeId = CsSequence.nextId(pbl_cls_MeterServiceDocument.SEQ_CHANGE);
		String str_query = "insert into cu_meterservicerent_change ( " + " CU_NAMECONTACTS_DETAIL_ID , " + " CU_METERSERVICERENT_CHANGE_ID ,"
				+ " SERVICERENT , " + " METERRENT , " + " CREATED , " + " UPDATED , " + " ISACTIVE , " + " AD_CLIENT_ID , " + " AD_ORG_ID ,"
				+ " CREATEDBY , " + " UPDATEDBY ) Values (" + detailId + " , " + changeId + " , " + q(d.pbl_str_getData("tbl_miscinfo", "UMI_SERVICERENT"))
				+ " , " + q(d.pbl_str_getData("tbl_miscinfo", "UMI_METERRENT")) + " , " + "sysdate ,sysdate,'Y',0, " + 0 + " , 0 , 0 )";
		int buttonsId = pbl_cls_MeterServiceDocument.nextButtonsId();
		String str_query2 = "Insert into cu_meterservicerent_buttons (" + "CU_NAMECONTACTS_DETAIL_ID," + "cu_meterservicerent_buttons_ID," + "DOCID,"
				+ "STATUS," + "CANSUBMIT," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values("
				+ detailId + "," + buttonsId + "," + docId + "," + q(status) + "," + canSubmit + "," + "0," + 0 + ",'Y',sysdate,sysdate,0,0)";

		boolean ok = true;
		for (String sql : custDetails) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction(sql);
		}
		if (ok)
			ok = d.pbl_bln_AddToTransaction(str_query);
		if (ok)
			ok = d.pbl_bln_AddToTransaction(str_query2);
		return commit(d, ok);
	}

	// ================================================================ FBR Tax Exemption (164)

	/** was pbl_bln_DelFromFBRWindw (line 7718) */
	public boolean pbl_bln_DelFromFBRWindw(pbl_cls_Document p_Doc, int p_int_recID) {
		return delete(p_Doc, p_int_recID, "cu_namecontacts_detail", "FBR_PANEL_BUTTONS", "FBR_PANEL_OLDINFO");
	}

	/** was pbl_bln_LoadFBR_ITExemption (line 3789) */
	public boolean pbl_bln_LoadFBR_ITExemption(pbl_cls_Document d, int docId, int canSubmit) {
		int version = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + docId);
		String status = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select docs_name from tbl_doc_status where docs_id=(select doc_docs_id_ref from tbl_doc_index where doc_id=" + docId + ")");
		int custId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref=" + docId);
		String statusId = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select docs_id from tbl_doc_status where docs_id=(select doc_docs_id_ref from tbl_doc_index where doc_id=" + docId + ")");
		char submit_b = "Submitted".equals(status) ? 'N' : 'Y';
		int int_status_id;
		try {
			int_status_id = Integer.parseInt(statusId.trim());
		} catch (Exception e) { // Compiere: uncaught NumberFormatException
			log.log(Level.WARNING, "LoadFBR_ITExemption: status of document " + docId, e);
			return commit(d, false);
		}

		String T = "TBL_FBR_TAXEXEMPTION";
		if (!d.pbl_bln_addNewTable(T, "select * from TBL_FBR_TAXEXEMPTION where UFTE_DOC_ID_REF =" + docId + " and UFTE_VERSION=" + version))
			return commit(d, false); // table could not be added
		if (!d.pbl_bln_isNextRowAvailable(T))
			return commit(d, false); // record Not Found in DataBase

		int detailId = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		ArrayList<String> custDetails = customerDetails(custId, detailId);
		if (custDetails == null)
			return commit(d, false);
		custDetails.add("UPDATE CU_NAMECONTACTS_DETAIL  SET  ACR_DOC_ID_REF =" + docId + " WHERE CU_NAMECONTACTS_DETAIL_ID = " + detailId);

		int panelButtonsId = CsSequence.nextId(pbl_cls_FBRExemptionDocument.SEQ_PANEL_BUTTONS);
		String letterDate = d.pbl_str_getData(T, "UFTE_FBR_LETTER_DATE");
		String str_query = " INSERT INTO FBR_PANEL_BUTTONS  \n " + "  ( \n " + " TAX_COMPONENTS,  FBR_PANEL_BUTTONS_ID, \n " + "  CU_NAMECONTACTS_DETAIL_ID, \n "
				+ " FBR_DOC_ID_REF, \n " + "  FBR_VERSION, \n " + "  FBR_BARCODENO, \n " + "  FBR_REGISTRATIONNO, \n " + " FBR_REGISTRATIONDATE, \n "
				+ " FBR_PERIODFROM, \n " + "  FBR_PERIODTO, \n " + "  FBR_VALIDUPTO, \n " + "  FBR_VUPTOBILLCYC_ID_REF, \n " + "  UFBR_REMARKS, \n "
				+ "   CREATED  , UPDATED  , ISACTIVE , AD_CLIENT_ID , AD_ORG_ID  , CREATEDBY  , UPDATEDBY ,  \n " + " CUSTID, \n " + " IT_EXEMPTION_CODE, \n "
				+ " SUBMIT_FB, \n " + "  REJECT_FB, \n " + "  STATUS , CANSUBMIT \n " + " , FBR_LETTER_NO " + ",FBR_LETTER_DATE ,SCC_ID_REF  \n " + " ) \n "
				+ "  VALUES \n " + " ( " + q(d.pbl_str_getData(T, "UFTE_BC_ID_REF")) + " , " + panelButtonsId + "," + detailId + ","
				+ d.pbl_str_getData(T, "UFTE_DOC_ID_REF") + " , " + d.pbl_str_getData(T, "UFTE_VERSION") + " , " + q(d.pbl_str_getData(T, "UFTE_BARCODENO"))
				+ " , " + q(d.pbl_str_getData(T, "UFTE_REGISTRATIONNO")) + " , " + "TO_DATE('" + d.pbl_str_getData(T, "UFTE_REGISTRATIONDATE")
				+ "','YYYY-MM-DD') ," + "TO_DATE('" + d.pbl_str_getData(T, "UFTE_PERIODFROM") + "','YYYY-MM-DD') ," + "TO_DATE('"
				+ d.pbl_str_getData(T, "UFTE_PERIODTO") + "','YYYY-MM-DD') ," + "TO_DATE('" + d.pbl_str_getData(T, "UFTE_VALIDUPTO") + "','YYYY-MM-DD') ,"
				+ d.pbl_str_getData(T, "UFTE_VUPTOBILLCYC_ID_REF") + " , " + q(d.pbl_str_getData(T, "UFTE_REMARKS")) + " , "
				+ "  SYSDATE , SYSDATE , 'Y' ,0 ,0 ,0 ,0 ,  \n " + custId + "," + d.pbl_str_getData(T, "UFTE_IT_CODE") + " , " + "'" + submit_b + "',"
				+ "'N' ," + int_status_id + " ," + canSubmit + "," + q(d.pbl_str_getData(T, "UFTE_FBR_LETTER_NO")) + " ,"
				+ (letterDate == null ? "null" : "TO_DATE('" + letterDate + "','YYYY-MM-DD')") + "," + d.pbl_str_getData(T, "UFTE_SCC_ID_REF") + "  " + ")";

		// kept as in Compiere: one id for all rows of the INSERT ... SELECT
		int oldInfoId = CsSequence.nextId(pbl_cls_FBRExemptionDocument.SEQ_PANEL_OLDINFO);
		String str_query2 = "  INSERT INTO FBR_PANEL_OLDINFO  \n " + "  ( \n " + "    FBR_PANEL_OLDINFO_ID   \n " + "  , CU_NAMECONTACTS_DETAIL_ID \n "
				+ "  , OFBR_BARCODENO  \n " + "   , OFBR_REGISTRATIONNO  \n " + "  , OFBR_REGISTRATIONDATE  \n " + "  , CUSTID  \n "
				+ "  , IT_exemption_code  \n " + "  , OFBR_PERIODFROM  \n " + "   , OFBR_PERIODTO   \n " + "   , OFBR_VALIDUPTO   \n "
				+ "   , OFBR_VUPTOBILLCYC_ID_REF  \n " + "   , OFBR_REMARKS  \n " + " , ISACTIVE,AD_CLIENT_ID,AD_ORG_ID,CREATED,UPDATED,CREATEDBY,UPDATEDBY  \n "
				+ "  )  \n " + "  SELECT \n " + oldInfoId + ",\n" + detailId + "," + "  FTE_BARCODENO, \n " + "  FTE_REGISTRATIONNO, \n "
				+ "FTE_REGISTRATIONDATE," + "  FTE_CUST_ID_REF, \n " + "  FTE_IT_CODE,  \n " + "  FTE_PERIODFROM, \n " + "  FTE_PERIODTO, \n "
				+ "  FTE_VALIDUPTO, \n " + "  FTE_VUPTOBILLCYC_ID_REF, \n " + "   FTE_REMARKS, \n " + " 'Y' ,0,0  ,SYSDATE ,SYSDATE ,0  ,0 \n "
				+ "  FROM TBL_MD_FBR_TAXEXEMPTION  where  FTE_CUST_ID_REF = " + custId;

		String str_query3 = "INSERT   \n " + " INTO FBR_SUBMIT_BUTTONS  (  \n "
				+ "   FBR_SUBMIT_BUTTONS_ID,CU_NAMECONTACTS_DETAIL_ID, FBRS_DOC_ID_REF, FBRS_VERSION,  \n "
				+ "   CREATED  , UPDATED  , ISACTIVE , AD_CLIENT_ID , AD_ORG_ID  , CREATEDBY  , UPDATEDBY ,  \n " + "   CUSTID,  \n " + "  SUBMIT_FB,  \n "
				+ "   REJECT_FB,  \n " + "   CANSUBMIT,  \n " + "   STATUS  \n " + "   )  \n " + "  VALUES (  \n " + "    FBR_SUBMIT_BUTTONS_ID.NEXTVAL, "
				+ detailId + " , 0 , 0,  \n " + "   SYSDATE , SYSDATE , 'Y' ,0 ,0 ,0 ,0 ,     \n " + "   0,  \n " + "   'Y',  \n " + "   'N',  \n "
				+ "   0,  \n " + "   0  \n " + " )  ";

		boolean ok = true;
		for (String sql : custDetails) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction(sql);
		}
		if (ok)
			ok = d.pbl_bln_AddToTransaction(str_query);
		if (ok)
			ok = d.pbl_bln_AddToTransaction(str_query2);
		if (ok)
			ok = d.pbl_bln_AddToTransaction(str_query3);
		return commit(d, ok);
	}

	/**
	 * was pbl_bln_LoadFBR_ITExemptionFinaled (line 4315): View Details of window 1000329 "Finalized Customer Updates". Differs from
	 * {@link #pbl_bln_LoadFBR_ITExemption}: the customer details come from <code>customerId</code> (FINALIZED_DETAIL.CUSTOMERID), CUSTID
	 * from the document; FBR_PANEL_BUTTONS gets no FBR_DOC_ID_REF / FBR_VERSION, SUBMIT_FB 'N', REJECT_FB 0, STATUS 'N'; no
	 * FBR_PANEL_OLDINFO / FBR_SUBMIT_BUTTONS rows (all as in Compiere). Difference: an empty value is written as NULL (Compiere wrote
	 * nothing for an empty bar code / registration date, which made the INSERT fail).
	 */
	public boolean pbl_bln_LoadFBR_ITExemptionFinaled(pbl_cls_Document d, int docId, int canSubmit, int customerId) {
		int version = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + docId);
		int custId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref=" + docId);
		char submit_b = 'N'; // Compiere: initial value, never changed

		String T = "TBL_FBR_TAXEXEMPTION";
		if (!d.pbl_bln_addNewTable(T, "select * from TBL_FBR_TAXEXEMPTION  where UFTE_VERSION = " + version + "  AND  UFTE_DOC_ID_REF = " + docId))
			return commit(d, false); // table could not be added
		if (!d.pbl_bln_isNextRowAvailable(T))
			return commit(d, false); // record Not Found in DataBase

		int detailId = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		ArrayList<String> custDetails = customerDetails(customerId, detailId);
		if (custDetails == null)
			return commit(d, false);
		custDetails.add("UPDATE CU_NAMECONTACTS_DETAIL  SET  ACR_DOC_ID_REF =" + docId + " WHERE CU_NAMECONTACTS_DETAIL_ID = " + detailId);

		int panelButtonsId = CsSequence.nextId(pbl_cls_FBRExemptionDocument.SEQ_PANEL_BUTTONS);
		String str_query = "INSERT INTO FBR_PANEL_BUTTONS (TAX_COMPONENTS, FBR_PANEL_BUTTONS_ID, CU_NAMECONTACTS_DETAIL_ID, FBR_BARCODENO,"
				+ " FBR_REGISTRATIONNO, FBR_REGISTRATIONDATE, FBR_PERIODFROM, FBR_PERIODTO, FBR_VALIDUPTO, FBR_VUPTOBILLCYC_ID_REF, UFBR_REMARKS,"
				+ " CREATED, UPDATED, ISACTIVE, AD_CLIENT_ID, AD_ORG_ID, CREATEDBY, UPDATEDBY, CUSTID, IT_EXEMPTION_CODE, SUBMIT_FB, REJECT_FB,"
				+ " STATUS, CANSUBMIT, FBR_LETTER_NO, FBR_LETTER_DATE, SCC_ID_REF) VALUES ("
				+ num(d.pbl_str_getData(T, "UFTE_BC_ID_REF")) + ", " + panelButtonsId + ", " + detailId + ", "
				+ q(d.pbl_str_getData(T, "UFTE_BARCODENO")) + ", " + q(d.pbl_str_getData(T, "UFTE_REGISTRATIONNO")) + ", "
				+ date(d.pbl_str_getData(T, "UFTE_REGISTRATIONDATE")) + ", " + date(d.pbl_str_getData(T, "UFTE_PERIODFROM")) + ", "
				+ date(d.pbl_str_getData(T, "UFTE_PERIODTO")) + ", " + date(d.pbl_str_getData(T, "UFTE_VALIDUPTO")) + ", "
				+ num(d.pbl_str_getData(T, "UFTE_VUPTOBILLCYC_ID_REF")) + ", " + q(d.pbl_str_getData(T, "UFTE_REMARKS")) + ", "
				+ "SYSDATE, SYSDATE, 'Y', 0, 0, 0, 0, " + custId + ", " + num(d.pbl_str_getData(T, "UFTE_IT_CODE")) + ", "
				+ "'" + submit_b + "', 0, 'N', " + canSubmit + ", " + q(d.pbl_str_getData(T, "UFTE_FBR_LETTER_NO")) + ", "
				+ date(d.pbl_str_getData(T, "UFTE_FBR_LETTER_DATE")) + ", " + num(d.pbl_str_getData(T, "UFTE_SCC_ID_REF")) + ")";

		boolean ok = true;
		for (String sql : custDetails) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction(sql);
		}
		if (ok)
			ok = d.pbl_bln_AddToTransaction(str_query);
		return commit(d, ok);
	}

	/** number of a loaded document value, NULL when empty */
	private static String num(String v) {
		return v == null || v.trim().isEmpty() || v.trim().equalsIgnoreCase("null") ? "null" : v.trim();
	}

	/** date (YYYY-MM-DD) of a loaded document value, NULL when empty */
	private static String date(String v) {
		if (v == null || v.trim().isEmpty() || v.trim().equalsIgnoreCase("null"))
			return "null";
		String s = v.trim();
		return "TO_DATE('" + (s.length() > 10 ? s.substring(0, 10) : s) + "','YYYY-MM-DD')";
	}

	// ================================================================ helpers

	private static boolean delete(pbl_cls_Document d, int id, String... tables) {
		boolean ok = true;
		for (String t : tables) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction("delete from " + t + " where CU_NAMECONTACTS_DETAIL_ID=" + id);
		}
		return ok;
	}

	/** was new pbl_cls_CustomerDetailsLoader().pbl_bln_LoadCustomerDetails(custId, detailId, PARENT_TAB): detail + meters */
	private static ArrayList<String> customerDetails(int custId, int detailId) {
		try {
			return Cp52CustomerDetails.loadCustomerDetails(custId, detailId);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + custId, e);
			return null;
		}
	}

	/** Compiere: commit when every statement worked, else rollback */
	private static boolean commit(pbl_cls_Document d, boolean ok) {
		if (ok)
			return d.pbl_bln_CommitTransaction();
		d.pbl_bln_RollbackTransaction();
		return false;
	}

	/** was pvt_MakeQueryValue (iDempiere: ' doubled, empty -&gt; null) */
	private static String q(String v) {
		return pbl_cls_CCDocument.q(v);
	}
}
