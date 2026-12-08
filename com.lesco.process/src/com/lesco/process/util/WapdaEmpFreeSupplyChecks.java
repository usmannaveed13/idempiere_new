package com.lesco.process.util;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.logging.Level;

import org.compiere.util.CLogger;
import org.compiere.util.DB;

/**
 * Port of the check part of Compiere <code>org.compiere.cs.pbl_cls_WapdaEmployeeFreeSupply</code> (E:\cs\pbl_cls_WapdaEmployeeFreeSupply.java):
 * constructor with PPO no. and custID0 (line 127), the prt_int_*Checks (156-718), pbl_int_perfromChecks (719), pbl_str_getWECode (767) and
 * pbl_int_getFreeUnits (816). Method names are kept. The adjustment part (obj_arr_performWEAdjustment, Compiere's compiled billing engine) is
 * NOT ported: it is only used by the hidden "Calculate Adjustment" button (AD_Process 1000520).
 * <p>
 * Dates are "yyyy-MM-dd" strings ("" when empty), as Compiere's pbl_str_getData gave them. SQL reads behave like Compiere's
 * pbl_cls_Document.pbl_bln_executeQuery (read from Compiere.jar bytecode): no row = "", NULL number = "0", NULL text = null.
 */
public class WapdaEmpFreeSupplyChecks {

	private static final CLogger log = CLogger.getCLogger(WapdaEmpFreeSupplyChecks.class);

	private int m_int_actUnits = 0, m_int_Grade = 0, m_int_EPFno = 0, m_int_balanceUnit = 0, m_int_changeType = 1;
	private int m_int_FreeUnit = 0, m_int_uAdjusted = 0, m_int_empCode = 0, m_int_custID = 0, m_int_custID0 = 0;
	private String m_str_PPOno = "", m_str_name = "";
	private String[] m_str_arr_RefNo;
	private String m_str_dJ = "", m_str_dR = "", m_str_EffDate = "";
	private final SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd");
	private boolean m_isRetired = false;
	/** customer id after prt_int_ChangeOfWEChecks (the new customer for a Change) */
	int m_int_CustID = 0;
	/** set by the queue Approve (step 2); not used by the checks that are live in Compiere */
	public boolean isApproving = false;

	/** Compiere constructor (line 127) used by submitWEFS / approveWEFS */
	public WapdaEmpFreeSupplyChecks(int p_int_actUnits, int p_int_Grade, int p_int_empCode, int p_int_EPFno, String p_str_PPOno,
			int p_int_FreeUnit, int p_int_uAdjusted, String p_str_name, String p_str_dJ, int p_int_balanceUnit, boolean p_isRetired,
			String p_str_dR, String p_str_EffDate, int p_int_custID, String[] p_str_arr_RefNo, int p_int_changeType, int p_int_custID0) {
		m_int_actUnits = p_int_actUnits;
		m_int_Grade = p_int_Grade;
		m_int_empCode = p_int_empCode;
		m_int_EPFno = p_int_EPFno;
		m_str_PPOno = p_str_PPOno == null ? "" : p_str_PPOno;
		m_int_FreeUnit = p_int_FreeUnit;
		m_int_uAdjusted = p_int_uAdjusted;
		m_str_name = p_str_name;
		m_int_balanceUnit = p_int_balanceUnit;
		m_str_dJ = p_str_dJ == null ? "" : p_str_dJ;
		m_str_EffDate = p_str_EffDate == null ? "" : p_str_EffDate;
		m_isRetired = p_isRetired;
		m_str_dR = p_str_dR;
		m_int_custID = p_int_custID;
		m_str_arr_RefNo = p_str_arr_RefNo;
		m_int_changeType = p_int_changeType;
		m_int_custID0 = p_int_custID0;
	}

	/** Compiere's no-argument constructor (callout pbl_str_WEFSFreeUnits) */
	public WapdaEmpFreeSupplyChecks() {
	}

	// ------------------------------------------------------------------ checks (Compiere order and codes)

	private int prt_int_unitsChecks() {
		return 0; // Compiere: both checks commented out
	}

	private int prt_int_GradeChecks() {
		if (m_int_Grade == 0)
			return 5019;
		return 0;
	}

	private int prt_int_empCodeChecks() {
		return 0;
	}

