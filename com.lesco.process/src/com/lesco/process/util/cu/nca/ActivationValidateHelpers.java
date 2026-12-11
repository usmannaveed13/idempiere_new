package com.lesco.process.util.cu.nca;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

import org.compiere.util.CLogger;
import org.compiere.util.DB;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.pbl_cls_DBChecks;

/**
 * The small Compiere field-check classes (E:\lesco, package org.compiere.lesco) that the New Connection Activation validation
 * ({@link ActivationValidateGeneral} ... {@link ActivationValidateInserts}) calls and that were not ported yet. Same names, same SQL, same
 * return codes; nested here so the validation code keeps the Compiere calls (<code>new cls_Feeder(f, ou).pbl_int_CheckFeederExistence()</code>).
 * Already ported classes are reused: CuChecks (NIC, feeder, OU, reference no parser) and util.cu.misc (cls_TariffAndLoad,
 * cls_GovtDepartment, cls_StandardClassification, cls_SeasonalCode, pbl_cls_SecurityAmount).
 * <p>
 * Compiere quirks kept: cls_BatchNumber / cls_OperationUnit / cls_MeterType compare the "no row" status with -1, but "no row" is -2, so a
 * missing batch / OU / meter type gives the "inactive" code (2028 / 2030 / 2076). cls_MeterType.pbl_int_MatchMeterCodeWithMF always
 * returns 0.
 */
public final class ActivationValidateHelpers {

	private static final CLogger log = CLogger.getCLogger(ActivationValidateHelpers.class);

	private ActivationValidateHelpers() {
	}

	/** Compiere pbl_cls_DBChecks.pbl_stc_dbl_getValue: -2 when there is no row / no number */
	static double pbl_stc_dbl_getValue(String table, String col, String whereCol, int whereValue) {
		pbl_cls_Document doc = new pbl_cls_Document();
		doc.prt_vid_setQuery("SELECT " + col + " FROM " + table + " WHERE " + whereCol + "=" + whereValue);
		try {
			return Double.parseDouble(doc.pbl_bln_executeQuery(1));
		} catch (Exception e) {
			return -2;
		}
	}

	/** cls_ApplicationNumber (E:\lesco): letter + 6 digits (2001 empty, 2002 no letter, 2003 length, 2004 zero, 2005 not a number) */
	public static class cls_ApplicationNumber {
		private final String m_pvt_str_AppNo;

		public cls_ApplicationNumber(String p_str_AppNo) {
			m_pvt_str_AppNo = p_str_AppNo;
		}

		public int pbl_int_PerformCheck() {
			if (null == m_pvt_str_AppNo || m_pvt_str_AppNo.trim().equals(""))
				return 2001;
			else if (!Character.isLetter(m_pvt_str_AppNo.charAt(0)))
				return 2002;
			else if (m_pvt_str_AppNo.length() != 7)
				return 2003;
			try {
				int int_AppNo = Integer.parseInt(m_pvt_str_AppNo.substring(1));
				return int_AppNo == 0 ? 2004 : 0;
			} catch (Exception ex) {
				return 2005;
			}
		}
	}

	/** cls_ApplicationDate (E:\lesco): the application date must not be in the future (2006 empty, 2007 future) */
	public static class cls_ApplicationDate {
		private final java.sql.Date m_pvt_date_AppDate;

		public cls_ApplicationDate(java.sql.Date p_obj_AppDate) {
			m_pvt_date_AppDate = p_obj_AppDate;
		}

		@SuppressWarnings("deprecation")
		public int pbl_int_PerformCheck() {
			java.sql.Date SystemDate = new java.sql.Date(System.currentTimeMillis());
			if (null == m_pvt_date_AppDate)
				return 2006;
			if ((m_pvt_date_AppDate.getYear() + 1900) < (SystemDate.getYear() + 1900))
				return 0;
			else if ((m_pvt_date_AppDate.getYear() + 1900) > (SystemDate.getYear() + 1900))
				return 2007;
			else if ((m_pvt_date_AppDate.getMonth() + 1) < (SystemDate.getMonth() + 1))
				return 0;
			else if ((m_pvt_date_AppDate.getMonth() + 1) > (SystemDate.getMonth() + 1))
				return 2007;
			else if (m_pvt_date_AppDate.getDate() > SystemDate.getDate())
				return 2007;
			return 0;
		}
	}

	/** cls_CapitalCostDate (E:\lesco): the down payment date must be after the application date (2137) */
	public static class cls_CapitalCostDate {
		private final java.sql.Date m_pvt_date_DownPayment;

