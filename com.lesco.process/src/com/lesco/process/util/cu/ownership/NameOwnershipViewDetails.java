package com.lesco.process.util.cu.ownership;

import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_NameContactsDocument;
import com.lesco.process.util.cu.pbl_cls_NameOwnershipDocument;

/**
 * Port of the Change of Name (Ownership) part of Compiere <code>org.compiere.lesco.pbl_cls_CU_ViewDetails</code> (E:\lesco): it loads
 * a saved document of type 11 back into window 1000355 (Edit from the Customer Updates Queue, CANSUBMIT 1) or the read-only window
 * 1000738 (View Details, CANSUBMIT 0).
 * <ul>
 * <li>pbl_bln_DelNameOwnershipWindow (line 7797): delete the window rows of one id (CU_BG rows stay, as in Compiere)</li>
 * <li>pbl_bln_LoadNameOwnership (line 2683): customer details + meters, correction row from TBL_PERSONALINFO (current version, the
 * application letter of the customer), approval row, buttons row with DOCID / STATUS / CANSUBMIT, capital cost row from the security
 * installment (TBL_BILLINSTALLMENT type 13) and UMI_SECURITYMODE, CU_BG rows from TBL_BANKGURANTEE (then APPNO 'G') or one empty row;
 * commit or rollback</li>
 * </ul>
 * Same SQL as Compiere; ' in a text value is doubled. Kept as in Compiere: the approval id comes from the CU_NAMECONTACTS_DETAIL
 * sequence (Compiere: DB.getNextID(ctx, "CU_NAMECONTACTS_DETAIL")); the CU_BG ids of the copied bank guarantees come from the Oracle
 * sequence AD_ORG_ID; the capital cost total is down payment + installments * amount. Difference: the CU_BG_SEQ id is only taken
 * when the empty CU_BG row is inserted (Compiere always took one); a Java error (e.g. a decimal installment amount) returns false
 * (rollback) instead of ending the process.
 */
public class NameOwnershipViewDetails {

	private static final CLogger log = CLogger.getCLogger(NameOwnershipViewDetails.class);

	/** the new CU_NAMECONTACTS_DETAIL_ID (window record to open) */
	public int m_int_recid = 0;

	/** was pbl_bln_DelNameOwnershipWindow (line 7797) */
	public boolean pbl_bln_DelNameOwnershipWindow(pbl_cls_Document p_Doc, int p_int_recID) {
		String[] tables = { "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history", "cu_namecontacts_correction",
				"cu_capitalcost", "cu_namecontacts_approval", "cu_ownership_buttons" };
		boolean ok = true;
		for (String t : tables) {
			if (ok)
				ok = p_Doc.pbl_bln_AddToTransaction("delete from " + t + " where CU_NAMECONTACTS_DETAIL_ID=" + p_int_recID);
		}
		return ok;
	}

	/** was pbl_bln_LoadNameOwnership(p_obj_UserData, p_int_CU_Doc_ID, p_int_CanSubmit) (line 2683) */
	public boolean pbl_bln_LoadNameOwnership(pbl_cls_Document d, int docId, int canSubmit) {
		try {
			return load(d, docId, canSubmit);
		} catch (RuntimeException e) {
			log.log(Level.WARNING, "LoadNameOwnership " + docId, e);
			d.pbl_bln_RollbackTransaction();
			return false;
		}
	}

	private boolean load(pbl_cls_Document d, int docId, int canSubmit) {
		int version = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + docId);
		String status = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select docs_name from tbl_doc_status where docs_id=(select doc_docs_id_ref from tbl_doc_index where doc_id=" + docId + ")");
		int custId = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref=" + docId);

