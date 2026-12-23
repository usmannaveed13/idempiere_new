package com.lesco.process.process.cs;

import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;
import org.compiere.util.Env;

import com.lesco.process.util.cs.Cp52Document;
import com.lesco.process.util.cs.Cp52Form;
import com.lesco.process.util.cs.Cp52Window;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_CP52Filter</code> (E:\cs, Customer Services Panel button CP-52,
 * AD_Process_ID 1001118). Copies the customer data of the panel row into the CP-52 helper tables
 * (CU_NAMECONTACTS_DETAIL and the CP_* child tables) in ONE transaction, then opens AD window 1000731 on the new
 * CU_NAMECONTACTS_DETAIL record.
 * <p>
 * All checks, queries and messages are as in Compiere. Differences:
 * <ul>
 * <li>Compiere <code>ADialog.error(msg)</code> + return false is now an {@link AdempiereException} with the same text
 * (shown by the process dialog; nothing is changed)</li>
 * <li>Compiere returned false silently on unexpected errors; here the error text is shown, everything is rolled back</li>
 * <li>Compiere <code>pi.setSummary("StartWindowFromProcess: 1000731")</code> is replaced by AEnv.zoom on the UI thread</li>
 * </ul>
 * Compiere and iDempiere share the database; nothing in the database or Application Dictionary is changed.
 */
public class CP52Filter extends SvrProcess {

	/** AD_Process_ID of the CP-52 button (only this ID does anything, as in Compiere) */
	public static final int PROCESS_CP52 = 1001118;
	/** target window */
	public static final int AD_WINDOW_ID = 1000731;
	public static final String TABLE_NAME = "CU_NAMECONTACTS_DETAIL";
	public static final String KEY_COLUMN = "CU_NAMECONTACTS_DETAIL_ID";

	private int recordId = 0;

	@Override
	protected void prepare() {
	}

	/** was startProcess */
	@Override
	protected String doIt() throws Exception {
		int recID = getRecord_ID();
		int pid = getProcessInfo().getAD_Process_ID();
		int userId = getAD_User_ID();
		int clientId = getAD_Client_ID();
		int orgId = Env.getAD_Org_ID(getCtx());
		if (log.isLoggable(Level.INFO))
			log.info("CP-52 pid=" + pid + " CS_PanelFilter_ID=" + recID + " client=" + clientId + " org=" + orgId + " user=" + userId);

		if (pid != PROCESS_CP52)
			return "This button is not yet ported to iDempiere"; // Compiere: flag stays false, nothing happens

		openCP52(recID, userId, clientId, orgId); // throws AdempiereException with the Compiere text on any failure
		zoom(recordId);
		return "";
	}

	/** was pvt_bln_OpenCP52 */
	private void openCP52(int panelId, int userId, int clientId, int orgId) {
		String q = "select BUTTON_CUST_ID_REF from CS_PANELFILTERBUTTON where CS_PANELFILTER_ID=" + panelId;
		int customerId = Cp52Document.getIntFromSelectQuery(q);
		int currMonth = Cp52Document.getIntFromSelectQuery(" SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT  = 1 ");

		Cp52Document doc = new Cp52Document();
		try {
			doc.addNewTable("tbl_queue", "SELECT doc_id FROM TBL_DOC_INDEX_DATAENTRY "
					+ " inner join TBL_BILLINGDETAIL_DATAENTRY on doc_id  =  UBILLD_DOC_ID_REF and doc_currentversion = UBILLD_VERSION "
					+ " WHERE UBILLD_CUST_ID_REF = " + customerId + " AND " + " doc_docs_id_ref in (18,7,59) AND "
					+ " DOC_BILLCYC_ID_REF = " + currMonth + " AND " + " doc_doct_id_ref = 84 ");

			if (doc.isNextRowAvailable("tbl_queue"))
				throw new AdempiereException("This Record is Already Under Progress !!!");

			q = " select abs(cust_status) status , cust_b_id_ref , cust_trf_id_Ref  from tbl_md_customers where cust_id = " + customerId;
			doc.addNewTable("Cust_status_batch", q);

			int custStatus = 0, batchNo = 0, trfIdRef = 0;
			try {
				if (doc.isNextRowAvailable("Cust_status_batch")) {
					custStatus = Integer.parseInt(doc.getData("Cust_status_batch", "status"));
					batchNo = Integer.parseInt(doc.getData("Cust_status_batch", "cust_b_id_ref"));
					trfIdRef = Integer.parseInt(doc.getData("Cust_status_batch", "cust_trf_id_Ref"));
				}
			} catch (NumberFormatException e) {
				// Compiere: the exception left startProcess, flag = false, no message
				throw new AdempiereException("CP-52 could not read the customer status/batch/tariff of customer " + customerId
						+ ": " + e.getMessage(), e);
			}

			if (orgId >= 90001 && orgId <= 90020) {
				if (!(trfIdRef == 1 || trfIdRef == 3 || trfIdRef == 4))
					throw new AdempiereException("You can adjust only consumers of Tariff 1 , 3 and 4  Only !!!");
			}
			if (userId != 1000749) {
				doc.setQuery(" SELECT COUNT(*) FROM TBL_ALLOW_SPECIAL_ADJUSTMENTS WHERE ASA_STATUS = 0 AND ASA_CUST_ID_REF =   "
						+ customerId + " ");
				int count = Integer.parseInt(doc.executeQuery(1));
				if (count == 0) {
					if (custStatus == 2 && (batchNo != 26 && batchNo != 36))
						throw new AdempiereException("Customer Status is Disconnected , so you cann't open the CP-52 Form  !!!");
				}
			}
			doc.removeTable("Cust_status_batch");
		} finally {
			doc.closeTables();
		}

		if (customerId <= 0) {
			// Compiere: only a console line, returned false, nothing visible
			throw new AdempiereException("INVALID Customer ID From Customer Details (CS_PANELFILTER_ID=" + panelId + ")");
		}

		Cp52Form form = new Cp52Form(userId);
		boolean done = false;
		String error = null;
		try {
			done = form.startTransaction();
			if (done)
				done = form.clearCP52(panelId);
			if (done)
				done = form.copyCP52FromCustIDNetmetering(customerId, userId, clientId, orgId);
			if (done)
				done = form.commitTransaction();
		} catch (Exception e) {
			// e.g. missing sequence, empty units query: Compiere left the transaction open (= not committed); we roll back
			log.log(Level.SEVERE, "CP-52 failed for customer " + customerId, e);
			done = false;
			error = e.getMessage() != null ? e.getMessage() : e.toString();
		}
		if (!done) {
			form.rollbackTransaction(); // never commit partial data
			if (error == null)
				error = form.getLastError();
			throw new AdempiereException("CP-52 could not be created, nothing was saved. " + (error == null ? "" : error));
		}
		recordId = form.recordId;
	}

	/** was pi.setWindowRecID + setSummary("StartWindowFromProcess: 1000731"): open the window on the UI thread */
	private void zoom(final int newRec) {
		if (newRec <= 0)
			return;
		Cp52Window.open(getProcessInfo(), Cp52Window.AD_WINDOW_ID, newRec); // testing page: shown in its box; filters EVERY tab by CU_NAMECONTACTS_DETAIL_ID (no AEnv.zoom: it filters the first tab only)
	}
}