		public cls_CapitalCostDate(java.sql.Date p_dt_DP_Date) {
			m_pvt_date_DownPayment = p_dt_DP_Date;
		}

		public int pbl_int_PerformCheck(java.sql.Date p_dt_AppDate) {
			if (null == m_pvt_date_DownPayment)
				return 0;
			if (null != p_dt_AppDate) {
				long long_DiffInDays = (m_pvt_date_DownPayment.getTime() - p_dt_AppDate.getTime()) / 1000 / 60 / 60 / 24;
				if (long_DiffInDays <= 0)
					return 2137;
			}
			return 0;
		}
	}

	/** cls_ConnectionDate (E:\lesco): 2032 empty, 2033 not in the past, 2048 not after the application date, 2034 not after a payment date */
	public static class cls_ConnectionDate {
		private final java.sql.Date m_pvt_date_ConnDate;

		public cls_ConnectionDate(java.sql.Date p_obj_ConnDate) {
			m_pvt_date_ConnDate = p_obj_ConnDate;
		}

		public int pbl_int_PerformCheck(java.sql.Date p_dt_AppDate) {
			if (null == m_pvt_date_ConnDate)
				return 2032;
			long long_DiffInDays = (new java.util.Date().getTime() - m_pvt_date_ConnDate.getTime()) / 1000 / 60 / 60 / 24;
			if (long_DiffInDays < 1)
				return 2033;
			if (null != p_dt_AppDate) {
				long_DiffInDays = (m_pvt_date_ConnDate.getTime() - p_dt_AppDate.getTime()) / 1000 / 60 / 60 / 24;
				if (long_DiffInDays <= 0)
					return 2048;
			}
			return 0;
		}

		public int pbl_int_MatchWithSecDate(java.sql.Date p_dt_SecDate) {
			if (null != p_dt_SecDate) {
				long long_DiffInDays = (m_pvt_date_ConnDate.getTime() - p_dt_SecDate.getTime()) / 1000 / 60 / 60 / 24;
				if (long_DiffInDays <= 0)
					return 2034;
			}
			return 0;
		}
	}

	/** cls_IncomeTax (E:\lesco): income tax code against the tax exemption type of the tariff (2090 / 2091 / 2092) */
	public static class cls_IncomeTax {
		private final int m_pvt_int_ITCode;

		public cls_IncomeTax(int p_int_IncomeTaxCode) {
			m_pvt_int_ITCode = p_int_IncomeTaxCode;
		}

		public int pbl_int_PerformCheck(int int_TaxExemptionType) {
			if (int_TaxExemptionType == 0 && m_pvt_int_ITCode == 1)
				return 2090;
			else if (int_TaxExemptionType == 0 && m_pvt_int_ITCode == 2)
				return 2091;
			else if (int_TaxExemptionType == 0 && m_pvt_int_ITCode == 3)
				return 2092;
			else if (int_TaxExemptionType == 1 && m_pvt_int_ITCode == 2)
				return 2091;
			else if (int_TaxExemptionType == 1 && m_pvt_int_ITCode == 3)
				return 2092;
			else if (int_TaxExemptionType == 2 && m_pvt_int_ITCode == 1)
				return 2090;
			else if (int_TaxExemptionType == 2 && m_pvt_int_ITCode == 3)
				return 2092;
			return 0;
		}
	}

	/** cls_ReferenceNo_Parser (E:\lesco) = CuChecks.RefNo ("batch-ou-consumer" split on "-") */
	public static class cls_ReferenceNo_Parser {
		private final CuChecks.RefNo m_ref;
		public int m_int_BID;
		public int m_int_OUID;
		public int m_int_ConsumerNo;

		public cls_ReferenceNo_Parser(String p_str_RefNo) {
			m_ref = new CuChecks.RefNo(p_str_RefNo);
		}

		public int pbl_int_ParseIDs(int p_RefNo_Type) {
			int r = m_ref.pbl_int_ParseIDs(p_RefNo_Type);
			m_int_BID = m_ref.m_int_BID;
			m_int_OUID = m_ref.m_int_OUID;
			m_int_ConsumerNo = m_ref.m_int_ConsumerNo;
			return r;
		}
	}

	/** cls_ReferenceNumber (E:\lesco): only the three methods the activation calls, same SQL text (incl. the brackets) */
	public static class cls_ReferenceNumber {
		private final int m_pvt_int_BID;
		private final int m_pvt_int_OUID;
		private final int m_pvt_int_ConsumerNo;

		public cls_ReferenceNumber(int p_int_BatchID, int p_int_OUID, int p_int_ConsumerNo) {
			m_pvt_int_BID = p_int_BatchID;
			m_pvt_int_OUID = p_int_OUID;
			m_pvt_int_ConsumerNo = p_int_ConsumerNo;
		}

