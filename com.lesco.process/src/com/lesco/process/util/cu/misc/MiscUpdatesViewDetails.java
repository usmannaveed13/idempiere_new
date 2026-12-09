package com.lesco.process.util.cu.misc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_MiscUpdatesDocument;
import com.lesco.process.util.cu.pbl_cls_NameContactsDocument;

/**
 * The Miscellaneous Updates (document type 13) part of Compiere <code>org.compiere.lesco.pbl_cls_CU_ViewDetails</code> (E:\lesco lines
 * 1662-2550 and 7871; the jar text is identical, D:\lesco_fixes\q\misc\vd_jar.java): fills window 1000372 (Edit, CANSUBMIT 1) or the
 * read-only window 1000740 (View Details, CANSUBMIT 0) from a document of the Customer Updates Queue. Called by
 * CustomerUpdatesFilter.openDocument; the commit / rollback is done here, as in Compiere.
 * <p>
 * Kept as in Compiere: the zero rows of other charges come from <code>tbl_md_othercharge</code>, which does not exist in LESCO, so
 * that step is skipped; a customer-type attribute id is taken from the sequence for every attribute of the customer type, also for
 * those that are not inserted; the return value of the window delete inside the load is ignored.
 * <p>
 * Intended differences: record ids from the Oracle sequences &lt;TABLE&gt;_SEQ (CsSequence) instead of DB.getNextID; the unused
 * CABLE_OPERATER_HEADER id and the unused reference no text are not made; a RuntimeException (Compiere: uncaught, e.g. no execution
 * date or a capital cost amount with decimals) rolls back and returns false.
 */
public class MiscUpdatesViewDetails {

	private static final CLogger log = CLogger.getCLogger(MiscUpdatesViewDetails.class);

	/** the new CU_NAMECONTACTS_DETAIL_ID (window record) */
	public int m_int_recid = 0;

	/** was pbl_bln_DelMiscUpdatesWindow (E:\lesco line 7871) */
	public boolean pbl_bln_DelMiscUpdatesWindow(pbl_cls_Document p_Doc, int p_int_recID) {
		String[] tables = { "cu_namecontacts_detail", "cu_namecontacts_meters", "cu_namecontacts_history", "cu_misc_execdate",
				"cu_misc_cus_attributes", "cu_connectioninfo", "cu_othercharges", "cu_othercharges_detail", "cu_capitalcost",
				"cu_namecontacts_approval", "cu_misc_buttons", "cu_bg" };
		boolean bln_IsDeleted = true;
		for (String t : tables) {
			if (bln_IsDeleted)
				bln_IsDeleted = p_Doc.pbl_bln_AddToTransaction("delete from " + t + " where CU_NAMECONTACTS_DETAIL_ID=" + p_int_recID);
		}
		return bln_IsDeleted;
	}

	/**
	 * was pbl_bln_LoadMiscUpdates(p_obj_UserData, p_int_CU_Doc_ID, p_int_CanSubmit) (E:\lesco line 1662): window rows from the current
	 * version of the document; commits on success, else rolls back.
	 */
	public boolean pbl_bln_LoadMiscUpdates(pbl_cls_Document d, int docId, int canSubmit) {
		try {
			boolean ok = load(d, docId, canSubmit);
			if (ok)
				d.pbl_bln_CommitTransaction();
			else
				d.pbl_bln_RollbackTransaction();
			return ok;
		} catch (RuntimeException e) {
			log.log(Level.WARNING, "LoadMiscUpdates " + docId, e);
			d.pbl_bln_RollbackTransaction();
			return false;
		}
	}

