package com.lesco.process.process.cu;

import java.util.logging.Level;

import org.compiere.model.MTable;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.cu.nca.ActivationActions;
import com.lesco.process.util.cu.nca.ActivationSubmit;
import com.lesco.process.util.cu.nca.NewApplicationButtons;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cu.CuQueueButtons;
import com.lesco.process.util.cu.FinalizedButtons;
import com.lesco.process.util.cu.urc.UnRegisteredConsumers;

/**
 * Port of Compiere <code>org.compiere.lesco.CUStateManager</code> (E:\lesco), buttons Select All (1001581) and Unselect All (1001583)
 * of window 1000304 "Customer Updates Queue": ticks / unticks every queue row of the filter. Same for window 1000329 "Finalized
 * Customer Updates" (1001585 / 1001587, Compiere: "update finalized_detail set SELECTED='Y'|'N' where FINALIZED_FILTER_ID=..").
 * <p>
 * New Connection (Step 6): window 1000110 buttons Submit Application (1000055) and Connection Activation (1000057), see
 * util.cu.nca.NewApplicationButtons; window 1000287 buttons Submit (1000074, util.cu.nca.ActivationSubmit), Reject (1000220),
 * Allow Edit (1000223) and Approve (1000263) (util.cu.nca.ActivationActions).
 * <p>
 * Un Registered Consumers (Step 8): window 1000808 button Submit (1001560), see util.cu.urc.UnRegisteredConsumers.
 * <p>
 * Differences to Compiere: Record_ID (CUQUEUE_BUTTONS_ID) is mapped to the filter id, and afterwards the button counters are
 * recalculated (Compiere left them as they were, so Approve / Reject stayed read-only until a row was clicked).
 */
public class CUStateManager extends SvrProcess {

	public static final int PROCESS_SELECT_ALL = 1001581;
	public static final int PROCESS_UNSELECT_ALL = 1001583;
	/** window 1000329 "Finalized Customer Updates" */
	public static final int PROCESS_FINALIZED_SELECT_ALL = 1001585;
	public static final int PROCESS_FINALIZED_UNSELECT_ALL = 1001587;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		// New Connection Application (window 1000110, Record_ID = NEW_BUTTONS_ID) and New Connection Activation (window 1000287,
		// Record_ID = NEWACTIVATION_ID): Compiere CUStateManager branches 1000055, 1000057, 1000074, 1000220, 1000223, 1000263
		if (pid == NewApplicationButtons.PROCESS_SUBMIT_APPLICATION || pid == NewApplicationButtons.PROCESS_CONNECTION_ACTIVATION
				|| pid == ActivationSubmit.PROCESS_SUBMIT || pid == ActivationActions.PROCESS_REJECT || pid == ActivationActions.PROCESS_ALLOW_EDIT
				|| pid == ActivationActions.PROCESS_APPROVE) {
			ErrorDescription.pbl_bln_PrepareErrors();
			try {
				if (pid == NewApplicationButtons.PROCESS_SUBMIT_APPLICATION)
					return NewApplicationButtons.submitApplication(getProcessInfo(), getTable_ID(), getRecord_ID(), getAD_User_ID());
				if (pid == NewApplicationButtons.PROCESS_CONNECTION_ACTIVATION)
					return NewApplicationButtons.connectionActivation(getProcessInfo(), getTable_ID(), getRecord_ID(), getAD_User_ID());
				if (pid == ActivationSubmit.PROCESS_SUBMIT)
					return ActivationSubmit.submit(getProcessInfo(), getRecord_ID(), getAD_User_ID());
				if (pid == ActivationActions.PROCESS_REJECT)
					return ActivationActions.reject(getProcessInfo(), getRecord_ID(), getAD_User_ID());
				if (pid == ActivationActions.PROCESS_ALLOW_EDIT)
					return ActivationActions.allowEdit(getProcessInfo(), getRecord_ID(), getAD_User_ID());
				return ActivationActions.approve(getProcessInfo(), getRecord_ID(), getAD_User_ID());
			} finally {
				pbl_cls_Document.pbl_stc_vid_closeOpen();
			}
		}
		// Un Registered Consumers (window 1000808, Record_ID = CU_CP136D_ID): Compiere CUStateManager branch 1001560
		if (pid == UnRegisteredConsumers.PROCESS_SUBMIT) {
			ErrorDescription.pbl_bln_PrepareErrors();
			return UnRegisteredConsumers.submit(getProcessInfo(), getRecord_ID(), getAD_User_ID());
		}
		String table = getTable_ID() > 0 ? MTable.getTableName(getCtx(), getTable_ID()) : null;
		if (pid == PROCESS_FINALIZED_SELECT_ALL || pid == PROCESS_FINALIZED_UNSELECT_ALL) {
			int filterId = FinalizedButtons.filterId(table, getRecord_ID());
			String flag = pid == PROCESS_FINALIZED_SELECT_ALL ? "Y" : "N";
			try {
				int n = DB.executeUpdateEx("update finalized_detail set SELECTED=? where FINALIZED_FILTER_ID=?", new Object[] { flag, filterId },
						null);
				if (log.isLoggable(Level.INFO))
					log.info("FINALIZED_FILTER_ID=" + filterId + " SELECTED=" + flag + " rows=" + n);
				return "";
			} finally {
				try {
					FinalizedButtons.update(filterId);
				} catch (Exception e) {
					log.log(Level.WARNING, "finalized buttons", e);
				}
				ProcessWindowRefresh.refreshAllTabs(getProcessInfo());
			}
		}
		if (pid != PROCESS_SELECT_ALL && pid != PROCESS_UNSELECT_ALL)
			return CSPanelFilterButton.NOT_PORTED;
		int filterId = CuQueueButtons.filterId(table, getRecord_ID());
		String flag = pid == PROCESS_SELECT_ALL ? "Y" : "N";
		try {
			int n = DB.executeUpdateEx("update cuqueue set SELECTED=? where CUQUEUE_FILTER_ID=?", new Object[] { flag, filterId }, null);
			if (log.isLoggable(Level.INFO))
				log.info("CUQUEUE_FILTER_ID=" + filterId + " SELECTED=" + flag + " rows=" + n);
			return "";
		} finally {
			try {
				CuQueueButtons.update(filterId);
			} catch (Exception e) {
				log.log(Level.WARNING, "button counters", e);
			}
			ProcessWindowRefresh.refreshAllTabs(getProcessInfo());
		}
	}
}