		/** 2040 the reference no belongs to a customer, 2194 it is an old reference no; 0 also on an SQL error (as Compiere) */
		public int pbl_int_IsReferenceNoActiveInMasterData() {
			String str_MasterQuery = "select cust_status from tbl_md_customers where " + "cust_b_id_ref=" + m_pvt_int_BID + " AND "
					+ "cust_ou_id_ref=" + m_pvt_int_OUID + " AND " + "cust_consumerno=" + m_pvt_int_ConsumerNo;
			try {
				if (exists(str_MasterQuery))
					return 2040;
				String ref = "lpad(" + m_pvt_int_BID + ",2,0)||'-'|| " + m_pvt_int_OUID + " ||'-'||lpad(" + m_pvt_int_ConsumerNo + ",7,0)";
				String str_MasterQuery1 = "select " + ref + ",CUST_OLD_REFNO" + " from tbl_md_customers "
						+ " inner join tbl_md_operationunits on ou_id = cust_ou_id_ref" + " where " + " " + ref + "= CUST_OLD_REFNO ";
				if (exists(str_MasterQuery1))
					return 2194;
				return 0;
			} catch (Exception p_ex) {
				log.warning(p_ex.toString());
				return 0;
			}
		}

		public int pbl_int_IsReferenceNoActiveInFormData() {
			return formData("");
		}

		/**
		 * Neighbour reference no must be a customer in master data (Un Registered Consumers, window 1000808): batch / OU check, then 2026
		 * when no customer, 2000 on an SQL error. Kept as in Compiere (E:\lesco = Compiere.jar): the OU result is only returned when the
		 * BATCH result is not 0, so an unknown OU is never reported here (the customer lookup then gives 2026).
		 */
		public int pbl_int_IsValidNieghborReferenceNo() {
			int int_BatchResult = new cls_BatchNumber(m_pvt_int_BID).pbl_int_CheckBatchExistence();
			if (0 != int_BatchResult)
				return int_BatchResult;
			int int_OUResult = new cls_OperationUnit(m_pvt_int_OUID).pbl_int_CheckOUExistence();
			if (0 != int_BatchResult) // sic
				return int_OUResult;
			String str_RefNoExistenceQuery = "SELECT Cust_ID FROM TBL_MD_CUSTOMERS WHERE " + "CUST_B_ID_REF=" + m_pvt_int_BID + " AND "
					+ "CUST_OU_ID_REF=" + m_pvt_int_OUID + " AND " + "CUST_CONSUMERNO=" + m_pvt_int_ConsumerNo;
			try {
				return exists(str_RefNoExistenceQuery) ? 0 : 2026;
			} catch (Exception ex) {
				log.warning(str_RefNoExistenceQuery + ": " + ex);
				return 2000;
			}
		}

		public int pbl_int_IsRefNoActiveInFormData_ForEdit(int p_int_DOC_ID) {
			return formData(" AND doc_id != " + p_int_DOC_ID + " ");
		}

		/** 2125 Submitted, 2126 Approved (not posted), 2127 Editing Allowed in this billing cycle; 2000 on an SQL error */
		private int formData(String except) {
			String str_Form_Query = "(SELECT DOC_DOCS_ID_REF " + " FROM TBL_DOC_INDEX "
					+ " INNER JOIN TBL_CUSTOMER ON UCUST_DOC_ID_REF = DOC_ID AND UCUST_VERSION = DOC_CURRENTVERSION "
					+ " WHERE DOC_DOCT_ID_REF IN (3,10,12) " + " AND DOC_DOCS_ID_REF IN (7,18,10) " + " AND DOC_ISPOSTED = 0 "
					+ " AND DOC_BILLCYC_ID_REF = (SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1) "
					+ " AND UCUST_B_ID_REF =  " + m_pvt_int_BID + " " + " AND UCUST_OU_ID_REF = " + m_pvt_int_OUID + " "
					+ " AND UCUST_CONSUMERNO = " + (m_pvt_int_ConsumerNo) + " " + except + ")";
			int int_Submitted_Staus = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Submitted");
			int int_EditingAllowed_Staus = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name",
					"Editing Allowed");
			int int_Approved_Staus = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Approved");
			PreparedStatement ps = null;
			ResultSet rs = null;
			try {
				ps = DB.prepareStatement(str_Form_Query, null);
				rs = ps.executeQuery();
				while (rs.next()) {
					int int_result = rs.getInt(1);
					if (int_result == int_Submitted_Staus)
						return 2125;
					else if (int_result == int_Approved_Staus)
						return 2126;
					else if (int_result == int_EditingAllowed_Staus)
						return 2127;
				}
				return 0;
			} catch (Exception p_ex) {
				log.warning(str_Form_Query + ": " + p_ex);
				return 2000;
			} finally {
				DB.close(rs, ps);
			}
		}

