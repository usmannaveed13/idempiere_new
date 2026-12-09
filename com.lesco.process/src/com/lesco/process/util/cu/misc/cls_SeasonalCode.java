package com.lesco.process.util.cu.misc;

/**
 * Port of Compiere <code>org.compiere.lesco.cls_SeasonalCode</code> (Compiere.jar, decompiled to
 * D:\lesco_fixes\compiere_decompiled\misc\src, 21 lines): seasonal code 1 only for a seasonal tariff (2058).
 */
public class cls_SeasonalCode {

	private int m_pvt_int_SCode;

	public cls_SeasonalCode(int p_int_SeasonalCode) {
		m_pvt_int_SCode = p_int_SeasonalCode;
	}

	public int pbl_int_PerformCheck(int int_IsSeasonalTariff) {
		if (m_pvt_int_SCode == 1 && int_IsSeasonalTariff == 0)
			return 2058; // Seasonal Supply Code can be 1 only for Tariffs (07, 08, 10, 11, 13, 16)
		return 0;
	}
}
