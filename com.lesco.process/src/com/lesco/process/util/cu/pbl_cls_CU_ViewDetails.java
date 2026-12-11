package com.lesco.process.util.cu;

import java.util.ArrayList;
import java.util.Map;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;

/**
 * Port of the Name/Contacts and Feeder/Transformer part of Compiere <code>org.compiere.lesco.pbl_cls_CU_ViewDetails</code> (E:\lesco,
 * 8527 lines): it loads a saved Customer Updates document back into its window, for Edit (window 1000341 / 1000833) and View Details
 * (read-only windows 1000734 / 1000835) of the Customer Updates Queue.
 * <ul>
 * <li>pbl_bln_DelNameContactsWindow / pbl_bln_DelFTWindow (line 7662 / 7848): delete the window rows of one id</li>
 * <li>pbl_bln_LoadNameContacts (line 5601): customer details + meters, correction row from the document's TBL_PERSONALINFO (current
 * version), approval row, buttons row with DOCID / STATUS / CANSUBMIT; commit or rollback</li>
 * <li>pbl_bln_LoadFT (line 4918): same with the correction row from TBL_CUSTOMER / TBL_CONNECTIONINFO (current version)</li>
 * <li>pbl_bln_DelReferenceNoWindow / pbl_bln_LoadReferenceNo (line 7752 / 4608): Correction of Reference No, windows 1000349 / 1000736</li>
 * <li>pbl_bln_DelUnRegisteredConsumers / pbl_bln_LoadUnRegisteredConsumers (Compiere.jar): Un Registered Consumers, window 1000808 (queue
 * Edit + View Details, Finalized View Details)</li>
 * </ul>
 * The other document types of the Compiere class are not ported yet.
 * <p>
 * Same SQL as Compiere. Differences: ' in a text value is doubled; ids come from the same Oracle sequences through CsSequence.
 * Kept as in Compiere: the Feeder/Transformer reference no is "B_ID-OU_ID-consumer no" without its last character (Compiere cuts it
 * with substring(0, length-1)); it is only shown, Submit of an edited document uses the reference no of the customer details.
 */
public class pbl_cls_CU_ViewDetails {

	/** the new CU_NAMECONTACTS_DETAIL_ID (window record to open) */
	public int m_int_recid = 0;

	// ---------------------------------------------------------------- delete the window rows

	/** was pbl_bln_DelNameContactsWindow */
	public boolean pbl_bln_DelNameContactsWindow(pbl_cls_Document p_Doc, int p_int_recID) {
		return delete(p_Doc, p_int_recID, "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history",
				"cu_namecontacts_correction", "cu_namecontacts_approval", "cu_namecontacts_buttons");
	}

	/** was pbl_bln_DelFTWindow */
	public boolean pbl_bln_DelFTWindow(pbl_cls_Document p_Doc, int p_int_recID) {
		return delete(p_Doc, p_int_recID, "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history",
				"cu_refno_correction", "cu_namecontacts_approval", "cu_ft_buttons");
	}