	/**
	 * if First Digit is 0,1,9 than no further check required; if First digit is 2 than next two digits and the last 4 digits are checked
	 * (CP-93, Page 12). Plus the uniqueness checks of the EPF no. against TBL_MD_WAPDAEMPLOYEE / TBL_EPF.
	 */
	private int prt_int_EPFChecks() {
		int counter = 0;
		String int_ppo = m_str_PPOno.equals("") ? "0" : m_str_PPOno;

		if (m_int_EPFno > 0 && !(int_ppo.trim().equals("0")))
			return 5530;

		if (m_int_EPFno > 0) {
			// Compiere quirk kept: the EPF no. is compared with WE_PPONO
			counter = Integer.parseInt(first("SELECT COUNT(*) FROM TBL_MD_CUSTOMERS INNER JOIN TBL_MD_WAPDAEMPLOYEE ON CUST_ID = WE_CUST_ID_REF "
					+ "WHERE CUST_ISWAPDAEMPLOYEE = 1 AND WE_PPONO = ?", String.valueOf(m_int_EPFno)));
			if (m_int_changeType == 1 && counter > 0)
				return 5062;
		}

		if (m_int_empCode == 2 || m_int_empCode == 5 || m_int_empCode == 6 || m_int_empCode == 7)
			return 0;
		if (m_int_empCode == 3 || m_int_empCode == 4) {
			if (m_int_EPFno == 0 && (int_ppo.trim().equals("0")))
				return 5555;
		}

		if (m_int_EPFno > 0) {
			String str_value = first("SELECT we_cust_id_ref FROM tbl_md_wapdaemployee INNER JOIN tbl_md_customers ON cust_id = we_cust_id_ref "
					+ "AND cust_isWapdaEmployee = 1 WHERE WE_EPFNO = ?", m_int_EPFno);

			String str_epf = "0", str_ConsumerNo = "0", str_Batch = "0", str_OU = "0";
			String str_epf_number = "" + m_int_EPFno;
			if (str_epf_number.length() == 0)
				return 5084;
			// EPF# check (Ahmad Sheeraz): left pad to 7 digits
			while (str_epf_number.length() < 7)
				str_epf_number = "0" + str_epf_number;
			String epf_start_code = str_epf_number.charAt(0) + "";

			if (!epf_start_code.equals("2") && !epf_start_code.equals("9") && !epf_start_code.equals("1")) {
				String sql = "SELECT lpad(EPF_EPFNO,7,0),EPF_CONSUMERNO,EPF_BATCH,EPF_SUBDIV FROM tbl_epf WHERE EPF_EPFNO = ?";
				str_epf = firstCol(sql, 1, m_int_EPFno);
				str_ConsumerNo = firstCol(sql, 2, m_int_EPFno);
				str_Batch = firstCol(sql, 3, m_int_EPFno);
				str_OU = firstCol(sql, 4, m_int_EPFno);
				str_epf_number = "" + str_epf;
				if (str_epf_number.length() == 1)
					return 5084;
				else if ("0".equals(str_epf))
					return 5084;
			}

			// WEFS (Add/Change) must be on Active Customers (customer status 1)
			int cstatus = Integer.parseInt(first("SELECT cust_status FROM TBL_MD_CUSTOMERS WHERE CUST_ID = ?", m_int_custID));
			if (cstatus != 1)
				return 5094;

			if (m_int_changeType == 1) {
				counter = Integer.parseInt(first("SELECT COUNT(*) FROM TBL_MD_CUSTOMERS INNER JOIN TBL_MD_WAPDAEMPLOYEE ON CUST_ID = WE_CUST_ID_REF "
						+ "WHERE CUST_ISWAPDAEMPLOYEE = 1 AND WE_EPFNO = ?", m_int_EPFno));
				if (counter > 0)
					return 5062;
				if (!epf_start_code.equals("2") && !epf_start_code.equals("9") && !epf_start_code.equals("1")) {
					if ("".equals(str_epf))
						return 5084;
					else if (!"0".equals(str_ConsumerNo) && !"0".equals(str_OU) && !"0".equals(str_Batch))
						return 5062;
				}
			} else if (m_int_changeType == 2) {
				counter = Integer.parseInt(first("SELECT COUNT(*) FROM TBL_MD_CUSTOMERS INNER JOIN TBL_MD_WAPDAEMPLOYEE ON CUST_ID = WE_CUST_ID_REF "
						+ "WHERE CUST_ISWAPDAEMPLOYEE = 1 AND WE_EPFNO = ? AND WE_CUST_ID_REF <> ?", m_int_EPFno, m_int_custID0));
				if (counter > 0)
					return 5062;
				if ("".equals(str_value))
					return 5047;
			}
		} else if (!(m_int_empCode == 3 || m_int_empCode == 4)) {
			return 5081;
		}

		String str_EPFnoAct = "" + m_int_EPFno, str_EPFno;
		while (str_EPFnoAct.length() < 7)
			str_EPFnoAct = "0" + str_EPFnoAct;
		str_EPFno = str_EPFnoAct.substring(0, 1);
		if (str_EPFno.equals("0") || str_EPFno.equals("1") || str_EPFno.equals("9"))
			return 0;
		if (!str_EPFno.equals("2"))
			return 5047;
		if (str_EPFnoAct.length() < 4)
			return 5047;
		// digits 2-3 (company): Compiere's "> 13" check was removed 2020-10-21
		str_EPFno = str_EPFnoAct.substring(3);
		int EPFno = Integer.parseInt(str_EPFno);
		if (EPFno <= 0)
			return 5047;
		return 0;
	}

