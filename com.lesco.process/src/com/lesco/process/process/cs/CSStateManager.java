package com.lesco.process.process.cs;

import java.util.logging.Level;

import org.compiere.process.SvrProcess;
import org.compiere.util.DB;

import com.lesco.process.util.BillInstalment;
import com.lesco.process.util.BillInstalmentSubmit;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.CsQueueButtons;
import com.lesco.process.util.DueDateExtensionSubmit;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.PtvFeeAdjustmentSubmit;
import com.lesco.process.util.WapdaEmpFreeSupplySubmit;
import com.lesco.process.util.WithdrawLpsSubmit;
import com.lesco.process.util.WithdrawInstalmentActions;
import com.lesco.process.util.WithdrawInstalmentSubmit;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_CSStateManager</code> (Customer Services document state buttons:
 * Submit / Approve / Reject / Editing Allowed of every CS document type). One class serves many buttons, selected by
 * AD_Process_ID. Ported so far:
 * <ul>
 * <li>1000470 BI Submit (Bill Instalment, Compiere submitBI_1) - see {@link BillInstalmentSubmit}</li>
 * <li>1001573 CSQueue Select All, 1001575 CSQueue Un Select All (window Customer Services Queue)</li>
 * <li>1000479 WBI Submit, 1000481 / 1000483 / 1000485 WBI Approve / Reject / Editing Allowed (window Withdraw Installment)</li>
 * <li>1000368 DDE Submit (window 1000127 Due Date Extension) - see {@link DueDateExtensionSubmit}</li>
 * <li>1000402 PTVFA Submit (window 1000385), 1000512 WEFS Submit (window 1000422 WE Free Supply) - see {@link WapdaEmpFreeSupplySubmit}</li>
 * </ul>
 * Every other AD_Process_ID using this class (including BI Approve 1000472, Reject 1000474, Editing Allowed 1000476)
 * gets {@link CSPanelFilterButton#NOT_PORTED} and nothing is changed.
 * <p>
 * Compiere and iDempiere share the same database: no table or Application Dictionary change is needed.
 */
public class CSStateManager extends SvrProcess {

	public static final int PROCESS_BI_SUBMIT = BillInstalmentSubmit.PROCESS_ID;
	public static final int PROCESS_WBI_SUBMIT = WithdrawInstalmentSubmit.PROCESS_ID;
	public static final int PROCESS_WBI_APPROVE = 1000481;
	public static final int PROCESS_WBI_REJECT = 1000483;
	public static final int PROCESS_WBI_ALLOW_EDIT = 1000485;
	public static final int PROCESS_DDE_SUBMIT = DueDateExtensionSubmit.PROCESS_ID;
	public static final int PROCESS_PTVFA_SUBMIT = PtvFeeAdjustmentSubmit.PROCESS_ID;
	public static final int PROCESS_WEFS_SUBMIT = WapdaEmpFreeSupplySubmit.PROCESS_ID;
	public static final int PROCESS_WLPS_SUBMIT = WithdrawLpsSubmit.PROCESS_ID;
	public static final int PROCESS_QUEUE_SELECT_ALL = 1001573;
	public static final int PROCESS_QUEUE_UNSELECT_ALL = 1001575;
	public static final int PROCESS_FQUEUE_SELECT_ALL = 1001577;
	public static final int PROCESS_FQUEUE_UNSELECT_ALL = 1001579;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		int recID = getRecord_ID();
		int userId = getAD_User_ID();
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID(CS_PANELFILTER_ID)=" + recID + " user=" + userId);

		if (pid == PROCESS_BI_SUBMIT)
			return biSubmit(recID, userId);
		if (pid == PROCESS_QUEUE_SELECT_ALL)
			return queueSelect(recID, "Y");
		if (pid == PROCESS_QUEUE_UNSELECT_ALL)
			return queueSelect(recID, "N");
		if (pid == PROCESS_FQUEUE_SELECT_ALL)
			return fqueueSelect(recID, "Y");
		if (pid == PROCESS_FQUEUE_UNSELECT_ALL)
			return fqueueSelect(recID, "N");
		if (pid == PROCESS_WBI_SUBMIT)
			return wbiSubmit(recID, userId);
		if (pid == PROCESS_WBI_APPROVE || pid == PROCESS_WBI_REJECT || pid == PROCESS_WBI_ALLOW_EDIT)
			return wbiAction(pid, recID, userId);
		if (pid == PROCESS_DDE_SUBMIT)
			return ddeSubmit(recID, userId);
		if (pid == PROCESS_PTVFA_SUBMIT)
			return ptvSubmit(recID, userId);
		if (pid == PROCESS_WEFS_SUBMIT)
			return wefsSubmit(recID, userId);
		if (pid == PROCESS_WLPS_SUBMIT)
			return wlpsSubmit(recID, userId);
		// WLPS Approve 1000460 (inactive), Reject 1000462, Editing Allowed 1000464: fields not displayed in window 1000403
		// WEFS Approve 1000514 (inactive), Reject 1000516, Editing Allowed 1000518: fields not displayed in window 1000422;
		// Calculate Adjustment 1000520: field not displayed (needs Compiere's compiled billing engine)
		// PTVFA Approve 1000406 (inactive), Reject 1000404, Editing Allowed 1000408: fields not displayed in window 1000385
		// DDE Approve 1000376 (inactive in AD), Reject 1000378, Editing Allowed 1000380: their fields are not displayed in window 1000127
		return CSPanelFilterButton.NOT_PORTED;
	}

	/** was doIt branch pid == 1000402: submitPTVFeeAdj + "Submitted successfully" + pi.setCloseWindow() */
	private String ptvSubmit(int recID, int userId) {
		String msg = PtvFeeAdjustmentSubmit.submit(recID, userId); // throws with the Compiere text, everything rolled back
		try {
			ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo());
		} catch (Exception e) {
			log.log(Level.WARNING, "refresh after submit", e);
		}
		BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), msg);
		return msg;
	}

	/** was doIt branch pid == 1000458: submitWLPS + "Submitted successfully" + pi.setCloseWindow() */
	private String wlpsSubmit(int recID, int userId) {
		String msg = WithdrawLpsSubmit.submit(recID, userId); // throws with the Compiere text, everything rolled back
		try {
			ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo());
		} catch (Exception e) {
			log.log(Level.WARNING, "refresh after submit", e);
		}
		BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), msg);
		return msg;
	}

	/** was doIt branch pid == 1000512: submitWEFS + "Submitted successfully" + pi.setCloseWindow() */
	private String wefsSubmit(int recID, int userId) {
		String msg = WapdaEmpFreeSupplySubmit.submit(recID, userId); // throws with the Compiere text, everything rolled back
		try {
			ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo());
		} catch (Exception e) {
			log.log(Level.WARNING, "refresh after submit", e);
		}
		BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), msg);
		return msg;
	}

	/** was doIt branch pid == 1000368: submitDueDateExtention_1 + "Submitted successfully" + pi.setCloseWindow() */
	private String ddeSubmit(int recID, int userId) {
		int office = BillInstalment.officeOf(userId); // was int_office (TBL_USERS.UUSR_OU_ID_REF)
		String msg = DueDateExtensionSubmit.submit(recID, office, userId); // throws with the Compiere text, everything rolled back
		try {
			ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo()); // form shows 'Submitted', Submit disabled
		} catch (Exception e) {
			log.log(Level.WARNING, "refresh after submit", e);
		}
		BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), msg);
		return msg;
	}

	/** was doIt branch pid == 1000479: submitWBI + "Submitted successfully" + pi.setCloseWindow() */
	private String wbiSubmit(int recID, int userId) {
		String msg = WithdrawInstalmentSubmit.submit(recID, userId); // throws with the Compiere text, everything rolled back
		try {
			ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo()); // form shows 'Submitted', Submit disabled
		} catch (Exception e) {
			log.log(Level.WARNING, "refresh after submit", e);
		}
		BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), msg);
		return msg;
	}

	/**
	 * was doIt branches 1000481 / 1000483 / 1000485: prt_int_approve / prt_int_reject / prt_int_allowEdit with type "Withdrawal of
	 * Instalment" on the DOC_ID of the CS_WITHDRAWINSTALMENT row. NOTE: Compiere's pbl_cls_CSStateManager (this AD_Process class) did the
	 * withdrawal in Java for Approve; here the Oracle function FNC_POST_WD_OF_BILLINSTALLMENT is used, like the queue (agreed).
	 */
	private String wbiAction(int pid, int recID, int userId) {
		int docId = WithdrawInstalmentActions.docOfForm(recID);
		String error;
		String ok;
		if (pid == PROCESS_WBI_APPROVE) {
			error = WithdrawInstalmentActions.approve(docId, userId, true);
			ok = WithdrawInstalmentActions.APPROVED_OK;
		} else if (pid == PROCESS_WBI_REJECT) {
			error = WithdrawInstalmentActions.reject(docId, userId);
			ok = WithdrawInstalmentActions.REJECT_OK;
		} else {
			error = WithdrawInstalmentActions.allowEdit(docId, userId);
			ok = WithdrawInstalmentActions.ALLOW_EDIT_OK;
		}
		if (error != null)
			throw new org.adempiere.exceptions.AdempiereException(error);
		BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), ok); // Compiere: pi.setCloseWindow()
		return ok;
	}

	/**
	 * was doIt branches 1001573 / 1001575: update cs_queue set SELECTED = 'Y'|'N' where CS_QueueFilter_ID = recID
	 * (E:\cs\pbl_cls_CSStateManager.java lines 801-812, autocommit, then pi.refreshWindow(1),(2)). Compiere left NO_OF_REC / BSTATUS to its
	 * callout; here they are recalculated (same rule) so the buttons are enabled / disabled together with the grid.
	 */
	private String queueSelect(int filterId, String selected) {
		DB.executeUpdateEx("update cs_queue set SELECTED = ? where CS_QueueFilter_ID = ?", new Object[] { selected, filterId }, null);
		CsQueueButtons.update(filterId);
		ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo());
		return "";
	}

	/**
	 * was doIt branches 1001577 / 1001579 (window "Finalized Customer Service Transactions"): update cs_fqueue set SELECTED = 'Y'|'N' where
	 * CS_QueueFilter_ID = recID (E:\cs\pbl_cls_CSStateManager.java lines 813-824), then refresh. NO_OF_REC of CS_FQUEUEBUTTONS is recalculated
	 * here (Compiere left it to its callout) so View Details / Print are enabled or disabled together with the grid.
	 */
	private String fqueueSelect(int filterId, String selected) {
		DB.executeUpdateEx("update cs_fqueue set SELECTED = ? where CS_QueueFilter_ID = ?", new Object[] { selected, filterId }, null);
		CsQueueButtons.updateFinalized(filterId);
		ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo());
		return "";
	}

	/** was doIt branch pid == 1000470: submitBI_1 + "Submitted successfully" + pi.setCloseWindow() */
	private String biSubmit(int recID, int userId) {
		int office = BillInstalment.officeOf(userId); // was int_office (TBL_USERS.UUSR_OU_ID_REF)
		// throws AdempiereException with the Compiere text on any error; everything is rolled back
		String msg = BillInstalmentSubmit.submit(recID, office, userId);
		try {
			ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo()); // form shows 'Submitted', Submit disabled
		} catch (Exception e) {
			log.log(Level.WARNING, "refresh after submit", e);
		}
		BillInstalmentWindow.closeAfterSubmit(getProcessInfo(), msg);
		return msg;
	}
}