	private static boolean delete(pbl_cls_Document d, int id, String... tables) {
		boolean ok = true;
		for (String t : tables) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction("delete from " + t + " where CU_NAMECONTACTS_DETAIL_ID=" + id);
		}
		return ok;
	}

	// ---------------------------------------------------------------- Correction of Name/Contacts

	/** was pbl_bln_LoadNameContacts(p_obj_UserData, p_int_CU_Doc_ID, p_int_CanSubmit) */
	public boolean pbl_bln_LoadNameContacts(pbl_cls_Document d, int docId, int canSubmit) {
		int version = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + docId);
		String status = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select docs_name from tbl_doc_status where docs_id=(select doc_docs_id_ref from tbl_doc_index where doc_id=" + docId + ")");
		int custId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref=" + docId);

		if (!d.pbl_bln_canIAddMoreTable())
			return false; // PersonalInfo table could not be added
		d.pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + docId + " and upi_version=" + version);
		if (!d.pbl_bln_isNextRowAvailable("tbl_personalinfo"))
			return false; // PersonalInfo record Not Found in DataBase
		if (!customerOk(custId))
			return false;

		int detailId = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		ArrayList<String> custDetails = customerDetails(custId, detailId);
		if (custDetails == null)
			return false;
		custDetails.add("UPDATE CU_NAMECONTACTS_DETAIL  SET  ACR_DOC_ID_REF =" + docId + " WHERE CU_NAMECONTACTS_DETAIL_ID = " + detailId);

		String pi = "tbl_personalinfo";
		int correctionId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_CORRECTION);
		String insCorrection = "insert into CU_NAMECONTACTS_CORRECTION(CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_CORRECTION_ID,NAME,RELATIONTYPE,"
				+ "RELATIONNAME,ADDRESSLINE1,ADDRESSLINE2,CITY,AREA,BLOCK,PHONE,CELL,CELL1,CELL2,CELL3,CELL4,FAX,EMAIL,NIC,"
				+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + correctionId + ","
				+ q(d.pbl_str_getData(pi, "UPI_NAME")) + "," + q(d.pbl_str_getData(pi, "UPI_RELATIONTYPE_REF")) + ","
				+ q(d.pbl_str_getData(pi, "UPI_RELATIONNAME")) + "," + q(d.pbl_str_getData(pi, "UPI_ADDRESS1")) + ","
				+ q(d.pbl_str_getData(pi, "UPI_ADDRESS2")) + "," + q(d.pbl_str_getData(pi, "UPI_CTY_ID_REF")) + ","
				+ q(d.pbl_str_getData(pi, "UPI_AREA_AB_ID_REF")) + "," + q(d.pbl_str_getData(pi, "UPI_BLOCK_AB_ID_REF")) + ","
				+ q(d.pbl_str_getData(pi, "UPI_PHONE")) + "," + q(d.pbl_str_getData(pi, "UPI_CELL")) + "," + q(d.pbl_str_getData(pi, "UPI_CELL1"))
				+ "," + q(d.pbl_str_getData(pi, "UPI_CELL2")) + "," + q(d.pbl_str_getData(pi, "UPI_CELL3")) + ","
				+ q(d.pbl_str_getData(pi, "UPI_CELL4")) + "," + q(d.pbl_str_getData(pi, "UPI_FAX")) + "," + q(d.pbl_str_getData(pi, "UPI_EMAIL"))
				+ "," + q(d.pbl_str_getData(pi, "UPI_NIC")) + ",0,0,'Y',sysdate,sysdate,0,0)";
		int approvalId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_APPROVAL);
		int buttonsId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_BUTTONS);
		String insButtons = "Insert into CU_NAMECONTACTS_BUTTONS (CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_BUTTONS_ID,DOCID,STATUS,CANSUBMIT,"
				+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + buttonsId + "," + docId + ","
				+ q(status) + "," + canSubmit + ",0,0,'Y',sysdate,sysdate,0,0)";

		// Compiere order: correction, customer details, approval, buttons
		boolean ok = d.pbl_bln_AddToTransaction(insCorrection);
		for (String sql : custDetails) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction(sql);
		}
		if (ok)
			ok = d.pbl_bln_AddToTransaction(approval(detailId, approvalId));
		if (ok)
			ok = d.pbl_bln_AddToTransaction(insButtons);
		return commit(d, ok);
	}

	// ---------------------------------------------------------------- Change of Feeder & Transformer

	/** was pbl_bln_LoadFT(p_obj_UserData, p_int_CU_Doc_ID, p_int_CanSubmit) */
	public boolean pbl_bln_LoadFT(pbl_cls_Document d, int docId, int canSubmit) {
		int version = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + docId);
		String status = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select docs_name from tbl_doc_status where docs_id=(select doc_docs_id_ref from tbl_doc_index where doc_id=" + docId + ")");
		int custId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref=" + docId);

		if (!d.pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + docId + " and ucust_version=" + version))
			return false;
		if (!d.pbl_bln_isNextRowAvailable("tbl_customer"))
			return false; // TBL_Customer record Not Found
		if (!d.pbl_bln_addNewTable("tbl_connectioninfo",
				"select * from tbl_connectioninfo where uci_doc_id_ref=" + docId + " and uci_version=" + version))
			return false;
		if (!d.pbl_bln_isNextRowAvailable("tbl_connectioninfo"))
			return false; // Tbl_ConnectionInfo record Not Found
		if (!customerOk(custId))
			return false;
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from tbl_md_customers where cust_id=" + custId);
		int ouId = pbl_cls_DBChecks.getInt(c, "CUST_OU_ID_REF");

		int detailId = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		ArrayList<String> custDetails = customerDetails(custId, detailId);
		if (custDetails == null)
			return false;
		custDetails.add("UPDATE CU_NAMECONTACTS_DETAIL  SET  ACR_DOC_ID_REF =" + docId + " WHERE CU_NAMECONTACTS_DETAIL_ID = " + detailId);

		String refNo = d.pbl_str_getData("tbl_customer", "ucust_b_id_ref") + "-" + d.pbl_str_getData("tbl_customer", "ucust_ou_id_ref") + "-"
				+ d.pbl_str_getData("tbl_customer", "ucust_consumerno");
		refNo = refNo.substring(0, refNo.length() - 1); // kept as in Compiere
		String fId = d.pbl_str_getData("tbl_connectioninfo", "uci_f_id_ref");
		String dtId = d.pbl_str_getData("tbl_connectioninfo", "uci_dt_id_ref");

		int correctionId = CsSequence.nextId(pbl_cls_FTDocument.SEQ_CORRECTION);
		String insCorrection = "insert into CU_REFNO_CORRECTION(CU_NAMECONTACTS_DETAIL_ID,CU_REFNO_CORRECTION_ID,REFERENCENO,FEEDER,TRANSFORMER,"
				+ "SUBDIV,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + correctionId + ","
				+ q(refNo) + "," + q(fId) + "," + q(dtId) + "," + ouId + ",0,0,'Y',sysdate,sysdate,0,0)";
		int approvalId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_APPROVAL);
		int buttonsId = CsSequence.nextId(pbl_cls_FTDocument.SEQ_BUTTONS);
		String insButtons = "Insert into CU_FT_BUTTONS (CU_NAMECONTACTS_DETAIL_ID,CU_FT_BUTTONS_ID,DOCID,STATUS,CANSUBMIT,AD_CLIENT_ID,AD_ORG_ID,"
				+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + buttonsId + "," + docId + "," + q(status) + ","
				+ canSubmit + ",0,0,'Y',sysdate,sysdate,0,0)";

		boolean ok = d.pbl_bln_AddToTransaction(insCorrection);
		for (String sql : custDetails) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction(sql);
		}
		if (ok)
			ok = d.pbl_bln_AddToTransaction(approval(detailId, approvalId));
		if (ok)
			ok = d.pbl_bln_AddToTransaction(insButtons);
		return commit(d, ok);
	}

	// ---------------------------------------------------------------- Correction of Reference No

	/** was pbl_bln_DelReferenceNoWindow (line 7752) */
	public boolean pbl_bln_DelReferenceNoWindow(pbl_cls_Document p_Doc, int p_int_recID) {
		return delete(p_Doc, p_int_recID, "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history",
				"cu_refno_correction", "cu_namecontacts_approval", "cu_refno_buttons");
	}

	/**
	 * was pbl_bln_LoadReferenceNo(p_obj_UserData, p_int_CU_Doc_ID, p_int_CanSubmit) (line 4608): as LoadFT, but the reference no
	 * "B_ID-OU_ID-consumer no" of the document is not cut and the sub-division is the document's OU.
	 */
	public boolean pbl_bln_LoadReferenceNo(pbl_cls_Document d, int docId, int canSubmit) {
		int version = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + docId);
		String status = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select docs_name from tbl_doc_status where docs_id=(select doc_docs_id_ref from tbl_doc_index where doc_id=" + docId + ")");
		int custId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref=" + docId);

		if (!d.pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + docId + " and ucust_version=" + version))
			return false;
		if (!d.pbl_bln_isNextRowAvailable("tbl_customer"))
			return false; // TBL_Customer record Not Found
		if (!d.pbl_bln_addNewTable("tbl_connectioninfo",
				"select * from tbl_connectioninfo where uci_doc_id_ref=" + docId + " and uci_version=" + version))
			return false;
		if (!d.pbl_bln_isNextRowAvailable("tbl_connectioninfo"))
			return false; // Tbl_ConnectionInfo record Not Found
		if (!customerOk(custId))
			return false;

		int detailId = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		ArrayList<String> custDetails = customerDetails(custId, detailId);
		if (custDetails == null)
			return false;
		custDetails.add("UPDATE CU_NAMECONTACTS_DETAIL  SET  ACR_DOC_ID_REF =" + docId + " WHERE CU_NAMECONTACTS_DETAIL_ID = " + detailId);

		String ouId = d.pbl_str_getData("tbl_customer", "ucust_ou_id_ref");
		String refNo = d.pbl_str_getData("tbl_customer", "ucust_b_id_ref") + "-" + ouId + "-" + d.pbl_str_getData("tbl_customer", "ucust_consumerno");
		String fId = d.pbl_str_getData("tbl_connectioninfo", "uci_f_id_ref");
		String dtId = d.pbl_str_getData("tbl_connectioninfo", "uci_dt_id_ref");

		int correctionId = CsSequence.nextId(pbl_cls_FTDocument.SEQ_CORRECTION);
		String insCorrection = "insert into CU_REFNO_CORRECTION(CU_NAMECONTACTS_DETAIL_ID,CU_REFNO_CORRECTION_ID,REFERENCENO,FEEDER,TRANSFORMER,"
				+ "SUBDIV,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + correctionId + ","
				+ q(refNo) + "," + q(fId) + "," + q(dtId) + "," + q(ouId) + ",0,0,'Y',sysdate,sysdate,0,0)";
		int approvalId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_APPROVAL);
		int buttonsId = CsSequence.nextId(pbl_cls_ReferenceNoDocument.SEQ_BUTTONS);
		String insButtons = "Insert into CU_REFNO_BUTTONS (CU_NAMECONTACTS_DETAIL_ID,CU_REFNO_BUTTONS_ID,DOCID,STATUS,CANSUBMIT,AD_CLIENT_ID,"
				+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + buttonsId + "," + docId + "," + q(status)
				+ "," + canSubmit + ",0,0,'Y',sysdate,sysdate,0,0)";

		// Compiere order: correction, customer details, approval, buttons
		boolean ok = d.pbl_bln_AddToTransaction(insCorrection);
		for (String sql : custDetails) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction(sql);
		}
		if (ok)
			ok = d.pbl_bln_AddToTransaction(approval(detailId, approvalId));
		if (ok)
			ok = d.pbl_bln_AddToTransaction(insButtons);
		return commit(d, ok);
	}

	// ---------------------------------------------------------------- helpers

	/**
	 * Compiere read TBL_MD_CUSTOMERS into unused variables; only a row with an empty connection date failed the load
	 * (rs.getDate(...).toString() threw). No row: only a log line.
	 */
	private static boolean customerOk(int custId) {
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from tbl_md_customers where cust_id=" + custId);
		return c == null || c.get("CUST_DATEOFCONNECTION") != null;
	}

	/** was new pbl_cls_CustomerDetailsLoader().pbl_bln_LoadCustomerDetails(custId, detailId, PARENT_TAB) */
	private static ArrayList<String> customerDetails(int custId, int detailId) {
		try {
			return Cp52CustomerDetails.loadCustomerDetails(custId, detailId);
		} catch (Exception e) {
			e.printStackTrace();
			return null;
		}
	}

	private static String approval(int detailId, int approvalId) {
		return "Insert into CU_NAMECONTACTS_APPROVAL (CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_APPROVAL_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,"
				+ "CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + approvalId + ",0,0,'Y',sysdate,sysdate,0,0)";
	}

	// ---------------------------------------------------------------- Un Registered Consumers (window 1000808, Step 8)

	/** was pbl_bln_DelUnRegisteredConsumers(p_Doc, p_int_recID) (sic: the queue / finalized filter id is used as CU_CP136D_ID) */
	public boolean pbl_bln_DelUnRegisteredConsumers(pbl_cls_Document p_Doc, int p_int_recID) {
		return p_Doc.pbl_bln_AddToTransaction("delete from CU_CP136D where CU_CP136D_ID=" + p_int_recID);
	}

	/**
	 * was pbl_bln_LoadUnRegisteredConsumers(p_obj_UserData, p_int_CU_Doc_ID, p_int_CanSubmit) (Compiere.jar = E:\lesco): one CU_CP136D row
	 * from the current version of TBL_CUSTOMER, TBL_CONNECTIONINFO, TBL_PERSONALINFO, TBL_CUSTOMERBILLADJUSTMENT and the billing detail
	 * with component 14; new id = m_int_recid (Compiere DB.getNextID(ctx, "CU_CP136D") = CU_CP136D_SEQ). Reference no "B_ID-OU_ID-consumer
	 * no"; the stored neighbour reference no "BB-SUBDIV_CODE-CCCCCCC" (UCUST_OLD_REFNO) is turned back into "B-OU_ID-CCCCCCC". The button
	 * flags come from the document status (p_int_CanSubmit is not used, as in Compiere): 18 Submitted = Submit 'N', Approve / Allow Edit /
	 * Reject 'Y'; 7 Editing Allowed = Submit 'Y', others 'N'; any other status = all 'N'. Commit or rollback.
	 */
	public boolean pbl_bln_LoadUnRegisteredConsumers(pbl_cls_Document p_obj_UserData, int p_int_CU_Doc_ID, int p_int_CanSubmit) {
		int int_CURRENT_VERSION = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + p_int_CU_Doc_ID);
		int int_STATUS = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_docs_id_ref from tbl_doc_index where doc_id=" + p_int_CU_Doc_ID);
		String[][] sets = { { "tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + p_int_CU_Doc_ID + " and ucust_version=" },
				{ "tbl_connectioninfo", "select * from tbl_connectioninfo where uci_doc_id_ref=" + p_int_CU_Doc_ID + " and uci_version=" },
				{ "tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + p_int_CU_Doc_ID + " and upi_version=" },
				{ "tbl_CustomerBillAdjustment",
						"select * from tbl_CustomerBillAdjustment where UCBILLA_DOC_ID_REF=" + p_int_CU_Doc_ID + " and UCBILLA_VERSION=" },
				{ "tbl_Component", "SELECT * FROM TBL_BILLINGDETAIL inner join TBL_BILLEDCOMPONENTS on UBILLC_UBILLD_ID_REF = UBILLD_ID "
						+ "WHERE UBILLC_BC_ID_REF = 14 and UBILLD_DOC_ID_REF =" + p_int_CU_Doc_ID + " and UBILLD_VERSION=" } };
		for (String[] s : sets) {
			if (!p_obj_UserData.pbl_bln_addNewTable(s[0], s[1] + int_CURRENT_VERSION) || !p_obj_UserData.pbl_bln_isNextRowAvailable(s[0])) {
				org.compiere.util.CLogger.getCLogger(getClass()).warning(s[0] + " record Not Found for document " + p_int_CU_Doc_ID);
				return false;
			}
		}
		int int_CU_CP136D_ID = m_int_recid = CsSequence.nextId("CU_CP136D_SEQ");
		String str_RefNo_FromDoc = p_obj_UserData.pbl_str_getData("tbl_customer", "ucust_b_id_ref") + "-"
				+ p_obj_UserData.pbl_str_getData("tbl_customer", "ucust_ou_id_ref") + "-" + p_obj_UserData.pbl_str_getData("tbl_customer", "ucust_consumerno");
		String str_neighbourRefno = p_obj_UserData.pbl_str_getData("tbl_customer", "UCUST_OLD_REFNO");
		String str_F_ID = p_obj_UserData.pbl_str_getData("tbl_connectioninfo", "uci_f_id_ref");
		String str_Tariff = p_obj_UserData.pbl_str_getData("tbl_connectioninfo", "UCI_TRF_ID_REF");
		String str_NIC = p_obj_UserData.pbl_str_getData("tbl_personalinfo", "UPI_NIC");
		String str_Name = p_obj_UserData.pbl_str_getData("tbl_personalinfo", "UPI_NAME");
		String str_RelationType = p_obj_UserData.pbl_str_getData("tbl_personalinfo", "UPI_RELATIONTYPE_REF");
		String str_RelationName = p_obj_UserData.pbl_str_getData("tbl_personalinfo", "UPI_RELATIONNAME");
		String str_Address1 = p_obj_UserData.pbl_str_getData("tbl_personalinfo", "UPI_ADDRESS1");
		String str_Address2 = p_obj_UserData.pbl_str_getData("tbl_personalinfo", "UPI_ADDRESS2");
		String str_Months = p_obj_UserData.pbl_str_getData("tbl_CustomerBillAdjustment", "UCBILLA_NOOFMONTHS");
		String str_UnitsCharged = p_obj_UserData.pbl_str_getData("tbl_CustomerBillAdjustment", "UCBILLA_TOTALUNITADJUSTED");
		String str_AmountCharged = p_obj_UserData.pbl_str_getData("tbl_Component", "UBILLC_COMPVALUE");
		int int_Version = Integer.parseInt(p_obj_UserData.pbl_str_getData("tbl_customer", "UCUST_VERSION"));
		String n = str_neighbourRefno == null ? "" : str_neighbourRefno.replace("'", "''");
		p_obj_UserData.prt_vid_setQuery("SELECT \n CASE  WHEN SUBSTR(LPAD('" + n + "', 16, '0'), 1, 1) = '0' THEN SUBSTR(LPAD('" + n
				+ "', 16, '0'), 2, 1) ELSE SUBSTR(LPAD('" + n + "', 16, '0'), 1, 2) END||'-'||subdiv_id||'-'||SUBSTR(LPAD('" + n
				+ "',16,0),10,7) NEI \n" + " FROM DUAL \n" + " inner join vu_subdiv_hierarchy on subdiv_code = SUBSTR(LPAD('" + n + "',16,0),4,5) ");
		String str_Nei = p_obj_UserData.pbl_bln_executeQuery(1);
		String flags = "case when " + int_STATUS + " = 18 then 'N' else case when " + int_STATUS + " = 7 then 'Y' else 'N' end end,";
		String other = "case when " + int_STATUS + " = 18 then 'Y' else case when " + int_STATUS + " = 7 then 'N' else 'N' end end,";
		String str_InsertQuery = "insert into CU_CP136D(CU_CP136D_ID,REFERENCENO,TARIFF,NIC,PERIOD_IN_MONTHS,UNITS_CHARGED,AMOUNT_CHARGED,"
				+ "FEEDER_CODE,CONSUMER_NAME,RELATIONTYPE,RELATION_NAME,ADDRESSLINE1,ADDRESSLINE2,SUBMIT,APPROVE,ALLOWEDIT,REJECT,DOCID,"
				+ "ACR_DOC_ID_REF,VERSION,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY,neighborreferenceno ) values("
				+ int_CU_CP136D_ID + "," + q(str_RefNo_FromDoc) + "," + q(str_Tariff) + "," + q(str_NIC) + "," + q(str_Months) + ","
				+ q(str_UnitsCharged) + "," + q(str_AmountCharged) + "," + q(str_F_ID) + "," + q(str_Name) + "," + q(str_RelationType) + ","
				+ q(str_RelationName) + "," + q(str_Address1) + "," + q(str_Address2) + "," + flags + other + other + other + p_int_CU_Doc_ID
				+ "," + p_int_CU_Doc_ID + "," + int_Version + "," + "0,0,'Y',sysdate,sysdate,0,0 , " + q(str_Nei) + " )";
		return commit(p_obj_UserData, p_obj_UserData.pbl_bln_AddToTransaction(str_InsertQuery));
	}

	// ---------------------------------------------------------------- Occupant CNIC (window 1001118, Step 9)

	/** was pbl_bln_DelOccupant(p_Doc, p_int_recID) (sic: the queue filter id is used as CU_PANEL_FILTER_ID) */
	public boolean pbl_bln_DelOccupant(pbl_cls_Document p_Doc, int p_int_recID) {
		boolean ok = p_Doc.pbl_bln_AddToTransaction("delete from cu_panel_filter where CU_PANEL_FILTER_ID=" + p_int_recID);
		if (ok)
			ok = p_Doc.pbl_bln_AddToTransaction("delete from cu_panel_detail where CU_PANEL_FILTER_ID=" + p_int_recID);
		if (ok)
			ok = p_Doc.pbl_bln_AddToTransaction("delete from CU_occupantCNIC where CU_PANEL_FILTER_ID=" + p_int_recID);
		return ok;
	}

	/**
	 * was pbl_bln_LoadOccupantDetail(p_obj_UserData, p_int_CU_Doc_ID, p_int_CanSubmit, wiewtype) (Compiere.jar): the document is in the data
	 * entry tables (TBL_DOC_INDEX_cu_dataentry). New id m_int_recid (Compiere DB.getNextID(ctx, "cu_panel_detail")) for cu_panel_filter,
	 * cu_panel_detail (pbl_cls_CustomerDetailsLoader.pbl_bln_LoadOccupantcustDtail) and CU_occupantCNIC (id from AD_Sequence
	 * "CU_occupantCNIC") with the CNIC / code of the current tbl_occupant_nic version, DOCID, the status name and CANSUBMIT. wiewtype 2 (View
	 * Details) = SUBMIT 'N' (Submit read-only), 1 (Edit) = 'Y'. Commit or rollback.
	 */
	public boolean pbl_bln_LoadOccupantDetail(pbl_cls_Document p_obj_UserData, int p_int_CU_Doc_ID, int p_int_CanSubmit, int wiewtype) {
		int int_CURRENT_VERSION = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index_cu_dataentry where doc_id=" + p_int_CU_Doc_ID);
		String str_STATUS = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select docs_name from tbl_doc_status where docs_id=(select doc_docs_id_ref from tbl_doc_index_cu_dataentry where doc_id="
						+ p_int_CU_Doc_ID + ")");
		int int_CUST_ID = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities_cu_dataentry where doce_doc_id_ref=" + p_int_CU_Doc_ID);
		p_obj_UserData.pbl_bln_addNewTable("tbl_occupant_nic", "select * from tbl_occupant_nic where ONC_DOC_ID_REF=" + p_int_CU_Doc_ID
				+ " and onc_version=" + int_CURRENT_VERSION);
		if (!p_obj_UserData.pbl_bln_isNextRowAvailable("tbl_occupant_nic")) {
			org.compiere.util.CLogger.getCLogger(getClass()).warning("tbl_occupant_nic record Not Found for document " + p_int_CU_Doc_ID);
			return false;
		}
		int int_PannelDetail_ID = m_int_recid = org.compiere.util.DB.getNextID(org.compiere.util.Env.getCtx(), "cu_panel_detail", null);
		java.util.List<String> al_CustDetails;
		try {
			al_CustDetails = Cp52CustomerDetails.loadOccupantPanelDetail(int_CUST_ID, int_PannelDetail_ID, int_PannelDetail_ID);
		} catch (Exception e) { // Compiere: an exception here ended the button with an error
			org.compiere.util.CLogger.getCLogger(getClass()).warning("customer details of " + int_CUST_ID + ": " + e);
			return commit(p_obj_UserData, false);
		}
		al_CustDetails.add("UPDATE CU_occupantCNIC  SET  DOCID =" + p_int_CU_Doc_ID + " WHERE CU_PANEL_FILTER_ID = " + int_PannelDetail_ID);
		int int_occupant_ID = org.compiere.util.DB.getNextID(org.compiere.util.Env.getCtx(), pbl_cls_OccupantDocument.T_OCCUPANT, null);
		String str_InsertQuery2 = "insert into CU_occupantCNIC(cu_occupantcnic_id,  cu_panel_filter_id,  occupant_nic,  CNIC_CODE ,  submit,  docid,  "
				+ "status , CANSUBMIT ,AD_CLIENT_ID, AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_occupant_ID + ","
				+ int_PannelDetail_ID + "," + q(p_obj_UserData.pbl_str_getData("tbl_occupant_nic", "ONC_OCCUPANT_CNIC")) + " ,"
				+ q(p_obj_UserData.pbl_str_getData("tbl_occupant_nic", "ONC_CNIC_CODE")) + "," + (wiewtype == 2 ? "'N'" : "'Y'") + " ,"
				+ p_int_CU_Doc_ID + "," + q(str_STATUS) + "," + p_int_CanSubmit + "," + "0,0,'Y',sysdate,sysdate,0,0)";
		String str_InsertQuery3 = "insert into cu_panel_filter(cu_panel_filter_id, customerid, detail_occupant, AD_CLIENT_ID, AD_ORG_ID,ISACTIVE,"
				+ "CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_PannelDetail_ID + ","
				+ q(p_obj_UserData.pbl_str_getData("tbl_occupant_nic", "ONC_CUSTOMER_ID")) + ", 'N'," + "0,0,'Y',sysdate,sysdate,0,0)";
		boolean ok = p_obj_UserData.pbl_bln_AddToTransaction(str_InsertQuery2);
		if (ok)
			ok = p_obj_UserData.pbl_bln_AddToTransaction(str_InsertQuery3);
		for (String sql : al_CustDetails)
			if (ok)
				ok = p_obj_UserData.pbl_bln_AddToTransaction(sql);
		return commit(p_obj_UserData, ok);
	}

	/** Compiere: commit when every statement worked, else rollback */
	private static boolean commit(pbl_cls_Document d, boolean ok) {
		if (ok)
			return d.pbl_bln_CommitTransaction();
		d.pbl_bln_RollbackTransaction();
		return false;
	}

	/** was pvt_MakeQueryValue (iDempiere: ' doubled) */
	private static String q(String v) {
		return pbl_cls_NameContactsDocument.q(v);
	}
}
