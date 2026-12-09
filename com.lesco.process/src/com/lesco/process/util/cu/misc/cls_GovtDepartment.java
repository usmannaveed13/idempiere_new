package com.lesco.process.util.cu.misc;

import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Port of Compiere <code>org.compiere.lesco.cls_GovtDepartment</code> (Compiere.jar, decompiled to
 * D:\lesco_fixes\compiere_decompiled\misc\src, 46 lines): Govt Department Code check of the Miscellaneous Updates Submit.
 * TBL_MD_GOVTDEPTCODES.GDC_STATUS 1 = 0 (ok), -1 = 2043, anything else 2044 (also "no row", getStatus gives -2; kept as in Compiere).
 * Not ported: pbl_int_MatchGovtDeptWithEDCode (not called by this tab: the Submit makes its own ED / GDC check).
 */
public class cls_GovtDepartment {

	private int m_pvt_int_GovtID;

	public cls_GovtDepartment(int p_int_GovtDeptId) {
		m_pvt_int_GovtID = p_int_GovtDeptId;
	}

	public int pbl_int_CheckGovtDeptExistence() {
		int int_GDCStatus = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_GOVTDEPTCODES", "GDC_STATUS", "GDC_ID", m_pvt_int_GovtID);
		if (1 == int_GDCStatus)
			return 0;
		else if (-1 == int_GDCStatus)
			return 2043; // Govt Department Code Not Found in Master Data
		else
			return 2044; // Govt Department Code Not Active in Master Data
	}
}