	/** Free Units must be greater than 0 */
	private int prt_int_fUnitsChecks() {
		if (m_int_FreeUnit <= 0)
			return 5025;
		return 0;
	}

	/** Name can not be empty */
	private int prt_int_nameChecks() {
		if (m_str_name != null && m_str_name.trim().equals(""))
			return 5026;
		return 0;
	}

	/** Date of Joining can not be greater than current date */
	private int prt_int_dateJoiningChecks() {
		if (m_str_dJ.trim().equals(""))
			return 5046;
		java.util.Date d = new java.util.Date();
		try {
			java.util.Date dj = df.parse(m_str_dJ, new ParsePosition(0));
			if (d.compareTo(dj) < 0)
				return 5055;
		} catch (Exception e) {
			return 5046;
		}
		return 0;
	}

	/** Effective Date can not be less than Date of Joining */
	private int prt_int_dateEffectiveChecks() {
		if (m_str_EffDate.trim().equals(""))
			return 5057;
		try {
			Calendar de = new GregorianCalendar();
			de.setTime(df.parse(m_str_EffDate, new ParsePosition(0)));
			Calendar dj = new GregorianCalendar();
			dj.setTime(df.parse(m_str_dJ, new ParsePosition(0)));
			if (dj.getTime().compareTo(de.getTime()) > 0)
				return 5058;
		} catch (Exception e) {
			return 5057;
		}
		return 0;
	}

	/** effective year check (Rehan Iqbal): effective date not before 1 July of the current billing year */
	private int prt_int_EfectiveYearChecks() {
		try {
			Calendar de = new GregorianCalendar();
			de.setTime(df.parse(m_str_EffDate, new ParsePosition(0)));
			Calendar curDate = new GregorianCalendar();
			java.sql.Timestamp month = DB.getSQLValueTSEx(null, "SELECT BILLCYC_MONTH FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1");
			if (month != null)
				curDate.setTime(month);
			curDate.set(Calendar.DATE, 1);
			if (curDate.get(Calendar.MONTH) < Calendar.JULY)
				curDate.set(Calendar.YEAR, curDate.get(Calendar.YEAR) - 1);
			curDate.set(Calendar.MONTH, Calendar.JULY);
			if (curDate.getTime().compareTo(de.getTime()) > 0)
				return 5063;
		} catch (Exception e) {
			return 5057;
		}
		return 0;
	}

	/** Date of Retirement must be greater than Date of Joining (only for Activation/Add) */
	private int prt_int_dateRetirementChecks() {
		if (m_int_changeType != 1)
			return 0;
		if ((m_str_dR != null && m_str_dR.length() > 1) || m_int_changeType == 1 || m_isRetired) {
			if (m_str_dR == null || m_str_dR.trim().equals(""))
				return 5045;
			try {
				java.util.Date dr = df.parse(m_str_dR, new ParsePosition(0));
				java.util.Date dj = df.parse(m_str_dJ, new ParsePosition(0));
				if (dj.compareTo(dr) >= 0)
					return 5056;
			} catch (Exception e) {
				return 5045;
			}
		}
		return 0;
	}

