package com.lesco.process.util.cu.tariff;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * The Compiere check classes the validation of "Change of Tariff/Load" (CUTariffLoadStateManager.pbl_bln_ValidateTariffLoad) calls,
 * ported unchanged (same SQL, same error codes, same order of the checks):
 * <ul>
 * <li>{@link TariffAndLoad} = org.compiere.lesco.cls_TariffAndLoad</li>
 * <li>{@link #standardClassChangeCheck} = cls_StandardClassification.pbl_int_PerformChangeCheck</li>
 * <li>{@link #seasonalCodeCheck} = cls_SeasonalCode.pbl_int_PerformCheck</li>
 * <li>{@link #streetLightCategoryCheck} = cls_StreetLightCategory.pbl_int_CheckSLCExistence</li>
 * <li>{@link Wattage} = cls_Wattage</li>
 * <li>{@link #locationCheck} / {@link #manufacturerCheck} = cls_Location / cls_Manufacturer</li>
 * <li>{@link MeterType} = cls_MeterType</li>
 * <li>{@link KwhMeter}, {@link #validateKWHMeter}, {@link #validateKVARH_MDI_Meter} = org.compiere.mu.cls_KWH_Meter /
 * cls_MeterValidator (Compiere.jar, decompiled)</li>
 * <li>{@link #executionDateCheck} = org.compiere.mu.cls_ExecutionDate.pbl_int_PerformCheck</li>
 * <li>{@link #isDateLessThanSystem} = org.compiere.ca.ValidateDate.isDateLessThanSystem</li>
 * <li>{@link #matchConnectionTypeWithBatch} = cls_BatchNumber.pbl_int_MatchConnectionTypeWithBatch (the one-argument version with
 * 2144, not the "_batch" version of CuChecks)</li>
 * <li>{@link #getDescription} = pbl_cls_DBChecks.getDescription</li>
 * <li>{@link #tariffChangeErrors} = the tariff code transition table of the validation (Compiere lines 1007-2144, one "if" per old
 * tariff code, generated from the Compiere source)</li>
 * </ul>
 * Compiere's pbl_stc_rst_executeQuery returned null on an SQL error (the callers then return 2000): {@link #firstRow} returns null on an
 * error and {@link #NO_ROW} when there is no row.
 */
public final class TariffLoadChecks {

	private static final CLogger log = CLogger.getCLogger(TariffLoadChecks.class);

	/** {@link #firstRow}: the query found no row */
	public static final Map<String, Object> NO_ROW = Collections.unmodifiableMap(new HashMap<String, Object>());

	private TariffLoadChecks() {
	}

	// ---------------------------------------------------------------- DB helpers

	/** first row as COLUMN (upper case) -&gt; value; {@link #NO_ROW} when there is no row; null on an SQL error */
	public static Map<String, Object> firstRow(String sql) {
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(sql, null);
			rs = ps.executeQuery();
			if (!rs.next())
				return NO_ROW;
			Map<String, Object> row = new HashMap<>();
			int n = rs.getMetaData().getColumnCount();
			for (int i = 1; i <= n; i++)
				row.put(rs.getMetaData().getColumnName(i).toUpperCase(), rs.getObject(i));
			return row;
		} catch (Exception e) {
			log.warning(sql + ": " + e);
			return null;
		} finally {
			DB.close(rs, ps);
		}
	}

	/** rs.getInt of a {@link #firstRow} column (null = 0) */
	public static int getInt(Map<String, Object> row, String col) {
		return pbl_cls_DBChecks.getInt(row, col);
	}

	/** rs.getString of a {@link #firstRow} column (numbers as Oracle prints them) */
	public static String getString(Map<String, Object> row, String col) {
		Object o = row == null ? null : row.get(col.toUpperCase());
		if (o == null)
			return null;
		if (o instanceof BigDecimal)
			return ((BigDecimal) o).toPlainString();
		if (o instanceof java.sql.Timestamp)
			return o.toString();
		return o.toString();
	}

	/** was pbl_cls_DBChecks.getDescription(q): first column of the first row as text, "" when no row or on an error */
	public static String getDescription(String q) {
		pbl_cls_Document d = new pbl_cls_Document();
		d.prt_vid_setQuery(q);
		try {
			return d.pbl_bln_executeQuery(1);
		} catch (Exception e) {
			return "";
		}
	}

	/** pbl_cls_Document.prt_vid_setQuery + pbl_bln_executeQuery(col): column col of the first row as text, "" when no row / error */
	public static String executeQuery(String q, int col) {
		pbl_cls_Document d = new pbl_cls_Document();
		d.prt_vid_setQuery(q);
		return d.pbl_bln_executeQuery(col);
	}

	// ---------------------------------------------------------------- tariff change table

	/** line 1007: (isTrf66) and the new tariff code is none of these: 2174 */
	static final int[] TRF66_ALLOWED = { 1, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 19, 25, 26, 28, 29, 37, 38, 45, 46, 47, 49, 50, 53, 66, 72, 73, 76, 79, 82, 83, 84, 85, 86, 87, 88, 89, 90, 91, 92 };

	/** lines 1074-2144: { old tariff code, the new tariff codes allowed ... }; any other new code: 2174 */
	static final int[][] MATRIX = {
		{ 1, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 53, 66 }, // line 1074
		{ 3, 1, 4, 5, 6, 7, 8, 9, 10, 11, 12, 66 }, // line 1097
		{ 4, 1, 3, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 19, 25, 26, 28, 29, 35, 36, 37, 38, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 59, 60, 61, 66 }, // line 1118
		{ 5, 1, 3, 4, 6, 7, 8, 9, 10, 11, 12, 13, 14, 19, 25, 26, 28, 29, 37, 38, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 59, 60, 61, 66 }, // line 1168
		{ 6, 1, 3, 4, 5, 7, 8, 9, 10, 11, 12, 13, 14, 19, 25, 26, 28, 29, 37, 38, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 59, 60, 61, 66 }, // line 1218
		{ 7, 1, 3, 4, 5, 6, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 66 }, // line 1267
		{ 8, 1, 3, 4, 5, 6, 7, 9, 10, 11, 12, 13, 14, 15, 16, 17, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 66 }, // line 1304
		{ 9, 1, 3, 4, 5, 6, 7, 8, 10, 11, 12, 13, 14, 15, 16, 17, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 66 }, // line 1341
		{ 10, 1, 3, 4, 4, 5, 6, 7, 8, 9, 11, 12, 13, 14, 15, 16, 17, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 66 }, // line 1378
		{ 11, 1, 3, 4, 4, 5, 6, 7, 8, 9, 10, 12, 13, 14, 15, 16, 17, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 66 }, // line 1416
		{ 12, 1, 3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 14, 15, 16, 17, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 66 }, // line 1454
		{ 13, 4, 5, 6, 7, 8, 9, 10, 11, 12, 14, 15, 16, 17, 66 }, // line 1491
		{ 14, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 15, 16, 17, 66 }, // line 1512
		{ 15, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 66 }, // line 1533
		{ 16, 7, 8, 9, 10, 11, 12, 13, 14, 15, 17, 66 }, // line 1562
		{ 17, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 66 }, // line 1588
		{ 19, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 25, 26, 28, 29, 35, 36, 37, 38, 59, 60, 61, 66 }, // line 1614
		{ 25, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 26, 28, 29, 35, 36, 37, 38, 59, 60, 61, 66 }, // line 1646
		{ 26, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 25, 28, 29, 35, 36, 37, 38, 59, 60, 61, 66 }, // line 1680
		{ 28, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 25, 26, 29, 35, 36, 37, 38, 59, 60, 61, 66 }, // line 1714
		{ 29, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 25, 26, 28, 35, 36, 37, 38, 59, 60, 61, 66 }, // line 1748
		{ 37, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 25, 26, 28, 29, 35, 36, 38, 59, 60, 61, 66 }, // line 1782
		{ 38, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 25, 26, 28, 29, 35, 36, 37, 59, 60, 61, 66 }, // line 1817
		{ 45, 7, 8, 9, 10, 11, 12, 41, 42, 43, 44, 46, 47, 48, 49, 50, 51, 52, 53, 54, 66 }, // line 1917
		{ 46, 7, 8, 9, 10, 11, 12, 41, 42, 43, 44, 45, 47, 48, 49, 50, 51, 52, 53, 54, 66 }, // line 1946
		{ 47, 7, 8, 9, 10, 11, 12, 41, 42, 43, 44, 45, 46, 48, 49, 50, 51, 52, 53, 54, 66 }, // line 1975
		{ 49, 7, 8, 9, 10, 11, 12, 41, 42, 43, 44, 45, 46, 47, 48, 50, 51, 52, 53, 54, 66 }, // line 2004
		{ 50, 7, 8, 9, 10, 11, 12, 41, 42, 43, 44, 45, 46, 47, 48, 49, 51, 52, 53, 54, 66 }, // line 2033
		{ 53, 7, 8, 9, 10, 11, 12, 41, 42, 43, 44, 45, 46, 47, 48, 49, 50, 51, 52, 54, 66 }, // line 2060
		{ 66, 1, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17, 19, 25, 26, 28, 29, 37, 38, 45, 46, 47, 49, 50, 53, 56, 72, 73, 76, 79, 82, 83, 84, 85, 86, 87, 88, 89, 90, 91, 92 }, // line 2091
	};

	/**
	 * How many times Compiere added 2174 for a change of the tariff code (called only when the code changes): once for the "isTrf66" list
	 * and once for the row of the old code (the old code 66 can give both).
	 */
	public static int tariffChangeErrors(boolean isTrf66, int oldCode, int newCode) {
		int n = 0;
		if (isTrf66 && !contains(TRF66_ALLOWED, newCode, 0))
			n++;
		for (int[] row : MATRIX) {
			if (row[0] == oldCode && !contains(row, newCode, 1))
				n++;
		}
		return n;
	}

	private static boolean contains(int[] a, int v, int from) {
		for (int i = from; i < a.length; i++)
			if (a[i] == v)
				return true;
		return false;
	}

	// ---------------------------------------------------------------- cls_TariffAndLoad

	/** was org.compiere.lesco.cls_TariffAndLoad */
	public static final class TariffAndLoad {
		private final int m_pvt_int_TariffID;
		private final double m_pvt_dbl_Load;
		private int m_pvt_int_TrfCode;
		private int m_pvt_int_MinLoad;
		private int m_pvt_int_MaxLoad;
		private int m_pvt_int_NoOfTimeSlices;
		private int m_pvt_int_Type;
		private int m_pvt_int_IsSeasonal;
		private int m_pvt_int_TaxExemptionType;

		public TariffAndLoad(int p_int_Tariff, double p_dbl_Load) {
			m_pvt_int_TariffID = p_int_Tariff;
			m_pvt_dbl_Load = p_dbl_Load;
		}

		/** TBL_LST_TARIFFS.TRF_STATUS 1 = 0; else 2013 (Compiere compared "no row" with -1, it is -2, so 2012 never comes here) */
		public int pbl_int_CheckTariffExistence() {
			int int_TariffStatus = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_LST_TARIFFS", "TRF_STATUS", "TRF_ID", m_pvt_int_TariffID);
			if (1 == int_TariffStatus)
				return 0;
			else if (-1 == int_TariffStatus)
				return 2012;
			else
				return 2013;
		}

		/** reads the tariff row (2000 SQL error, 2012 no row), then load below the minimum (2014, not for code 66) / above the maximum (2015) */
		public int pbl_int_MatchLoadWithTariff() {
			Map<String, Object> r = firstRow("SELECT * FROM TBL_MD_TARIFFS WHERE TRF_ID=" + m_pvt_int_TariffID);
			if (null == r)
				return 2000;
			if (r == NO_ROW)
				return 2012;
			m_pvt_int_TrfCode = getInt(r, "trf_code");
			m_pvt_int_MinLoad = getInt(r, "trf_minLoad");
			m_pvt_int_MaxLoad = getInt(r, "trf_maxLoad");
			m_pvt_int_NoOfTimeSlices = getInt(r, "trf_NoOfTimeSlices");
			m_pvt_int_Type = getInt(r, "trf_Type");
			m_pvt_int_IsSeasonal = getInt(r, "TRF_CANSEASONAL");
			m_pvt_int_TaxExemptionType = getInt(r, "TRF_TAXEXEMPTIONTYPE");
			if (m_pvt_dbl_Load < m_pvt_int_MinLoad && m_pvt_int_TrfCode != 66)
				return 2014;
			else if (m_pvt_dbl_Load > m_pvt_int_MaxLoad)
				return 2015;
			return 0;
		}

		/** industrial tariff with general connection, or general tariff with another connection type: 2016 */
		public int pbl_int_MatchConnectionTypeWithTariff(int p_int_ConnectionType) {
			if ((m_pvt_int_Type == 2 && p_int_ConnectionType == 1) || (m_pvt_int_Type == 1 && p_int_ConnectionType != 1))
				return 2016;
			return 0;
		}

		public int pbl_int_getTariffCode() {
			return m_pvt_int_TrfCode;
		}

		public int pbl_int_getNoOfTimeSlices() {
			return m_pvt_int_NoOfTimeSlices;
		}

		public int pbl_int_getIsSeasonal() {
			return m_pvt_int_IsSeasonal;
		}

		public int pbl_int_getTaxExemptionType() {
			return m_pvt_int_TaxExemptionType;
		}
	}

	// ---------------------------------------------------------------- small checks

	/**
	 * was cls_StandardClassification.pbl_int_PerformChangeCheck: old classification 4344 / 4345 changed to another one while the customer
	 * has sales tax (billing component 20): 2557. An SQL error of the sales tax query is thrown (Compiere: NullPointerException, so the
	 * validation ended with 2556).
	 */
	public static int standardClassChangeCheck(int sccId, int p_int_CustID) {
		int int_OLD_SC_ID = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_CUSTOMERS", "CUST_SCC_ID_REF", "CUST_ID", p_int_CustID);
		int int_OLD_SC_Code = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_STANDARDCLASSCODES", "SCC_CODE", "SCC_ID", int_OLD_SC_ID);
		int int_SC_Code = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_STANDARDCLASSCODES", "SCC_CODE", "SCC_ID", sccId);
		if (-1 != int_OLD_SC_Code && -1 != int_SC_Code) {
			if (int_OLD_SC_Code == 4344 || int_OLD_SC_Code == 4345) {
				if (!(int_SC_Code == 4344 || int_SC_Code == 4345)) {
					Map<String, Object> r = firstRow("Select Sum(cbc_billingcomponentamount) ST from tbl_md_customerbillcomponents "
							+ "where cbc_bc_id_ref = 20 and cbc_cust_id_ref =" + p_int_CustID);
					if (r == null)
						throw new IllegalStateException("sales tax query failed for customer " + p_int_CustID);
					if (getInt(r, "ST") != 0)
						return 2557;
				}
			}
		}
		return 0;
	}

	/** was cls_SeasonalCode.pbl_int_PerformCheck: seasonal code 1 on a tariff that cannot be seasonal: 2058 */
	public static int seasonalCodeCheck(int seasonalCode, int isSeasonalTariff) {
		if (seasonalCode == 1 && isSeasonalTariff == 0)
			return 2058;
		return 0;
	}

	/** was cls_StreetLightCategory.pbl_int_CheckSLCExistence: 2086 when not in TBL_MD_STREETLIGHTCATEGORIES */
	public static int streetLightCategoryCheck(int slcId) {
		return pbl_cls_DBChecks.pbl_stc_bln_checkExistence("TBL_MD_STREETLIGHTCATEGORIES", "SLC_ID", slcId) ? 0 : 2086;
	}

	/** was cls_Location.pbl_int_CheckLocationExistence: 2071 when not in TBL_MD_METERLOCATIONS */
	public static int locationCheck(int locationId) {
		return pbl_cls_DBChecks.pbl_stc_bln_checkExistence("TBL_MD_METERLOCATIONS", "ML_ID", locationId) ? 0 : 2071;
	}

	/** was cls_Manufacturer.pbl_int_CheckManufacturerExistence: 2073 when not in TBL_MD_MANUFACTURERS */
	public static int manufacturerCheck(int manufId) {
		return pbl_cls_DBChecks.pbl_stc_bln_checkExistence("TBL_MD_MANUFACTURERS", "MANUF_ID", manufId) ? 0 : 2073;
	}

	/**
	 * was cls_BatchNumber.pbl_int_MatchConnectionTypeWithBatch(int): batch type 1 needs connection type 1 (2143), batch type 2 must not
	 * have connection type 1 (2144), batch type 3 needs 1 or 2 (2145)
	 */
	public static int matchConnectionTypeWithBatch(int batchId, int connectionType) {
		int int_BatchType = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_BATCHES", "B_TYPE", "B_ID", batchId);
		if (int_BatchType == 1 && connectionType != 1)
			return 2143;
		else if (int_BatchType == 2 && connectionType == 1)
			return 2144;
		else if (int_BatchType == 3 && (connectionType != 1 && connectionType != 2))
			return 2145;
		return 0;
	}

	/** was org.compiere.mu.cls_ExecutionDate.pbl_int_PerformCheck: 2501 no date, 2538 older than last year, 2502 after today */
	@SuppressWarnings("deprecation")
	public static int executionDateCheck(java.sql.Date execDate) {
		java.sql.Date SystemDate = new java.sql.Date(System.currentTimeMillis());
		if (execDate == null)
			return 2501;
		if (execDate.getYear() + 1900 < SystemDate.getYear() + 1900 - 1)
			return 2538;
		if (execDate.getYear() + 1900 < SystemDate.getYear() + 1900)
			return 0;
		if (execDate.getYear() + 1900 > SystemDate.getYear() + 1900)
			return 2502;
		if (execDate.getMonth() + 1 < SystemDate.getMonth() + 1)
			return 0;
		if (execDate.getMonth() + 1 > SystemDate.getMonth() + 1)
			return 2502;
		if (execDate.getDate() > SystemDate.getDate())
			return 2502;
		return 0;
	}

	/** was org.compiere.ca.ValidateDate.isDateLessThanSystem ("yyyy-mm-dd" &lt;= today; Date.valueOf throws on another format) */
	@SuppressWarnings("deprecation")
	public static boolean isDateLessThanSystem(String date) {
		java.sql.Date var1 = java.sql.Date.valueOf(date);
		java.sql.Date var2 = new java.sql.Date(System.currentTimeMillis());
		if (var1.getYear() + 1900 < var2.getYear() + 1900)
			return true;
		if (var1.getYear() + 1900 > var2.getYear() + 1900)
			return false;
		if (var1.getMonth() + 1 < var2.getMonth() + 1)
			return true;
		if (var1.getMonth() + 1 > var2.getMonth() + 1)
			return false;
		return var1.getDate() <= var2.getDate();
	}

	// ---------------------------------------------------------------- cls_Wattage

	/** was org.compiere.lesco.cls_Wattage */
	public static final class Wattage {
		private final int m_pvt_int_WID;
		private int m_pvt_int_WapdaBulb;
		private int m_pvt_int_LocalBulb;
		private int m_pvt_int_LocalTube;
		private int m_pvt_int_LocalLamp;
		private int m_pvt_int_Wattage;

		public Wattage(int p_int_WID) {
			m_pvt_int_WID = p_int_WID;
		}

		/** 0 found (values read), 2088 not in tbl_md_WattageCategory, 2000 SQL error */
		public int pbl_int_CheckWattageExistence() {
			Map<String, Object> r = firstRow("SELECT * FROM tbl_md_WattageCategory WHERE WC_ID=" + m_pvt_int_WID);
			if (null == r)
				return 2000;
			if (r == NO_ROW)
				return 2088;
			m_pvt_int_Wattage = getInt(r, "WC_WATTAGE");
			m_pvt_int_WapdaBulb = getInt(r, "WC_ISWAPDABULB");
			m_pvt_int_LocalBulb = getInt(r, "WC_ISLOCALBULB");
			m_pvt_int_LocalTube = getInt(r, "WC_ISLOCALTUBE");
			m_pvt_int_LocalLamp = getInt(r, "WC_ISLOCALLAMP");
			return 0;
		}

		public int pbl_int_GetWattage() {
			return m_pvt_int_Wattage;
		}

		public int pbl_int_GetIsWapdaBulb() {
			return m_pvt_int_WapdaBulb;
		}

		public int pbl_int_GetIsLocalBulb() {
			return m_pvt_int_LocalBulb;
		}

		public int pbl_int_GetIsLocalTube() {
			return m_pvt_int_LocalTube;
		}

		public int pbl_int_GetIsLocalLamp() {
			return m_pvt_int_LocalLamp;
		}
	}

	// ---------------------------------------------------------------- cls_MeterType

	/** was org.compiere.lesco.cls_MeterType */
	public static final class MeterType {
		private final int m_pvt_int_MTID;

		public MeterType(int p_int_MeterTypeID) {
			m_pvt_int_MTID = p_int_MeterTypeID;
		}

		/** MT_STATUS 1 = 0; else 2076 (2075 only for -1, which "no row" (-2) never is) */
		public int pbl_int_CheckMeterTypeExistence() {
			int int_Status = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_METERTYPES", "MT_STATUS", "MT_ID", m_pvt_int_MTID);
			if (1 == int_Status)
				return 0;
			else if (-1 == int_Status)
				return 2075;
			return 2076;
		}

		/** the meter type belongs to another manufacturer: 2077 */
		public int pbl_int_MatchMeterCodeWithManuf(int p_int_ManufID) {
			int int_ManufID = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_METERTYPES", "MT_Manuf_ID_Ref", "MT_ID", m_pvt_int_MTID);
			return int_ManufID == p_int_ManufID ? 0 : 2077;
		}

		/** always 0 (as in Compiere) */
		public int pbl_int_MatchMeterCodeWithMF(double p_int_MF) {
			return 0;
		}

		/**
		 * combined meter codes 050300 / 050500 only in set 1 (2330, 2332) and 050400 / 050600 only in the other sets (2331, 2333), counted
		 * on MU_IndustrialMeters of the window (p_bln_FromAct: industrialmeters of Connection Activation)
		 */
		public int pbl_int_MatchMeterCodeWithCode(int p_int_Rec_ID, int p_int_SetNumber, boolean p_bln_FromAct) {
			String Str_TableName = " MU_IndustrialMeters ", Str_KeyColumnName = " CU_NAMECONTACTS_DETAIL_ID ";
			if (p_bln_FromAct) {
				Str_TableName = " industrialmeters ";
				Str_KeyColumnName = " NEWACTIVATION_ID ";
			}
			String str_MeterCode = pbl_cls_DBChecks
					.pbl_stc_str_getStringFromSelectQuery("SELECT MT_METERCODE FROM TBL_MD_METERTYPES WHERE MT_ID = " + m_pvt_int_MTID);
			if (str_MeterCode.equals("050300") || str_MeterCode.equals("050400") || str_MeterCode.equals("050500") || str_MeterCode.equals("050600")) {
				String str_Query = "SELECT COUNT(MT_METERCODE) FROM " + Str_TableName + " INNER JOIN avu_metercode_list ON MT_VIEW_ID = METERCODE "
						+ " WHERE " + Str_KeyColumnName + " = " + p_int_Rec_ID;
				if (str_MeterCode.equals("050300") || str_MeterCode.equals("050500")) {
					if (p_int_SetNumber > 1)
						return 2330;
					if (str_MeterCode.equals("050300"))
						str_Query += " AND SETNO > 1 AND MT_METERCODE <> '050400'";
					if (str_MeterCode.equals("050500"))
						str_Query += " AND SETNO > 1 AND MT_METERCODE <> '050600'";
					if (pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(str_Query) > 0)
						return 2332;
				}
				if (str_MeterCode.equals("050400") || str_MeterCode.equals("050600")) {
					if (p_int_SetNumber == 1)
						return 2331;
					if (str_MeterCode.equals("050400"))
						str_Query += " AND SETNO = 1 AND MT_METERCODE <> '050300'";
					if (str_MeterCode.equals("050600"))
						str_Query += " AND SETNO = 1 AND MT_METERCODE <> '050500'";
					if (pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery(str_Query) > 0)
						return 2333;
				}
			}
			return 0;
		}
	}

	// ---------------------------------------------------------------- cls_KWH_Meter / cls_MeterValidator

	/** was org.compiere.mu.cls_KWH_Meter: the KWH meter of a set, compared with its KVARH / MDI meters when they are "combo" */
	public static final class KwhMeter {
		public String Feeder, MeterNumber, Location, Manufacturer, MeterCode, MultiplyFactor, MeterRange, InitialMR;

		public KwhMeter(String p_str_Feeder, String p_str_MeterNumber, String p_str_Location, String p_str_Manufacturer, String p_str_MeterCode,
				String p_str_MultiplyFactor, String p_str_MeterRange, String p_str_InitialMR) {
			Feeder = p_str_Feeder;
			MeterNumber = p_str_MeterNumber;
			Location = p_str_Location;
			Manufacturer = p_str_Manufacturer;
			MeterCode = p_str_MeterCode;
			MultiplyFactor = p_str_MultiplyFactor;
			MeterRange = p_str_MeterRange;
			InitialMR = p_str_InitialMR;
		}
	}

	private static boolean empty(String s) {
		return s == null || s.trim().equals("");
	}

	/**
	 * was cls_MeterValidator.pbl_stc_ValidateKWHMeter: feeder (2069 / feeder check), meter no (2070), location (2072 / 2071), manufacturer
	 * (2074 / 2073), multiplying factor (2079), meter code = MT_ID (2078 / meter type checks), meter range (2081), initial reading (2082,
	 * 2083 when it has more digits than the range). A text that is not a number throws NumberFormatException, as in Compiere.
	 */
	public static ArrayList<Integer> validateKWHMeter(String p_str_Feeder, int p_int_OU, String p_str_MeterNo, String p_str_Loc, String p_str_Manf,
			String p_str_MCode, String p_str_MF, String p_str_MR, String p_str_InitialMR) {
		ArrayList<Integer> al_ErrorList = new ArrayList<>();
		if (!empty(p_str_Feeder) && !p_str_Feeder.trim().equals("0")) {
			int int_result = CuChecks.feederCheck(Integer.parseInt(p_str_Feeder), p_int_OU);
			if (int_result != 0)
				al_ErrorList.add(int_result);
		} else {
			al_ErrorList.add(2069);
		}
		if (empty(p_str_MeterNo))
			al_ErrorList.add(2070);
		if (!empty(p_str_Loc)) {
			int int_result = locationCheck(Integer.parseInt(p_str_Loc));
			if (int_result != 0)
				al_ErrorList.add(int_result);
		} else {
			al_ErrorList.add(2072);
		}
		int int_ManufCode = -1;
		if (!empty(p_str_Manf)) {
			int_ManufCode = Integer.parseInt(p_str_Manf);
			int int_result = manufacturerCheck(int_ManufCode);
			if (int_result != 0)
				al_ErrorList.add(int_result);
		} else {
			al_ErrorList.add(2074);
		}
		double int_MF = -1.0;
		if (!empty(p_str_MF))
			int_MF = Double.parseDouble(p_str_MF);
		else
			al_ErrorList.add(2079);
		if (!empty(p_str_MCode)) {
			MeterType obj_MT = new MeterType(Integer.parseInt(p_str_MCode));
			int int_result = obj_MT.pbl_int_CheckMeterTypeExistence();
			if (int_result != 0) {
				al_ErrorList.add(int_result);
			} else if (-1 != int_ManufCode) {
				int_result = obj_MT.pbl_int_MatchMeterCodeWithManuf(int_ManufCode);
				if (int_result != 0)
					al_ErrorList.add(int_result);
				if (-1.0 != int_MF) {
					int_result = obj_MT.pbl_int_MatchMeterCodeWithMF(int_MF);
					if (int_result != 0)
						al_ErrorList.add(int_result);
				}
			}
		} else {
			al_ErrorList.add(2078);
		}
		int int_MRange = -1;
		if (!empty(p_str_MR))
			int_MRange = Integer.parseInt(p_str_MR);
		else
			al_ErrorList.add(2081);
		if (!empty(p_str_InitialMR)) {
			double dbl_MR = Double.parseDouble(p_str_InitialMR);
			if (-1 != int_MRange && dbl_MR >= Math.pow(10.0, int_MRange))
				al_ErrorList.add(2083);
		} else {
			al_ErrorList.add(2082);
		}
		return al_ErrorList;
	}

	/**
	 * was cls_MeterValidator.pbl_stc_ValidateKVARH_MDI_Meter: the KVARH (type 2) / MDI (type 3) meter of a set; "combo" meters must have the
	 * KWH meter's number, location, manufacturer, factor, code and range. A text that is not a number throws NumberFormatException, as in
	 * Compiere (except for the meter number check, which Compiere wrapped in a try).
	 */
	public static ArrayList<Integer> validateKVARH_MDI_Meter(String p_str_IsCombo, String p_str_MeterType, String p_str_KVARH_Code,
			String p_str_ResetNo, String p_str_MeterNumber, String p_str_Location, String p_str_Manufacturer, String p_str_MeterCode,
			String p_str_MultiplyingFactor, String p_str_MeterRange, String p_str_InitialMR, int p_int_SetNumber, boolean p_bln_FromActivation,
			int p_int_RecID, KwhMeter p_obj_KWH_Meter) {
		ArrayList<Integer> al_ErrorList = new ArrayList<>();
		String str_MeterNumber = p_obj_KWH_Meter.MeterNumber;
		String str_Location = p_obj_KWH_Meter.Location;
		String str_Manufacturer = p_obj_KWH_Meter.Manufacturer;
		String str_MeterCode = p_obj_KWH_Meter.MeterCode;
		String str_MultiplyFactor = p_obj_KWH_Meter.MultiplyFactor;
		String str_MeterRange = p_obj_KWH_Meter.MeterRange;
		boolean combo = p_str_IsCombo != null && p_str_IsCombo.equals("Y");
		int int_MeterType = 0;
		if (!empty(p_str_MeterType)) {
			if (!p_str_MeterType.equals("1") && !p_str_MeterType.equals("2") && !p_str_MeterType.equals("3"))
				al_ErrorList.add(2104);
			else
				int_MeterType = Integer.parseInt(p_str_MeterType);
		} else {
			al_ErrorList.add(2103);
		}
		if (2 == int_MeterType) {
			if (!empty(p_str_KVARH_Code)) {
				if (!p_str_KVARH_Code.equals("1") && !p_str_KVARH_Code.equals("2"))
					al_ErrorList.add(2106);
			} else {
				al_ErrorList.add(2105);
			}
		}
		if (3 == int_MeterType) {
			if (!empty(p_str_ResetNo)) {
				if (Integer.parseInt(p_str_ResetNo) > 999)
					al_ErrorList.add(2113);
			} else {
				al_ErrorList.add(2140);
			}
		}
		try {
			if (!empty(p_str_MeterNumber)) {
				if (combo && !empty(str_MeterNumber) && !str_MeterNumber.trim().equalsIgnoreCase(p_str_MeterNumber))
					al_ErrorList.add(2107);
			} else {
				al_ErrorList.add(2070);
			}
		} catch (Exception p_obj_Exp) {
			log.fine("meter number check: " + p_obj_Exp);
		}
		if (!empty(p_str_Location)) {
			if (combo) {
				if (!empty(str_Location) && !str_Location.equals(p_str_Location))
					al_ErrorList.add(2108);
			} else {
				int int_result = locationCheck(Integer.parseInt(p_str_Location));
				if (int_result != 0)
					al_ErrorList.add(int_result);
			}
		} else {
			al_ErrorList.add(2072);
		}
		int int_ManufCode_KM = -1;
		if (!empty(p_str_Manufacturer)) {
			if (combo) {
				if (!empty(str_Manufacturer) && !str_Manufacturer.equals(p_str_Manufacturer))
					al_ErrorList.add(2109);
			} else {
				int_ManufCode_KM = Integer.parseInt(p_str_Manufacturer);
				int int_result = manufacturerCheck(int_ManufCode_KM);
				if (int_result != 0)
					al_ErrorList.add(int_result);
			}
		} else {
			al_ErrorList.add(2074);
		}
		int int_mf = -1;
		if (!empty(p_str_MultiplyingFactor)) {
			if (combo) {
				if (!empty(str_MultiplyFactor) && !str_MultiplyFactor.equals(p_str_MultiplyingFactor))
					al_ErrorList.add(2111);
			} else {
				int_mf = Integer.parseInt(p_str_MultiplyingFactor);
			}
		} else {
			al_ErrorList.add(2079);
		}
		if (!empty(p_str_MeterCode)) {
			if (combo) {
				if (!empty(str_MeterCode) && !str_MeterCode.equals(p_str_MeterCode))
					al_ErrorList.add(2110);
			} else {
				MeterType obj_MT = new MeterType(Integer.parseInt(p_str_MeterCode));
				int int_result = obj_MT.pbl_int_CheckMeterTypeExistence();
				if (int_result != 0) {
					al_ErrorList.add(int_result);
				} else if (-1 != int_ManufCode_KM) {
					int_result = obj_MT.pbl_int_MatchMeterCodeWithManuf(int_ManufCode_KM);
					if (int_result != 0)
						al_ErrorList.add(int_result);
					if (-1 != int_mf) {
						int_result = obj_MT.pbl_int_MatchMeterCodeWithMF(int_mf);
						if (int_result != 0)
							al_ErrorList.add(int_result);
					}
				}
				int_result = obj_MT.pbl_int_MatchMeterCodeWithCode(p_int_RecID, p_int_SetNumber, p_bln_FromActivation);
				if (int_result != 0)
					al_ErrorList.add(int_result);
			}
		} else {
			al_ErrorList.add(2078);
		}
		int int_MRange_KM = -1;
		if (2 == int_MeterType) {
			if (!empty(p_str_MeterRange)) {
				if (combo) {
					if (!empty(str_MeterRange)) {
						if (!str_MeterRange.equals(p_str_MeterRange))
							al_ErrorList.add(2112);
						else
							int_MRange_KM = Integer.parseInt(p_str_MeterRange);
					}
				} else {
					int_MRange_KM = Integer.parseInt(p_str_MeterRange);
				}
			} else {
				al_ErrorList.add(2081);
			}
		}
		if (3 == int_MeterType) {
			if (empty(p_str_InitialMR))
				al_ErrorList.add(2509);
		} else if (!empty(p_str_InitialMR)) {
			double dbl_MR = Double.parseDouble(p_str_InitialMR);
			if (-1 != int_MRange_KM && dbl_MR >= Math.pow(10.0, int_MRange_KM))
				al_ErrorList.add(2083);
		} else {
			al_ErrorList.add(2082);
		}
		return al_ErrorList;
	}
}
