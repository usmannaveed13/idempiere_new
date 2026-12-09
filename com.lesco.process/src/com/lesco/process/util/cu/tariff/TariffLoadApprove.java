package com.lesco.process.util.cu.tariff;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentApprove;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_TariffLoadDocument;

/**
 * Port of the Approve part of Compiere <code>org.compiere.lesco.pbl_cls_TariffLoadDocument</code> (E:\lesco), document type 12 "Change of
 * Tariff/Load":
 * <ul>
 * <li>{@link #pbl_bln_ApproveTariffLoad} (line 4009): window button Approve (AD_Process 1000427) and the Customer Updates Queue Approve.
 * Checks: billing/updation lock of the batch / sub-division (TBL_LOCKING), Prepare Disconnection submitted (type 34, data entry tables),
 * customer locked (CA_LOCKEDAGE &gt; 0). Then status Approved (not posted) + history; when neither the old nor the new batch /
 * sub-division is in billing this cycle (TBL_BILLING_STATUS) the document is posted at once, otherwise at month end.</li>
 * <li>{@link #pbl_bln_ApproveTariffLoad_Post} (line 4589): the approved version into the master data (TBL_MD_CUSTOMERS, other charges,
 * street light, capital cost / security instalments, bank guarantee, meters) and the document posted.</li>
 * </ul>
 * Not ported: pbl_bln_ApproveTariffLoad_BillCyc (line 5383), only called by org.compiere.apps.bps.cbc.pbl_cls_CBCStateManager (billing
 * cycle change / month-end posting of the approved, not posted documents of a division), which belongs to another module.
 * <p>
 * Kept as in Compiere (see the comments in the code): the result of Approve is the result of the Post when the document is posted at
 * once, even if the history insert before it failed; only the last of the 11 table loads of the Post is checked; Post reads the bank
 * guarantee values from the document itself (Compiere: super) while it iterates obj_Doc (both are the same object in every caller); the
 * meter values of TBL_MD_CUSTOMERMETERDETAILS are written unquoted; tariff id 53 (not code) triggers the TBL_TRANSTARIFF_66 backup;
 * str_ApproveQuery6FL (TBL_CONNECTIONINFO) is built but never executed. "Customer locked" (CA_LOCKEDAGE) fails without a message.
 * <p>
 * Differences: pbl_cls_TransactionLockStaus.pbl_stc_isDocumentTransLocked = BillInstalmentApprove.isLocked (same SQL: TBL_DOC_ENTITIES
 * batch / OU of the document, TBL_LOCKING.LCK_STATUS = 1 in the current cycle); open ResultSets are read and closed at once; ' in text
 * values is doubled; the "RtnError: " prefix of the Prepare Disconnection message is dropped (iDempiere shows it as an error).
 */
public final class TariffLoadApprove {

	private static final CLogger log = CLogger.getCLogger(TariffLoadApprove.class);

	/** Compiere AproveError when the batch / sub-division is locked */
	public static final String LOCKED_MSG = "The transaction(s) cannot be approved at this time because Billing and Updation is under process "
			+ "for customer(s) involved in the transaction(s). Please try after some time.";

	private TariffLoadApprove() {
	}

	// ---------------------------------------------------------------- Approve

	/** was pbl_bln_ApproveTariffLoad(docId); statements go to self's transaction */
	public static boolean pbl_bln_ApproveTariffLoad(pbl_cls_TariffLoadDocument self, int p_int_Doc_ID) {
		if (0 == p_int_Doc_ID)
			return false;
		if (BillInstalmentApprove.isLocked(p_int_Doc_ID)) {
			self.AproveError = LOCKED_MSG;
			return false;
		}
		boolean bln_IsAdded = false;
		int int_Approved_Status_ID = 10;
		int int_Approve_Action_ID = 10;
		int int_ou_id = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_OU_ID_REF", "doc_id", p_int_Doc_ID);
		int int_CurrrentVersion = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);
		int int_Cust_ID = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_entities", "doce_cust_id_ref", "doce_doc_id_ref", p_int_Doc_ID);

		int current_month = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(" SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1 ");
		// Check # 14: Prepare Disconnection is submitted for this customer
		int int_counter = 0;
		try {
			int_counter = int1("SELECT count(UMRD_CUST_ID_REF) FROM TBL_DOC_INDEX_MU_DATAENTRY "
					+ " inner join TBL_MRDETAIL_MU_DATAENTRY on doc_id = UMRD_DOC_ID_REF AND DOC_CURRENTVERSION = UMRD_VERSION " + " WHERE "
					+ " doc_doct_id_ref = 34 and " + " DOC_BILLCYC_ID_REF = " + current_month + " AND " + " doc_docs_id_ref in (18,7,59) "
					+ " AND UMRD_CUST_ID_REF = " + int_Cust_ID, 0);
		} catch (SQLException e1) {
			log.log(Level.WARNING, "ApproveTariffLoad: prepare disconnection check", e1); // Compiere: ignored, counter 0
		}
		if (int_counter != 0) {
			self.AproveError = "Prepare Disconnection is Submitted For this Customer,So, you cann't Approve this Transaction. ";
			return false;
		}
		// Check # 15: customer lock status
		try {
			if (int1("Select CA_LockedAge from tbl_md_customerAccount where ca_cust_id_ref = " + int_Cust_ID, 0) > 0) {
				log.info("ApproveTariffLoad: customer " + int_Cust_ID + " is locked (CA_LOCKEDAGE > 0)"); // Compiere: no message
				return false;
			}
		} catch (SQLException p_obj_ex) {
			log.log(Level.WARNING, "ApproveTariffLoad: lock status", p_obj_ex); // Compiere: ignored
		}

