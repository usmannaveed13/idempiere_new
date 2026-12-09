package com.lesco.process.util.cu.misc;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * Port of Compiere <code>org.compiere.lesco.cls_TariffAndLoad</code> (C:\Compiere2\lib\Compiere.jar, decompiled to
 * D:\lesco_fixes\compiere_decompiled\misc\src, 125 lines): tariff checks used by the Submit validation of Miscellaneous Updates
 * (CUMiscUpdatesStateManager.pbl_bln_ValidateMiscUpdates). Same SQL and error codes:
 * <ul>
 * <li>{@link #pbl_int_CheckTariffExistence()}: TBL_LST_TARIFFS.TRF_STATUS 1 = 0, -1 = 2012, anything else 2013 (also "no row", because
 * getStatus gives -2 then; kept as in Compiere)</li>
 * <li>{@link #pbl_int_MatchLoadWithTariff()}: 2000 DB error, 2012 no tariff row, 2014 load &lt; min (not for tariff code 66), 2015 load
 * &gt; max</li>
 * <li>{@link #pbl_int_MatchConnectionTypeWithTariff(int)}: 2016</li>
 * </ul>
 * Not ported: pbl_int_MatchNoOfMetersWithTariff (not called by this tab).
 */
public class cls_TariffAndLoad {

	private static final CLogger log = CLogger.getCLogger(cls_TariffAndLoad.class);

	private int m_pvt_int_TariffID;
	private double m_pvt_dbl_Load;
	private int m_pvt_int_TrfCode;
	private int m_pvt_int_MinLoad;
	private int m_pvt_int_MaxLoad;
	private int m_pvt_int_NoOfTimeSlices;
	private int m_pvt_int_Type;
	private int m_pvt_int_IsSeasonal;
	private int m_pvt_int_TaxExemptionType;

	public cls_TariffAndLoad(int p_int_Tariff, double p_dbl_Load) {
		m_pvt_int_TariffID = p_int_Tariff;
		m_pvt_dbl_Load = p_dbl_Load;
	}

	public int pbl_int_CheckTariffExistence() {
		int int_TariffStatus = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_LST_TARIFFS", "TRF_STATUS", "TRF_ID", m_pvt_int_TariffID);
		if (1 == int_TariffStatus)
			return 0;
		else if (-1 == int_TariffStatus)
			return 2012; // Tariff Not available in Tariff Table
		else
			return 2013; // Tariff is Inactive
	}

	public int pbl_int_MatchLoadWithTariff() {
		String str_MatchLoadQuery = "SELECT * FROM TBL_MD_TARIFFS WHERE TRF_ID=" + m_pvt_int_TariffID;
		PreparedStatement ps = null;
		ResultSet rst_RS = null;
		try {
			ps = DB.prepareStatement(str_MatchLoadQuery, null);
			rst_RS = ps.executeQuery();
			if (!rst_RS.next())
				return 2012; // Tariff Not available in Tariff Table
			m_pvt_int_TrfCode = rst_RS.getInt("trf_code");
			m_pvt_int_MinLoad = rst_RS.getInt("trf_minLoad");
			m_pvt_int_MaxLoad = rst_RS.getInt("trf_maxLoad");
			m_pvt_int_NoOfTimeSlices = rst_RS.getInt("trf_NoOfTimeSlices");
			m_pvt_int_Type = rst_RS.getInt("trf_Type");
			m_pvt_int_IsSeasonal = rst_RS.getInt("TRF_CANSEASONAL");
			m_pvt_int_TaxExemptionType = rst_RS.getInt("TRF_TAXEXEMPTIONTYPE");
		} catch (Exception ex) {
			log.log(Level.WARNING, str_MatchLoadQuery, ex);
			return 2000; // Error occurred while accessing DataBase
		} finally {
			DB.close(rst_RS, ps);
		}
		if (m_pvt_dbl_Load < m_pvt_int_MinLoad && m_pvt_int_TrfCode != 66)
			return 2014; // Input Load is Less than the minimum possible Load for this Tariff
		else if (m_pvt_dbl_Load > m_pvt_int_MaxLoad)
			return 2015; // Input Load is Greater than the maximum possible Load for this Tariff
		return 0;
	}

	public int pbl_int_MatchConnectionTypeWithTariff(int p_int_ConnectionType) {
		if ((m_pvt_int_Type != 2 || p_int_ConnectionType != 1) && (m_pvt_int_Type != 1 || p_int_ConnectionType == 1))
			return 0;
		return 2016; // Tariff Type is NOT matched with the given Connection Type
	}

	public int pbl_int_getTariffCode() {
		return m_pvt_int_TrfCode;
	}

	public int pbl_int_getIsSeasonal() {
		return m_pvt_int_IsSeasonal;
	}

	public int pbl_int_getNoOfTimeSlices() {
		return m_pvt_int_NoOfTimeSlices;
	}

	public int pbl_int_getTaxExemptionType() {
		return m_pvt_int_TaxExemptionType;
	}
}
