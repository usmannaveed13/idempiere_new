package com.lesco.process.process.cs;

import java.util.List;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.util.BillInstalment;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.DueDateExtension;
import com.lesco.process.util.DueDateExtensionActions;
import com.lesco.process.util.PtvFeeAdjustment;
import com.lesco.process.util.WapdaEmpFreeSupply;
import com.lesco.process.util.ChangeMdiHistory;
import com.lesco.process.util.WithdrawLps;
import com.lesco.process.util.WithdrawInstalment;
import com.lesco.process.util.WithdrawInstalmentActions;
import com.lesco.process.util.cs.Cp52ViewLoader;
import com.lesco.process.util.cs.Cp52Window;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_CSPanelFilterButton_DataEntry</code> (Customer Services Queue, tab "CSQ_Buttons").
 * One class serves several buttons, selected by AD_Process_ID. Ported so far:
 * <ul>
 * <li>1000451 View Detail (CS_QUEUEVIEWDETAIL), transaction type <b>Bill Instalment</b>: fills the helper rows of a new panel id
 * from the selected queue document and opens AD window 1000409 on them. Transaction type <b>CP-52</b>: rebuilds the CP-52 record of the
 * document under a new CU_NAMECONTACTS_DETAIL_ID ({@link Cp52ViewLoader}) and opens window 1000743 "CP-52(RO)" on it.
 * Other types answer "not yet ported".</li>
 * <li>1000849 Edit Transaction (CS_QUEUE_EDITTRANS), same as View Detail but editable (isvd=0); re-submit is BI Submit 1000470.
 * For <b>CP-52</b> the same rebuild, opened in the editable window 1000731.</li>
 * </ul>
 * Every other AD_Process_ID returns {@link CSPanelFilterButton#NOT_PORTED}.
 * <p>
 * Compiere and iDempiere share the same database: no table or Application Dictionary change is needed.
 */
public class CSPanelFilterButtonDataEntry extends SvrProcess {

	public static final int PROCESS_VIEW_DETAIL = 1000451;
	public static final int PROCESS_EDIT_TRANSACTION = 1000849;
	/** CS_QUEUE.UPDATETYPE of a CP-52 (doc type 84) */
	public static final String CP52_TYPE = "CP-52";

	@Override
	protected void prepare() {
	}

	/** was RunProcess + doIt: dispatch on AD_Process_ID */
	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		if (pid == PROCESS_VIEW_DETAIL)
			return viewDetail(getRecord_ID(), false);
		if (pid == PROCESS_EDIT_TRANSACTION)
			return viewDetail(getRecord_ID(), true);
		return CSPanelFilterButton.NOT_PORTED;
	}

	/**
	 * was RunProcess, branch pid == 1000451 || 1000849 / prt_bln_setDoc (Bill Instalment) / prt_bln_updateDoc; recID = CS_QUEUEFILTER_ID.
	 * Edit Transaction is the same branch with ViewDetail = 0 (isvd = 0, editable form).
	 */
	private String viewDetail(int filterId, boolean edit) {
		final String button = edit ? "Edit Transaction" : "View Detail";
		// the selected row (the button is enabled for exactly one selected row)
		int selected = DB.getSQLValue(null, "SELECT COUNT(*) FROM CS_Queue WHERE Selected='Y' AND CS_QUEUEFILTER_ID=?", filterId);
		if (selected < 1)
			throw new AdempiereException("Please select a transaction first.");
		if (selected > 1)
			throw new AdempiereException(edit ? "Please select only one transaction to edit." : "Please select only one transaction to view its detail.");
		List<Object> row = DB.getSQLValueObjectsEx(null, "SELECT CUSTOMERID,UPDATETYPE,Status,Doc_ID FROM CS_Queue "
				+ "WHERE Selected='Y' AND CS_QUEUEFILTER_ID=?", filterId);
		if (row == null || row.size() < 4)
			throw new AdempiereException("The selected queue row was not found.");
		int cust = toInt(row.get(0));
		String type = row.get(1) == null ? "" : row.get(1).toString();
		String status = row.get(2) == null ? "" : row.get(2).toString();
		int docId = toInt(row.get(3));

		if (CP52_TYPE.equalsIgnoreCase(type.trim()))
			return viewDetailCp52(button, edit, cust, docId, status, filterId);

		if (WithdrawInstalmentActions.isWithdrawal(type))
			return viewDetailWithdraw(button, edit, cust, docId, status, filterId);

		if (DueDateExtensionActions.isDde(type))
			return viewDetailDde(button, edit, cust, docId, status, filterId);

		if (PtvFeeAdjustment.isPtv(type))
			return viewDetailPtv(button, edit, cust, docId, status, filterId);

		if (WapdaEmpFreeSupply.isWefs(type))
			return viewDetailWefs(button, edit, cust, docId, status, filterId);

		if (ChangeMdiHistory.isCmh(type))
			return viewDetailCmh(button, edit, cust, docId, status, filterId);

		if (WithdrawLps.isWlps(type))
			return viewDetailWlps(button, edit, cust, docId, status, filterId);

		if (!BillInstalment.DOC_TYPE.equalsIgnoreCase(type.trim()))
			throw new AdempiereException(button + " for " + (type.trim().isEmpty() ? "this transaction type" : type.trim())
					+ " is not yet ported to iDempiere");
		if (cust <= 0 || docId <= 0)
			throw new AdempiereException("The selected queue row has no customer or document (CUSTOMERID=" + cust + ", DOC_ID=" + docId + ").");

		// same id source as Compiere (DB.getNextID of Cs_CustomerDetail = Oracle sequence), nothing is overwritten
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		BillInstalment.assertIdFree(newRec);
		try {
			int clientId = getAD_Client_ID();
			int userId = getAD_User_ID();
			int orgId = Env.getAD_Org_ID(getCtx());
			if (!new CSPanelFilterButton().fillCustomerAndMeter(newRec, cust, clientId, orgId, userId))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (edit)
				BillInstalment.prepareEdit(newRec, cust, docId, status);
			else
				BillInstalment.prepareViewDetail(newRec, cust, docId, status);
			// Compiere: update Cs_CustomerDetail set ACR_Doc_ID_Ref = DocID where CS_PanelFilter_ID = newRec
			DB.executeUpdateEx("UPDATE Cs_CustomerDetail SET ACR_Doc_ID_Ref=? WHERE CS_PanelFilter_ID=?", new Object[] { docId, newRec },
					null);
		} catch (RuntimeException e) {
			BillInstalment.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info(button + " Bill Instalment: queueFilter=" + filterId + " customer=" + cust + " doc=" + docId + " status=" + status
					+ " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), BillInstalment.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	/**
	 * was the same branch (prt_bln_setDoc / prt_bln_PrepareWBIDoc / prt_bln_updateDoc with type "Withdrawal of Instalment"): helper rows
	 * of a new panel id from the selected document, then AD window 1000414 on them.
	 */
	private String viewDetailWithdraw(String button, boolean edit, int cust, int docId, String status, int filterId) {
		if (cust <= 0 || docId <= 0)
			throw new AdempiereException("The selected queue row has no customer or document (CUSTOMERID=" + cust + ", DOC_ID=" + docId + ").");
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		WithdrawInstalment.assertIdFree(newRec);
		try {
			int clientId = getAD_Client_ID();
			int userId = getAD_User_ID();
			int orgId = Env.getAD_Org_ID(getCtx());
			if (!new CSPanelFilterButton().fillCustomerAndMeter(newRec, cust, clientId, orgId, userId))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (edit)
				WithdrawInstalment.prepareEdit(newRec, cust, docId, status);
			else
				WithdrawInstalment.prepareViewDetail(newRec, cust, docId, status);
			DB.executeUpdateEx("UPDATE Cs_CustomerDetail SET ACR_Doc_ID_Ref=? WHERE CS_PanelFilter_ID=?", new Object[] { docId, newRec },
					null);
		} catch (RuntimeException e) {
			WithdrawInstalment.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info(button + " Withdrawal of Instalment: queueFilter=" + filterId + " customer=" + cust + " doc=" + docId + " status=" + status
					+ " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), WithdrawInstalment.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	/**
	 * was the same branch (prt_bln_setDoc / prt_bln_PrepareDDEDoc / prt_bln_DDEHistory / prt_bln_updateDoc with type "Due Date Extension"):
	 * helper rows of a new panel id from the selected document, then AD window 1000127 on them (read-only for View Detail, editable for Edit).
	 */
	private String viewDetailDde(String button, boolean edit, int cust, int docId, String status, int filterId) {
		if (cust <= 0 || docId <= 0)
			throw new AdempiereException("The selected queue row has no customer or document (CUSTOMERID=" + cust + ", DOC_ID=" + docId + ").");
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		DueDateExtension.assertIdFree(newRec);
		try {
			int clientId = getAD_Client_ID();
			int userId = getAD_User_ID();
			int orgId = Env.getAD_Org_ID(getCtx());
			if (!new CSPanelFilterButton().fillCustomerAndMeter(newRec, cust, clientId, orgId, userId))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (edit)
				DueDateExtension.prepareEdit(newRec, cust, docId, status);
			else
				DueDateExtension.prepareViewDetail(newRec, cust, docId, status);
			DB.executeUpdateEx("UPDATE Cs_CustomerDetail SET ACR_Doc_ID_Ref=? WHERE CS_PanelFilter_ID=?", new Object[] { docId, newRec },
					null);
		} catch (RuntimeException e) {
			DueDateExtension.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info(button + " Due Date Extension: queueFilter=" + filterId + " customer=" + cust + " doc=" + docId + " status=" + status
					+ " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), DueDateExtension.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	/**
	 * was the same branch with type "PTV Fee Adjustment" (prt_bln_setDoc / prt_bln_PreparePTVFADoc / prt_bln_PTVFAHistory /
	 * prt_bln_updateDoc): helper rows of a new panel id from the selected document, then AD window 1000385.
	 */
	private String viewDetailPtv(String button, boolean edit, int cust, int docId, String status, int filterId) {
		if (cust <= 0 || docId <= 0)
			throw new AdempiereException("The selected queue row has no customer or document (CUSTOMERID=" + cust + ", DOC_ID=" + docId + ").");
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		PtvFeeAdjustment.assertIdFree(newRec);
		try {
			int clientId = getAD_Client_ID();
			int userId = getAD_User_ID();
			int orgId = Env.getAD_Org_ID(getCtx());
			if (!new CSPanelFilterButton().fillCustomerAndMeter(newRec, cust, clientId, orgId, userId))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (edit)
				PtvFeeAdjustment.prepareEdit(newRec, cust, docId, status);
			else
				PtvFeeAdjustment.prepareViewDetail(newRec, cust, docId, status);
			DB.executeUpdateEx("UPDATE Cs_CustomerDetail SET ACR_Doc_ID_Ref=? WHERE CS_PanelFilter_ID=?", new Object[] { docId, newRec },
					null);
		} catch (RuntimeException e) {
			PtvFeeAdjustment.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info(button + " PTV Fee Adjustment: queueFilter=" + filterId + " customer=" + cust + " doc=" + docId + " status=" + status
					+ " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), PtvFeeAdjustment.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	/**
	 * was the same branch with type "WAPDA Employee Free Supply" (prt_bln_setDoc / prt_bln_PrepareWEFSDoc / prt_bln_WEFSHistory /
	 * prt_bln_updateDoc): helper rows of a new panel id from the selected document, then AD window 1000422.
	 */
	private String viewDetailWefs(String button, boolean edit, int cust, int docId, String status, int filterId) {
		if (cust <= 0 || docId <= 0)
			throw new AdempiereException("The selected queue row has no customer or document (CUSTOMERID=" + cust + ", DOC_ID=" + docId + ").");
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		WapdaEmpFreeSupply.assertIdFree(newRec);
		try {
			int clientId = getAD_Client_ID();
			int userId = getAD_User_ID();
			int orgId = Env.getAD_Org_ID(getCtx());
			if (!new CSPanelFilterButton().fillCustomerAndMeter(newRec, cust, clientId, orgId, userId))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (edit)
				WapdaEmpFreeSupply.prepareEdit(newRec, cust, docId, status);
			else
				WapdaEmpFreeSupply.prepareViewDetail(newRec, cust, docId, status);
			DB.executeUpdateEx("UPDATE Cs_CustomerDetail SET ACR_Doc_ID_Ref=? WHERE CS_PanelFilter_ID=?", new Object[] { docId, newRec },
					null);
		} catch (RuntimeException e) {
			WapdaEmpFreeSupply.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info(button + " WE Free Supply: queueFilter=" + filterId + " customer=" + cust + " doc=" + docId + " status=" + status
					+ " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), WapdaEmpFreeSupply.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	/**
	 * was the same branch with type "Change MDI History" (DataEntry prt_bln_setDoc CMH / prt_bln_PrepareCMHDoc / prt_bln_updateDoc CMH):
	 * view window 1001175 for Submitted / Approved / Rejected, window 1001173 otherwise (Editing Allowed: Submit enabled).
	 */
	private String viewDetailCmh(String button, boolean edit, int cust, int docId, String status, int filterId) {
		if (cust <= 0 || docId <= 0)
			throw new AdempiereException("The selected queue row has no customer or document (CUSTOMERID=" + cust + ", DOC_ID=" + docId + ").");
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		ChangeMdiHistory.assertIdFree(newRec);
		try {
			if (!new CSPanelFilterButton().fillCustomerAndMeter(newRec, cust, getAD_Client_ID(), Env.getAD_Org_ID(getCtx()), getAD_User_ID()))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			ChangeMdiHistory.prepareQueue(newRec, cust, docId, status, edit ? 0 : 1);
			DB.executeUpdateEx("UPDATE Cs_CustomerDetail SET ACR_Doc_ID_Ref=? WHERE CS_PanelFilter_ID=?", new Object[] { docId, newRec },
					null);
		} catch (RuntimeException e) {
			ChangeMdiHistory.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info(button + " Change MDI History: queueFilter=" + filterId + " customer=" + cust + " doc=" + docId + " status=" + status
					+ " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), ChangeMdiHistory.windowFor(status), BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	/** was the same branch with type "Withdrawl of LPS" (prt_bln_PrepareWLPSDoc / prt_bln_WLPSHistory / prt_bln_updateDoc), window 1000403 */
	private String viewDetailWlps(String button, boolean edit, int cust, int docId, String status, int filterId) {
		if (cust <= 0 || docId <= 0)
			throw new AdempiereException("The selected queue row has no customer or document (CUSTOMERID=" + cust + ", DOC_ID=" + docId + ").");
		int newRec = CsSequence.nextId(CsSequence.SEQ_CUSTOMERDETAIL);
		WithdrawLps.assertIdFree(newRec);
		try {
			if (!new CSPanelFilterButton().fillCustomerAndMeter(newRec, cust, getAD_Client_ID(), Env.getAD_Org_ID(getCtx()), getAD_User_ID()))
				throw new AdempiereException("Error Code(5010): Customer Record Not Found.");
			if (edit)
				WithdrawLps.prepareEdit(newRec, cust, docId, status);
			else
				WithdrawLps.prepareViewDetail(newRec, cust, docId, status);
			DB.executeUpdateEx("UPDATE Cs_CustomerDetail SET ACR_Doc_ID_Ref=? WHERE CS_PanelFilter_ID=?", new Object[] { docId, newRec },
					null);
		} catch (RuntimeException e) {
			WithdrawLps.cleanup(newRec);
			throw e;
		}
		if (log.isLoggable(Level.INFO))
			log.info(button + " Withdraw LPS: queueFilter=" + filterId + " customer=" + cust + " doc=" + docId + " status=" + status + " newRec=" + newRec);
		BillInstalmentWindow.open(getProcessInfo(), WithdrawLps.AD_WINDOW_ID, BillInstalment.T_CUSTOMERDETAIL, newRec);
		return "";
	}

	/**
	 * was pbl_cls_CSPanelFilterButton_DataEntry 783-803: CP-52 -> pbl_cls_CP52_DataEntry.pbl_int_ViewDetail (window 1000743) /
	 * pbl_int_Edit (window 1000731); both rebuild the CP-52 record under a new id from the *_DATAENTRY tables of the document.
	 */
	private String viewDetailCp52(String button, boolean edit, int cust, int docId, String status, int filterId) {
		if (docId <= 0)
			throw new AdempiereException("The selected queue row has no document (DOC_ID=" + docId + ").");
		int recId = Cp52ViewLoader.load(docId); // one transaction; throws with nothing saved
		if (log.isLoggable(Level.INFO))
			log.info(button + " CP-52: queueFilter=" + filterId + " customer=" + cust + " doc=" + docId + " status=" + status + " newDetailId="
					+ recId);
		Cp52Window.open(getProcessInfo(), edit ? Cp52Window.AD_WINDOW_ID : Cp52Window.AD_WINDOW_ID_READONLY, recId);
		return "";
	}

	private static int toInt(Object o) {
		return o instanceof Number ? ((Number) o).intValue() : 0;
	}
}