		if (!d.pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + docId + " and upi_version=" + version))
			return false; // Tbl_PersonalInfo table could not be added
		if (!d.pbl_bln_isNextRowAvailable("tbl_personalinfo"))
			return false; // Tbl_Personalinfo record Not Found
		if (!d.pbl_bln_addNewTable("tbl_bankgurantee", "select * from tbl_bankgurantee where bg_doc_id_ref=" + docId + " and bg_version=" + version))
			return false; // Tbl_BankGurantee table could not be added
		if (d.pbl_bln_canIAddMoreTable())
			d.pbl_bln_addNewTable("securityAmount", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + docId
					+ " and UBI_INSTALLMENTTYPE=13 and UBI_VERSION=" + version + "");
		if (d.pbl_bln_canIAddMoreTable())
			d.pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where UMI_DOC_ID_rEF=" + docId + " and UMI_VERSION=" + version + "");

		// master data: only the application letter is used; an empty connection date / application no failed the load in Compiere
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from tbl_md_customers where cust_id=" + custId);
		String str_APPNO_LETTER = "";
		if (c != null) {
			Object appNo = c.get("CUST_APPLICATIONNO");
			if (c.get("CUST_DATEOFCONNECTION") == null || appNo == null || appNo.toString().isEmpty())
				return false;
			str_APPNO_LETTER = "" + appNo.toString().charAt(0);
		}

		int detailId = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		ArrayList<String> custDetails;
		try {
			custDetails = Cp52CustomerDetails.loadCustomerDetails(custId, detailId);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + custId, e);
			return false;
		}
		custDetails.add("UPDATE CU_NAMECONTACTS_DETAIL  SET  ACR_DOC_ID_REF =" + docId + " WHERE CU_NAMECONTACTS_DETAIL_ID = " + detailId);

		String pi = "tbl_personalinfo";
		int correctionId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_CORRECTION);
		String str_InsertQuery2 = "insert into CU_NAMECONTACTS_CORRECTION(" + "CU_NAMECONTACTS_DETAIL_ID," + "CU_NAMECONTACTS_CORRECTION_ID,"
				+ "NAME," + "RELATIONTYPE," + "RELATIONNAME," + "PHONE," + "CELL," + "CELL1," + "CELL2," + "CELL3," + "CELL4," + "FAX," + "EMAIL,"
				+ "NIC," + "GSTNO," + "NTN," + "APPNO," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY,"
				+ "UPDATEDBY) values(" + detailId + "," + correctionId + "," + q(d.pbl_str_getData(pi, "upi_name")) + ","
				+ q(d.pbl_str_getData(pi, "upi_relationtype_ref")) + "," + q(d.pbl_str_getData(pi, "upi_relationname")) + ","
				+ q(d.pbl_str_getData(pi, "upi_phone")) + "," + q(d.pbl_str_getData(pi, "upi_cell")) + "," + q(d.pbl_str_getData(pi, "upi_cell1"))
				+ "," + q(d.pbl_str_getData(pi, "upi_cell2")) + "," + q(d.pbl_str_getData(pi, "upi_cell3")) + ","
				+ q(d.pbl_str_getData(pi, "upi_cell4")) + "," + q(d.pbl_str_getData(pi, "upi_fax")) + "," + q(d.pbl_str_getData(pi, "upi_email"))
				+ "," + q(d.pbl_str_getData(pi, "upi_nic")) + "," + q(d.pbl_str_getData(pi, "upi_gst")) + "," + q(d.pbl_str_getData(pi, "upi_ntn"))
				+ "," + q(str_APPNO_LETTER) + "," + "0,0,'Y',sysdate,sysdate,0,0)";

		// capital cost and security
		int capitalCostId = CsSequence.nextId(pbl_cls_NameOwnershipDocument.SEQ_CAPITALCOST);
		String UBI_DOWNPAYMENT_S = "''", UBI_NOOFINSTALLMENT_S = "''", UBI_AMOUNTPERINSTALLMENTS_S = "''", UBI_bankCode_S = "''";
		String SECURITYINVOLVED = "'N'";
		int total_security = 0;
		String UBI_Paymentdate_S = "";
		int int_securityMode = 0;
		String s = "securityAmount";
		if (d.pbl_bln_isNextRowAvailable(s)) {
			UBI_DOWNPAYMENT_S = d.pbl_str_getData(s, "UBI_DOWNPAYMENT");
			UBI_NOOFINSTALLMENT_S = d.pbl_str_getData(s, "UBI_NOOFINSTALLMENT");
			UBI_AMOUNTPERINSTALLMENTS_S = d.pbl_str_getData(s, "UBI_AMOUNTPERINSTALLMENTS");
			UBI_bankCode_S = d.pbl_str_getData(s, "UBI_BB_ID_REF");
			UBI_Paymentdate_S = d.pbl_str_getData(s, "UBI_PAYMENTDATE");
			total_security = Integer.parseInt(nz(UBI_DOWNPAYMENT_S)) + Integer.parseInt(nz(UBI_NOOFINSTALLMENT_S)) * Integer.parseInt(nz(UBI_AMOUNTPERINSTALLMENTS_S));
			if (total_security > 0)
				SECURITYINVOLVED = "'Y'";
		}
		if (d.pbl_bln_isNextRowAvailable("tbl_miscinfo"))
			int_securityMode = Integer.parseInt(d.pbl_str_getData("tbl_miscinfo", "UMI_SECURITYMODE"));
		String str_InsertQuery5 = "Insert into CU_CAPITALCOST (" + "CU_NAMECONTACTS_DETAIL_ID," + "CU_CAPITALCOST_ID," + "SECURITY_MODE , "
				+ "TOTAL_S," + "DOWNPAYMENT_S," + "INSTALLMENT_S," + "AMOUNTPERINSTALLMENT_S," + "DOWNPAYMENTDATE_S," + "BANKCODE_S,"
				+ "SECURITYINVOLVED," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values("
				+ detailId + "," + capitalCostId + "," + int_securityMode + "," + total_security + "," + UBI_DOWNPAYMENT_S + ","
				+ UBI_NOOFINSTALLMENT_S + "," + UBI_AMOUNTPERINSTALLMENTS_S + "," + "to_date('" + UBI_Paymentdate_S + "','YYYY-MM-DD'),"
				+ UBI_bankCode_S + "," + SECURITYINVOLVED + "," + "0,0,'Y',sysdate,sysdate,0,0)";

		// bank guarantees of the document, or one empty row
		String str_InsertQuery6, str_UpdateQuery = null;
		if (d.pbl_bln_isNextRowAvailable("TBL_BANKGURANTEE")) {
			str_InsertQuery6 = "insert into CU_BG(" + "CU_BG_ID," + "CU_NAMECONTACTS_DETAIL_ID," + "BG_INVOLVED," + "BANK_NAME," + "AMOUNT,"
					+ "START_DATE," + "EXPIRY_DATE," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY,"
					+ "UPDATEDBY)  select  AD_ORG_ID.nextval ," + detailId + "," + "'Y'," + " BG_BANK_NAME," + "BG_AMOUNT,BG_START_DATE , BG_EXPIRY_DATE ,"
					+ "0,0,'Y',sysdate,sysdate,0,0" + " FROM TBL_BANKGURANTEE where bg_doc_id_ref=" + docId + " and bg_version=" + version;
			str_UpdateQuery = "update CU_NAMECONTACTS_CORRECTION set APPNO = 'G' where CU_NAMECONTACTS_DETAIL_ID = " + detailId;
		} else {
			int bgId = CsSequence.nextId(pbl_cls_NameOwnershipDocument.SEQ_BG);
			str_InsertQuery6 = "Insert into cu_bg (" + "CU_BG_ID," + "CU_NAMECONTACTS_DETAIL_ID," + "APPNO," + "AD_CLIENT_ID," + "AD_ORG_ID,"
					+ "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + bgId + "," + detailId + ","
					+ pbl_cls_NameOwnershipDocument.text(str_APPNO_LETTER) + "," + "0,0,'Y',sysdate,sysdate,0,0)";
		}

		// kept as in Compiere: the approval id from the CU_NAMECONTACTS_DETAIL sequence
		int approvalId = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		String str_InsertQuery3 = "Insert into CU_NAMECONTACTS_APPROVAL (" + "CU_NAMECONTACTS_DETAIL_ID," + "CU_NAMECONTACTS_APPROVAL_ID,"
				+ "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values(" + detailId + ","
				+ approvalId + "," + "0,0,'Y',sysdate,sysdate,0,0)";
		int buttonsId = CsSequence.nextId(pbl_cls_NameOwnershipDocument.SEQ_BUTTONS);
		String str_InsertQuery4 = "Insert into CU_OWNERSHIP_BUTTONS (" + "CU_NAMECONTACTS_DETAIL_ID," + "CU_OWNERSHIP_BUTTONS_ID," + "DOCID,"
				+ "STATUS," + "CANSUBMIT," + "AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED," + "CREATEDBY," + "UPDATEDBY) values("
				+ detailId + "," + buttonsId + "," + docId + "," + q(status) + "," + canSubmit + "," + "0,0,'Y',sysdate,sysdate,0,0)";

		// Compiere order: correction, customer details, approval, buttons, capital cost, bank guarantee, APPNO 'G'
		boolean ok = d.pbl_bln_AddToTransaction(str_InsertQuery2);
		for (String sql : custDetails) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction(sql);
		}
		for (String sql : new String[] { str_InsertQuery3, str_InsertQuery4, str_InsertQuery5, str_InsertQuery6, str_UpdateQuery }) {
			if (ok && sql != null)
				ok = d.pbl_bln_AddToTransaction(sql);
		}
		if (ok)
			return d.pbl_bln_CommitTransaction();
		d.pbl_bln_RollbackTransaction();
		return false;
	}

	private static String nz(String v) {
		return v == null ? "0" : v;
	}

	private static String q(String v) {
		return pbl_cls_NameOwnershipDocument.q(v);
	}
}
