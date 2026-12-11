package com.lesco.process.util.cu;

import java.util.ArrayList;

import com.lesco.process.process.cm.pbl_cls_Document;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_ConnectionActivationDocument</code> (E:\lesco, 2057 lines), window 1000287
 * "New Connection Activation". Same SQL as Compiere; extends the ported pbl_cls_Document.
 * <ul>
 * <li>constructors / pbl_stc_prepareDoc / pbl_str_getQueryData (lines 20-92)</li>
 * <li>pbl_bln_DeleteFromActWindow (line 95): deletes the window rows of one activation (13 tables)</li>
 * <li>pbl_int_getNextSLD_ID / pbl_int_getNextCMD_ID (lines 216-239): max+1 ids, kept as in Compiere</li>
 * <li>pbl_bln_ApproveActivation (lines 250-1347): Approve, used by window button 1000263 (util.cu.nca.ActivationActions) and by the
 * Customer Updates Queue (util.cu.nca.ActApproveQueue)</li>
 * <li>pbl_stc_isActivationDocumentTransLocked: port of pbl_cls_TransactionLockStaus (Compiere.jar) method of the same name, same SQL</li>
 * <li>pbl_bln_ApproveUnRegisteredConsumers (Step 8, Compiere.jar): queue Approve of document type 125 "Un-Registered Consumers"</li>
 * </ul>
 * Not ported: pbl_bln_ApproveBankGuarantee (other menu, not part of New Connection);
 * pbl_cls_SecurityAdjustmentDocument (org.compiere.ca) is only used by ApproveBankGuarantee, so it is not needed.
 * <p>
 * The Approve follows the NEWER deployed C:\Compiere2\lib\Compiere.jar (2026-07-07) where it differs from E:\lesco: EV charging station
 * (TBL_EVCS_DETAILS -&gt; TBL_MD_EVCS_DETAILS, latest UEV_VERSION), the full TBL_MD_NMADVANCEUNITS insert (21 columns) and CMD_DT_ID_REF in
 * tbl_md_customermeterdetails. The results of the two "set customer id" updates (net metering / EVCS) are ignored, as in the jar.
 * <p>
 * Intended differences of the Approve: text values have ' doubled; the external AMR insert (NEW_CONNECTION_ORDER@DBLINK_157) runs only
 * when AD_SysConfig LESCO_AMR_NEWCONN_DBLINK holds the DB link name (not set = skipped, logged); an unreadable TBL_NMADVANCEUNITS / TBL_EVCS_DETAILS count
 * fails the approve cleanly (Compiere: NumberFormatException). The AMR SQL is built with loops but gives the same text columns / values.
 * Kept as in Compiere: only the first addNewTable result is checked; a missing form row is only logged; the net-metering statements are
 * not guarded by the previous result; TBL_ERP_CP90_METERS is updated with the LAST meter number (no meter row = invalid SQL = approve
 * fails); dates are put in as to_date('&lt;value&gt;') (an empty application / connection date fails the approve).
 */
public class pbl_cls_ConnectionActivationDocument extends pbl_cls_Document {

	public int m_int_NewActivation_ID;
	public int m_int_UserID;
	public String AproveError = "";

	public pbl_cls_ConnectionActivationDocument() {
	}

	public pbl_cls_ConnectionActivationDocument(int user_id) {
		m_int_UserID = user_id;
	}

	public pbl_cls_ConnectionActivationDocument(String p_arr_tables[], int p_int_Doc_ID) {
		super(p_arr_tables);
		m_int_NewActivation_ID = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery("select newactivation_id from newactivation where newactivation_id=" + p_int_Doc_ID);
	}

	/** Compiere 04-07-13: three argument constructor, so the user id of tbl_doc_index is the approving user */
	public pbl_cls_ConnectionActivationDocument(String p_arr_tables[], int p_int_Doc_ID, int user_id) {
		this(p_arr_tables, p_int_Doc_ID);
		m_int_UserID = user_id;
	}

	public static pbl_cls_ConnectionActivationDocument pbl_stc_prepareDoc(String p_arr_tables[], int p_int_Doc_ID) {
		return new pbl_cls_ConnectionActivationDocument(p_arr_tables, p_int_Doc_ID);
	}

	public static pbl_cls_ConnectionActivationDocument pbl_stc_prepareDoc(String p_arr_tables[], int p_int_Doc_ID, int user_id) {
		return new pbl_cls_ConnectionActivationDocument(p_arr_tables, p_int_Doc_ID, user_id);
	}

	@Override
	public String[] pbl_str_getQueryData(String p_str_table, String[] p_arr_cols) {
		String arr_values[] = new String[p_arr_cols.length];
		for (int i = 0; i < p_arr_cols.length; i++)
			arr_values[i] = pbl_str_getData(p_str_table, p_arr_cols[i]);
		return arr_values;
	}

	/** was pbl_bln_DeleteFromActWindow (line 95): the rows of all tabs of window 1000287 for one activation */
	public boolean pbl_bln_DeleteFromActWindow(int p_int_Act_ID) {
		String[] tables = { "newactivation", "act_connectioninfo", "act_othercharges", "othercharges", "act_capitalcost", "act_noofmeters",
				"generalmeters", "industrialmeters", "act_streetlightcategory", "streetlightfixtures", "act_preapprovalinfo", "cus_attributes",
				"act_bankgurantee" };
		boolean bln_IsDeleted = true;
		for (String t : tables) {
			if (!bln_IsDeleted)
				break;
			bln_IsDeleted = super.pbl_bln_AddToTransaction("delete from " + t + " where newactivation_id=" + p_int_Act_ID);
		}
		return bln_IsDeleted;
	}

	/** was pbl_int_getNextSLD_ID (line 216): max+1 of tbl_streetlightdetail, kept as in Compiere */
	public int pbl_int_getNextSLD_ID() {
		super.prt_vid_setQuery("select max(ucsld_id)+1 from tbl_streetlightdetail");
		try {
			int id = Integer.parseInt(super.pbl_bln_executeQuery(1));
			return id > 1 ? id : 1;
		} catch (Exception e) {
			return 1;
		}
	}

	/** was pbl_int_getNextCMD_ID (line 229): max+1 of tbl_meterdetails, kept as in Compiere */
	public int pbl_int_getNextCMD_ID() {
		super.prt_vid_setQuery("select max(UCMD_CMD_ID_REF)+1 from tbl_meterdetails");
		try {
			int id = Integer.parseInt(super.pbl_bln_executeQuery(1));
			return id > 1 ? id : 1;
		} catch (Exception e) {
			return 1;
		}
	}

	// ---------------------------------------------------------------- Approve (pbl_bln_ApproveActivation, line 250)

	/** AD_SysConfig: name of the Oracle DB link to the AMR system (Compiere: NEW_CONNECTION_ORDER@DBLINK_157). Not set = step skipped. */
	public static final String SYSCONFIG_AMR_NEWCONN_DBLINK = "LESCO_AMR_NEWCONN_DBLINK";

	/** text shown by Compiere when the batch / sub-division is locked for billing */
	public static final String LOCKED_MSG = "The transaction(s) cannot be approved at this time because Billing and Updation is under process "
			+ "for customer(s) involved in the transaction(s). Please try after some time.";

	private static final org.compiere.util.CLogger s_log = org.compiere.util.CLogger.getCLogger(pbl_cls_ConnectionActivationDocument.class);

