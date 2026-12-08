package com.lesco.process.process.cm;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;

/**
 * Port of Compiere <code>org.compiere.apps.cm.pbl_cls_importDataFromMDM</code> (decompiled Compiere.jar), window 1001163 "Import Data from MDM":
 * Import (1002675) = Oracle FNC_IMPORT_MDM, unchanged. Export to Excel (1002677) is not ported: it needs the POI bundle, which com.lesco.process
 * does not have (9 runs in 2026); the other ids of the class do not exist in the AD.
 */
public class pbl_cls_importDataFromMDM extends SvrProcess {

	public static final int PROCESS_IMPORT = 1002675;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		return CmProcessInfo.run(getProcessInfo(), this::legacyDoIt);
	}

	private String legacyDoIt() {
		CmProcessInfo m_pi = new CmProcessInfo(getProcessInfo());
		if (m_pi.getAD_Process_ID() != PROCESS_IMPORT)
			throw new AdempiereException("MDM Export to Excel is not ported to iDempiere yet.");
		pbl_cls_Document m_userDoc = new pbl_cls_Document();
		String str_return = m_userDoc.pbl_str_StartTransaction_Fnc_ReturnString3("{ ? = call FNC_IMPORT_MDM(" + m_pi.getRecord_ID() + "," + getAD_User_ID() + ") }");
		if ("1".equals(str_return)) {
			m_userDoc.pbl_bln_CommitTransaction();
			m_pi.refreshWindow(0);
			return " Import Successfully ";
		}
		m_userDoc.pbl_bln_RollbackTransaction();
		return str_return; // Compiere shows the function's text
	}
}