	/** the statements of the load; false = a table / row is missing or a statement failed (the caller rolls back) */
	private boolean load(pbl_cls_Document d, int p_int_CU_Doc_ID, int p_int_CanSubmit) {
		int v = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + p_int_CU_Doc_ID);
		String str_EXECUTIONDATE = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("select doc_executiondate from tbl_doc_index where doc_id="
				+ p_int_CU_Doc_ID);
		String str_STATUS = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
				"select docs_name from tbl_doc_status where docs_id=(select doc_docs_id_ref from tbl_doc_index where doc_id=" + p_int_CU_Doc_ID + ")");
		int int_CUST_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref="
				+ p_int_CU_Doc_ID);

		if (!d.pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + p_int_CU_Doc_ID + " and ucust_version=" + v)
				|| !d.pbl_bln_isNextRowAvailable("tbl_customer"))
			return false; // TBL_Customer record Not Found
		if (!d.pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + p_int_CU_Doc_ID + " and upi_version="
				+ v) || !d.pbl_bln_isNextRowAvailable("tbl_personalinfo"))
			return false; // Tbl_Personalinfo record Not Found
		if (!d.pbl_bln_addNewTable("tbl_connectioninfo", "select TBL_CONNECTIONINFO.*,to_char(UCI_STRN_NO) UCI_STRN_NO_STR from tbl_connectioninfo "
				+ "where uci_doc_id_ref=" + p_int_CU_Doc_ID + " and uci_version=" + v) || !d.pbl_bln_isNextRowAvailable("tbl_connectioninfo"))
			return false; // Tbl_ConnectionInfo record Not Found
		if (!d.pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where umi_doc_id_ref=" + p_int_CU_Doc_ID + " and umi_version=" + v)
				|| !d.pbl_bln_isNextRowAvailable("tbl_miscinfo"))
			return false; // Tbl_MiscInfo record Not Found
		if (!d.pbl_bln_addNewTable("tbl_customertypedetail", "select * from tbl_customertypedetail where uctd_doc_id_ref=" + p_int_CU_Doc_ID
				+ " and uctd_version=" + v))
			return false;
		if (!d.pbl_bln_addNewTable("tbl_otherchargesdetails", "select * from tbl_otherchargesdetails where ucocd_doc_id_ref=" + p_int_CU_Doc_ID
				+ " and ucocd_version=" + v))
			return false;
		if (!d.pbl_bln_addNewTable("tbl_bankgurantee", "select * from tbl_bankgurantee where bg_doc_id_ref=" + p_int_CU_Doc_ID + " and bg_version="
				+ v))
			return false;
		d.pbl_bln_addNewTable("TBL_CABLEINFO", "select * from TBL_CABLEINFO where UCABI_DOC_ID_REF=" + p_int_CU_Doc_ID + " and UCABI_VERSION=" + v);
		d.pbl_bln_addNewTable("TBL_CABLEDETAIL", "select * from TBL_CABLEDETAIL where UCABD_DOC_ID_REF=" + p_int_CU_Doc_ID);
		d.pbl_bln_addNewTable("capitalCost", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_CU_Doc_ID
				+ " and UBI_INSTALLMENTTYPE=12 and UBI_VERSION=" + v);
		d.pbl_bln_addNewTable("securityAmount", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_CU_Doc_ID
				+ " and UBI_INSTALLMENTTYPE=13 and UBI_VERSION=" + v);

		// customer: only an empty connection date / application no fails (Compiere read the values into unused variables)
		String str_APPNO_LETTER = "";
		String str_ConnType = "";
		String str_Tariff = "";
		String str_CustomerQuery = "select * from tbl_md_customers where cust_id=" + int_CUST_ID;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(str_CustomerQuery, null);
			rs = ps.executeQuery();
			if (rs.next()) {
				rs.getDate("CUST_DATEOFCONNECTION").toString();
				str_APPNO_LETTER = String.valueOf(rs.getString("CUST_APPLICATIONNO").charAt(0));
				str_ConnType = rs.getString("CUST_CONNECTIONTYPE");
				str_Tariff = rs.getString("CUST_TRF_ID_REF");
			} else {
				log.warning("No customer row: " + str_CustomerQuery);
			}
		} catch (Exception p_obj_ex) {
			log.log(Level.WARNING, str_CustomerQuery, p_obj_ex);
			return false;
		} finally {
			DB.close(rs, ps);
		}

		int int_NAME_CONTACTS_DETAIL_ID = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		pbl_bln_DelMiscUpdatesWindow(d, int_NAME_CONTACTS_DETAIL_ID); // (result not used in Compiere)
		ArrayList<String> al_CustDetails;
		try {
			al_CustDetails = Cp52CustomerDetails.loadCustomerDetails(int_CUST_ID, int_NAME_CONTACTS_DETAIL_ID);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + int_CUST_ID, e);
			return false;
		}
		al_CustDetails.add("UPDATE CU_NAMECONTACTS_DETAIL  SET  ACR_DOC_ID_REF =" + p_int_CU_Doc_ID + " WHERE CU_NAMECONTACTS_DETAIL_ID = "
				+ int_NAME_CONTACTS_DETAIL_ID);

		String cta = d.pbl_str_getData("tbl_miscinfo", "UMI_CTA_ID_REF");
		int int_CU_MISC_EXECDATE_ID = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_EXECDATE);
		String str_InsertQuery2 = "insert into CU_MISC_EXECDATE(CU_NAMECONTACTS_DETAIL_ID,CU_MISC_EXECDATE_ID,EXECUTIONDATE,PRESENTOCCUPANT,"
				+ "CUSTOMERTYPE,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + ","
				+ int_CU_MISC_EXECDATE_ID + "," + "to_date('" + str_EXECUTIONDATE.substring(0, 10) + "','YYYY-MM-DD'),"
				+ q(d.pbl_str_getData("tbl_miscinfo", "UMI_PRESENTOCCUPANT")) + "," + q(cta) + "," + "0,0,'Y',sysdate,sysdate,0,0)";

		ArrayList<String> al_CTD_Quries = new ArrayList<>();
		ArrayList<String> al_CTD_IDs = new ArrayList<>();
		while (d.pbl_bln_isNextRowAvailable("tbl_customertypedetail")) {
			int cus_attributes_id = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_ATTRIBUTES);
			al_CTD_IDs.add(d.pbl_str_getData("tbl_customertypedetail", "UCTD_CTA_ID_REF"));
			al_CTD_Quries.add("insert into cu_misc_cus_attributes(CU_NAMECONTACTS_DETAIL_ID,CU_MISC_CUS_ATTRIBUTES_ID,CUSTOMERTYPE,ATTRIBUTE,VALUE,"
					+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + ","
					+ cus_attributes_id + "," + q(cta) + "," + q(d.pbl_str_getData("tbl_customertypedetail", "UCTD_CTA_ID_REF")) + ","
					+ q(d.pbl_str_getData("tbl_customertypedetail", "UCTD_CAV_ID_REF")) + "," + "0,0,'Y',sysdate,sysdate,0,0)");
		}
		try {
			// the other attributes of the customer type, without a value
			if (d.pbl_bln_addNewTable("TBL_MD_customertypesattributes", "select * from TBL_MD_customertypesattributes where cta_parent_ref=" + cta)) {
				while (d.pbl_bln_isNextRowAvailable("TBL_MD_customertypesattributes")) {
					// kept as in Compiere: an id is taken also for an attribute that is not inserted
					int cus_attributes_id = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_ATTRIBUTES);
					String str_CTA_ID = d.pbl_str_getData("TBL_MD_customertypesattributes", "CTA_ID");
					boolean bln_IsMatched = false;
					for (String id : al_CTD_IDs) {
						if (str_CTA_ID.equals(String.valueOf(id)))
							bln_IsMatched = true;
					}
					if (!bln_IsMatched)
						al_CTD_Quries.add("insert into cu_misc_cus_attributes(CU_NAMECONTACTS_DETAIL_ID,CU_MISC_CUS_ATTRIBUTES_ID,CUSTOMERTYPE,ATTRIBUTE,"
								+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + ","
								+ cus_attributes_id + "," + q(cta) + "," + q(str_CTA_ID) + "," + "0,0,'Y',sysdate,sysdate,0,0)");
				}
			}
		} catch (Exception ee) {
			log.log(Level.WARNING, "customer type attributes", ee);
		}

		int int_CU_CONNECTIONINFO_ID = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_CONNECTIONINFO);
		String str_InsertQuery3 = "insert into CU_CONNECTIONINFO(CU_NAMECONTACTS_DETAIL_ID,CU_CONNECTIONINFO_ID,CONNECTIONTYPE,TARIFF,GSTNO,NTN,"
				+ "APPNO,ISGSTEXEMPTED,STRNO,GOVTDEPARTMENTCODE,STANDARDCLASSIFICATIONCODE,RURALURBAN,ELECTRICITYDUTY,SEASONALCODE,INCOMETAXCODE,"
				+ "METERRENT,SERVICERENT,TRANSFORMERCODE,SUPPLYPOINTS,NOOFTVSETS,NOOFACS,GST_CODE, ETAX_CODE,  FTAX_CODE,  STAX_CODE, ITS_CODE, "
				+ "RETAILERSALESTAX, ADDITIONALSALESTAX, ADVANCEINCOMETAX , CUST_ISZRIC_CODE , ISAMR ,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,"
				+ "CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_CONNECTIONINFO_ID + "," + q(str_ConnType) + ","
				+ q(str_Tariff) + ", " + q(d.pbl_str_getData("tbl_personalinfo", "UPI_GST")) + "," + q(d.pbl_str_getData("tbl_personalinfo", "UPI_NTN"))
				+ "," + q(ci(d, "UCI_APPNO")) + "," + " case when " + q(ci(d, "UCI_IS_ETAX_EXMT")) + "=1 then 'Y' else 'N' end ,"
				+ q(ci(d, "UCI_STRN_NO_STR")) + "," + q(d.pbl_str_getData("tbl_miscinfo", "UMI_GDC_ID_REF")) + ","
				+ q(d.pbl_str_getData("tbl_miscinfo", "UMI_SCC_ID_REF")) + "," + q(d.pbl_str_getData("tbl_customer", "UCUST_RURALURBAN")) + ","
				+ q(ci(d, "UCI_ELECTRICITYDUTY")) + "," + q(ci(d, "UCI_SEASONALCODE_REF")) + "," + q(ci(d, "UCI_INCOMETAXCODE_REF")) + ","
				+ q(d.pbl_str_getData("tbl_miscinfo", "UMI_METERRENT")) + "," + q(d.pbl_str_getData("tbl_miscinfo", "UMI_SERVICERENT")) + ","
				+ q(ci(d, "UCI_DT_ID_REF")) + "," + q(ci(d, "UCI_SUPPLYPOINTS")) + "," + q(d.pbl_str_getData("tbl_miscinfo", "UMI_NOOFTVSETS")) + ","
				+ q(d.pbl_str_getData("tbl_miscinfo", "UMI_NOOFACS")) + "," + q(ci(d, "UCI_GST_CODE")) + "," + q(ci(d, "UCI_ETAX_CODE")) + ","
				+ q(ci(d, "UCI_FTAX_CODE")) + "," + q(ci(d, "UCI_STAX_CODE")) + "," + q(ci(d, "UCI_ITS_CODE")) + "," + q(ci(d, "UCI_RSTAX_CODE")) + ","
				+ q(ci(d, "UCI_ASTAX_CODE")) + "," + q(ci(d, "UCI_ATAX_CODE")) + "," + " case when " + q(ci(d, "UCI_ZRIC_CODE"))
				+ " in (1,2)  THEN 'Y' ELSE 'N' END ," + q(ci(d, "UCI_ISAMR")) + "," + "0,0,'Y',sysdate,sysdate,0,0)";

		int int_CU_OTHERCHARGES_ID = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_OTHERCHARGES);
		String str_IsOC = "'N'";
		int int_OC = 0;
		try {
			int_OC = Integer.parseInt(d.pbl_str_getData("tbl_miscinfo", "UMI_TOTALOTHERCHARGES"));
			if (int_OC > 0)
				str_IsOC = "'Y'";
		} catch (Exception p_obj_ex) {
			log.fine("TotalOtherCharges: " + p_obj_ex);
		}
		String str_InsertQuery4 = "insert into CU_OTHERCHARGES(CU_NAMECONTACTS_DETAIL_ID,CU_OTHERCHARGES_ID,OTHERCHARGES,TOTALOTHERCHARGES,AD_CLIENT_ID,"
				+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_OTHERCHARGES_ID + ","
				+ str_IsOC + "," + int_OC + "," + "0,0,'Y',sysdate,sysdate,0,0)";
		ArrayList<String> al_OCD_Queries = new ArrayList<>();
		ArrayList<String> al_OC_IDs = new ArrayList<>();
		while (d.pbl_bln_isNextRowAvailable("tbl_otherchargesdetails")) {
			int int_CU_OCD_ID = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_OTHERCHARGES_DETAIL);
			al_OC_IDs.add(d.pbl_str_getData("tbl_otherchargesdetails", "ucocd_oc_id_ref"));
			al_OCD_Queries.add("insert into cu_othercharges_detail(CU_NAMECONTACTS_DETAIL_ID,CU_OTHERCHARGES_DETAIL_ID,AMOUNT,TITLE,AD_CLIENT_ID,"
					+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_OCD_ID + ","
					+ q(d.pbl_str_getData("tbl_otherchargesdetails", "UCOCD_OTHERCHARGESAMOUNT")) + ","
					+ q(d.pbl_str_getData("tbl_otherchargesdetails", "UCOCD_OC_ID_REF")) + "," + "0,0,'Y',sysdate,sysdate,0,0)");
		}
		// kept as in Compiere: tbl_md_othercharge does not exist in LESCO, so this step is skipped there
		if (d.pbl_bln_addNewTable("OtherCharges", "select OC_ID from tbl_md_othercharge")) {
			while (d.pbl_bln_isNextRowAvailable("OtherCharges")) {
				int int_CU_OCD_ID = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_OTHERCHARGES_DETAIL);
				String str_OC_ID = d.pbl_str_getData("OtherCharges", "OC_ID");
				boolean bln_IsMatched = false;
				for (String id : al_OC_IDs) {
					if (str_OC_ID.equals(String.valueOf(id)))
						bln_IsMatched = true;
				}
				if (!bln_IsMatched)
					al_OCD_Queries.add("Insert Into cu_othercharges_detail(CU_NAMECONTACTS_DETAIL_ID,CU_OTHERCHARGES_DETAIL_ID,AMOUNT,TITLE,"
							+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + ","
							+ int_CU_OCD_ID + "," + "0," + str_OC_ID + "," + "0,0,'Y',sysdate,sysdate,0,0)");
			}
		}

		int int_CU_CAPITALCOST_ID = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_CAPITALCOST);
		String UBI_DOWNPAYMENT = "''", UBI_NOOFINSTALLMENT = "''", UBI_AMOUNTPERINSTALLMENTS = "''", UBI_bankCode = "''";
		String UBI_DOWNPAYMENT_S = "''", UBI_NOOFINSTALLMENT_S = "''", UBI_AMOUNTPERINSTALLMENTS_S = "''", UBI_bankCode_S = "''";
		String CAPITALCOSTINVOLVED = "'N'", SECURITYINVOLVED = "'N'";
		int total_capital_cost = 0, total_security = 0;
		String UBI_Paymentdate = "", UBI_Paymentdate_S = "";
		if (d.pbl_bln_isNextRowAvailable("capitalCost")) {
			UBI_DOWNPAYMENT = d.pbl_str_getData("capitalCost", "UBI_DOWNPAYMENT");
			UBI_NOOFINSTALLMENT = d.pbl_str_getData("capitalCost", "UBI_NOOFINSTALLMENT");
			UBI_AMOUNTPERINSTALLMENTS = d.pbl_str_getData("capitalCost", "UBI_AMOUNTPERINSTALLMENTS");
			UBI_bankCode = d.pbl_str_getData("capitalCost", "UBI_BB_ID_REF");
			UBI_Paymentdate = d.pbl_str_getData("capitalCost", "UBI_PAYMENTDATE");
			total_capital_cost = total(UBI_DOWNPAYMENT, UBI_NOOFINSTALLMENT, UBI_AMOUNTPERINSTALLMENTS);
			if (total_capital_cost > 0)
				CAPITALCOSTINVOLVED = "'Y'";
		}
		if (d.pbl_bln_isNextRowAvailable("securityAmount")) {
			UBI_DOWNPAYMENT_S = d.pbl_str_getData("securityAmount", "UBI_DOWNPAYMENT");
			UBI_NOOFINSTALLMENT_S = d.pbl_str_getData("securityAmount", "UBI_NOOFINSTALLMENT");
			UBI_AMOUNTPERINSTALLMENTS_S = d.pbl_str_getData("securityAmount", "UBI_AMOUNTPERINSTALLMENTS");
			UBI_bankCode_S = d.pbl_str_getData("securityAmount", "UBI_BB_ID_REF");
			UBI_Paymentdate_S = d.pbl_str_getData("securityAmount", "UBI_PAYMENTDATE");
			total_security = total(UBI_DOWNPAYMENT_S, UBI_NOOFINSTALLMENT_S, UBI_AMOUNTPERINSTALLMENTS_S);
			if (total_security > 0)
				SECURITYINVOLVED = "'Y'";
		}
		String str_InsertQuery5 = "Insert into CU_CAPITALCOST (CU_NAMECONTACTS_DETAIL_ID,CU_CAPITALCOST_ID,TOTAL_CC,DOWNPAYMENT_CC,INSTALLMENT_CC,"
				+ "AMOUNTPERINSTALLMENT_CC,DOWNPAYMENTDATE_CC,BANKCODE_CC,TOTAL_S,DOWNPAYMENT_S,INSTALLMENT_S,AMOUNTPERINSTALLMENT_S,DOWNPAYMENTDATE_S,"
				+ "BANKCODE_S,CAPITALCOSTINVOLVED,SECURITYINVOLVED,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values("
				+ int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_CAPITALCOST_ID + "," + total_capital_cost + "," + UBI_DOWNPAYMENT + ","
				+ UBI_NOOFINSTALLMENT + "," + UBI_AMOUNTPERINSTALLMENTS + "," + "to_date('" + UBI_Paymentdate + "','YYYY-MM-DD')," + UBI_bankCode + ","
				+ total_security + "," + UBI_DOWNPAYMENT_S + "," + UBI_NOOFINSTALLMENT_S + "," + UBI_AMOUNTPERINSTALLMENTS_S + "," + "to_date('"
				+ UBI_Paymentdate_S + "','YYYY-MM-DD')," + UBI_bankCode_S + "," + CAPITALCOSTINVOLVED + "," + SECURITYINVOLVED + ","
				+ "0,0,'Y',sysdate,sysdate,0,0)";
		int int_CU_NAMECONTACTS_APPROVAL_ID = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_APPROVAL);
		String str_InsertQuery6 = "Insert into CU_NAMECONTACTS_APPROVAL (CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_APPROVAL_ID,AD_CLIENT_ID,AD_ORG_ID,"
				+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_NAMECONTACTS_APPROVAL_ID + ","
				+ "0,0,'Y',sysdate,sysdate,0,0)";
		int int_CU_MISC_BUTTONS_ID = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_BUTTONS);
		String str_InsertQuery7 = "Insert into CU_MISC_BUTTONS (CU_NAMECONTACTS_DETAIL_ID,CU_MISC_BUTTONS_ID,DOCID,STATUS,CANSUBMIT,AD_CLIENT_ID,"
				+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + int_NAME_CONTACTS_DETAIL_ID + "," + int_CU_MISC_BUTTONS_ID + ","
				+ p_int_CU_Doc_ID + "," + q(str_STATUS) + "," + p_int_CanSubmit + "," + "0,0,'Y',sysdate,sysdate,0,0)";

		String str_InsertQuery8 = null;
		String str_UpdateQuery8_1 = null;
		int int_New_cableoperator_header_ID = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_CABLE_HEADER);
		if (d.pbl_bln_isNextRowAvailable("TBL_CABLEINFO")) {
			str_InsertQuery8 = "Insert into CABLE_OPERATOR_HEADER_MISC (CABLEOPERATORTYPE,NOOFPOLES,CABLE_OPERATER_HEADER_ID,CU_NAMECONTACTS_DETAIL_ID,"
					+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + d.pbl_str_getData("TBL_CABLEINFO", "UCABI_CABOPTYP_ID_REF")
					+ "," + d.pbl_str_getData("TBL_CABLEINFO", "UCABI_NUMBEROFPOLES") + "," + int_New_cableoperator_header_ID + ","
					+ int_NAME_CONTACTS_DETAIL_ID + "," + "0,0,'Y',sysdate,sysdate,0,0)";
			str_UpdateQuery8_1 = "update CU_CONNECTIONINFO set CABLEOPERATOR = 'Y' where CU_NAMECONTACTS_DETAIL_ID = " + int_NAME_CONTACTS_DETAIL_ID;
		}
		String str_InsertQuery10;
		int int_CU_BG_ID = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_BG);
		if (d.pbl_bln_isNextRowAvailable("TBL_BANKGURANTEE"))
			str_InsertQuery10 = "insert into CU_BG(CU_BG_ID,CU_NAMECONTACTS_DETAIL_ID,BG_INVOLVED,BANK_NAME,AMOUNT,START_DATE,EXPIRY_DATE, BG_EXIST , "
					+ "AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) select  IND_CU_BG_ID.NEXTVAL ," + int_NAME_CONTACTS_DETAIL_ID
					+ ",'Y', BG_BANK_NAME , BG_AMOUNT , BG_START_DATE ,BG_EXPIRY_DATE ," + "BG_ID , 0,0,'Y',sysdate,sysdate,0,0 FROM TBL_BANKGURANTEE "
					+ "Where BG_DOC_ID_rEF = " + p_int_CU_Doc_ID + " and bg_version = " + v + " ";
		else
			str_InsertQuery10 = "Insert into cu_bg (CU_BG_ID,CU_NAMECONTACTS_DETAIL_ID,APPNO,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,"
					+ "UPDATEDBY) values(" + int_CU_BG_ID + "," + int_NAME_CONTACTS_DETAIL_ID + ",'" + str_APPNO_LETTER + "',"
					+ "0,0,'Y',sysdate,sysdate,0,0)";
		ArrayList<String> al_cableDetail = new ArrayList<>();
		while (d.pbl_bln_isNextRowAvailable("TBL_CABLEDETAIL")) {
			int int_New_cableoperator_detail_ID = CsSequence.nextId(pbl_cls_MiscUpdatesDocument.SEQ_CABLE_DETAIL);
			al_cableDetail.add("Insert into CABLE_OPERATOR_DETAIL_MISC (FIXTURES,QUALITY,CABLE_OPERATER_DETAIL_ID,CU_NAMECONTACTS_DETAIL_ID,AD_CLIENT_ID,"
					+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + d.pbl_str_getData("TBL_CABLEDETAIL", "UCABD_CABFIXR_ID_REF")
					+ "," + d.pbl_str_getData("TBL_CABLEDETAIL", "UCABD_FIXTUREQTY") + "," + int_New_cableoperator_detail_ID + ","
					+ int_NAME_CONTACTS_DETAIL_ID + "," + "0,0,'Y',sysdate,sysdate,0,0)");
		}

		// Compiere order: execution date, connection info, other charges, capital cost, approval, buttons, [cable header, CABLEOPERATOR
		// = 'Y'], bank guarantee, customer details, customer type attributes, other charges details, cable details
		ArrayList<String> all = new ArrayList<>();
		all.add(str_InsertQuery2);
		all.add(str_InsertQuery3);
		all.add(str_InsertQuery4);
		all.add(str_InsertQuery5);
		all.add(str_InsertQuery6);
		all.add(str_InsertQuery7);
		if (str_InsertQuery8 != null)
			all.add(str_InsertQuery8);
		if (str_UpdateQuery8_1 != null)
			all.add(str_UpdateQuery8_1);
		all.add(str_InsertQuery10);
		all.addAll(al_CustDetails);
		all.addAll(al_CTD_Quries);
		all.addAll(al_OCD_Queries);
		all.addAll(al_cableDetail);
		boolean bln_IsInserted = true;
		for (String s : all) {
			if (bln_IsInserted)
				bln_IsInserted = d.pbl_bln_AddToTransaction(s);
		}
		return bln_IsInserted;
	}

	private static String ci(pbl_cls_Document d, String col) {
		return d.pbl_str_getData("tbl_connectioninfo", col);
	}

	/** down payment + installments x amount, as Compiere (a value with decimals throws) */
	private static int total(String dp, String n, String amount) {
		return Integer.parseInt(dp == null ? "0" : dp) + Integer.parseInt(n == null ? "0" : n) * Integer.parseInt(amount == null ? "0" : amount);
	}

	private static String q(String v) {
		return pbl_cls_MiscUpdatesDocument.q(v);
	}
}
