package com.lesco.process.process.cu;

import java.util.logging.Level;

import org.compiere.process.SvrProcess;

import com.lesco.process.util.cu.mfed.MFEDPanel;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_initChangeofMutiplyingFactorSM</code> (E:\lesco, 92 lines; a ProcessCall), the
 * button "Change of Multiplying Factor" of the Customer Updates Panel (window 1000340, tab Buttons), AD_Process 1001104 (AD classname
 * <code>org.compiere.lesco.pbl_cls_initChangeofMutiplyingFactorSM</code>, mapped in LescoProcessFactory).
 * <p>
 * Record_ID is the CU_PANEL_BUTTONS_ID of the Buttons tab and is mapped to the CU_PANEL_FILTER_ID (as CUPanelFilter.filterId; Compiere:
 * all tabs level 0, Record_ID was the filter id). The work is done in {@link MFEDPanel#openChangeofMultiplyingFactor(int)}: check that
 * no type 78 document of the customer is Submitted / Editing Allowed in the current billing cycle, fill window 1000722 and open it.
 * ProcessCall.startProcess became SvrProcess.doIt; other process ids did nothing in Compiere and return "" here.
 */
public class pbl_cls_initChangeofMutiplyingFactorSM extends SvrProcess {

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " user=" + getAD_User_ID());
		if (pid != MFEDPanel.PROCESS_MULTIPLYING_FACTOR)
			return "";
		return MFEDPanel.openChangeofMultiplyingFactor(MFEDPanel.filterId(getTable_ID(), getRecord_ID()));
	}
}