		String str_ApproveQuery3 = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Approved_Status_ID + "," + "doc_usr_id_ref= "
				+ self.m_int_UserID + ",DOC_LASTACTION_TIMESTAMP = systimestamp , " + "DOC_ISPOSTED=0" + " WHERE DOC_ID=" + p_int_Doc_ID;
		String str_ApproveQuery5 = "insert into TBL_DOC_history (" + "DOCH_DOC_ID_REF," + "DOCH_TIMESTAMP," + "DOCH_USR_ID_REF,"
				+ "DOCH_OU_ID_REF," + "DOCH_VERSION," + "DOCH_REMARKS," + "DOCH_DOCS_ID_REF," + "DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + ","
				+ "sysdate," + self.m_int_UserID + "," + int_ou_id + "," + int_CurrrentVersion + "," + "'Change of Tariff/Load Approved',"
				+ int_Approved_Status_ID + "," + int_Approve_Action_ID + ")";
		bln_IsAdded = self.pbl_bln_AddToTransaction(str_ApproveQuery3);
		if (bln_IsAdded)
			bln_IsAdded = self.pbl_bln_AddToTransaction(str_ApproveQuery5);

		try {
			int b_old = 0, ou_old = 0, b_new = 0, ou_new = 0, int_new_connectiontypes = 0;
			Map<String, Object> o = TariffLoadCopy.firstRow("SELECT UCUST_B_ID_REF,UCUST_OU_ID_REF " + " FROM TBL_CUSTOMER "
					+ " WHERE UCUST_DOC_ID_REF = " + p_int_Doc_ID + " " + " AND UCUST_VERSION = 0 ");
			if (o != null) {
				b_old = pbl_cls_DBChecks.getInt(o, "UCUST_B_ID_REF");
				ou_old = pbl_cls_DBChecks.getInt(o, "UCUST_OU_ID_REF");
			}
			Map<String, Object> n = TariffLoadCopy.firstRow("SELECT UCUST_B_ID_REF,UCUST_OU_ID_REF, ucust_connectiontype_ref "
					+ " FROM TBL_CUSTOMER " + " inner join tbl_doc_index on doc_id = UCUST_DOC_ID_REF " + " WHERE UCUST_DOC_ID_REF = "
					+ p_int_Doc_ID + " " + " AND UCUST_VERSION = DOC_CURRENTVERSION");
			if (n != null) {
				b_new = pbl_cls_DBChecks.getInt(n, "UCUST_B_ID_REF");
				ou_new = pbl_cls_DBChecks.getInt(n, "UCUST_OU_ID_REF");
				int_new_connectiontypes = pbl_cls_DBChecks.getInt(n, "ucust_connectiontype_ref");
			}
			int old_Status = int1("   SELECT COUNT(*) FROM TBL_BILLING_STATUS " + "  WHERE BILLCYC_ID_REF =  " + current_month
					+ "  AND B_ID_REF = " + b_old + "  AND OU_ID_REF = " + ou_old
					+ " AND CONNECTIONTYPE = ( select CUST_CONNECTIONTYPE  from tbl_md_customers WHERE CUST_iD  = " + int_Cust_ID + ")", 0);
			int new_Status = int1("   SELECT COUNT(*) FROM TBL_BILLING_STATUS " + "  WHERE BILLCYC_ID_REF =  " + current_month
					+ "  AND B_ID_REF = " + b_new + "  AND OU_ID_REF = " + ou_new + " AND CONNECTIONTYPE = " + int_new_connectiontypes, 0);
			if (old_Status == 0 && new_Status == 0) {
				// kept as in Compiere: the result of the Post replaces the result of the status / history statements above
				bln_IsAdded = pbl_bln_ApproveTariffLoad_Post(self, self, p_int_Doc_ID);
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "ApproveTariffLoad: billing status", e);
			return false;
		}
		return bln_IsAdded;
	}

	// ---------------------------------------------------------------- Post

	/**
	 * was pbl_bln_ApproveTariffLoad_Post(obj_Doc, docId): the current version of the document into the master data, document posted. The
	 * statements go to obj_Doc's transaction; the bank guarantee values are read from self (Compiere: super), as in Compiere.
	 */
	public static boolean pbl_bln_ApproveTariffLoad_Post(pbl_cls_TariffLoadDocument self, pbl_cls_Document obj_Doc, int p_int_Doc_ID) {
		if (0 == p_int_Doc_ID)
			return false;
		try {
			int int_Approved_Status_ID = 10;
			boolean istrue_trf_66 = false;
			int ver = pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "DOC_CurrentVersion", "doc_id", p_int_Doc_ID);
			int int_CurrrentVersion = ver;

			boolean bln_IsAdded = obj_Doc.pbl_bln_addNewTable("tbl_customer",
					"select * from tbl_customer where ucust_doc_id_ref=" + p_int_Doc_ID + " AND ucust_version=" + ver);
			bln_IsAdded = obj_Doc.pbl_bln_addNewTable("tbl_connectioninfo",
					"select * from tbl_connectioninfo where uci_doc_id_ref=" + p_int_Doc_ID + " AND uci_version=" + ver);
			bln_IsAdded = obj_Doc.pbl_bln_addNewTable("tbl_miscinfo",
					"select * from tbl_miscinfo where umi_doc_id_ref=" + p_int_Doc_ID + " AND umi_version=" + ver);
			bln_IsAdded = obj_Doc.pbl_bln_addNewTable("tbl_streetlightinfo",
					"select * from tbl_streetlightinfo where ucsli_doc_id_ref=" + p_int_Doc_ID + " AND ucsli_version=" + ver);
			bln_IsAdded = obj_Doc.pbl_bln_addNewTable("tbl_streetlightdetail",
					"select * from tbl_streetlightdetail where ucsld_doc_id_ref=" + p_int_Doc_ID + " AND ucsld_version=" + ver);
			bln_IsAdded = obj_Doc.pbl_bln_addNewTable("tbl_otherchargesdetails",
					"select * from tbl_otherchargesdetails where ucocd_doc_id_ref=" + p_int_Doc_ID + " AND ucocd_version=" + ver);
			bln_IsAdded = obj_Doc.pbl_bln_addNewTable("tbl_meterdetails",
					"select * from tbl_meterdetails where ucmd_doc_id_ref=" + p_int_Doc_ID + " AND ucmd_version=" + ver);
			bln_IsAdded = obj_Doc.pbl_bln_addNewTable("tbl_mrdetail",
					"select * from tbl_mrdetail where umrd_doc_id_ref=" + p_int_Doc_ID + " AND umrd_version=" + ver);
			bln_IsAdded = obj_Doc.pbl_bln_addNewTable("tbl_capitalcost", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_Doc_ID
					+ " and UBI_INSTALLMENTTYPE=12 and UBI_VERSION=" + ver);
			bln_IsAdded = obj_Doc.pbl_bln_addNewTable("tbl_security", "select * from TBL_BILLINSTALLMENT where UBI_DOC_ID_REF=" + p_int_Doc_ID
					+ " and UBI_INSTALLMENTTYPE=13 and UBI_VERSION=" + ver);
			bln_IsAdded = obj_Doc.pbl_bln_addNewTable("tbl_bankgurantee",
					"select * from TBL_BANKGURANTEE where BG_DOC_ID_REF=" + p_int_Doc_ID + " and BG_VERSION=" + ver);
			if (!bln_IsAdded) { // kept as in Compiere: only the last load is checked
				log.warning("ApproveTariffLoad_Post: one of the Form_DB tables is not added in the document");
				return false;
			}
			bln_IsAdded = obj_Doc.pbl_bln_isNextRowAvailable("tbl_customer");
			if (bln_IsAdded)
				bln_IsAdded = obj_Doc.pbl_bln_isNextRowAvailable("tbl_connectioninfo");
			if (bln_IsAdded)
				bln_IsAdded = obj_Doc.pbl_bln_isNextRowAvailable("tbl_miscinfo");
			if (!bln_IsAdded) {
				log.warning("ApproveTariffLoad_Post: TBL_CUSTOMER / TBL_CONNECTIONINFO / TBL_MISCINFO record not found for document " + p_int_Doc_ID);
				return false;
			}

			// backup of the old tariff (special case tariff 66): kept as in Compiere, the test is on the tariff ID 53
			int trf_id_Ref = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_connectioninfo", "uci_trf_id_ref"));
			String str_tbl_backup_66 = "";
			if (trf_id_Ref == 53 && bln_IsAdded) {
				istrue_trf_66 = true;
				obj_Doc.pbl_bln_addNewTable("tbl_trf_backup", "   SELECT UCI_CUST_ID_REF AS CUST_ID_rEF ,   MAX(CASE WHEN UCI_VERSION = 0 THEN "
						+ "TRF_CODE END) AS OLD_TRF_CODE  , \n " + " MAX(CASE WHEN UCI_VERSION = ( SELECT MAX(UCI_VERSION) FROM   tbl_connectioninfo "
						+ "WHERE UCI_DOC_ID_REF = " + p_int_Doc_ID + "  ) THEN TRF_CODE END )  AS NEW_TRF_CODE ,\n " + " UCI_DOC_ID_rEF as DOC_ID_REF \n "
						+ " FROM tbl_connectioninfo \n " + " INNER JOIN TBL_MD_TARIFFS ON TRF_ID = UCI_TRF_ID_REF \n " + " WHERE UCI_DOC_ID_REF = "
						+ p_int_Doc_ID + "  \n " + " GROUP BY UCI_DOC_ID_rEF , UCI_CUST_ID_REF \n ");
				if (obj_Doc.pbl_bln_isNextRowAvailable("tbl_trf_backup")) {
					int cust = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_trf_backup", "CUST_ID_rEF"));
					int oldCode = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_trf_backup", "OLD_TRF_CODE"));
					int newCode = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_trf_backup", "NEW_TRF_CODE"));
					int docRef = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_trf_backup", "DOC_ID_REF"));
					obj_Doc.prt_vid_setQuery("SELECT COUNT(*) AS COUNT_EXISTANCE FROM TBL_TRANSTARIFF_66 WHERE CUST_ID =  " + cust);
					int count = Integer.parseInt(obj_Doc.pbl_bln_executeQuery(1));
					if (count == 1)
						str_tbl_backup_66 = " UPDATE TBL_TRANSTARIFF_66 SET OLD_TRF_CODE = " + oldCode + "  , NEW_TRF_CODE = " + newCode
								+ "  , LAST_DOC_ID_REF = " + docRef + " WHERE CUST_ID = " + cust + " ";
					else
						str_tbl_backup_66 = "INSERT INTO TBL_TRANSTARIFF_66 ( CUST_ID , OLD_TRF_CODE , NEW_TRF_CODE , LAST_DOC_ID_REF) VALUES ( " + cust
								+ "," + oldCode + "," + newCode + "," + docRef + ") ";
				}
			}

			// general connection: the KVARH / MDI meters are removed
			boolean bol_connectiontype = false;
			String str_Update = "";
			int int_connectiontype = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_customer", "ucust_connectiontype_ref"));
			int int_cust_id_Ref = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_customer", "ucust_id"));
			if (int_connectiontype == 1) {
				bol_connectiontype = true;
				str_Update = "UPDATE TBL_MD_CUSTOMERMETERDETAILS SET CMD_METERSTATUS = -2 WHERE CMD_CUST_ID_rEF = " + int_cust_id_Ref
						+ " AND CMD_METERCATEGORY IN (2,3) AND CMD_METERSTATUS >=0";
			}

			int int_CNo_WithChkDigit, int_CNo, int_BID, int_OUID;
			try {
				int_CNo = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_customer", "ucust_consumerno"));
				int_BID = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_customer", "ucust_b_id_ref"));
				int_OUID = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_customer", "ucust_ou_id_ref"));
				int_CNo_WithChkDigit = int_CNo; // Compiere: the check digit calculation (cls_ReferenceNumber) is switched off
			} catch (Exception ex) {
				log.log(Level.WARNING, "ApproveTariffLoad_Post: new reference number", ex);
				return false;
			}

			String str_Cust_ID = obj_Doc.pbl_str_getData("tbl_customer", "ucust_id");
			String isPartial = obj_Doc.pbl_str_getData("tbl_miscinfo", "UMI_ISPARTAILBG");
			String appno = obj_Doc.pbl_str_getData("tbl_connectioninfo", "UCI_APPNO") == null ? ""
					: obj_Doc.pbl_str_getData("tbl_connectioninfo", "UCI_APPNO");

			String Ref_No_Old = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT lpad(b_no,2,0)||'-'||OU_CODE||'-'||lpad(UCUST_CONSUMERNO,7,0) "
					+ "CUST_CONSUMERNO from TBL_CUSTOMER inner join tbl_md_batches on b_id = UCUST_B_ID_REF inner join tbl_md_operationunits on "
					+ "ou_id = UCUST_OU_ID_REF WHERE UCUST_DOC_ID_REF = " + p_int_Doc_ID + " AND UCUST_VERSION = 0");
			if (Ref_No_Old == null)
				Ref_No_Old = "";

			if (!obj_Doc.pbl_bln_addNewTable("tbl_md_customers",
					"select CUST_B_ID_REF,CUST_OU_ID_REF,lpad(CUST_CONSUMERNO,7,0) CUST_CONSUMERNO from TBL_MD_CUSTOMERS WHERE CUST_ID=" + str_Cust_ID + "")) {
				log.warning("ApproveTariffLoad_Post: TBL_MD_CUSTOMERS not added");
				return false;
			}
			obj_Doc.pbl_bln_isNextRowAvailable("tbl_md_customers");
			int int_CNo_old = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_md_customers", "CUST_CONSUMERNO"));
			int int_BID_old = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_md_customers", "CUST_B_ID_REF"));
			int int_OUID_old = Integer.parseInt(obj_Doc.pbl_str_getData("tbl_md_customers", "CUST_OU_ID_REF"));
			// reference no not changed: keep the old reference no of the master
			if (int_BID == int_BID_old && int_OUID == int_OUID_old && int_CNo == int_CNo_old) {
				Map<String, Object> r = TariffLoadCopy.firstRow("SELECT CUST_OLD_REFNO FROM TBL_MD_CUSTOMERS WHERE CUST_ID =  "
						+ obj_Doc.pbl_str_getData("tbl_customer", "ucust_id") + " ");
				if (r != null)
					Ref_No_Old = r.get("CUST_OLD_REFNO") == null ? null : r.get("CUST_OLD_REFNO").toString();
			}

			// master customer: with meter details (meter changed) also the reference no month
			obj_Doc.prt_vid_setQuery(" select count(*) from tbl_meterdetails where ucmd_doc_id_ref=" + p_int_Doc_ID + " "
					+ " AND ucmd_version=" + int_CurrrentVersion);
			int int_count = Integer.parseInt(obj_Doc.pbl_bln_executeQuery(1));
			String ct = "tbl_customer", ci = "tbl_connectioninfo", mi = "tbl_miscinfo";
			String str_ApproveQuery1 = "update tbl_md_customers set " + "CUST_CONNECTIONTYPE=" + q(obj_Doc.pbl_str_getData(ct, "ucust_connectiontype_ref"))
					+ "," + "CUST_B_ID_REF=" + q(obj_Doc.pbl_str_getData(ct, "ucust_b_id_ref")) + "," + "CUST_OU_ID_REF="
					+ q(obj_Doc.pbl_str_getData(ct, "ucust_ou_id_ref")) + "," + "CUST_CONSUMERNO=" + int_CNo_WithChkDigit + ","
					+ (int_count > 0 ? "CUST_CNG_REF_MONTH=(SELECT BILLCYC_MONTH FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1)," : "")
					+ "CUST_OLD_REFNO= " + q(Ref_No_Old) + "," + "CUST_TRF_ID_REF=" + q(obj_Doc.pbl_str_getData(ci, "uci_trf_id_ref")) + ","
					+ "CUST_LOAD=" + q(obj_Doc.pbl_str_getData(ci, "uci_load")) + "," + "CUST_ISSTREETLIGHT="
					+ q(obj_Doc.pbl_str_getData(ci, "uci_isstreetlight")) + "," + "CUST_SCC_ID_REF=" + q(obj_Doc.pbl_str_getData(mi, "UMI_SCC_ID_REF"))
					+ "," + "CUST_SUPPLYPOINTS=" + q(obj_Doc.pbl_str_getData(ci, "uci_supplypoints")) + "," + "CUST_SEASONALCODE="
					+ q(obj_Doc.pbl_str_getData(ci, "uci_seasonalcode_ref")) + "," + "CUST_INCOMETAXCODE="
					+ q(obj_Doc.pbl_str_getData(ci, "uci_incometaxcode_ref")) + "," + "CUST_METERRENT=" + q(obj_Doc.pbl_str_getData(mi, "umi_meterrent"))
					+ "," + "CUST_SERVICERENT=" + q(obj_Doc.pbl_str_getData(mi, "umi_servicerent")) + "," + "CUST_TOTALOTHERCHARGES="
					+ q(obj_Doc.pbl_str_getData(mi, "umi_totalothercharges")) + "," + "CUST_TOTALSECURITY = CUST_TOTALSECURITY+"
					+ obj_Doc.pbl_str_getData(mi, "umi_totalsecurity") + "," + "CUST_TOTALCAPITALCOST="
					+ q(obj_Doc.pbl_str_getData(mi, "umi_totalcapitalcost")) + " WHERE CUST_ID=" + str_Cust_ID;

			// other charges
			ArrayList<String> al_OC_Quries = new ArrayList<>();
			boolean bln_IsOtherCharges = false;
			try {
				if (Integer.parseInt(obj_Doc.pbl_str_getData(mi, "umi_totalothercharges")) > 0)
					bln_IsOtherCharges = true;
			} catch (Exception exp) {
				// Compiere: not a number -> no other charges
			}
			if (bln_IsOtherCharges) {
				al_OC_Quries.add("delete from tbl_md_customerothercharges where coc_cust_id_ref=" + str_Cust_ID);
				while (obj_Doc.pbl_bln_isNextRowAvailable("tbl_otherchargesdetails")) {
					al_OC_Quries.add("insert into tbl_md_customerothercharges(" + "COC_CUST_ID_REF," + "COC_OTHERCHARGESAMOUNT,"
							+ "COC_OC_ID_REF) values(" + str_Cust_ID + "," + q(obj_Doc.pbl_str_getData("tbl_otherchargesdetails", "UCOCD_OTHERCHARGESAMOUNT"))
							+ "," + q(obj_Doc.pbl_str_getData("tbl_otherchargesdetails", "UCOCD_OC_ID_REF")) + ")");
				}
			} else {
				al_OC_Quries.add("delete from tbl_md_customerothercharges where COC_CUST_ID_REF=" + str_Cust_ID);
			}

			// street light
			ArrayList<String> al_SLD_Quries = new ArrayList<>();
			boolean bln_IsStreetLight = false;
			al_SLD_Quries.add("Delete from tbl_md_CustomerStreetLightInfo where CSLI_CUST_ID_REF=" + str_Cust_ID);
			al_SLD_Quries.add("Delete from tbl_md_CustomerStreetLightDeta where CSLD_CUST_ID_REF=" + str_Cust_ID);
			try {
				if (Integer.parseInt(obj_Doc.pbl_str_getData(ci, "uci_isstreetlight")) > 0)
					bln_IsStreetLight = true;
			} catch (Exception exp) {
				// Compiere: not a number -> no street light
			}
			if (bln_IsStreetLight) {
				if (obj_Doc.pbl_bln_isNextRowAvailable("tbl_streetlightinfo")) {
					String si = "tbl_streetlightinfo", sd = "tbl_streetlightdetail";
					al_SLD_Quries.add("insert into tbl_md_CustomerStreetLightInfo(" + "CSLI_CUST_ID_REF," + "CSLI_LENGTH," + "CSLI_SLC_ID_REF,"
							+ "CSLI_LINERATE," + "CSLI_GRANDTOTALWATTAGE) values (" + str_Cust_ID + "," + q(obj_Doc.pbl_str_getData(si, "ucsli_length"))
							+ "," + q(obj_Doc.pbl_str_getData(si, "UCSLI_SLC_ID_REF")) + "," + q(obj_Doc.pbl_str_getData(si, "ucsli_linerate")) + ","
							+ q(obj_Doc.pbl_str_getData(si, "ucsli_grandtotalwattage")) + ")");
					while (obj_Doc.pbl_bln_isNextRowAvailable(sd)) {
						al_SLD_Quries.add("insert into tbl_md_CustomerStreetLightDeta(" + "CSLD_CUST_ID_REF," + "CSLD_WC_ID_REF," + "CSLD_WAPDABULB,"
								+ "CSLD_LOCALBODYBULB," + "CSLD_LOCALBODYTUBE," + "CSLD_LOCALBODYLAMP," + "CSLD_TOTALWATTAGE," + "CSLD_REMARKS) values ("
								+ str_Cust_ID + "," + q(obj_Doc.pbl_str_getData(sd, "ucsld_wc_id_ref")) + ","
								+ z(obj_Doc.pbl_str_getData(sd, "ucsld_wapdabulb")) + "," + z(obj_Doc.pbl_str_getData(sd, "ucsld_localbodybulb")) + ","
								+ z(obj_Doc.pbl_str_getData(sd, "ucsld_localbodytube")) + "," + z(obj_Doc.pbl_str_getData(sd, "ucsld_localbodylamp")) + ","
								+ z(obj_Doc.pbl_str_getData(sd, "ucsld_totalwattage")) + "," + q(obj_Doc.pbl_str_getData(sd, "ucsld_remarks")) + ")");
					}
				} else {
					log.warning("ApproveTariffLoad_Post: street light info record not found for document " + p_int_Doc_ID);
					return false;
				}
			}

			// capital cost (12) / security (13) instalments
			int flag = 0;
			String str_customerInstallment = "";
			if (obj_Doc.pbl_bln_isNextRowAvailable("tbl_capitalcost")) {
				flag = 1;
				str_customerInstallment = installment(obj_Doc, "tbl_capitalcost", str_Cust_ID, "12,");
			}
			int flag1 = 0;
			String str_customerInstallment1 = "";
			if (obj_Doc.pbl_bln_isNextRowAvailable("tbl_security")) {
				flag1 = 1;
				str_customerInstallment1 = installment(obj_Doc, "tbl_security", str_Cust_ID, "13,");
			}

			// bank guarantee: values read from self (Compiere: super), rows iterated on obj_Doc - kept as in Compiere
			int flag2 = 0;
			ArrayList<String> al_BG_Queries = new ArrayList<>();
			String bg = "tbl_bankgurantee";
			while (obj_Doc.pbl_bln_isNextRowAvailable(bg)) {
				flag2 = 1;
				obj_Doc.pbl_bln_addNewTable("tbl_md_bankgurantee", "Select * from tbl_md_bankgurantee where mbg_cust_id_ref = " + str_Cust_ID);
				String start = self.pbl_str_getData(bg, "BG_START_DATE"), expiry = self.pbl_str_getData(bg, "BG_EXPIRY_DATE");
				String dates = " case when " + start + " is null then null else to_date('" + start + "','YYYY-MM-DD') end," + " case when "
						+ expiry + " is null then null else to_date('" + expiry + "','YYYY-MM-DD') end,";
				if (obj_Doc.pbl_bln_isNextRowAvailable("tbl_md_bankgurantee")) {
					int int_form_bg_id = Integer.parseInt(self.pbl_str_getData(bg, "BG_ID"));
					self.prt_vid_setQuery(" select MBG_ID FROM  TBL_MD_BANKGURANTEE WHERE  MBG_CUST_ID_REF = " + str_Cust_ID);
					int int_MD_bg_id = Integer.parseInt(self.pbl_bln_executeQuery(1));
					if (int_form_bg_id == int_MD_bg_id) {
						al_BG_Queries.add("update TBL_MD_BANKGURANTEE set " + "MBG_BANK_NAME = " + text(self.pbl_str_getData(bg, "BG_BANK_NAME")) + ","
								+ "MBG_AMOUNT = CASE WHEN " + isPartial + " = 1 THEN MBG_AMOUNT+" + self.pbl_str_getData(bg, "BG_AMOUNT") + " else "
								+ self.pbl_str_getData(bg, "BG_AMOUNT") + " end ," + "MBG_START_DATE = " + " case when " + start
								+ " is null then null else to_date('" + start + "','YYYY-MM-DD') end," + "MBG_EXPIRY_DATE = " + " case when " + expiry
								+ " is null then null else to_date('" + expiry + "','YYYY-MM-DD') end," + "MBG_STATUS = " + "1," + "MBG_TIMESTAMP = "
								+ "sysdate " + "where MBG_ID = " + int_MD_bg_id + " AND  MBG_CUST_ID_REF=" + str_Cust_ID);
					} else {
						al_BG_Queries.add("insert into TBL_MD_BANKGURANTEE(" + "MBG_ID," + "MBG_BANK_NAME," + "MBG_AMOUNT," + "MBG_START_DATE,"
								+ "MBG_EXPIRY_DATE," + "MBG_CUST_ID_REF," + "MBG_STATUS," + "MBG_TIMESTAMP" + ") values(" + self.pbl_str_getData(bg, "BG_ID")
								+ "," + text(self.pbl_str_getData(bg, "BG_BANK_NAME")) + "," + self.pbl_str_getData(bg, "BG_AMOUNT") + "," + dates
								+ str_Cust_ID + " ," + "1," + "sysdate" + ")");
					}
					al_BG_Queries.add("update tbl_md_customers set CUST_IS_BG = 1, " + " CUST_TOTALBANKGUARANTEE =  CUST_TOTALBANKGUARANTEE + "
							+ self.pbl_str_getData(bg, "bg_amount") + " , " + " CUST_APPLICATIONNO = CASE WHEN " + isPartial + " = 1 THEN "
							+ text(appno) + "||substr(CUST_APPLICATIONNO,2) " + " ELSE CUST_APPLICATIONNO END " + "  where cust_id=" + str_Cust_ID);
				} else {
					int int_MBG_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select MBG_ID_SEQ.NEXTVAL from dual");
					if (int_MBG_ID == 0)
						int_MBG_ID = 1;
					al_BG_Queries.add("insert into TBL_MD_BANKGURANTEE(" + "MBG_ID," + "MBG_BANK_NAME," + "MBG_AMOUNT," + "MBG_START_DATE,"
							+ "MBG_EXPIRY_DATE," + "MBG_CUST_ID_REF," + "MBG_STATUS," + "MBG_TIMESTAMP" + ") values(" + int_MBG_ID + ","
							+ text(self.pbl_str_getData(bg, "BG_BANK_NAME")) + "," + self.pbl_str_getData(bg, "BG_AMOUNT") + "," + dates + str_Cust_ID
							+ " ," + "1," + "sysdate" + ")");
					al_BG_Queries.add("update tbl_md_customers set CUST_IS_BG = 1, CUST_TOTALBANKGUARANTEE= nvl(CUST_TOTALBANKGUARANTEE,0)+ "
							+ self.pbl_str_getData(bg, "bg_amount") + ", " + " CUST_APPLICATIONNO = CASE WHEN " + isPartial + " = 1 THEN "
							+ text(appno) + "||substr(CUST_APPLICATIONNO,2) " + " ELSE CUST_APPLICATIONNO END " + "  where cust_id=" + str_Cust_ID);
				}
			}

			// meters (only when the meters were changed: TBL_MRDETAIL row of the document)
			String str_ApproveQuery3;
			String str_ApproveQuery6;
			ArrayList<String> al_Meter_Queries = new ArrayList<>();
			if (obj_Doc.pbl_bln_isNextRowAvailable("tbl_mrdetail")) {
				if (!obj_Doc.pbl_bln_addNewTable("tbl_mrmeterdetail", "SELECT umrmd_cmd_meter_id_ref FROM tbl_mrmeterdetail WHERE umrmd_umrd_id_ref="
						+ "(select umrd_id from tbl_mrdetail where umrd_doc_id_ref=" + p_int_Doc_ID + " AND umrd_version=(Select DOC_CURRENTVERSION "
						+ "from tbl_doc_index where doc_id = " + p_int_Doc_ID + "))")) {
					log.warning("ApproveTariffLoad_Post: tbl_mrmeterdetail not added");
					return false;
				}
				String str_MeterNumberList = "";
				while (obj_Doc.pbl_bln_isNextRowAvailable("tbl_mrmeterdetail"))
					str_MeterNumberList += "," + obj_Doc.pbl_str_getData("tbl_mrmeterdetail", "umrmd_cmd_meter_id_ref");
				if (str_MeterNumberList.length() > 1)
					str_MeterNumberList = str_MeterNumberList.substring(1);
				// kept as in Compiere: no removed meter -> "in ()" fails and the Post fails
				al_Meter_Queries.add("Update tbl_md_customermeterdetails Set cmd_meterstatus=-2 where cmd_meter_id in (" + str_MeterNumberList
						+ ") and CMD_CUST_ID_REF = " + str_Cust_ID + "");
				String md = "tbl_meterdetails";
				while (obj_Doc.pbl_bln_isNextRowAvailable(md)) {
					int int_CMD_ID = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("SELECT CMD_METER_ID.nextval FROM dual");
					// values unquoted, as in Compiere
					al_Meter_Queries.add("insert into tbl_md_customermeterdetails(" + "CMD_METER_ID," + "CMD_CUST_ID_REF," + "CMD_SETNO,"
							+ "CMD_METERCATEGORY," + "CMD_ISCOMBO," + "CMD_KVARHCODE," + "CMD_RESETNO," + "CMD_F_ID_REF," + "CMD_DT_ID_REF,"
							+ "CMD_METERNUMBER," + "CMD_ML_ID_REF," + "CMD_MANUF_ID_REF," + "CMD_MT_ID_REF," + "CMD_MULTIPLYINGFACTOR,"
							+ "CMD_METERRANGE," + "CMD_PRESENTREADING," + "CMD_METERSTATUS," + "METERCODE," + "CMD_PREVIOUSREADING,"
							+ "CMD_PREVIOUSMETERSTATUS," + "CMD_LOCKTIMEREAD) values(" + int_CMD_ID + "," + str_Cust_ID + ","
							+ obj_Doc.pbl_str_getData(md, "ucmd_setno") + "," + obj_Doc.pbl_str_getData(md, "ucmd_metercategory") + ","
							+ obj_Doc.pbl_str_getData(md, "ucmd_iscombo") + "," + obj_Doc.pbl_str_getData(md, "ucmd_kvarhcode") + ","
							+ obj_Doc.pbl_str_getData(md, "ucmd_resetno") + "," + obj_Doc.pbl_str_getData(md, "ucmd_f_id_ref") + ","
							+ obj_Doc.pbl_str_getData(md, "ucmd_dt_id_ref") + "," + obj_Doc.pbl_str_getData(md, "ucmd_meternumber") + ","
							+ obj_Doc.pbl_str_getData(md, "ucmd_ml_id_ref") + "," + obj_Doc.pbl_str_getData(md, "ucmd_manuf_id_ref") + ","
							+ obj_Doc.pbl_str_getData(md, "ucmd_mt_id_ref") + "," + obj_Doc.pbl_str_getData(md, "ucmd_multiplyingfactor") + ","
							+ obj_Doc.pbl_str_getData(md, "ucmd_meterrange") + "," + obj_Doc.pbl_str_getData(md, "ucmd_presentreading") + ","
							+ obj_Doc.pbl_str_getData(md, "ucmd_meterstatus") + ","
							+ "(SELECT lpad(MT_FUNCTION,2,0)||''||MT_BASE||''||MT_VOLTSPHASEWIRES||''||lpad(MT_AMPERES,2,0) FROM TBL_MD_METERTYPES WHERE MT_ID = "
							+ obj_Doc.pbl_str_getData(md, "ucmd_mt_id_ref") + ")" + ",0,0,0)");
					al_Meter_Queries.add("update tbl_meterdetails " + "set ucmd_cmd_id_ref=" + int_CMD_ID + " where ucmd_doc_id_ref=" + p_int_Doc_ID
							+ " and ucmd_version=" + int_CurrrentVersion + " and ucmd_setno=" + obj_Doc.pbl_str_getData(md, "ucmd_setno")
							+ " and ucmd_metercategory=" + obj_Doc.pbl_str_getData(md, "ucmd_metercategory"));
				}
				str_ApproveQuery3 = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Approved_Status_ID + "," + "DOC_LASTACTION_TIMESTAMP = systimestamp , "
						+ "DOC_ISPOSTED=1" + " WHERE DOC_ID=" + p_int_Doc_ID;
				str_ApproveQuery6 = "update tbl_md_customers set " + "CUST_F_ID_REF=(select UCMD_F_ID_REF FROM tbl_meterdetails where ucmd_doc_id_ref="
						+ p_int_Doc_ID + " AND UCMD_SETNO = 1 AND UCMD_METERCATEGORY = 1 AND ucmd_version=" + int_CurrrentVersion + "),"
						+ "CUST_DT_ID_REF=(select UCMD_DT_ID_REF FROM tbl_meterdetails where ucmd_doc_id_ref=" + p_int_Doc_ID
						+ " AND UCMD_SETNO = 1 AND UCMD_METERCATEGORY = 1 AND ucmd_version=" + int_CurrrentVersion + "),"
						+ "TOTAL_KWH_METER=(select max(UCMD_SETNO) FROM tbl_meterdetails where ucmd_doc_id_ref=" + p_int_Doc_ID
						+ " AND UCMD_METERCATEGORY = 1 AND ucmd_version=" + int_CurrrentVersion + ")" + " WHERE CUST_ID=" + str_Cust_ID;
			} else {
				str_ApproveQuery3 = "Update TBL_DOC_INDEX Set " + "DOC_DOCS_ID_REF=" + int_Approved_Status_ID + "," + "DOC_LASTACTION_TIMESTAMP = systimestamp , "
						+ "DOC_ISPOSTED=1" + " WHERE DOC_ID=" + p_int_Doc_ID;
				str_ApproveQuery6 = "update tbl_md_customers set " + "CUST_DT_ID_REF=" + q(obj_Doc.pbl_str_getData(ci, "uci_dt_id_ref"))
						+ " WHERE CUST_ID=" + str_Cust_ID;
			}
			// Compiere also built str_ApproveQuery6FL (update TBL_CONNECTIONINFO ...) but never executed it: not built here

			String str_ApproveQuery2 = "Update tbl_customer Set " + " ucust_consumerno=" + int_CNo_WithChkDigit + " where UCUST_DOC_ID_rEF="
					+ p_int_Doc_ID + " AND ucust_version=" + int_CurrrentVersion;

			if (bln_IsAdded && bol_connectiontype)
				bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(str_Update);
			if (bln_IsAdded)
				bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(str_ApproveQuery1);
			if (bln_IsAdded)
				bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(str_ApproveQuery2);
			if (bln_IsAdded)
				bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(str_ApproveQuery3);
			if (bln_IsAdded && istrue_trf_66)
				bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(str_tbl_backup_66);
			if (bln_IsAdded)
				bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(str_ApproveQuery6);
			if (bln_IsAdded && flag == 1)
				bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(str_customerInstallment);
			if (bln_IsAdded && flag1 == 1)
				bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(str_customerInstallment1);
			if (bln_IsAdded && flag2 == 1) {
				// kept as in Compiere: every bank guarantee statement runs, the result is the one of the last statement
				for (String sql : al_BG_Queries)
					bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(sql);
			}
			for (String sql : al_OC_Quries) {
				if (bln_IsAdded)
					bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(sql);
			}
			for (String sql : al_SLD_Quries) {
				if (bln_IsAdded)
					bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(sql);
			}
			for (String sql : al_Meter_Queries) {
				if (bln_IsAdded)
					bln_IsAdded = obj_Doc.pbl_bln_AddToTransaction(sql);
			}
			return bln_IsAdded;
		} catch (Exception exp) {
			log.log(Level.WARNING, "ApproveTariffLoad_Post " + p_int_Doc_ID, exp);
			return false;
		}
	}

	/** tbl_md_customerinstallments row of a TBL_BILLINSTALLMENT row (12 capital cost, 13 security); values unquoted as in Compiere */
	private static String installment(pbl_cls_Document d, String t, String custId, String type) {
		String n = d.pbl_str_getData(t, "UBI_NOOFINSTALLMENT"), a = d.pbl_str_getData(t, "UBI_AMOUNTPERINSTALLMENTS");
		return "insert into tbl_md_customerinstallments(" + "CI_CUST_ID_REF," + "CI_INSTALLMENTTYPE," + "CI_TOTALINSTALLMENTS,"
				+ "CI_REMAININGINSTALLMENTS," + "CI_INSTALLMENTMONTH," + "CI_INSTALLMENT_TOT_AMT," + "CI_INSTALLMENT_REM_AMT,"
				+ "CI_INSTALLMENT_BAL_AMT) values(" + custId + "," + type + n + "," + n + "," + "to_date('" + d.pbl_str_getData(t, "UBI_PAYMENTDATE")
				+ "','YYYY-MM-DD')," + "(" + n + ") * (" + a + ")," + "(" + n + ") * (" + a + ")," + "0)";
	}

	// ---------------------------------------------------------------- helpers

	/** was pvt_MakeQueryValue */
	private static String q(String v) {
		return pbl_cls_TariffLoadDocument.q(v);
	}

	/** was pvt_NullToZero */
	private static String z(String v) {
		return pbl_cls_TariffLoadDocument.pvt_NullToZero(v);
	}

	/** Compiere's '" + value + "' (always quoted), ' doubled; null -&gt; '' (= NULL; Compiere wrote the text 'null') */
	private static String text(String v) {
		return "'" + (v == null ? "" : v).replace("'", "''") + "'";
	}

	/** rs.getInt(1) of the first row, noRow when there is none; SQL errors are thrown */
	private static int int1(String sql, int noRow) throws SQLException {
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(sql, null);
			rs = ps.executeQuery();
			return rs.next() ? rs.getInt(1) : noRow;
		} finally {
			DB.close(rs, ps);
		}
	}
}