		private static boolean exists(String sql) throws Exception {
			PreparedStatement ps = null;
			ResultSet rs = null;
			try {
				ps = DB.prepareStatement(sql, null);
				rs = ps.executeQuery();
				return rs.next();
			} finally {
				DB.close(rs, ps);
			}
		}
	}

	/**
	 * cls_BatchNumber (Compiere.jar 2026-01-09 = E:\lesco): CheckBatchExistence (0 / 2027 / 2028) and MatchConnectionTypeWithBatch
	 * (2143 general batch, 2144 industrial batch, 2145 mixed batch). Not CuChecks.matchConnectionTypeWithBatch, which is the "_batch" variant
	 * without 2144.
	 */
	public static class cls_BatchNumber {
		private final int m_pvt_int_BatchID;

		public cls_BatchNumber(int p_int_BatchID) {
			m_pvt_int_BatchID = p_int_BatchID;
		}

		public int pbl_int_CheckBatchExistence() {
			return CuChecks.batchCheck(m_pvt_int_BatchID);
		}

		public int pbl_int_MatchConnectionTypeWithBatch(int p_int_ConnectionType) {
			int int_BatchType = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_BATCHES", "B_TYPE", "B_ID", m_pvt_int_BatchID);
			if (int_BatchType == 1 && p_int_ConnectionType != 1)
				return 2143;
			else if (int_BatchType == 2 && p_int_ConnectionType == 1)
				return 2144;
			else if (int_BatchType == 3 && (p_int_ConnectionType != 1 && p_int_ConnectionType != 2))
				return 2145;
			return 0;
		}
	}

	/** cls_OperationUnit.pbl_int_CheckOUExistence = CuChecks.ouCheck */
	public static class cls_OperationUnit {
		private final int m_pvt_int_OU_ID;

		public cls_OperationUnit(int p_int_OU_ID) {
			m_pvt_int_OU_ID = p_int_OU_ID;
		}

		public int pbl_int_CheckOUExistence() {
			return CuChecks.ouCheck(m_pvt_int_OU_ID);
		}
	}

	/** cls_NICNumber.pbl_int_PerformCheck = CuChecks.nicCheck */
	public static class cls_NICNumber {
		private final String m_pvt_str_NICNo;

		public cls_NICNumber(String p_str_NICNumber) {
			m_pvt_str_NICNo = p_str_NICNumber;
		}

		public int pbl_int_PerformCheck() {
			return CuChecks.nicCheck(m_pvt_str_NICNo);
		}
	}

	/** cls_Feeder.pbl_int_CheckFeederExistence (incl. pbl_int_CheckFeederSubDiv) = CuChecks.feederCheck: 2068 / 2085 / 2326 */
	public static class cls_Feeder {
		private final int m_pvt_int_FID, m_pvt_int_OUID;

		public cls_Feeder(int p_int_FeederID, int p_int_OUID) {
			m_pvt_int_FID = p_int_FeederID;
			m_pvt_int_OUID = p_int_OUID;
		}

		public int pbl_int_CheckFeederExistence() {
			return CuChecks.feederCheck(m_pvt_int_FID, m_pvt_int_OUID);
		}
	}

	/** cls_Transformer (E:\lesco): existence (2047) and the feeder of the transformer (DT_F_ID_REF, -2 when not found) */
	public static class cls_Transformer {
		private final int m_pvt_int_TID;

		public cls_Transformer(int p_int_TransformerID) {
			m_pvt_int_TID = p_int_TransformerID;
		}

		public int pbl_int_CheckTransformerExistence() {
			return CuChecks.transformerCheck(m_pvt_int_TID);
		}

		public int pbl_int_getFeeder() {
			return pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_DISTTRANSFORMERS", "DT_F_ID_REF", "DT_ID", m_pvt_int_TID);
		}
	}

	/** cls_Location (E:\lesco): meter location in TBL_MD_METERLOCATIONS (2071) */
	public static class cls_Location {
		private final int m_pvt_int_LID;

		public cls_Location(int p_int_LocationID) {
			m_pvt_int_LID = p_int_LocationID;
		}

		public int pbl_int_CheckLocationExistence() {
			return pbl_cls_DBChecks.pbl_stc_bln_checkExistence("TBL_MD_METERLOCATIONS", "ML_ID", m_pvt_int_LID) ? 0 : 2071;
		}
	}

	/** cls_Manufacturer (E:\lesco): manufacturer in TBL_MD_MANUFACTURERS (2073) */
	public static class cls_Manufacturer {
		private final int m_pvt_int_ManfID;

		public cls_Manufacturer(int p_int_ManufacturerID) {
			m_pvt_int_ManfID = p_int_ManufacturerID;
		}

		public int pbl_int_CheckManufacturerExistence() {
			return pbl_cls_DBChecks.pbl_stc_bln_checkExistence("TBL_MD_MANUFACTURERS", "MANUF_ID", m_pvt_int_ManfID) ? 0 : 2073;
		}
	}

	/** cls_MeterType (E:\lesco): MT_STATUS 1 (else 2076; 2075 never, see class Javadoc), manufacturer of the meter type (2077) */
	public static class cls_MeterType {
		private final int m_pvt_int_MTID;

		public cls_MeterType(int p_int_MeterTypeID) {
			m_pvt_int_MTID = p_int_MeterTypeID;
		}

		public int pbl_int_CheckMeterTypeExistence() {
			int int_Status = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_METERTYPES", "MT_STATUS", "MT_ID", m_pvt_int_MTID);
			if (1 == int_Status)
				return 0;
			else if (-1 == int_Status) // kept as in Compiere ("no row" is -2)
				return 2075;
			return 2076;
		}

		public int pbl_int_MatchMeterCodeWithManuf(int p_int_ManufID) {
			int int_ManufID = pbl_cls_DBChecks.pbl_stc_int_getStatus("TBL_MD_METERTYPES", "MT_Manuf_ID_Ref", "MT_ID", m_pvt_int_MTID);
			return int_ManufID == p_int_ManufID ? 0 : 2077;
		}

		/** kept as in Compiere: no check */
		public int pbl_int_MatchMeterCodeWithMF(double p_int_MF) {
			return 0;
		}
	}

	/** cls_StreetLightCategory (E:\lesco): category in TBL_MD_STREETLIGHTCATEGORIES (2086) and its SLC_Rate */
	public static class cls_StreetLightCategory {
		private final int m_pvt_int_SLC_ID;

		public cls_StreetLightCategory(int p_int_SLC_ID) {
			m_pvt_int_SLC_ID = p_int_SLC_ID;
		}

		public int pbl_int_CheckSLCExistence() {
			return pbl_cls_DBChecks.pbl_stc_bln_checkExistence("TBL_MD_STREETLIGHTCATEGORIES", "SLC_ID", m_pvt_int_SLC_ID) ? 0 : 2086;
		}

		public double pbl_dbl_getRate() {
			return pbl_stc_dbl_getValue("TBL_MD_STREETLIGHTCATEGORIES", "SLC_Rate", "SLC_ID", m_pvt_int_SLC_ID);
		}
	}

	/** cls_Wattage (E:\lesco): wattage category of tbl_md_WattageCategory (2088 not found, 2000 SQL error) and its flags */
	public static class cls_Wattage {
		private final int m_pvt_int_WID;
		private int m_pvt_int_WapdaBulb;
		private int m_pvt_int_LocalBulb;
		private int m_pvt_int_LocalTube;
		private int m_pvt_int_LocalLamp;
		private int m_pvt_int_Wattage;

		public cls_Wattage(int p_int_WID) {
			m_pvt_int_WID = p_int_WID;
		}

		public int pbl_int_CheckWattageExistence() {
			String str_MatchQuery = "SELECT * FROM tbl_md_WattageCategory WHERE WC_ID=" + m_pvt_int_WID;
			PreparedStatement ps = null;
			ResultSet rst_RS = null;
			try {
				ps = DB.prepareStatement(str_MatchQuery, null);
				rst_RS = ps.executeQuery();
				if (rst_RS.next()) {
					m_pvt_int_Wattage = rst_RS.getInt("WC_WATTAGE");
					m_pvt_int_WapdaBulb = rst_RS.getInt("WC_ISWAPDABULB");
					m_pvt_int_LocalBulb = rst_RS.getInt("WC_ISLOCALBULB");
					m_pvt_int_LocalTube = rst_RS.getInt("WC_ISLOCALTUBE");
					m_pvt_int_LocalLamp = rst_RS.getInt("WC_ISLOCALLAMP");
					return 0;
				}
				return 2088;
			} catch (Exception ex) {
				log.warning(str_MatchQuery + ": " + ex);
				return 2000;
			} finally {
				DB.close(rst_RS, ps);
			}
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
}