	/** PPO no. uniqueness (AQ 2015) and PPO required for retired / widows */
	private int prt_int_ppoRetiredCheck() {
		String str_cust_id;
		if (m_str_PPOno.length() > 1) {
			// Compiere quirk kept: the PPO no. is compared with WE_EPFNO
			str_cust_id = first("SELECT NVL(we_cust_id_ref,0) FROM TBL_MD_WAPDAEMPLOYEE WHERE TO_CHAR(WE_EPFNO) LIKE ?", m_str_PPOno);
			if (m_int_changeType == 1 && str_cust_id != null && str_cust_id.trim().length() > 0)
				return 5098;
		}
		if (!(m_int_empCode == 2 || m_int_empCode == 5 || m_int_empCode == 6 || m_int_empCode == 7))
			return 0;
		if (m_str_PPOno.trim().equals(""))
			return 5095;
		str_cust_id = first("SELECT NVL(we_cust_id_ref,0) FROM TBL_MD_WAPDAEMPLOYEE WHERE WE_PPONO = ?", m_str_PPOno);
		if (m_int_changeType == 1 && str_cust_id != null && str_cust_id.trim().length() > 0)
			return 5098;
		if (m_int_changeType == 2 && (str_cust_id == null || !str_cust_id.trim().equals("" + m_int_custID0)))
			return 5099;
		return 0;
	}

	/** Balance units must be less than annual free units */
	private int prt_int_balanceUnitsChecks() {
		if (m_int_balanceUnit > (m_int_FreeUnit * 12))
			return 5044;
		return 0;
	}

	/** Change (type 2): new customer id and reference no. must match; new customer not already a WAPDA employee, domestic, not locked */
	private int prt_int_ChangeOfWEChecks() {
		if (m_int_changeType == 2) {
			if ((m_str_arr_RefNo == null || m_str_arr_RefNo.length < 3) && m_int_custID == 0)
				return 5064;
			if (m_str_arr_RefNo != null) {
				try {
					int refCust = custOfRef(m_str_arr_RefNo);
					if (refCust < 0)
						return 5064;
					if (m_int_custID != 0 && m_int_custID != refCust)
						return 5064;
					m_int_custID = refCust;
				} catch (Exception e) {
					log.log(Level.WARNING, "ChangeOfWEChecks reference", e); // Compiere: printStackTrace, continue
				}
				try {
					int isWe = DB.getSQLValueEx(null, "SELECT NVL(CUST_ISWAPDAEMPLOYEE,0) FROM tbl_md_customers WHERE cust_id = ?", m_int_custID);
					if (isWe > 0 && m_int_custID != m_int_custID0)
						return 5082;
					java.util.List<Object> r = DB.getSQLValueObjectsEx(null, "SELECT trf_code,ca_LockedAge,scc_code,CUST_ELECTRICITYDUTY FROM tbl_md_customers "
							+ "INNER JOIN TBL_MD_STANDARDCLASSCODES ON scc_id = cust_scc_id_ref AND cust_id = ? INNER JOIN tbl_md_tariffs ON cust_trf_id_ref = trf_id "
							+ "INNER JOIN tbl_md_customeraccount ON cust_id = ca_cust_id_ref", m_int_custID);
					if (r != null && r.size() >= 4) {
						int trf_Code = WapdaEmpFreeSupply.toInt(r.get(0)), int_LockAge = WapdaEmpFreeSupply.toInt(r.get(1)),
								int_scc_code = WapdaEmpFreeSupply.toInt(r.get(2)), int_ed_code = WapdaEmpFreeSupply.toInt(r.get(3));
						// Compiere: here "ed != 1" (the panel button uses "ed == 1")
						if (!((trf_Code == 1 || trf_Code == 3) && (int_scc_code == 101 || int_scc_code == 0)) && int_ed_code != 1)
							return 5052;
						if (int_LockAge > 0 && int_LockAge < 900)
							return 5053;
					}
				} catch (Exception e) {
					log.log(Level.WARNING, "ChangeOfWEChecks customer", e); // Compiere: printStackTrace, continue
				}
			}
		}
		m_int_CustID = m_int_custID;
		return 0;
	}

	/** customer of "batch-ou-consumer" ids, -1 when not found (a non-numeric part = not found) */
	private static int custOfRef(String[] ref) {
		int b, ou, cno;
		try {
			b = Integer.parseInt(ref[0].trim());
			ou = Integer.parseInt(ref[1].trim());
			cno = Integer.parseInt(ref[2].trim());
		} catch (RuntimeException e) {
			return -1;
		}
		int cust = DB.getSQLValueEx(null, "SELECT cust_id FROM tbl_md_customers WHERE CUST_B_ID_REF = ? AND CUST_OU_ID_REF = ? AND CUST_CONSUMERNO = ?",
				b, ou, cno);
		return cust;
	}

