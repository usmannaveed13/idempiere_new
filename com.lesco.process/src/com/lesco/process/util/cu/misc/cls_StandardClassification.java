package com.lesco.process.util.cu.misc;

import java.util.Map;

import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Port of Compiere <code>org.compiere.lesco.cls_StandardClassification</code> (Compiere.jar, decompiled to
 * D:\lesco_fixes\compiere_decompiled\misc\src, 77 lines): Standard Classification Code checks of the Miscellaneous Updates Submit.
 * <ul>
 * <li>{@link #pbl_int_CheckStdClfExistence()}: 2046 when the SCC_ID is not in TBL_MD_STANDARDCLASSCODES</li>
 * <li>{@link #pbl_int_PerformCheck(int)}: tariff code 1/2 needs SCC 101..112 or 3501..3564 (2056); SCC 3207 only for tariff 4/5/6
 * (2057)</li>
 * <li>{@link #pbl_int_PerformChangeCheck(int)}: from SCC 4344/4345 to another code only when the sales tax bill component (20) of the
 * customer sums to 0 (2557)</li>
 * </ul>
 * The open ResultSet of pbl_stc_rst_executeQuery is replaced by {@link pbl_cls_DBChecks#pbl_stc_map_firstRow(String)}.
 */
public class cls_StandardClassification {

	private int m_pvt_int_SCC_ID;

	public cls_StandardClassification(int p_int_StdClfID) {
		m_pvt_int_SCC_ID = p_int_StdClfID;
	}

	public int pbl_int_CheckStdClfExistence() {
		if (pbl_cls_DBChecks.pbl_stc_bln_checkExistence("TBL_MD_STANDARDCLASSCODES", "SCC_ID", m_pvt_int_SCC_ID))
			return 0;
		return 2046; // Standard Classification Code Not Found in Master Data
	}

	public int pbl_int_PerformCheck(int p_int_TariffID) {
		int int_Trf_Code = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_TARIFFS", "TRF_CODE", "TRF_ID", p_int_TariffID);
		int int_SC_Code = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_STANDARDCLASSCODES", "SCC_CODE", "SCC_ID", m_pvt_int_SCC_ID);
		if (-1 != int_Trf_Code && -1 != int_SC_Code) {
			if (int_Trf_Code == 1 || int_Trf_Code == 2) {
				if ((int_SC_Code < 101 || int_SC_Code > 112) && (int_SC_Code < 3501 || int_SC_Code > 3564))
					return 2056; // Standard Classification Code Not According to Tariff ( A - 1 )
			}
			if (int_SC_Code == 3207 && int_Trf_Code != 4 && int_Trf_Code != 5 && int_Trf_Code != 6)
				return 2057; // Standard Classification Code 03207 is only for Tariff 04,05 and 06
		}
		return 0;
	}

	public int pbl_int_PerformChangeCheck(int p_int_CustID) {
		int int_OLD_SC_ID = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_CUSTOMERS", "CUST_SCC_ID_REF", "CUST_ID", p_int_CustID);
		int int_OLD_SC_Code = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_STANDARDCLASSCODES", "SCC_CODE", "SCC_ID", int_OLD_SC_ID);
		int int_SC_Code = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_STANDARDCLASSCODES", "SCC_CODE", "SCC_ID", m_pvt_int_SCC_ID);
		if (-1 != int_OLD_SC_Code && -1 != int_SC_Code && (int_OLD_SC_Code == 4344 || int_OLD_SC_Code == 4345)) {
			if (int_SC_Code != 4344 && int_SC_Code != 4345) {
				String Sql = "Select Sum(cbc_billingcomponentamount) ST from tbl_md_customerbillcomponents where cbc_bc_id_ref = 20 and cbc_cust_id_ref ="
						+ p_int_CustID;
				Map<String, Object> rs = pbl_cls_DBChecks.pbl_stc_map_firstRow(Sql);
				if (rs == null) // Compiere: the null ResultSet of a failed query threw (the Submit then gave 2556)
					throw new IllegalStateException("Query failed: " + Sql);
				if (pbl_cls_DBChecks.getInt(rs, "ST") != 0)
					return 2557; // Sales Tax Must be Zero to change from Standard Class Code 4344/4345.
			}
		}
		return 0;
	}
}
