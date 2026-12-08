package com.lesco.process.process.cu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.model.MTable;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cs.Cp52CustomerDetails;
import com.lesco.process.util.cu.pbl_cls_FTDocument;
import com.lesco.process.util.cu.pbl_cls_NameContactsDocument;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_CUPanelFilter</code> (Customer Updates Panel, AD window 1000340).
 * One class serves many buttons, selected by AD_Process_ID. Ported so far:
 * <ul>
 * <li>1000278 Details (tab Filter): fills tabs Customer Details (CU_PANEL_DETAIL) and Meter Details (CU_PANEL_METERS)
 * and sets CustID / Status of the Buttons tab (CU_PANEL_BUTTONS), whose read-only logic enables the buttons</li>
 * <li>1000885 Reset (tab Filter): clears the three tabs</li>
 * <li>1000279 Correction of Name / Contacts (tab Buttons): queue checks, fills window 1000341 (pbl_cls_NameContactsDocument) and opens
 * it on the new CU_NAMECONTACTS_DETAIL record</li>
 * <li>1001696 Change of Feeder / Transformer (tab Buttons): fills window 1000833 (pbl_cls_FTDocument) and opens it</li>
 * </ul>
 * The other buttons of the Buttons tab (Name / Contacts, Ownership, Reference No, Tariff / Load, Misc Updates, ED &amp; Govt,
 * Feeder / Transformer, Corporation, Meter / Service Rent, FBR Tax Exemption, ...) return a message and change nothing until
 * they are ported one by one.
 * <p>
 * Differences to Compiere: the filter values are bind variables (Compiere pasted them into the SQL text). The statements
 * run without a transaction (auto-commit), as Compiere's pbl_cls_DBChecks did, so the cleanup of a failed Details stays.
 * No table or Application Dictionary change is needed.
 */
public class CUPanelFilter extends SvrProcess {

	public static final int PROCESS_DETAILS = 1000278;
	public static final int PROCESS_RESET = 1000885;
	/** Buttons tab: Correction of Name / Contacts -&gt; window 1000341 */
	public static final int PROCESS_NAME_CONTACTS = 1000279;
	/** Buttons tab: Change of Feeder / Transformer -&gt; window 1000833 */
	public static final int PROCESS_FEEDER_TRANSFORMER = 1001696;
	public static final int WINDOW_NAME_CONTACTS = 1000341;
	public static final int WINDOW_FEEDER_TRANSFORMER = 1000833;
	/** was prt_vid_ErrorMsg_CU(2188) */
	private static final String ERROR_2188 = "Error Code(2188): Another Transaction of Customer Updates is already in Queue for this Customer";

	private int orgId = 0;

	@Override
	protected void prepare() {
	}