	/** all checks in Compiere's order; result: the error codes found, 0 for the rest (15 places) */
	public int[] pbl_int_perfromChecks() {
		int[] errors = new int[15];
		int error, i = 0;
		if ((error = prt_int_unitsChecks()) != 0)
			errors[i++] = error;
		if ((error = prt_int_GradeChecks()) != 0)
			errors[i++] = error;
		if ((error = prt_int_empCodeChecks()) != 0)
			errors[i++] = error;
		if ((error = prt_int_EPFChecks()) != 0)
			errors[i++] = error;
		if ((error = prt_int_fUnitsChecks()) != 0)
			errors[i++] = error;
		if ((error = prt_int_nameChecks()) != 0)
			errors[i++] = error;
		if ((error = prt_int_dateJoiningChecks()) != 0)
			errors[i++] = error;
		if ((error = prt_int_dateRetirementChecks()) != 0)
			errors[i++] = error;
		if ((error = prt_int_ppoRetiredCheck()) != 0)
			errors[i++] = error;
		if ((error = prt_int_balanceUnitsChecks()) != 0)
			errors[i++] = error;
		if ((error = prt_int_dateEffectiveChecks()) != 0)
			errors[i++] = error;
		if ((error = prt_int_EfectiveYearChecks()) != 0)
			errors[i++] = error;
		if ((error = prt_int_ChangeOfWEChecks()) != 0)
			errors[i++] = error;
		if (log.isLoggable(Level.FINE))
			log.fine("WEFS checks: " + i + " error(s), first " + errors[0]);
		return errors;
	}

	/** WE code from employee code and grade (BPS) */
	public String pbl_str_getWECode() {
		if (m_int_empCode == 1 || m_int_empCode == 7) {
			if (m_int_Grade < 5)
				return "A";
			if (m_int_Grade >= 5 && m_int_Grade < 17)
				return "B";
			if (m_int_Grade == 17)
				return "C";
			if (m_int_Grade == 18)
				return "D";
			if (m_int_Grade == 19)
				return "E";
			if (m_int_Grade == 20)
				return "F";
			if (m_int_Grade > 20 && m_int_Grade <= 22)
				return "G";
			if (m_int_Grade > 22)
				return "H";
		} else {
			if (m_int_Grade < 5)
				return "1";
			if (m_int_Grade >= 5 && m_int_Grade < 11)
				return "2";
			if (m_int_Grade >= 11 && m_int_Grade < 16)
				return "3";
			if (m_int_Grade == 16)
				return "4";
			if (m_int_Grade == 17)
				return "5";
			if (m_int_Grade == 18)
				return "6";
			if (m_int_Grade == 19)
				return "7";
			if (m_int_Grade == 20)
				return "8";
			if (m_int_Grade > 20)
				return "9";
		}
		return "0";
	}

	/** WE monthly free units of grade and employee code (table WEFREEUNITSTRUCTURE), 0 when not found */
	public int pbl_int_getFreeUnits(int p_int_grade, int p_int_wESpCode) {
		try {
			int v = DB.getSQLValueEx(null, "SELECT FreeUnits FROM wefreeunitstructure WHERE P1 = ? AND Grade = ?", p_int_wESpCode, p_int_grade);
			return Math.max(v, 0);
		} catch (Exception e) {
			log.log(Level.WARNING, "getFreeUnits", e);
			return 0;
		}
	}

	public int getCustID() {
		return m_int_CustID;
	}

	// ------------------------------------------------------------------ Compiere pbl_bln_executeQuery

	/** column 1 of the first row, see {@link #firstCol(String, int, Object...)} */
	static String first(String sql, Object... params) {
		return firstCol(sql, 1, params);
	}

	/**
	 * pbl_cls_Document.pbl_bln_executeQuery(column): first row, the column as text. No row = "", NULL number = "0" (getInt), NULL text = null.
	 * A database error is thrown (Compiere printed it and went on with "").
	 */
	static String firstCol(String sql, int column, Object... params) {
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(sql, null);
			for (int i = 0; i < params.length; i++)
				ps.setObject(i + 1, params[i]);
			rs = ps.executeQuery();
			if (!rs.next())
				return "";
			ResultSetMetaData md = rs.getMetaData();
			int type = md.getColumnType(column);
			if (type == Types.INTEGER || type == Types.NUMERIC || type == Types.DECIMAL) {
				double d = rs.getDouble(column);
				int n = rs.getInt(column);
				return d > n ? Double.toString(d) : Integer.toString(n);
			}
			if (type == Types.DATE || type == Types.TIMESTAMP) {
				java.sql.Date dt = rs.getDate(column);
				return dt == null ? "" : dt.toString();
			}
			return rs.getString(column);
		} catch (SQLException e) {
			throw new IllegalStateException(e.getMessage(), e);
		} finally {
			DB.close(rs, ps);
		}
	}
}
