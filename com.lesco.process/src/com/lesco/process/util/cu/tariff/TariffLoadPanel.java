package com.lesco.process.util.cu.tariff;

import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.model.MTable;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_TariffLoadDocument;

/**
 * Port of the Change of Tariff/Load branches of Compiere <code>org.compiere.lesco.pbl_cls_CUPanelFilter</code> (E:\lesco):
 * <ul>
 * <li>{@link #openTariffLoad(int)}: process 1000412 (Customer Updates Panel, tab Buttons; doIt line 372-434 + pvt_bln_OpenTariffLoad line
 * 1580): queue checks, fills window 1000383 "Change of Tariff/Load" (pbl_cls_TariffLoadDocument.pbl_bln_CopyTariffLoadFromCustID) and
 * opens it on the new CU_NAMECONTACTS_DETAIL record</li>
 * <li>{@link #addBankGuarantee(int, int)}: process 1002413 (production id; 1002325 on the Compiere test system), column
 * CU_CAPITALCOST.ADD_BANDKGRUANTEE on the Capital Cost tab of window 1000383 (doIt line 60-93 + pvt_bln_AddBankgruantee line 764): adds
 * a CU_TRF_BG row (tab Bank Guarantee) with the application no of the Tariff Correction tab</li>
 * </ul>
 * Kept as in Compiere: in pvt_bln_OpenTariffLoad the count of a Change of Tariff/Load already in process is never assigned
 * (<code>int int_count = 0; Integer.parseInt(..)</code>), so its message "The Customer is Already in Process" never comes; the query is
 * not run. In pvt_bln_AddBankgruantee the limits (one open / three existing bank guarantees, results 1 and 4) are commented out in
 * Compiere: only the insert is done; the two counts it read are not used and are not run here.
 * <p>
 * Differences: errors are raised as AdempiereException (Compiere: "RtnError : ..." text or a dialog); an empty APPNO is stored as NULL
 * (Compiere: the text 'null' when the Tariff Correction row has no application no); Record_ID of the Capital Cost row is mapped to its
 * CU_NAMECONTACTS_DETAIL_ID (Compiere Consolidated View: the detail record).
 */
public final class TariffLoadPanel {

	private static final CLogger log = CLogger.getCLogger(TariffLoadPanel.class);

	/** Buttons tab of the Customer Updates Panel: Change of Tariff/Load -&gt; window 1000383 */
	public static final int PROCESS_TARIFF_LOAD = 1000412;
	public static final int WINDOW_TARIFF_LOAD = 1000383;
	/** Capital Cost tab of window 1000383: add bank guarantee (Compiere production id; 1002325 = Compiere test system) */
	public static final int PROCESS_ADD_BANK_GUARANTEE = 1002413;
	public static final int PROCESS_ADD_BANK_GUARANTEE_TEST = 1002325;
	/** was prt_vid_ErrorMsg_CU(2188) */
	private static final String ERROR_2188 = "Error Code(2188): Another Transaction of Customer Updates is already in Queue for this Customer";

	private TariffLoadPanel() {
	}

	// ---------------------------------------------------------------- Change of Tariff/Load (1000412)

	/**
	 * was doIt branch 1000412 + pvt_bln_OpenTariffLoad: fill window 1000383 for the customer of the panel and open it. Compiere order: the
	 * "already queued for month end" check before the queue check 2188.
	 *
	 * @param filterId CU_PANEL_FILTER_ID
	 * @return "" after the window was opened
	 */
	public static String openTariffLoad(int filterId) {
		try {
			int custId = DB.getSQLValue(null, "Select CUSTOMERID from cu_panel_detail where CU_PANEL_FILTER_ID = ?", filterId);
			if (custId <= 0) // Compiere: Integer.parseInt("") threw -> "RtnError : Exception occured"
				throw new AdempiereException("Invalid Customer ID in Customer Details. Press Details first.");
			// another Customer Updates transaction of this customer in the queue (current billing cycle)
			String inQueue = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT UCUST_ID,doc_docs_id_ref,doc_isposted FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (9,10,11,12,13,78,129,139) " + " AND doc_docs_id_ref in (18,7,59) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) " + " AND UCUST_ID = "
					+ custId);
			// Check # 1: a Change of Tariff/Load of this customer is approved and waits for the month end posting
			String isPosted = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("SELECT doc_isposted FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (12) " + " AND doc_docs_id_ref in (10) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) " + " AND UCUST_ID = "
					+ custId);
			if ("0".equals(isPosted))
				throw new AdempiereException("Change Of Tariff Load For This Customer Already Queue For Month End Process.");
			// Check # 2
			if (inQueue != null && !inQueue.equals(""))
				throw new AdempiereException(ERROR_2188);