	/** was doIt: dispatch on AD_Process_ID */
	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		int recID = getRecord_ID();
		orgId = Env.getAD_Org_ID(getCtx());
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " CU_Panel_Filter_ID=" + recID + " org=" + orgId + " user=" + getAD_User_ID());

		if (pid == PROCESS_DETAILS) {
			boolean ok = customerDetails(recID);
			refreshTabs(); // Compiere: pi.refreshWindow(1..3) also after a failed filter
			if (!ok)
				throw new AdempiereException("Invalid Customer ID or Refference No ");
			return "";
		}
		if (pid == PROCESS_RESET) {
			reset(recID);
			refreshTabs();
			return "";
		}
		if (pid == PROCESS_NAME_CONTACTS)
			return openCorrNameContacts(filterId(recID));
		if (pid == PROCESS_FEEDER_TRANSFORMER)
			return openChangeFeederTrans(filterId(recID));
		return CSPanelFilterButton.NOT_PORTED;
	}

	/**
	 * The buttons are on the Buttons tab: Record_ID is then the CU_PANEL_BUTTONS_ID (Compiere, all tabs level 0: the CU_PANEL_FILTER_ID).
	 * Returns the CU_PANEL_FILTER_ID.
	 */
	private int filterId(int recID) {
		String table = getTable_ID() > 0 ? MTable.getTableName(getCtx(), getTable_ID()) : null;
		if (table != null && table.equalsIgnoreCase("cu_panel_buttons")) {
			int id = DB.getSQLValue(null, "SELECT cu_panel_filter_id FROM cu_panel_buttons WHERE cu_panel_buttons_id = ?", recID);
			if (id > 0)
				return id;
		}
		return recID;
	}

	// ---------------------------------------------------------------- Correction of Name / Contacts (1000279)

	/** was doIt branch 1000279 + pvt_bln_OpenCorrNameContacts: fill window 1000341 for the customer and open it */
	private String openCorrNameContacts(int filterId) {
		try {
			int custId = DB.getSQLValue(null, "Select CUSTOMERID from cu_panel_detail where CU_PANEL_FILTER_ID = ?", filterId);
			// Check # 1: another Customer Updates transaction of this customer is in the queue (current billing cycle)
			int inQueue = DB.getSQLValue(null, "SELECT COUNT(*) FROM TBL_DOC_INDEX "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version "
					+ " WHERE doc_doct_id_ref in (9,10,11,12,13,78,129,139) " + " AND doc_docs_id_ref in (18,7,59) "
					+ " AND doc_billcyc_id_ref = (select billcyc_id FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND uCUST_id = ?", custId);
			if (inQueue > 0)
				throw new AdempiereException(ERROR_2188);
			if (custId <= 0)
				throw new AdempiereException("Invalid Customer ID in Customer Details. Press Details first.");
			// Check # 2: a Correction of Name/Contacts of this customer is already in process
			int count = DB.getSQLValue(null, "SELECT count(UCUST_ID) FROM tbl_doc_index "
					+ " inner join TBL_CUSTOMER on doc_id = ucust_doc_id_Ref and doc_currentversion = ucust_version " + " WHERE "
					+ " doc_doct_id_ref = 9 and " + "  DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1) AND "
					+ " doc_docs_id_ref in (18,7,59) " + " AND UCUST_ID = ?", custId);
			if (count != 0)
				throw new AdempiereException("The Customer is Already in Process");

			pbl_cls_NameContactsDocument doc = new pbl_cls_NameContactsDocument();
			boolean ok = doc.pbl_bln_StartTransaction();
			if (ok)
				ok = doc.pbl_bln_CopyNameContactsFromCustID(custId);
			if (ok)
				ok = doc.pbl_bln_CommitTransaction();
			else
				doc.pbl_bln_RollbackTransaction();
			if (!ok)
				throw new AdempiereException("Unable to load data");
			// Compiere: "StartWindowFromProcess: 1000341" + pi.setWindowRecID
			BillInstalmentWindow.open(WINDOW_NAME_CONTACTS, pbl_cls_NameContactsDocument.T_DETAIL, "CU_NAMECONTACTS_DETAIL_ID", doc.m_int_recID);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	// ---------------------------------------------------------------- Change of Feeder / Transformer (1001696)

	/** was doIt branch 1001696 + pvt_bln_OpenChangeFeederTrans: fill window 1000833 for the customer and open it (no queue check) */
	private String openChangeFeederTrans(int filterId) {
		try {
			int custId = DB.getSQLValue(null, "select customerid from cu_panel_detail where cu_panel_filter_id = ?", filterId);
			if (custId <= 0)
				throw new AdempiereException("Invalid Customer ID in Customer Details. Press Details first.");
			pbl_cls_FTDocument doc = new pbl_cls_FTDocument();
			boolean ok = doc.pbl_bln_StartTransaction();
			if (ok)
				ok = doc.pbl_bln_CopyFTFromCustID(custId);
			if (ok)
				ok = doc.pbl_bln_CommitTransaction();
			else
				doc.pbl_bln_RollbackTransaction();
			if (!ok)
				throw new AdempiereException("Unable to load data");
			BillInstalmentWindow.open(WINDOW_FEEDER_TRANSFORMER, pbl_cls_FTDocument.T_DETAIL, "CU_NAMECONTACTS_DETAIL_ID", doc.m_int_recID);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	/** was pvt_bln_CustomerDetails */
	private boolean customerDetails(int recID) throws Exception {
		String col1 = "", col2 = "";
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("select customerid,referenceno from cu_panel_filter where cu_panel_filter_id = ?", null);
			ps.setInt(1, recID);
			rs = ps.executeQuery();
			if (rs.next()) {
				col1 = nvl(rs.getString(1));
				col2 = nvl(rs.getString(2));
			}
		} finally {
			DB.close(rs, ps);
		}

		// the user may only see customers of the operation units under his office (or its subset)
		StringBuilder where = new StringBuilder(" where ( cust_ou_id_ref in "
				+ " (SELECT ou_id FROM tbl_md_operationunits ou "
				+ " WHERE ''||ou_code like "
				+ " (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code= ? ) ) "
				+ " OR (cust_ou_id_ref in    "
				+ " (SELECT ou_id FROM tbl_md_operationunits ou   "
				+ " WHERE ou_code in  "
				+ " ( SELECT ou_code FROM tbl_md_operationunits,TBL_MD_OU_SUBSET "
				+ " WHERE ou_code like REPLACE(OUS_SUBSET,'0','_')  "
				+ " AND OUS_OU_ID_REF = (Select ou_id FROM tbl_md_operationunits WHERE ou_code = ? )) ) )) and ");
		List<Object> params = new ArrayList<>();
		params.add(orgId);
		params.add(orgId);

		boolean isFirst = true;
		boolean applyFilter = false;
		if (!col1.trim().equals("")) {
			where.append("CUST_ID = ? ");
			params.add(col1.trim());
			isFirst = false;
			applyFilter = true;
		}
		// Reference No: batch-OU-consumer (was cls_ReferenceNo_Parser.pbl_int_ParseIDs; an unreadable part stays 0)
		if (!col2.trim().equals("") && !col2.trim().equals("--")) {
			String[] parts = col2.split("-", 0);
			int bid = part(parts, 0), ouid = part(parts, 1), cno = part(parts, 2);
			where.append(isFirst ? "" : " and ").append(" cust_b_id_ref = ? AND cust_ou_id_ref = ? AND cust_consumerno = ? ");
			params.add(bid);
			params.add(ouid);
			params.add(cno);
			applyFilter = true;
			if (log.isLoggable(Level.FINE))
				log.fine("Reference No " + col2 + ": batch " + bid + ", OU " + ouid + ", consumer " + cno);
		}

		clearTabs(recID);
		if (!applyFilter) {
			setButtons(recID, null, null);
			log.info("Filter Data Not Selected");
			return false;
		}

		int custId = -1, custStatus = 0;
		try {
			ps = DB.prepareStatement("select cust_id, cust_status from tbl_md_customers " + where, null);
			for (int i = 0; i < params.size(); i++)
				ps.setObject(i + 1, params.get(i));
			rs = ps.executeQuery();
			if (rs.next()) {
				custId = rs.getInt(1);
				custStatus = rs.getInt(2);
			}
		} finally {
			DB.close(rs, ps);
		}
		if (custId < 0) {
			setButtons(recID, null, null);
			return false;
		}

		// Customer Details + Meter Details (was pbl_cls_CustomerDetailsLoader, CHILD_TAB)
		for (String sql : Cp52CustomerDetails.loadPanelDetails(custId, recID)) {
			if (log.isLoggable(Level.FINE))
				log.fine(sql);
			DB.executeUpdateEx(sql, null);
		}
		setButtons(recID, custId, Math.abs(custStatus));
		return true;
	}

	/** was pvt_bln_Reset */
	private void reset(int recID) {
		clearTabs(recID);
		// Compiere: CustID=0 here, '' after a failed Details
		DB.executeUpdateEx("update cu_panel_buttons set CustID=0 ,status='' where CU_PANEL_FILTER_ID = ?", new Object[] { recID }, null);
	}

	private void clearTabs(int recID) {
		DB.executeUpdateEx("delete from cu_panel_detail where cu_panel_filter_id = ?", new Object[] { recID }, null);
		DB.executeUpdateEx("delete from cu_panel_meters where cu_panel_filter_id = ?", new Object[] { recID }, null);
	}

	/**
	 * CustID / Status of the Buttons tab (null = '' as in Compiere).
	 * Compiere only updated the row: there the save of the Filter record also created the CU_PANEL_BUTTONS row
	 * (all 4 tabs were level 0). With Buttons as a child tab (level 1, like the Customer Services Panel) that row
	 * is created here when it is missing (id from AD_Sequence "cu_panel_buttons").
	 */
	private void setButtons(int recID, Integer custId, Integer status) {
		if (DB.getSQLValue(null, "SELECT COUNT(*) FROM cu_panel_buttons WHERE cu_panel_filter_id = ?", recID) <= 0) {
			int id = DB.getNextID(Env.getCtx(), "cu_panel_buttons", null);
			int user = getAD_User_ID();
			DB.executeUpdateEx("INSERT INTO cu_panel_buttons (cu_panel_buttons_id, cu_panel_filter_id, ad_client_id, ad_org_id, isactive,"
					+ " created, createdby, updated, updatedby) VALUES (?, ?, 0, 0, 'Y', SYSDATE, ?, SYSDATE, ?)",
					new Object[] { id, recID, user, user }, null);
		}
		if (custId == null)
			DB.executeUpdateEx("update cu_panel_buttons set CustID = NULL, status = NULL where CU_PANEL_FILTER_ID = ?", new Object[] { recID }, null);
		else
			DB.executeUpdateEx("update cu_panel_buttons set CustID = ?, status = ? where CU_PANEL_FILTER_ID = ?",
					new Object[] { custId, status, recID }, null);
	}

	private static int part(String[] parts, int i) {
		try {
			return Integer.parseInt(parts[i].trim());
		} catch (Exception e) {
			return 0;
		}
	}

	private static String nvl(String s) {
		return s == null ? "" : s;
	}

	/** was pi.refreshWindow(1..3) */
	private void refreshTabs() {
		ProcessWindowRefresh.refreshAllTabs(getProcessInfo());
	}
}
