package com.lesco.process.process.cs;

import java.util.List;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;

import com.lesco.process.util.BillInstalment;
import com.lesco.process.util.BillInstalmentAllowEdit;
import com.lesco.process.util.BillInstalmentApprove;
import com.lesco.process.util.CsQueueButtons;
import com.lesco.process.util.DueDateExtensionActions;
import com.lesco.process.util.PtvFeeAdjustment;
import com.lesco.process.util.PtvFeeAdjustmentActions;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.WapdaEmpFreeSupply;
import com.lesco.process.util.WapdaEmpFreeSupplyActions;
import com.lesco.process.util.ChangeMdiHistory;
import com.lesco.process.util.ChangeMdiHistoryActions;
import com.lesco.process.util.WithdrawLps;
import com.lesco.process.util.WithdrawLpsActions;
import com.lesco.process.util.WithdrawInstalmentActions;
import com.lesco.process.util.cs.Cp52QueueActions;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_CSStateManager_DataEntry</code> (Customer Services Queue, tab "CSQ_Buttons").
 * One class serves several buttons, selected by AD_Process_ID. Ported so far:
 * <ul>
 * <li>1000443 Approve (CS_QUEUE_APPROVE), transaction type <b>Bill Instalment</b> only, see {@link BillInstalmentApprove}</li>
 * <li>1000447 Allow Edit (CS_QUEUE_ALLOWEDIT), transaction type <b>Bill Instalment</b> only, see {@link BillInstalmentAllowEdit}</li>
 * </ul>
 * Reject (1000445): Bill Instalment ({@link BillInstalmentAllowEdit#reject}), CP-52 ({@link Cp52QueueActions}) and the other ported types; Approve / Allow Edit also handle CP-52 rows. Every other AD_Process_ID return {@link CSPanelFilterButton#NOT_PORTED}.
 * Compiere and iDempiere share the same database: no table or Application Dictionary change is needed.
 */
public class CSStateManagerDataEntry extends SvrProcess {

	public static final int PROCESS_APPROVE = BillInstalmentApprove.PROCESS_ID;
	public static final int PROCESS_ALLOW_EDIT = BillInstalmentAllowEdit.PROCESS_ID;
	public static final int PROCESS_REJECT = 1000445;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		if (pid == PROCESS_APPROVE)
			return approve(getRecord_ID());
		if (pid == PROCESS_ALLOW_EDIT)
			return allowEdit(getRecord_ID());
		if (pid == PROCESS_REJECT)
			return reject(getRecord_ID());
		return CSPanelFilterButton.NOT_PORTED;
	}

	/**
	 * was doIt branch 1000445 (prt_int_reject); recID = CS_QUEUEFILTER_ID. Bill Instalment rows: generic status change (rejectBI only calls
	 * prt_int_upDateDoc "Rejected"), see {@link BillInstalmentAllowEdit#reject}. Compiere then called LoadRemarksForm(ArrayList docs): that opens window 1000777 only when
	 * the docs are found in the live TBL_DOC_INDEX, which a CP-52 document never is, so no remarks form opens for CP-52.
	 */
	private String reject(int filterId) {
		List<BillInstalmentApprove.Row> rows = BillInstalmentApprove.selectedRows(filterId);
		if (rows.isEmpty())
			throw new AdempiereException("Please select a transaction first.");
		boolean anyPorted = false;
		for (BillInstalmentApprove.Row row : rows)
			anyPorted |= Cp52QueueActions.isCp52(row.type) || WithdrawInstalmentActions.isWithdrawal(row.type)
					|| DueDateExtensionActions.isDde(row.type) || PtvFeeAdjustment.isPtv(row.type) || WapdaEmpFreeSupply.isWefs(row.type)
					|| ChangeMdiHistory.isCmh(row.type) || WithdrawLps.isWlps(row.type)
					|| (row.type != null && BillInstalment.DOC_TYPE.equalsIgnoreCase(row.type.trim()));
		if (!anyPorted)
			return CSPanelFilterButton.NOT_PORTED;
		BillInstalmentApprove.Result r = new BillInstalmentApprove.Result();
		List<Integer> rejected = new java.util.ArrayList<>();
		try {
			for (BillInstalmentApprove.Row row : rows) {
				if (WithdrawInstalmentActions.isWithdrawal(row.type)) {
					// Withdrawal of Instalment: generic status change (9 / action 8); no remarks form (as for CP-52)
					String error = WithdrawInstalmentActions.reject(row.docId, getAD_User_ID());
					if (error == null) {
						r.approved++;
						rejected.add(row.docId);
						r.lines.add("Doc " + row.docId + ": " + WithdrawInstalmentActions.REJECT_OK);
					} else {
						r.failed++;
						r.lines.add("Doc " + row.docId + ": " + error);
					}
					continue;
				}
				if (PtvFeeAdjustment.isPtv(row.type)) {
					// PTV Fee Adjustment: generic status change (9 / action 8); no remarks form
					String error = PtvFeeAdjustmentActions.reject(row.docId, getAD_User_ID());
					if (error == null) {
						r.approved++;
						rejected.add(row.docId);
						r.lines.add("Doc " + row.docId + ": " + PtvFeeAdjustmentActions.REJECT_OK);
					} else {
						r.failed++;
						r.lines.add("Doc " + row.docId + ": " + error);
					}
					continue;
				}
				if (ChangeMdiHistory.isCmh(row.type) || WithdrawLps.isWlps(row.type)) {
					// Change MDI History / Withdraw LPS: generic status change (9 / action 8); no remarks form
					String error = ChangeMdiHistory.isCmh(row.type) ? ChangeMdiHistoryActions.reject(row.docId, getAD_User_ID())
							: WithdrawLpsActions.reject(row.docId, getAD_User_ID());
					if (error == null) {
						r.approved++;
						rejected.add(row.docId);
						r.lines.add("Doc " + row.docId + ": " + ChangeMdiHistoryActions.REJECT_OK);
					} else {
						r.failed++;
						r.lines.add("Doc " + row.docId + ": " + error);
					}
					continue;
				}
				if (WapdaEmpFreeSupply.isWefs(row.type)) {
					// WAPDA Employee Free Supply: generic status change (9 / action 8); no remarks form
					String error = WapdaEmpFreeSupplyActions.reject(row.docId, getAD_User_ID());
					if (error == null) {
						r.approved++;
						rejected.add(row.docId);
						r.lines.add("Doc " + row.docId + ": " + WapdaEmpFreeSupplyActions.REJECT_OK);
					} else {
						r.failed++;
						r.lines.add("Doc " + row.docId + ": " + error);
					}
					continue;
				}
				if (DueDateExtensionActions.isDde(row.type)) {
					// Due Date Extension: generic status change (9 / action 8); no remarks form (as for CP-52)
					String error = DueDateExtensionActions.reject(row.docId, getAD_User_ID());
					if (error == null) {
						r.approved++;
						rejected.add(row.docId);
						r.lines.add("Doc " + row.docId + ": " + DueDateExtensionActions.REJECT_OK);
					} else {
						r.failed++;
						r.lines.add("Doc " + row.docId + ": " + error);
					}
					continue;
				}
				if (row.type != null && BillInstalment.DOC_TYPE.equalsIgnoreCase(row.type.trim())) {
					// Bill Instalment: generic status change (9 / action 8), see BillInstalmentAllowEdit.reject; no remarks form
					String error = BillInstalmentAllowEdit.reject(row.docId, getAD_User_ID());
					if (error == null) {
						r.approved++;
						rejected.add(row.docId);
						r.lines.add("Doc " + row.docId + ": " + BillInstalmentAllowEdit.REJECT_OK);
					} else {
						r.failed++;
						r.lines.add("Doc " + row.docId + ": " + error);
					}
					continue;
				}
				if (!Cp52QueueActions.isCp52(row.type)) {
					r.failed++;
					String t = row.type == null ? "" : row.type.trim();
					r.lines.add("Doc " + row.docId + ": Reject for " + (t.isEmpty() ? "this transaction type" : t)
							+ " is not yet ported to iDempiere");
					continue;
				}
				String error = Cp52QueueActions.reject(row.docId, getAD_User_ID());
				if (error == null) {
					r.approved++;
					rejected.add(row.docId);
					r.lines.add("Doc " + row.docId + ": " + Cp52QueueActions.REJECT_OK);
				} else {
					r.failed++;
					r.lines.add("Doc " + row.docId + ": " + error);
				}
			}
			if (Cp52QueueActions.countInLiveIndex(rejected) > 0)
				r.lines.add("Remarks form (window 1000777) is not ported; the documents were rejected.");
		} finally {
			try {
				CsQueueButtons.update(filterId);
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not update the queue buttons of filter " + filterId, e);
			}
			ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo());
		}
		if (r.approved == 0)
			throw new AdempiereException(r.text());
		return r.text();
	}

	/** was doIt branch 1000447; recID = CS_QUEUEFILTER_ID */
	private String allowEdit(int filterId) {
		List<BillInstalmentApprove.Row> rows = BillInstalmentApprove.selectedRows(filterId);
		if (rows.isEmpty())
			throw new AdempiereException("Please select a transaction first.");
		BillInstalmentApprove.Result r;
		try {
			r = BillInstalmentAllowEdit.allowEdit(rows, getAD_User_ID());
		} finally {
			try {
				CsQueueButtons.update(filterId);
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not update the queue buttons of filter " + filterId, e);
			}
			ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo());
		}
		if (r.approved == 0)
			throw new AdempiereException(r.text()); // nothing allowed: shown as error
		return r.text();
	}

	/** was doIt branch 1000443; recID = CS_QUEUEFILTER_ID */
	private String approve(int filterId) {
		List<BillInstalmentApprove.Row> rows = BillInstalmentApprove.selectedRows(filterId);
		if (rows.isEmpty())
			throw new AdempiereException("Please select a transaction first.");
		BillInstalmentApprove.Result r;
		try {
			r = BillInstalmentApprove.approve(rows, getAD_User_ID());
		} finally {
			// buttons (NO_OF_REC / BSTATUS) and tabs, also the Consolidated View snapshot, whatever happened
			try {
				CsQueueButtons.update(filterId);
			} catch (Exception e) {
				log.log(Level.WARNING, "Could not update the queue buttons of filter " + filterId, e);
			}
			ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo());
		}
		if (r.approved == 0)
			throw new AdempiereException(r.text()); // nothing approved: shown as error
		return r.text();
	}
}