	/**
	 * was pbl_cls_TransactionLockStaus.pbl_stc_isActivationDocumentTransLocked (Compiere.jar): batch / sub-division of the document's
	 * TBL_CUSTOMER row (current version) locked in TBL_LOCKING for the current billing cycle. Same SQL; no row = not locked.
	 */
	public static boolean pbl_stc_isActivationDocumentTransLocked(int docId) {
		java.util.Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT UCust_b_id_ref,UCust_ou_id_ref FROM TBL_CUSTOMER "
				+ "INNER JOIN TBL_DOC_INDEX on DOC_ID = UCust_doc_id_ref and UCust_Version = DOC_CurrentVersion  WHERE UCust_doc_id_ref =" + docId);
		if (c == null)
			return false;
		java.util.Map<String, Object> l = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT LCK_STATUS FROM TBL_LOCKING WHERE LCK_B_ID_REF = "
				+ pbl_cls_DBChecks.getInt(c, "UCUST_B_ID_REF") + " AND LCK_SDIV_ID_REF =" + pbl_cls_DBChecks.getInt(c, "UCUST_OU_ID_REF")
				+ " and LCK_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)");
		return l != null && pbl_cls_DBChecks.getInt(l, "LCK_STATUS") == 1;
	}

	/**
	 * was pbl_bln_ApproveActivation(p_int_Doc_ID): the document (form level tables TBL_CUSTOMER ... of the doc id) becomes a customer of
	 * the master data (TBL_MD_CUSTOMERS + meters, attributes, other charges, cable, street light, instalments, bank guarantee, account,
	 * bill component), the form tables get the new customer id, TBL_DOC_INDEX Approved + posted, TBL_DOC_HISTORY row. All statements are
	 * added to the transaction the caller started; the caller commits / rolls back. Same SQL text as Compiere.
	 */
	public boolean pbl_bln_ApproveActivation(int p_int_Doc_ID) {
		if (0 == p_int_Doc_ID)
			return false;
		String str_meterNumber = "";

		// CheckLocked (Compiere 30-07-13)
		if (pbl_stc_isActivationDocumentTransLocked(p_int_Doc_ID)) {
			AproveError = LOCKED_MSG;
			return false;
		}

		boolean bln_IsAdded = pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + p_int_Doc_ID);
		// kept as in Compiere: only the result of the first table is checked
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_bankgurantee", "select * from tbl_bankgurantee where bg_doc_id_ref=" + p_int_Doc_ID);
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + p_int_Doc_ID);
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_meterdetails", "select * from tbl_meterdetails where ucmd_doc_id_ref=" + p_int_Doc_ID);
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_connectioninfo",
					"select tbl_connectioninfo.*, to_char(uci_strn_no) uci_strn_no_str from tbl_connectioninfo where uci_doc_id_ref=" + p_int_Doc_ID);
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where umi_doc_id_ref=" + p_int_Doc_ID);
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_streetlightdetail", "select * from tbl_streetlightdetail where ucsld_doc_id_ref=" + p_int_Doc_ID);
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_streetlightinfo", "select * from tbl_streetlightinfo where ucsli_doc_id_ref=" + p_int_Doc_ID);
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_customertypedetail", "select * from tbl_customertypedetail where uctd_doc_id_ref=" + p_int_Doc_ID);
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_otherchargesdetails", "select * from tbl_otherchargesdetails where ucocd_doc_id_ref=" + p_int_Doc_ID);
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_cableInfo", "select * from tbl_cableInfo where UCABI_DOC_ID_REF=" + p_int_Doc_ID);
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_cabledetail", "select * from tbl_cabledetail where ucabd_doc_id_ref=" + p_int_Doc_ID);
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_capitalcost", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_Doc_ID
					+ " and UBI_INSTALLMENTTYPE=12 and UBI_VERSION=(select max(UBI_VERSION) from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_Doc_ID + ")");
		if (bln_IsAdded)
			pbl_bln_addNewTable("tbl_security", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_Doc_ID
					+ " and UBI_INSTALLMENTTYPE=13 and UBI_VERSION=(select max(UBI_VERSION) from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_Doc_ID + ")");
		if (!bln_IsAdded)
			return false; // Tables Not Added in Document

		if (bln_IsAdded)
			bln_IsAdded = pbl_bln_isNextRowAvailable("tbl_customer");
		if (bln_IsAdded)
			bln_IsAdded = pbl_bln_isNextRowAvailable("tbl_personalinfo");
		if (bln_IsAdded)
			bln_IsAdded = pbl_bln_isNextRowAvailable("tbl_connectioninfo");
		if (bln_IsAdded)
			bln_IsAdded = pbl_bln_isNextRowAvailable("tbl_miscinfo");
		if (!bln_IsAdded)
			s_log.warning("Record Not Available for document " + p_int_Doc_ID + " in form level DB"); // Compiere: only printed, see below

		// Customer ID (Oracle sequence CUST_ID, as in Compiere)
		int int_CustomerID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select cust_id.nextval from dual");
		if (int_CustomerID == 0)
			int_CustomerID = 1;

		String str_NeighbourRefNo_Dashes = pbl_str_getData("tbl_personalinfo", "UPI_NEIGHBOURREFNO");

		int int_CNo_WithChkDigit = 0;
		try {
			int int_CNo = Integer.parseInt(pbl_str_getData("tbl_customer", "ucust_consumerno"));
			Integer.parseInt(pbl_str_getData("tbl_customer", "ucust_b_id_ref")); // Compiere: new cls_ReferenceNumber(BID, OUID, CNo), unused
			Integer.parseInt(pbl_str_getData("tbl_customer", "ucust_ou_id_ref"));
			int_CNo_WithChkDigit = int_CNo; // check digit switched off in Compiere
		} catch (Exception ex) {
			s_log.warning("Approve: New Reference Number could not be parsed (document " + p_int_Doc_ID + "): " + ex);
			return false;
		}

		int int_isbankgurantee = 0;
		if (pbl_bln_isNextRowAvailable("tbl_bankgurantee"))
			int_isbankgurantee = 1; // the first bank guarantee row is used below

		// EV charging station (Compiere.jar 2026: not in E:\lesco)
		String strEVSIns = "", strEVSUp = "";
		boolean isEVS = false;
		String evsVersion = "(select max(UEV_VERSION) from TBL_EVCS_DETAILS where UEV_DOC_ID_REF=" + p_int_Doc_ID + ")";
		prt_vid_setQuery("select COUNT(*) from TBL_EVCS_DETAILS where UEV_DOC_ID_REF=" + p_int_Doc_ID + " and  UEV_VERSION=" + evsVersion);
		int int_count1;
		try {
			int_count1 = Integer.parseInt(pbl_bln_executeQuery(1));
		} catch (Exception e) {
			// Compiere.jar: NumberFormatException out of the process; here a clean failure (rollback by the caller)
			AproveError = "TBL_EVCS_DETAILS could not be read.";
			return false;
		}
		if (int_count1 > 0) {
			isEVS = true;
			strEVSUp = " update TBL_EVCS_DETAILS set UEV_CUST_ID_REF = " + int_CustomerID + "  where UEV_DOC_ID_REF =" + p_int_Doc_ID
					+ " and  UEV_VERSION=" + evsVersion + " ";
			strEVSIns = " insert into TBL_MD_EVCS_DETAILS ( EV_CUST_ID_REF ,EV_CHARGER_TYPE ,  EV_CHARGER_LEVEL , EV_CHARGER_CAPACITY , EV_NO_OF_GUNS , "
					+ "EV_NEECA_REFERENCE_NUMBER , \n EV_AUTHORIZATION_DATE , EV_VALIDITY_UPTO ) \n"
					+ " SELECT UEV_CUST_ID_REF , UEV_CHARGER_TYPE , UEV_CHARGER_LEVEL,UEV_CHARGER_CAPACITY,UEV_NO_OF_GUNS,UEV_NEECA_REFERENCE_NUMBER,\n"
					+ " UEV_AUTHORIZATION_DATE, UEV_VALIDITY_UPTO FROM TBL_EVCS_DETAILS WHERE UEV_DOC_ID_REF =" + p_int_Doc_ID + " and  UEV_VERSION="
					+ evsVersion + " \n";
		}

		// net metering
		prt_vid_setQuery("select count(*) from TBL_NMADVANCEUNITS where nm_doc_id_ref =" + p_int_Doc_ID + " ");
		int int_count;
		try {
			int_count = Integer.parseInt(pbl_bln_executeQuery(1));
		} catch (Exception e) {
			// Compiere: NumberFormatException out of the process; here a clean failure (rollback by the caller)
			AproveError = "TBL_NMADVANCEUNITS could not be read.";
			return false;
		}
		String strNetmeteringIns = "", strNetmeteringUp = "";
		boolean isNetmeter = false;
		if (int_count > 0) {
			isNetmeter = true;
			strNetmeteringUp = " update TBL_NMADVANCEUNITS set NM_CUST_ID_REF = " + int_CustomerID + "  where nm_doc_id_ref =" + p_int_Doc_ID + " ";
			// Compiere.jar version (all net-metering columns, customer id from NM_CUST_ID_REF set by the update above)
			strNetmeteringIns = " INSERT INTO TBL_MD_NMADVANCEUNITS ( \n"
					+ "  NMD_CUST_ID_REF,NMD_BALANCEUNITS,NMD_PERIOD,NMD_BALANCEUNITS_PEAK,NMD_SANCTION_DG_CAPACITY, NMD_DATE_OF_COMMISSIONING,\n"
					+ "  NMD_DATE_OF_EXPIRY,NMD_EXPORTMDI,NMD_BILLEDUNITS_OP,NMD_BILLEDUNITS_P,\n"
					+ "  NMD_NETMETERING_FLAG,NMD_EXP_CREDIT,NMD_EXP_ITAX,NMD_RENEWAL_DATE,NMD_APPLICATION_DATE,NMD_AGREEMENT_DATE,NMD_LICENSE_DATE,"
					+ "NMD_CONCURRENCE_NO,NMD_ISSUANCE_DN_DATE,NMD_PAYMENT_DN_DATE,NMD_METER_INSTALLATION_DATE) \n"
					+ "  SELECT \n"
					+ "  NM_CUST_ID_REF, NM_BALANCEUNITS, NM_PERIOD, NM_BALANCEUNITS_PEAK, MD_SANCTION_DG_CAPACITY, MD_DATE_OF_COMMISSIONING,\n"
					+ "  NM_DATE_OF_EXPIRY, NM_EXPORTMDI, NM_BILLEDUNITS_OP, NM_BILLEDUNITS_P, \n"
					+ "  NM_NETMETERING_FLAG,NM_EXP_CREDIT, NM_EXP_ITAX, NM_RENEWALDATE , NM_APPLICATION_DATE,NM_AGREEMENT_DATE,NM_LICENSE_DATE,"
					+ "NM_CONCURRENCE_NO, NM_ISSUANCE_DN_DATE,NM_PAYMENT_DN_DATE,NM_METER_INSTALLATION_DATE \n"
					+ "  FROM TBL_NMADVANCEUNITS \n"
					+ "  WHERE NM_DOC_ID_REF =   " + p_int_Doc_ID + " ";
		}

		int int_isamr = 0;
		try {
			int_isamr = Integer.parseInt(pbl_str_getData("tbl_miscinfo", "UMI_ISAMR"));
		} catch (Exception ex) {
			int_isamr = 0;
		}
		String C = "tbl_customer", P = "tbl_personalinfo", CI = "tbl_connectioninfo", M = "tbl_miscinfo";
		String str_Customer_Query = "insert into tbl_md_customers(" + "CUST_ID," + "CUST_ISCORPORATE," + "CUST_ISGSTEXEMPTED," + "CUST_CORPORATEID,"
				+ "CUST_CONNECTIONTYPE," + "CUST_CONSUMERNO," + "CUST_B_ID_REF," + "CUST_OU_ID_REF," + "CUST_ISWAPDAEMPLOYEE," + "CUST_RURALURBAN,"
				+ "CUST_STATUS," + "CUST_NAME," + "CUST_RELATIONTYPE," + "CUST_RELATIONNAME," + "CUST_ADDRESS1," + "CUST_ADDRESS2," + "CUST_CTY_ID_REF,"
				+ "CUST_AREA_REF," + "CUST_BLOCK_REF," + "CUST_PHONE," + "CUST_FAX," + "CUST_CELL," + "CUST_CELL1," + "CUST_CELL2," + "CUST_CELL3,"
				+ "CUST_CELL4," + "CUST_EMAIL," + "CUST_NIC , CUST_OCCUPANT_CNIC ," + "CUST_GST," + "CUST_NTN," + "CUST_NEIGHBOURREFERENCENO,"
				+ "CUST_APPLICATIONDATE," + "CUST_APPLICATIONNO," + "CUST_DATEOFCONNECTION," + "CUST_TRF_ID_REF," + "CUST_LOAD," + "CUST_F_ID_REF,"
				+ "CUST_DT_ID_REF," + "CUST_SUPPLYPOINTS," + "CUST_SEASONALCODE," + "CUST_SEASONANAGE," + "CUST_INCOMETAXCODE," + "  CUST_GST_CODE ,"
				+ " CUST_ETAX_CODE ," + " CUST_FTAX_CODE ," + " CUST_STAX_CODE ," + " CUST_ITS_CODE ," + " CUST_RSTAX_CODE ," + " CUST_ASTAX_CODE ,"
				+ " CUST_ATAX_CODE ," + "CUST_ELECTRICITYDUTY," + "CUST_ISSTREETLIGHT," + "CUST_IS_ETAX_EXMT," + "CUST_STRN_NO," + "CUST_PRESENTOCCUPANT,"
				+ "CUST_SCC_ID_REF," + "CUST_CTA_ID_REF," + "CUST_GDC_ID_REF," + "CUST_NOOFTVSETS," + "CUST_NOOFACS," + "CUST_METERRENT,"
				+ "CUST_SERVICERENT," + "CUST_TOTALOTHERCHARGES," + "CUST_IS_BG," + "CUST_TOTALSECURITY," + "CUST_SECURITY_DATE,"
				+ "CUST_TOTALCAPITALCOST," + "TOTAL_KWH_METER,CUST_ISAMR) values("
				+ int_CustomerID + "," + pbl_str_getData(C, "ucust_iscorporate") + "," + pbl_str_getData(C, "ucust_isgstexempted") + ","
				+ pbl_str_getData(C, "ucust_corporate_id") + "," + pbl_str_getData(C, "ucust_connectiontype_ref") + "," + int_CNo_WithChkDigit + ","
				+ pbl_str_getData(C, "ucust_b_id_ref") + "," + pbl_str_getData(C, "ucust_ou_id_ref") + "," + pbl_str_getData(C, "ucust_iswapdaemployee")
				+ "," + pbl_str_getData(C, "ucust_ruralurban") + "," + "0,"
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_name")) + "," + pbl_str_getData(P, "upi_relationtype_ref") + ","
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_relationname")) + "," + pvt_MakeQueryValue(pbl_str_getData(P, "upi_address1")) + ","
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_address2")) + "," + pbl_str_getData(P, "upi_cty_id_ref") + ","
				+ pbl_str_getData(P, "upi_area_ab_id_ref") + "," + pbl_str_getData(P, "upi_block_ab_id_ref") + ","
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_phone")) + "," + pvt_MakeQueryValue(pbl_str_getData(P, "upi_fax")) + ","
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_cell")) + "," + pvt_MakeQueryValue(pbl_str_getData(P, "upi_cell1")) + ","
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_cell2")) + "," + pvt_MakeQueryValue(pbl_str_getData(P, "upi_cell3")) + ","
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_cell4")) + "," + pvt_MakeQueryValue(pbl_str_getData(P, "upi_email")) + ","
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_nic")) + ","
				+ "FNC_GET_VALIDATED_CNIC(REGEXP_REPLACE(" + pvt_MakeQueryValue(pbl_str_getData(P, "upi_nic")) + ", '\\D', ''))  ,"
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_gst")) + "," + pvt_MakeQueryValue(pbl_str_getData(P, "upi_ntn")) + ","
				+ pvt_MakeQueryValue(str_NeighbourRefNo_Dashes) + ","
				+ "to_date('" + pbl_str_getData(P, "upi_applicationdate") + "','YYYY-MM-DD'),"
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_applicationno")) + ","
				+ "to_date('" + pbl_str_getData(CI, "uci_dateofconnection") + "','YYYY-MM-DD'),"
				+ pbl_str_getData(CI, "uci_trf_id_ref") + "," + pbl_str_getData(CI, "uci_load") + "," + pbl_str_getData(CI, "uci_f_id_ref") + ","
				+ pbl_str_getData(CI, "uci_dt_id_ref") + "," + pbl_str_getData(CI, "uci_supplypoints") + "," + pbl_str_getData(CI, "uci_seasonalcode_ref")
				+ "," + pbl_str_getData(CI, "uci_seasonalage") + "," + pbl_str_getData(CI, "uci_incometaxcode_ref") + ","
				+ pbl_str_getData(CI, "UCI_GST_CODE") + "," + pbl_str_getData(CI, "UCI_ETAX_CODE") + "," + pbl_str_getData(CI, "UCI_FTAX_CODE") + ","
				+ pbl_str_getData(CI, "UCI_STAX_CODE") + "," + pbl_str_getData(CI, "UCI_ITS_CODE") + "," + pbl_str_getData(CI, "UCI_RSTAX_CODE") + ","
				+ pbl_str_getData(CI, "UCI_ASTAX_CODE") + "," + pbl_str_getData(CI, "UCI_ATAX_CODE") + ","
				+ pbl_str_getData(CI, "uci_electricityduty") + "," + pbl_str_getData(CI, "uci_isstreetlight") + "," + pbl_str_getData(CI, "uci_is_etax_exmt")
				+ "," + pbl_str_getData(CI, "uci_strn_no_str") + ","
				+ pvt_MakeQueryValue(pbl_str_getData(M, "umi_presentoccupant")) + "," + pbl_str_getData(M, "umi_scc_id_ref") + ","
				+ pbl_str_getData(M, "umi_cta_id_ref") + "," + pbl_str_getData(M, "umi_gdc_id_ref") + "," + pbl_str_getData(M, "umi_nooftvsets") + ","
				+ pbl_str_getData(M, "umi_noofacs") + "," + pbl_str_getData(M, "umi_meterrent") + "," + pbl_str_getData(M, "umi_servicerent") + ","
				+ pbl_str_getData(M, "umi_totalothercharges") + "," + int_isbankgurantee + "," + pbl_str_getData(M, "umi_totalsecurity") + ","
				+ " decode(" + pbl_str_getData(M, "UMI_SECURITYDATE") + ",null,null,to_date('" + pbl_str_getData(M, "UMI_SECURITYDATE") + "','YYYY-MM-DD')),"
				+ pbl_str_getData(M, "umi_totalcapitalcost") + ","
				+ " (select max(UCMD_SETNO) FROM tbl_meterdetails where ucmd_doc_id_ref=" + p_int_Doc_ID
				+ " AND UCMD_METERCATEGORY = 1 AND ucmd_version=(select DOC_CURRENTVERSION from TBL_DOC_INDEX where DOC_ID=" + p_int_Doc_ID + "))"
				+ "," + int_isamr + ")";

		// Customer Type Details
		ArrayList<String> al_CTD_Quries = new ArrayList<>();
		while (pbl_bln_isNextRowAvailable("tbl_customertypedetail")) {
			al_CTD_Quries.add("insert into tbl_md_customertypedetails(" + "CTD_Cust_ID_Ref," + "CTD_CTA_ID_Ref," + "CTD_CAV_CTA_ID_Ref,"
					+ "CTD_CAV_ID_Ref) values(" + int_CustomerID + "," + pbl_str_getData(M, "umi_cta_id_ref") + ","
					+ pbl_str_getData("tbl_customertypedetail", "uctd_cta_id_ref") + "," + pbl_str_getData("tbl_customertypedetail", "uctd_cav_id_ref") + ")");
		}

		// Meter Details (meter id: Oracle sequence CMD_METER_ID, as in Compiere)
		ArrayList<String> al_CMD_Quries = new ArrayList<>();
		ArrayList<String> al_CMD_Quries_Update = new ArrayList<>();
		String MD = "tbl_meterdetails";
		while (pbl_bln_isNextRowAvailable(MD)) {
			int int_CMD_Meter_ID = pbl_cls_DBChecks
					.pbl_stc_str_getIntFromSelectQuery("select CMD_METER_ID.nextval from tbl_doc_index where doc_id = " + p_int_Doc_ID);
			str_meterNumber = pvt_MakeQueryValue(pbl_str_getData(MD, "UCMD_METERNUMBER"));
			al_CMD_Quries.add("insert into tbl_md_customermeterdetails(" + "CMD_METER_ID," + "CMD_CUST_ID_REF," + "CMD_SETNO," + "CMD_METERCATEGORY,"
					+ "CMD_DT_ID_REF ," + "CMD_ISCOMBO," + "CMD_KVARHCODE," + "CMD_F_ID_REF," + "CMD_METERNUMBER," + "CMD_ML_ID_REF," + "CMD_MANUF_ID_REF," + "CMD_MT_ID_REF,"
					+ "CMD_MULTIPLYINGFACTOR," + "CMD_METERRANGE," + "CMD_PRESENTREADING," + "CMD_METERSTATUS," + "METERCODE," + "CMD_RESETNO) values("
					+ int_CMD_Meter_ID + "," + int_CustomerID + "," + pbl_str_getData(MD, "UCMD_SETNO") + "," + pbl_str_getData(MD, "UCMD_METERCATEGORY")
					+ "," + pbl_str_getData(MD, "UCMD_DT_ID_REF") + "," + pbl_str_getData(MD, "UCMD_ISCOMBO") + "," + pbl_str_getData(MD, "UCMD_KVARHCODE") + "," + pbl_str_getData(MD, "UCMD_F_ID_REF")
					+ "," + pvt_MakeQueryValue(pbl_str_getData(MD, "UCMD_METERNUMBER")) + "," + pbl_str_getData(MD, "UCMD_ML_ID_REF") + ","
					+ pbl_str_getData(MD, "UCMD_MANUF_ID_REF") + "," + pbl_str_getData(MD, "UCMD_MT_ID_REF") + ","
					+ pbl_str_getData(MD, "UCMD_MULTIPLYINGFACTOR") + "," + pbl_str_getData(MD, "UCMD_METERRANGE") + ","
					+ pbl_str_getData(MD, "UCMD_PRESENTREADING") + "," + pbl_str_getData(MD, "UCMD_METERSTATUS") + ","
					+ "(SELECT lpad(MT_FUNCTION,2,0)||''||MT_BASE||''||MT_VOLTSPHASEWIRES||''||lpad(MT_AMPERES,2,0) FROM TBL_MD_METERTYPES WHERE MT_ID = "
					+ pbl_str_getData(MD, "ucmd_mt_id_ref") + ") ," + pbl_str_getData(MD, "UCMD_RESETNO") + ")");
			al_CMD_Quries_Update.add("Update tbl_meterdetails Set " + "ucmd_cust_id_ref=" + int_CustomerID + "," + "ucmd_cmd_id_ref=" + int_CMD_Meter_ID
					+ " where ucmd_doc_id_ref=" + p_int_Doc_ID + " AND " + "UCMD_SETNO=" + pbl_str_getData(MD, "UCMD_SETNO") + " AND "
					+ "UCMD_METERCATEGORY=" + pbl_str_getData(MD, "UCMD_METERCATEGORY"));
		}

		// Other Charges
		ArrayList<String> al_OC_Quries = new ArrayList<>();
		while (pbl_bln_isNextRowAvailable("tbl_otherchargesdetails")) {
			al_OC_Quries.add("insert into tbl_md_customerothercharges(" + "COC_CUST_ID_REF," + "COC_OTHERCHARGESAMOUNT," + "COC_OC_ID_REF) values("
					+ int_CustomerID + "," + pbl_str_getData("tbl_otherchargesdetails", "ucocd_otherchargesamount") + ","
					+ pbl_str_getData("tbl_otherchargesdetails", "ucocd_oc_id_ref") + ")");
		}

		// Cable info / details
		String str_cab_Query = "";
		String str_cab_Query_del = "";
		if (pbl_bln_isNextRowAvailable("tbl_cableInfo")) {
			str_cab_Query_del = "DELETE FROM TBL_MD_CUSTOMERCABLEINFO WHERE CCABI_CUST_ID_REF =" + int_CustomerID + " ";
			str_cab_Query = "insert into TBL_MD_CUSTOMERCABLEINFO(" + "CCABI_CUST_ID_REF," + "CCABI_CABOPTYP_ID_REF," + "CCABI_NUMBEROFPOLES,"
					+ "CCABI_POLERENT," + "CCABI_GRANDTOTALFIXTURES) values(" + int_CustomerID + "," + pbl_str_getData("tbl_cableInfo", "UCABI_CABOPTYP_ID_REF")
					+ "," + pbl_str_getData("tbl_cableInfo", "UCABI_NUMBEROFPOLES") + "," + pbl_str_getData("tbl_cableInfo", "UCABI_POLERENT") + ","
					+ pbl_str_getData("tbl_cableInfo", "UCABI_GRANDTOTALFIXTURES") + ")";
		}
		ArrayList<String> al_cab_Quries = new ArrayList<>();
		al_cab_Quries.add("update tbl_cableInfo set UCABI_CUST_ID_REF = " + int_CustomerID + " where UCABI_DOC_ID_REF= " + p_int_Doc_ID);
		if (pbl_bln_isNextRowAvailable("tbl_cabledetail")) {
			al_cab_Quries.add("DELETE FROM TBL_MD_CUSTOMERCABLEDETAILS WHERE CCABD_CUST_ID_REF = " + int_CustomerID + "");
			al_cab_Quries.add(cableDetail(int_CustomerID));
		}
		while (pbl_bln_isNextRowAvailable("tbl_cabledetail"))
			al_cab_Quries.add(cableDetail(int_CustomerID));
		al_cab_Quries.add("update tbl_cabledetail set UCABD_CUST_ID_REF = " + int_CustomerID + " where UCABD_DOC_ID_REF= " + p_int_Doc_ID);

		// Street Light Info
		String str_SLI_Query = "";
		if (pbl_bln_isNextRowAvailable("tbl_streetlightinfo")) {
			str_SLI_Query = "insert into tbl_md_customerstreetlightinfo(" + "CSLI_CUST_ID_REF," + "CSLI_LENGTH," + "CSLI_SLC_ID_REF," + "CSLI_LINERATE,"
					+ "CSLI_GRANDTOTALWATTAGE) values(" + int_CustomerID + "," + pbl_str_getData("tbl_streetlightinfo", "ucsli_length") + ","
					+ pbl_str_getData("tbl_streetlightinfo", "ucsli_slc_id_ref") + "," + pbl_str_getData("tbl_streetlightinfo", "ucsli_linerate") + ","
					+ pbl_str_getData("tbl_streetlightinfo", "ucsli_grandtotalwattage") + ")";
		}

		// Street Light Details
		ArrayList<String> al_SLD_Quries = new ArrayList<>();
		String SLD = "tbl_streetlightdetail";
		while (pbl_bln_isNextRowAvailable(SLD)) {
			al_SLD_Quries.add("insert into tbl_md_customerstreetlightdeta(" + "CSLD_CUST_ID_REF," + "CSLD_WC_ID_REF," + "CSLD_WAPDABULB,"
					+ "CSLD_LOCALBODYBULB," + "CSLD_LOCALBODYTUBE," + "CSLD_LOCALBODYLAMP," + "CSLD_TOTALWATTAGE," + "CSLD_REMARKS) values("
					+ int_CustomerID + "," + pbl_str_getData(SLD, "ucsld_wc_id_ref") + "," + pbl_str_getData(SLD, "ucsld_wapdabulb") + ","
					+ pbl_str_getData(SLD, "ucsld_localbodybulb") + "," + pbl_str_getData(SLD, "ucsld_localbodytube") + ","
					+ pbl_str_getData(SLD, "ucsld_localbodylamp") + "," + pbl_str_getData(SLD, "ucsld_totalwattage") + ","
					+ pvt_MakeQueryValue(pbl_str_getData(SLD, "ucsld_remarks")) + ")");
		}

		// instalments: capital cost (12) and security (13)
		String str_customerInstallment = "";
		if (pbl_bln_isNextRowAvailable("tbl_capitalcost"))
			str_customerInstallment = instalment(int_CustomerID, 12, "tbl_capitalcost");
		String str_customerInstallment1 = "";
		if (pbl_bln_isNextRowAvailable("tbl_security"))
			str_customerInstallment1 = instalment(int_CustomerID, 13, "tbl_security");

		// Bank guarantee (id: Oracle sequence MBG_ID, as in Compiere)
		String str_BG_Query = "";
		String str_UpdateBG = "";
		String str_update_mdCust_bg = "";
		if (int_isbankgurantee == 1) {
			int int_MBG_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select MBG_ID.nextval from dual");
			if (int_MBG_ID == 0)
				int_MBG_ID = 1;
			String BG = "tbl_bankgurantee";
			str_BG_Query = "insert into TBL_MD_BANKGURANTEE(" + "MBG_ID," + "MBG_BANK_NAME," + "MBG_AMOUNT," + "MBG_START_DATE," + "MBG_EXPIRY_DATE,"
					+ "MBG_CUST_ID_REF," + "MBG_STATUS," + "MBG_TIMESTAMP" + ") values(" + int_MBG_ID + ",'" + esc(pbl_str_getData(BG, "BG_BANK_NAME"))
					+ "'," + pbl_str_getData(BG, "BG_AMOUNT") + "," + " case when " + pbl_str_getData(BG, "BG_START_DATE")
					+ " is null then null else to_date('" + pbl_str_getData(BG, "BG_START_DATE") + "','YYYY-MM-DD') end," + " case when "
					+ pbl_str_getData(BG, "BG_EXPIRY_DATE") + " is null then null else to_date('" + pbl_str_getData(BG, "BG_EXPIRY_DATE")
					+ "','YYYY-MM-DD') end," + int_CustomerID + " ," + "1," + "sysdate" + ")";
			str_UpdateBG = "Update tbl_bankgurantee Set " + "bg_cust_id_ref=" + int_CustomerID + " where bg_doc_id_ref=" + p_int_Doc_ID;
			str_update_mdCust_bg = " update TBL_MD_CUSTOMERS  " + "set CUST_TOTALBANKGUARANTEE = " + pbl_str_getData(BG, "BG_AMOUNT")
					+ " where CUST_ID =  " + int_CustomerID;
		}

		// (Document + Form) Changes
		String str_Update1 = "Update tbl_customer Set " + "ucust_id=" + int_CustomerID + "," + " ucust_consumerno=" + int_CNo_WithChkDigit + ","
				+ " ucust_status=1" + " where ucust_doc_id_ref=" + p_int_Doc_ID;
		String str_Update2 = "Update tbl_personalinfo Set " + "upi_cust_id_ref=" + int_CustomerID + " where upi_doc_id_ref=" + p_int_Doc_ID;
		String str_Update3 = "Update tbl_connectioninfo Set " + "uci_cust_id_ref=" + int_CustomerID + " where uci_doc_id_ref=" + p_int_Doc_ID;
		String str_Update4 = "Update tbl_miscinfo Set " + "umi_cust_id_ref=" + int_CustomerID + " where umi_doc_id_ref=" + p_int_Doc_ID;
		String str_Update5 = "Update tbl_streetlightinfo Set " + "ucsli_cust_id_ref=" + int_CustomerID + " where ucsli_doc_id_ref=" + p_int_Doc_ID;
		String str_Update6 = "Update tbl_streetlightdetail Set " + "ucsld_cust_id_ref=" + int_CustomerID + " where ucsld_doc_id_ref=" + p_int_Doc_ID;
		String str_Update7 = "Update tbl_customertypedetail Set " + "uctd_cust_id_ref=" + int_CustomerID + " where uctd_doc_id_ref=" + p_int_Doc_ID;
		String str_Update8 = "Update tbl_otherchargesdetails Set " + "ucocd_cust_id_ref=" + int_CustomerID + " where ucocd_doc_id_ref=" + p_int_Doc_ID;

		int int_Approved_Status_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Approved");
		int int_Approve_Action_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_actions", "doca_id", "doca_name", "Approve");

		// billing cycle of the account row (Compiere 30-11-2012 / 17-05-13)
		int MR_Status = 0, billing_Status = 0;
		int int_billingCycle = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1");
		java.util.Map<String, Object> mr = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT " + " COUNT(*) counter" + " FROM TBL_BILLING_STATUS "
				+ " WHERE BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ) " + " AND B_ID_REF = "
				+ pbl_str_getData(C, "ucust_b_id_ref") + " AND OU_ID_REF = " + pbl_str_getData(C, "ucust_ou_id_ref") + " AND CONNECTIONTYPE = "
				+ pbl_str_getData(C, "UCUST_CONNECTIONTYPE_REF"));
		if (mr == null)
			return false; // Compiere: exception -> return false (COUNT(*) always gives a row)
		MR_Status = pbl_cls_DBChecks.getInt(mr, "COUNTER");
		if (MR_Status == 0)
			int_billingCycle = int_billingCycle - 1;
		if (MR_Status == 1) {
			java.util.Map<String, Object> b = pbl_cls_DBChecks.pbl_stc_map_firstRow("SELECT  COUNT(*) counter FROM tbl_doc_index "
					+ " inner join tbl_doc_entities on doce_doc_id_ref = doc_id " + " inner join TBL_MD_BILLINGCYCLES on billcyc_id = doc_billcyc_id_ref "
					+ " WHERE doce_ou_id_ref = " + pbl_str_getData(C, "ucust_ou_id_ref") + " " + " AND doce_b_id_ref= " + pbl_str_getData(C, "ucust_b_id_ref")
					+ " " + " AND doce_cust_id_ref = 0 " + " AND BILLCYC_ISCURRENT = 1 " + " AND doc_doct_id_ref in(43,44) AND DOC_DOCS_ID_REF <> 30 ");
			if (b == null)
				return false;
			billing_Status = pbl_cls_DBChecks.getInt(b, "COUNTER");
			if (billing_Status == 1)
				int_billingCycle = int_billingCycle - 1;
		}

		int int_ou_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", p_int_Doc_ID);
		int int_CurrrentVersion = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);

		String str_Update9 = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Approved_Status_ID + "," + "doc_usr_id_ref= " + m_int_UserID
				+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ), "
				+ "DOC_ISPOSTED=1" + " WHERE DOC_ID=" + p_int_Doc_ID;
		String str_Update10 = "Update TBL_DOC_entities Set " + "doce_consumerno=" + int_CNo_WithChkDigit + "," + " DOCE_CUST_ID_REF=" + int_CustomerID
				+ " WHERE doce_DOC_ID_ref=" + p_int_Doc_ID;
		String str_Update11 = "insert into TBL_DOC_history (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF," + "DOCH_OU_ID_REF,"
				+ "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + "," + "sysdate," + ""
				+ m_int_UserID + "," + int_ou_id + "," + int_CurrrentVersion + "," + "'Connection Activation Approved'," + int_Approved_Status_ID + ","
				+ int_Approve_Action_ID + ")";
		String str_Update12 = "Update TBL_BILLINSTALLMENT Set " + "UBI_CUST_ID_REF=" + int_CustomerID + " where UBI_DOC_ID_REF=" + p_int_Doc_ID;
		// kept as in Compiere: str_meterNumber is the number of the LAST meter row; with no meter row the statement is invalid SQL and the
		// approve fails
		String str_Update13 = "Update TBL_ERP_CP90_METERS Set " + "ERPCP90_CUST_ID_REF=" + int_CustomerID
				+ " , ERPCP90_STATUS = 1 , ERPCP90_D_STATUS = 0 , ERPCP90_DOC_EXECUTIONDATE = SYSDATE  " + " where ERPCP90_REFERENCE_NO = "
				+ pbl_str_getData(P, "UPI_ERP_TRACKING_NO") + "  AND " + "ERPCP90_METER_NO =  " + str_meterNumber;

		String str_query = " insert into tbl_md_customeraccount(  CA_PREVIOUSNETPAYABLE ,  CA_PREVIOUSASSESSMENT ,  CA_PREVIOUSDUEDATE ,  CA_TOTALCYCLEPAYMENTS ,  "
				+ "CA_LASTPAYMENTDATE ,  CA_LASTPAYMENTAMOUNT ,  CA_CURRENTASSESSMENT ,  CA_AVERAGEASSESSMENT ,  CA_TOTALACCOUNTBALANCE ,  CA_UNPAIDDEBT ,  "
				+ "CA_NUMBEROFADVICES ,  CA_TOTALDEFERREDAMOUNT ,  CA_LOCKEDAGE ,  CA_TOTALKWHUNITS ,  CA_TOTALKVARHUNITS ,  CA_MDICHARGED ,  "
				+ "CA_ADVANCEAMOUNT ,  CA_ISBYPASSBILING ,  CA_BILLCYC_ID_REF ,  CA_CUST_ID_REF ,  CA_LASTPAYMENTBB_ID_REF ,  CA_CURRENTDUEDATE, "
				+ "CA_LOCKPERIODCREDIT ) " + " values (0,  0,  null,  0,  null,  0,  0,  0,  0,  0,  0,  0,  0, " + " 0, " + " 0, " + " 0, " + " 0,  0, "
				+ "" + int_billingCycle + "," + " " + int_CustomerID + ",  0, " + " null,0 )";
		String str_queryComp = " insert into TBL_MD_CUSTOMERBILLCOMPONENTS ( " + "CBC_TYPE, " + "CBC_BILLINGCOMPONENTAMOUNT," + "CBC_BC_ID_REF,"
				+ "CBC_CUST_ID_REF) VALUES (1,0,14," + int_CustomerID + ")";

		// Adding to Transaction (Compiere order)
		if (bln_IsAdded)
			bln_IsAdded = pbl_bln_AddToTransaction(str_Customer_Query);
		if (isNetmeter) { // kept as in Compiere.jar: not guarded by bln_IsAdded, result of the update ignored
			pbl_bln_AddToTransaction(strNetmeteringUp);
			bln_IsAdded = pbl_bln_AddToTransaction(strNetmeteringIns);
		}
		if (isEVS) { // Compiere.jar: same pattern as net metering
			pbl_bln_AddToTransaction(strEVSUp);
			bln_IsAdded = pbl_bln_AddToTransaction(strEVSIns);
		}
		bln_IsAdded = addAll(bln_IsAdded, al_CTD_Quries);
		bln_IsAdded = addAll(bln_IsAdded, al_CMD_Quries);
		bln_IsAdded = addAll(bln_IsAdded, al_OC_Quries);
		if (!str_cab_Query_del.trim().equals("") && bln_IsAdded)
			bln_IsAdded = pbl_bln_AddToTransaction(str_cab_Query_del);
		if (!str_cab_Query.trim().equals("") && bln_IsAdded)
			bln_IsAdded = pbl_bln_AddToTransaction(str_cab_Query);
		bln_IsAdded = addAll(bln_IsAdded, al_cab_Quries);
		if (!str_SLI_Query.trim().equals("") && bln_IsAdded)
			bln_IsAdded = pbl_bln_AddToTransaction(str_SLI_Query);
		bln_IsAdded = addAll(bln_IsAdded, al_SLD_Quries);
		if (bln_IsAdded)
			bln_IsAdded = pbl_bln_AddToTransaction(str_Update1);
		if (bln_IsAdded)
			bln_IsAdded = pbl_bln_AddToTransaction(str_Update2);
		bln_IsAdded = addAll(bln_IsAdded, al_CMD_Quries_Update);
		for (String u : new String[] { str_Update3, str_Update4, str_Update5, str_Update6, str_Update7, str_Update8, str_Update9, str_Update10,
				str_Update11, str_Update12, str_Update13 }) {
			if (bln_IsAdded)
				bln_IsAdded = pbl_bln_AddToTransaction(u);
		}
		if (!str_BG_Query.equals("")) {
			if (bln_IsAdded)
				bln_IsAdded = pbl_bln_AddToTransaction(str_BG_Query);
			if (bln_IsAdded)
				bln_IsAdded = pbl_bln_AddToTransaction(str_UpdateBG);
			if (bln_IsAdded)
				bln_IsAdded = pbl_bln_AddToTransaction(str_update_mdCust_bg);
		}
		if (!str_customerInstallment.equals("") && bln_IsAdded)
			bln_IsAdded = pbl_bln_AddToTransaction(str_customerInstallment);
		if (!str_customerInstallment1.equals("") && bln_IsAdded)
			bln_IsAdded = pbl_bln_AddToTransaction(str_customerInstallment1);
		if (bln_IsAdded)
			bln_IsAdded = pbl_bln_AddToTransaction(str_query);
		if (bln_IsAdded)
			bln_IsAdded = pbl_bln_AddToTransaction(str_queryComp);

		if (int_isamr == 1)
			pvt_vid_newConnectionOrderAMR(p_int_Doc_ID, int_CustomerID);

		return bln_IsAdded;
	}

	/**
	 * was the int_isamr == 1 block of pbl_bln_ApproveActivation: one row into NEW_CONNECTION_ORDER@DBLINK_157 (external AMR system). Its result
	 * is ignored, as in Compiere. iDempiere: runs only when AD_SysConfig {@link #SYSCONFIG_AMR_NEWCONN_DBLINK} holds the DB link name
	 * (e.g. DBLINK_157); otherwise skipped with a log line, so a local test never writes to a LESCO system.
	 */
	private void pvt_vid_newConnectionOrderAMR(int p_int_Doc_ID, int int_CustomerID) {
		String link = org.compiere.model.MSysConfig.getValue(SYSCONFIG_AMR_NEWCONN_DBLINK, "");
		if (link == null || link.trim().isEmpty()) {
			s_log.info("AMR new connection order skipped for document " + p_int_Doc_ID + " (AD_SysConfig " + SYSCONFIG_AMR_NEWCONN_DBLINK + " not set)");
			return;
		}
		link = link.trim();
		if (!link.matches("[A-Za-z0-9_$#.]+")) {
			s_log.warning("AMR new connection order skipped: invalid DB link name in AD_SysConfig " + SYSCONFIG_AMR_NEWCONN_DBLINK);
			return;
		}
		StringBuilder sets = new StringBuilder();
		for (int s = 1; s <= 4; s++) {
			sets.append("  MDI_PRS_CUM_READING_SET").append(s).append(", METER_STATUS_MDI_SET").append(s).append(", MDI_RESET_NO_SET").append(s)
					.append(", KWH_PRS_READING_SET").append(s).append(", METER_STATUS_KWH_SET").append(s).append(", KVARH_PRS_READING_SET").append(s)
					.append(", METER_STATUS_KVARH_SET").append(s).append(s < 4 ? ",  " : "");
		}
		StringBuilder vals = new StringBuilder();
		for (int s = 1; s <= 4; s++) {
			String w = "CMD_SETNO = " + s + " AND CMD_METERCATEGORY = ";
			vals.append("  MAX(CASE WHEN ").append(w).append("3 THEN CMD_PRESENTREADING END) MDI_PRS_CUM_READING_SET").append(s).append(", ")
					.append("  MAX(CASE WHEN ").append(w).append("3 THEN CMD_METERSTATUS END) METER_STATUS_MDI_SET").append(s).append(", ")
					.append("  MAX(CASE WHEN ").append(w).append("3 THEN CMD_RESETNO END) MDI_RESET_NO_SET").append(s).append(", ")
					.append("  MAX(CASE WHEN ").append(w).append("1 THEN CMD_PRESENTREADING END) KWH_PRS_READING_SET").append(s).append(", ")
					.append("  MAX(CASE WHEN ").append(w).append("1 THEN CMD_METERSTATUS END) METER_STATUS_KWH_SET").append(s).append(", ")
					.append("  MAX(CASE WHEN ").append(w).append("2 THEN CMD_PRESENTREADING END)  KVARH_PRS_READING_SET").append(s).append(", ")
					.append("  MAX(CASE WHEN ").append(w).append("2 THEN CMD_METERSTATUS END) METER_STATUS_KVARH_SET").append(s).append(",   ");
		}
		for (int c = 1; c <= 3; c++) {
			String name = c == 1 ? "MF_KWH_" : c == 2 ? "MF_KVARH_" : "MF_MDI_";
			for (int s = 1; s <= 4; s++)
				vals.append("  MAX(CASE WHEN CMD_SETNO = ").append(s).append(" AND CMD_METERCATEGORY = ").append(c)
						.append(" THEN CMD_MULTIPLYINGFACTOR END) ").append(name).append(s).append(",   ");
		}
		for (int s = 1; s <= 4; s++)
			vals.append("  MAX(CASE WHEN CMD_SETNO = ").append(s)
					.append(" AND CMD_METERCATEGORY = 1 THEN LPAD(MT_FUNCTION,2,0)|| MT_BASE ||MT_VOLTSPHASEWIRES ||LPAD(MT_AMPERES,2,0) END) METERCODE_")
					.append(s).append(s < 4 ? ",   " : "   ");
		String sql = "INSERT INTO NEW_CONNECTION_ORDER@" + link + " ( "
				+ "  ID,IMPORT_STATUS,ORDER_ID,CONSUMER_CLASS,CREATED_ON, AUTHENTICATED_ON,  APPROVED_ON,CREATED_BY,AUTHENTICATED_BY,APPROVED_BY,SIM_CARD_NO, "
				+ "  EXECUTION_DATE, " + "  CUSTOMER_ID, " + "  CUSTOMER_NAME, " + "  CUSTOMER_ADDRESS, " + "  CUSTOMER_PHONE, " + "  METER_NO, "
				+ "  REF_NO, " + "  FEEDER_CODE, " + "  DIST_TRANSFORMER, " + "  LOCATION_CODE, " + "  MANUFACTURER, " + "  MULTIPLYING_FACTOR, "
				+ "  TARIFF_CODE, " + "  SANCTIONED_LOAD, " + "  METER_RANGE,   " + sets
				+ ",MF_KWH_SET1,MF_KWH_SET2,MF_KWH_SET3,MF_KWH_SET4,MF_KVARH_SET1,MF_KVARH_SET2,MF_KVARH_SET3,MF_KVARH_SET4,MF_MDI_SET1,MF_MDI_SET2,MF_MDI_SET3,MF_MDI_SET4, "
				+ "  meter_code_set1,meter_code_set2,meter_code_set3,meter_code_set4 " + "  ) "
				+ "  SELECT " + p_int_Doc_ID + "  ,0," + p_int_Doc_ID
				+ ",0,SYSDATE, SYSDATE,SYSDATE,'INCHARGE_MCO_DCO','AMO_TEST','AMCS_TEST','03470010629'," + "  TO_CHAR(SYSDATE,'YYYY-MM-DD'), "
				+ "  CUST_ID, " + "  MAX(CUST_NAME||' '||CUST_RELATIONNAME), " + "  MAX(CUST_ADDRESS1||' '||CUST_ADDRESS2), " + "  MAX(CUST_PHONE), "
				+ "  MAX(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN CMD_METERNUMBER ELSE '0' END) METER_NO, "
				+ "  MAX(LPAD(CUST_B_ID_REF,2,0)||SUBDIV_CODE||LPAD(CUST_CONSUMERNO,7,0))REF_NO, " + "  MAX(LPAD(F_CODE,6,0)) FEEDER_CODE, "
				+ "  MAX(LPAD(F_CODE,6,0))||'001' DIST_TRANSFORMER, "
				+ "  MAX(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN ML_CODE ELSE '0' END) LOCATION_CODE, "
				+ "  MAX(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN MANUF_NAME END) MANUFACTURER, "
				+ "  MAX(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN CMD_MULTIPLYINGFACTOR ELSE 0 END) MULTIPLYING_FACTOR, "
				+ "  MAX(LPAD(TRF_CODE,2,0)) TARIFF_CODE, " + "  MAX(CUST_LOAD) SANCTIONED_LOAD, "
				+ "  MAX(CASE WHEN CMD_SETNO = 1 AND CMD_METERCATEGORY = 1 THEN CMD_METERRANGE ELSE 6 END) METER_RANGE, " + vals
				+ "  FROM TBL_MD_CUSTOMERS " + "  INNER JOIN VU_SUBDIV_HIERARCHY ON SUBDIV_ID = CUST_OU_ID_REF "
				+ "  INNER JOIN TBL_MD_CUSTOMERMETERDETAILS ON CMD_CUST_ID_REF = CUST_ID " + "  INNER JOIN TBL_MD_FEEDERS ON F_ID = CUST_F_ID_REF "
				+ "  INNER JOIN TBL_MD_METERTYPES ON MT_ID = CMD_MT_ID_REF " + "  INNER JOIN TBL_MD_METERLOCATIONS ON ML_ID = CMD_ML_ID_REF "
				+ "  INNER JOIN TBL_MD_MANUFACTURERS ON MANUF_ID = MT_MANUF_ID_REF " + "  INNER JOIN TBL_MD_TARIFFS ON TRF_ID = CUST_TRF_ID_rEF "
				+ "  WHERE CUST_ID = " + int_CustomerID + "  GROUP BY CUST_ID";
		pbl_bln_AddToTransaction(sql); // result ignored, as in Compiere
	}

	private String cableDetail(int custId) {
		return "insert into TBL_MD_CUSTOMERCABLEDETAILS(" + "CCABD_CUST_ID_REF," + "CCABD_CABFIXR_ID_REF," + "CCABD_FIXTUREQTY,"
				+ "CCABD_TOTALFIXTURESAMOUNT) values(" + custId + "," + pbl_str_getData("tbl_cabledetail", "UCABD_CABFIXR_ID_REF") + ","
				+ pbl_str_getData("tbl_cabledetail", "UCABD_FIXTUREQTY") + "," + pbl_str_getData("tbl_cabledetail", "UCABD_TOTALFIXTUREAMOUNT") + ")";
	}

	private String instalment(int custId, int type, String t) {
		String n = pbl_str_getData(t, "UBI_NOOFINSTALLMENT"), a = pbl_str_getData(t, "UBI_AMOUNTPERINSTALLMENTS");
		return "insert into tbl_md_customerinstallments(" + "CI_CUST_ID_REF," + "CI_INSTALLMENTTYPE," + "CI_TOTALINSTALLMENTS,"
				+ "CI_REMAININGINSTALLMENTS," + "CI_INSTALLMENTMONTH," + "CI_INSTALLMENT_TOT_AMT," + "CI_INSTALLMENT_REM_AMT,"
				+ "CI_INSTALLMENT_BAL_AMT) values(" + custId + "," + type + "," + n + "," + n + "," + "to_date('" + pbl_str_getData(t, "UBI_PAYMENTDATE")
				+ "','YYYY-MM-DD')," + "(" + n + ") * (" + a + ")," + "(" + n + ") * (" + a + ")," + "0)";
	}

	private boolean addAll(boolean ok, ArrayList<String> sqls) {
		for (String s : sqls) {
			if (ok)
				ok = pbl_bln_AddToTransaction(s);
		}
		return ok;
	}

	// ---------------------------------------------------------------- Un Registered Consumers (Step 8)

	/**
	 * was pbl_bln_ApproveUnRegisteredConsumers(p_int_Doc_ID) (Compiere.jar = E:\lesco), used by the Customer Updates Queue Approve for
	 * document type 125. The caller has started the transaction. Reads the current version of TBL_CUSTOMER, TBL_PERSONALINFO,
	 * TBL_METERDETAILS, TBL_CONNECTIONINFO, TBL_MISCINFO, TBL_CUSTOMERBILLADJUSTMENT and the billing detail with component 14; refuses a
	 * locked batch / sub-division (same lock check as the activation); new CUST_ID from the sequence CUST_ID; inserts TBL_MD_CUSTOMERS
	 * (status 2), updates the form rows with the customer id, sets the document Approved (posted), writes the history, opens
	 * TBL_MD_CUSTOMERACCOUNT with the amount charged as balance and current adjustment, and TBL_MD_CUSTOMERBILLCOMPONENTS component 14.
	 * <p>
	 * Kept as in Compiere: only the first addNewTable result and the row checks are combined in one flag (a missing row is only logged,
	 * the approve then fails on the first statement); the billing-status count uses the CONNECTIONTYPE of the NEW customer id, which is not
	 * inserted yet, so it is always 0 and the account gets the PREVIOUS billing cycle; the history remark is "Connection Activation
	 * Approved".
	 */
	public boolean pbl_bln_ApproveUnRegisteredConsumers(int p_int_Doc_ID) {
		if (p_int_Doc_ID == 0)
			return false;
		int int_CURRENT_VERSION = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + p_int_Doc_ID);
		boolean bln_IsAdded = super.pbl_bln_addNewTable("tbl_customer",
				"select * from tbl_customer where ucust_doc_id_ref=" + p_int_Doc_ID + " and ucust_VERSION=" + int_CURRENT_VERSION);
		if (bln_IsAdded) { // results not checked, as in Compiere
			super.pbl_bln_addNewTable("tbl_personalinfo",
					"select * from tbl_personalinfo where upi_doc_id_ref=" + p_int_Doc_ID + " and upi_VERSION=" + int_CURRENT_VERSION);
			super.pbl_bln_addNewTable("tbl_meterdetails",
					"select * from tbl_meterdetails where ucmd_doc_id_ref=" + p_int_Doc_ID + " and ucmd_VERSION=" + int_CURRENT_VERSION);
			super.pbl_bln_addNewTable("tbl_connectioninfo",
					"select * from tbl_connectioninfo where uci_doc_id_ref=" + p_int_Doc_ID + " and uci_VERSION=" + int_CURRENT_VERSION);
			super.pbl_bln_addNewTable("tbl_miscinfo",
					"select * from tbl_miscinfo where umi_doc_id_ref=" + p_int_Doc_ID + " and umi_VERSION=" + int_CURRENT_VERSION);
			super.pbl_bln_addNewTable("tbl_CustomerBillAdjustment", "select * from tbl_CustomerBillAdjustment where UCBILLA_DOC_ID_REF="
					+ p_int_Doc_ID + " and UCBILLA_VERSION=" + int_CURRENT_VERSION);
			super.pbl_bln_addNewTable("tbl_Component",
					"SELECT * FROM TBL_BILLINGDETAIL inner join TBL_BILLEDCOMPONENTS on UBILLC_UBILLD_ID_REF = UBILLD_ID WHERE UBILLC_BC_ID_REF = 14 and UBILLD_DOC_ID_REF ="
							+ p_int_Doc_ID + " and UBILLD_VERSION=" + int_CURRENT_VERSION);
		}
		if (!bln_IsAdded)
			return false;
		for (String t : new String[] { "tbl_customer", "tbl_personalinfo", "tbl_connectioninfo", "tbl_miscinfo", "tbl_CustomerBillAdjustment",
				"tbl_Component" }) {
			if (bln_IsAdded)
				bln_IsAdded = super.pbl_bln_isNextRowAvailable(t);
		}
		if (!bln_IsAdded)
			org.compiere.util.CLogger.getCLogger(getClass())
					.warning("Record Not Available for given Document in Form level DB: " + p_int_Doc_ID);

		if (pbl_stc_isActivationDocumentTransLocked(p_int_Doc_ID)) {
			AproveError = "The transaction(s) cannot be approved at this time because Billing and Updation is under process for customer(s) involved in the transaction(s). Please try after some time.";
			return false;
		}
		int int_CustomerID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select cust_id.nextval from dual");
		if (int_CustomerID == 0)
			int_CustomerID = 1;
		int int_CNo, int_BID, int_OUID;
		try {
			int_CNo = Integer.parseInt(pbl_str_getData("tbl_customer", "ucust_consumerno"));
			int_BID = Integer.parseInt(pbl_str_getData("tbl_customer", "ucust_b_id_ref"));
			int_OUID = Integer.parseInt(pbl_str_getData("tbl_customer", "ucust_ou_id_ref"));
		} catch (Exception ex) {
			org.compiere.util.CLogger.getCLogger(getClass()).warning("Approve: new reference no could not be read: " + ex);
			return false;
		}
		String old_Refno = pbl_str_getData("tbl_customer", "UCUST_OLD_REFNO");
		String C = "tbl_customer", P = "tbl_personalinfo", CI = "tbl_connectioninfo", M = "tbl_miscinfo";
		String str_Customer_Query = "insert into tbl_md_customers(CUST_ID,CUST_ISCORPORATE,CUST_ISGSTEXEMPTED,CUST_CONNECTIONTYPE,CUST_CONSUMERNO,"
				+ "CUST_B_ID_REF,CUST_OU_ID_REF,CUST_ISWAPDAEMPLOYEE,CUST_STATUS,CUST_NAME,CUST_RELATIONTYPE,CUST_RELATIONNAME,CUST_ADDRESS1,"
				+ "CUST_ADDRESS2,CUST_CTY_ID_REF,CUST_NIC,CUST_NEIGHBOURREFERENCENO,CUST_APPLICATIONNO,CUST_TRF_ID_REF,CUST_LOAD,CUST_F_ID_REF,"
				+ "CUST_SEASONALCODE,CUST_INCOMETAXCODE,CUST_ELECTRICITYDUTY,CUST_ISSTREETLIGHT,CUST_SCC_ID_REF,CUST_NOOFTVSETS,CUST_NOOFACS,"
				+ "CUST_TOTALSECURITY,CUST_TOTALCAPITALCOST , CUST_OLD_REFNO) values(" + int_CustomerID + "," + pbl_str_getData(C, "ucust_iscorporate")
				+ " ," + pbl_str_getData(C, "ucust_isgstexempted") + "," + pbl_str_getData(C, "ucust_connectiontype_ref") + "," + int_CNo + ","
				+ pbl_str_getData(C, "ucust_b_id_ref") + "," + pbl_str_getData(C, "ucust_ou_id_ref") + "," + pbl_str_getData(C, "ucust_iswapdaemployee")
				+ "," + "2," + pvt_MakeQueryValue(pbl_str_getData(P, "upi_name")) + "," + pbl_str_getData(P, "upi_relationtype_ref") + ","
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_relationname")) + "," + pvt_MakeQueryValue(pbl_str_getData(P, "upi_address1")) + ","
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_address2")) + "," + pbl_str_getData(P, "upi_cty_id_ref") + ","
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_nic")) + "," + pvt_MakeQueryValue(pbl_str_getData(P, "UPI_NEIGHBOURREFNO")) + ","
				+ pvt_MakeQueryValue(pbl_str_getData(P, "upi_applicationno")) + "," + pbl_str_getData(CI, "uci_trf_id_ref") + ","
				+ pbl_str_getData(CI, "uci_load") + "," + pbl_str_getData(CI, "uci_f_id_ref") + "," + pbl_str_getData(CI, "uci_seasonalcode_ref") + ","
				+ pbl_str_getData(CI, "uci_incometaxcode_ref") + "," + pbl_str_getData(CI, "uci_electricityduty") + ","
				+ pbl_str_getData(CI, "uci_isstreetlight") + "," + pbl_str_getData(M, "umi_scc_id_ref") + "," + pbl_str_getData(M, "umi_nooftvsets")
				+ "," + pbl_str_getData(M, "umi_noofacs") + "," + pbl_str_getData(M, "umi_totalsecurity") + ","
				+ pbl_str_getData(M, "umi_totalcapitalcost") + ",'" + esc(old_Refno) + "' " + ")";
		String str_Update1 = "Update tbl_customer Set ucust_id=" + int_CustomerID + "," + " ucust_consumerno=" + int_CNo + "," + " ucust_status=1"
				+ " where ucust_doc_id_ref=" + p_int_Doc_ID;
		String str_Update2 = "Update tbl_personalinfo Set upi_cust_id_ref=" + int_CustomerID + " where upi_doc_id_ref=" + p_int_Doc_ID;
		String str_Update3 = "Update tbl_connectioninfo Set uci_cust_id_ref=" + int_CustomerID + " where uci_doc_id_ref=" + p_int_Doc_ID;
		String str_Update4 = "Update tbl_miscinfo Set umi_cust_id_ref=" + int_CustomerID + " where umi_doc_id_ref=" + p_int_Doc_ID;
		String str_Update4a = "Update TBL_BILLINGDETAIL Set UBILLD_CUST_ID_REF=" + int_CustomerID + " where UBILLD_DOC_ID_REF=" + p_int_Doc_ID;
		int int_Approved_Status_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Approved");
		int int_Approve_Action_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_actions", "doca_id", "doca_name", "Approve");
		int int_billingCycle = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery("SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1");
		int billing_Status;
		String str_Query = "SELECT  COUNT(*) counter  FROM TBL_BILLING_STATUS  WHERE BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 )  AND B_ID_REF = "
				+ pbl_str_getData(C, "ucust_b_id_ref") + " AND OU_ID_REF = " + pbl_str_getData(C, "ucust_ou_id_ref")
				+ " AND CONNECTIONTYPE = ( select CUST_CONNECTIONTYPE  from tbl_md_customers WHERE CUST_iD = " + int_CustomerID + " ) ";
		try {
			billing_Status = org.compiere.util.DB.getSQLValueEx(null, str_Query);
		} catch (Exception e) {
			org.compiere.util.CLogger.getCLogger(getClass()).warning(str_Query + ": " + e);
			return false;
		}
		if (billing_Status == 0)
			int_billingCycle--;
		int int_ou_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", p_int_Doc_ID);
		int int_CurrrentVersion = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);
		String str_Update5 = "Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + int_Approved_Status_ID + "," + "DOC_LASTACTION_TIMESTAMP = systimestamp , "
				+ "DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ) , " + "DOC_ISPOSTED=1"
				+ " WHERE DOC_ID=" + p_int_Doc_ID;
		String str_Update6 = "Update TBL_DOC_entities Set doce_consumerno=" + int_CNo + "," + " DOCE_CUST_ID_REF=" + int_CustomerID
				+ " WHERE doce_DOC_ID_ref=" + p_int_Doc_ID;
		String str_Update7 = "insert into TBL_DOC_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,"
				+ "DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + "," + "sysdate," + m_int_UserID + "," + int_ou_id + ","
				+ int_CurrrentVersion + "," + "'Connection Activation Approved'," + int_Approved_Status_ID + "," + int_Approve_Action_ID + ")";
		String amount = pbl_str_getData("tbl_Component", "UBILLC_COMPVALUE");
		String str_query = " insert into tbl_md_customeraccount(  CA_PREVIOUSNETPAYABLE ,  CA_PREVIOUSASSESSMENT ,  CA_PREVIOUSDUEDATE ,  "
				+ "CA_TOTALCYCLEPAYMENTS ,  CA_LASTPAYMENTDATE ,  CA_LASTPAYMENTAMOUNT ,  CA_CURRENTASSESSMENT ,  CA_AVERAGEASSESSMENT ,  "
				+ "CA_TOTALACCOUNTBALANCE , CA_CURRENTADJUSTMENT , CA_UNPAIDDEBT ,  CA_NUMBEROFADVICES ,  CA_TOTALDEFERREDAMOUNT ,  CA_LOCKEDAGE ,  "
				+ "CA_TOTALKWHUNITS ,  CA_TOTALKVARHUNITS ,  CA_MDICHARGED ,  CA_ADVANCEAMOUNT ,  CA_ISBYPASSBILING ,  CA_BILLCYC_ID_REF ,  "
				+ "CA_CUST_ID_REF ,  CA_LASTPAYMENTBB_ID_REF ,  CA_CURRENTDUEDATE, CA_LOCKPERIODCREDIT )  values (0,  0,  null,  0,  null,  0,  0,  0,  "
				+ amount + ", " + amount + " , 0,  0,  0,  0, " + " 0, " + " 0, " + " 0, " + " 0,  0, " + " " + int_billingCycle + "," + " "
				+ int_CustomerID + ",  0, " + " null,0 )";
		String str_query1 = "INSERT INTO TBL_MD_CUSTOMERBILLCOMPONENTS (CBC_TYPE,CBC_BILLINGCOMPONENTAMOUNT,CBC_BC_ID_REF,CBC_CUST_ID_REF) VALUES(1,"
				+ amount + "," + "14," + int_CustomerID + ")";
		ArrayList<String> sqls = new ArrayList<>();
		for (String s : new String[] { str_Customer_Query, str_Update1, str_Update2, str_Update3, str_Update4, str_Update4a, str_Update5,
				str_Update6, str_Update7, str_query, str_query1 })
			sqls.add(s);
		return addAll(bln_IsAdded, sqls);
	}

	/** was pvt_MakeQueryValue: empty -&gt; null, else quoted (iDempiere: ' doubled) */
	private static String pvt_MakeQueryValue(String p_str_Val) {
		if (null == p_str_Val || p_str_Val.trim().equals(""))
			return "null";
		return "'" + esc(p_str_Val) + "'";
	}

	private static String esc(String v) {
		return v == null ? null : v.replace("'", "''");
	}
}