			// pvt_bln_OpenTariffLoad. Check # 3 (type 12 Submitted / Editing Allowed / Approved / pending in this cycle) is dead code in
			// Compiere: int_count is never assigned. Kept as in Compiere (not checked).
			pbl_cls_TariffLoadDocument doc = new pbl_cls_TariffLoadDocument();
			boolean ok = doc.pbl_bln_StartTransaction();
			if (ok)
				ok = doc.pbl_bln_CopyTariffLoadFromCustID(custId);
			if (ok)
				ok = doc.pbl_bln_CommitTransaction();
			else
				doc.pbl_bln_RollbackTransaction();
			if (!ok)
				throw new AdempiereException("Could Not Open Change of Tariff/Load!");
			// Compiere: pi.setWindowRecID(m_int_recID) + "StartWindowFromProcess: 1000383"
			BillInstalmentWindow.open(WINDOW_TARIFF_LOAD, "cu_namecontacts_detail", "CU_NAMECONTACTS_DETAIL_ID", doc.m_int_recID);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	// ---------------------------------------------------------------- add bank guarantee (1002413)

	/**
	 * was doIt branch 1002413 / 1002325. After success the caller refreshes the window (Compiere: pi.refreshWindow(7), the Bank Guarantee
	 * tab).
	 *
	 * @param tableId  AD_Table_ID of the process (CU_CAPITALCOST)
	 * @param recordId Record_ID (CU_CAPITALCOST_ID; any other value is taken as the CU_NAMECONTACTS_DETAIL_ID)
	 * @return Compiere's success text " Ready for Bank Gurantee .. "
	 */
	public static String addBankGuarantee(int tableId, int recordId) {
		int detailId = detailId(tableId, recordId);
		int correction = pvt_bln_AddBankgruantee(detailId);
		if (correction == 1) // unreachable: the check is commented out in Compiere
			throw new AdempiereException(" System allow only one Bank gurantee at a time ");
		if (correction == 2)
			throw new AdempiereException(" Problem in Adding Bank gurantee ");
		if (correction == 4) // unreachable: the check is commented out in Compiere
			throw new AdempiereException(" System only allow three bank gurantee ");
		return " Ready for Bank Gurantee .. ";
	}

	/**
	 * was pvt_bln_AddBankgruantee: a new CU_TRF_BG row (id IND_CU_BG_ID.NEXTVAL) with the APPNO of the Tariff Correction row; auto-commit
	 * as Compiere's pbl_cls_DBChecks.pbl_stc_bln_ExecuteUpdate.
	 *
	 * @return 2 = insert failed, 3 = done (1 / 4 were the limits, commented out in Compiere)
	 */
	public static int pvt_bln_AddBankgruantee(int detailId) {
		String appNo = pbl_cls_DBChecks
				.pbl_stc_str_getStringFromSelectQuery(" select APPNO from cu_connectioninfo where CU_NAMECONTACTS_DETAIL_ID = " + detailId);
		String sql = "Insert into cu_trf_bg (cu_trf_bg_ID,CU_NAMECONTACTS_DETAIL_ID,APPNO,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,"
				+ "CREATEDBY,UPDATEDBY) values(IND_CU_BG_ID.NEXTVAL ," + detailId + "," + q(appNo) + ",0,0,'Y',sysdate,sysdate,0,0)";
		int n = DB.executeUpdate(sql, (String) null);
		if (n < 0) {
			log.log(Level.WARNING, "bank guarantee not added: " + sql);
			return 2;
		}
		return 3;
	}

	/** Record_ID of a Capital Cost row -&gt; its CU_NAMECONTACTS_DETAIL_ID (like CUNameContactsStateManager.detailId) */
	public static int detailId(int tableId, int recordId) {
		String table = tableId > 0 ? MTable.getTableName(Env.getCtx(), tableId) : null;
		if (table != null && table.equalsIgnoreCase("cu_capitalcost")) {
			int id = DB.getSQLValue(null, "SELECT CU_NAMECONTACTS_DETAIL_ID FROM cu_capitalcost WHERE CU_CAPITALCOST_ID=?", recordId);
			if (id > 0)
				return id;
		}
		return recordId;
	}

	/** null / blank -&gt; NULL (Compiere: '"+value+"', i.e. the text 'null'), else quoted with ' doubled */
	private static String q(String v) {
		if (null == v || v.trim().equals(""))
			return "null";
		return "'" + v.replace("'", "''") + "'";
	}
}
