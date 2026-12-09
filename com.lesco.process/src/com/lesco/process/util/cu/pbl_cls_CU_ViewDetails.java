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
