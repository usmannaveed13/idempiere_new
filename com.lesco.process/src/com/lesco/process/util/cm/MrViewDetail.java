package com.lesco.process.util.cm;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

/**
 * MR Control Panel "View Details" (AD_Process 1000126). Port of Compiere <code>org.compiere.apps.cm.CMStateManager</code> (E:\cm):
 * doIt branch 1000126 (line 255), pbl_bln_viewDetail (7211) = prv_bln_ViewDetail_KeyPunch_arc (6599) with MR_VD_TAB1 / MR_VD_TAB2 /
 * MR_MDI_VD_TAB4 / MR_VD_TAB3, pbl_str_showWindow (7218).
 * <ul>
 * <li>Load Factor Exemption document (doc type 135): Oracle FNC_VIEWDETAIL_LOADFACTOR(doc) fills MR_LF_TAB0/1/2, window "LOAD FACTOR ENTRY".</li>
 * <li>Other MR documents: new MR_VD_TAB1 id; header (billing month, batch, subdivision, type, record counts / totals of TBL_MRMASTER), button
 * row MR_VD_TAB3 (Finalize / Allow Edit only for status 3), meter rows of the document's current version into MR_VD_TAB2 (General, doc
 * type 4 / 105) or MR_MDI_VD_TAB4 (industrial), then the exceptions of TBL_MRERRORS; window "MR View Details".</li>
 * </ul>
 * Nothing of the MR / billing data is changed: only the view helper tables of the new id (one transaction). Billing cycles before 129 read
 * the _ARC tables (Compiere).
 * <p>
 * Intended differences: the load factor window is opened on the row the function created (Compiere passed no record id); "update
 * mr_vd_tab3 set isselected" is limited to the new id (Compiere updated every row of the table, also other users' views).
 */
public final class MrViewDetail {

	private static final CLogger log = CLogger.getCLogger(MrViewDetail.class);

	public static final String WINDOW_VIEW = "MR View Details";
	public static final String WINDOW_LOAD_FACTOR = "LOAD FACTOR ENTRY";

	/** result: window name + id of its first tab row */
	public static final class Target {
		public final String window;
		public final String firstTable;
		public final String keyColumn;
		public final int id;
		/** tables of tabs that have no row for this id (the meter tab of the other document type) */
		public final String[] emptyTables;

		Target(String window, String firstTable, String keyColumn, int id, String... emptyTables) {
			this.window = window;
			this.firstTable = firstTable;
			this.keyColumn = keyColumn;
			this.id = id;
			this.emptyTables = emptyTables;
		}
	}

	private MrViewDetail() {
	}

	/** @param filterId MR_CP_TAB1_ID; the first ticked MR_CP_TAB2 row is shown */
	public static Target prepare(int filterId) {
		List<Object> sel = DB.getSQLValueObjectsEx(null, "SELECT * FROM (SELECT t2.DOC_ID, d.DOC_DOCT_ID_REF, t2.BATCHNO, t2.SUBDIV, t2.TYPE "
				+ "FROM MR_CP_TAB2 t2 INNER JOIN TBL_DOC_INDEX d ON d.DOC_ID = t2.DOC_ID WHERE t2.ISSELECTED = 'Y' AND t2.MR_CP_TAB1_ID = ? "
				+ "ORDER BY t2.MR_CP_TAB2_ID) WHERE ROWNUM = 1", filterId);
		if (sel == null || sel.isEmpty())
			throw new AdempiereException("Error in viewing detail: no document is ticked.");
		int docId = toInt(sel.get(0));
		int doctId = toInt(sel.get(1));
		if (doctId == 135)
			return loadFactor(docId);
		return viewDetail(docId, toInt(sel.get(2)), toInt(sel.get(3)), sel.get(4) == null ? "" : sel.get(4).toString());
	}

	/** doc type 135: FNC_VIEWDETAIL_LOADFACTOR (auto-commit like Compiere) */
	private static Target loadFactor(int docId) {
		String ret;
		String trxName = Trx.createTrxName("MRVDLoadFactor");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			java.sql.CallableStatement cs = null;
			try {
				cs = trx.getConnection().prepareCall("{ ? = call FNC_VIEWDETAIL_LOADFACTOR(?) }");
				cs.registerOutParameter(1, java.sql.Types.VARCHAR);
				cs.setInt(2, docId);
				cs.execute();
				ret = cs.getString(1);
			} finally {
				DB.close(cs);
			}
			trx.commit(true);
		} catch (SQLException e) {
			trx.rollback();
			throw new AdempiereException("MR Load Factor View Detail Problem: " + e.getMessage(), e);
		} finally {
			trx.close();
		}
		if (!"1".equals(ret == null ? null : ret.trim()))
			throw new AdempiereException("MR Load Factor View Detail Problem\n" + ret);
		int id = DB.getSQLValueEx(null, "SELECT MAX(MR_LF_TAB0_ID) FROM MR_LF_TAB0 WHERE ACR_DOC_ID_REF = ?", docId);
		return new Target(WINDOW_LOAD_FACTOR, "MR_LF_TAB0", "MR_LF_TAB0_ID", id);
	}

	/** prv_bln_ViewDetail_KeyPunch_arc for the view tables */
	private static Target viewDetail(int docId, int batch, int subdiv, String docType) {
		List<Object> d = DB.getSQLValueObjectsEx(null, "SELECT doc_docs_id_ref, doc_doct_id_ref, doc_billcyc_id_ref, "
				+ "(SELECT TO_CHAR(billcyc_month,'Month yyyy') FROM tbl_md_billingcycles WHERE billcyc_id = doc_billcyc_id_ref) "
				+ "FROM tbl_doc_index WHERE doc_id = ?", docId);
		if (d == null || d.isEmpty() || d.get(3) == null)
			throw new AdempiereException("Error in viewing detail: document " + docId + " / its billing month not found.");
		int status = toInt(d.get(0)), doctId = toInt(d.get(1)), billcyc = toInt(d.get(2));
		String month = d.get(3).toString();
		String arc = billcyc < 129 ? "_arc" : "";
		List<Object> m = DB.getSQLValueObjectsEx(null, "SELECT NVL(UMRM_NOOFMRRECORDS,0), NVL(UMRM_MRRECORDSENTERED,0), NVL(UMRM_NOOFEXCEPTIONS,0), "
				+ "NVL(UMRM_TOTALUNITS,0), NVL(UMRM_TOTALMDI,0), NVL(UMRM_TOTALKVARH,0), NVL(UMRM_TOTALUNITS_EXP,0) FROM TBL_MRMASTER "
				+ "WHERE UMRM_DOC_ID_REF = ? AND UMRM_VERSION = (SELECT DOC_CURRENTVERSION FROM TBL_DOC_INDEX WHERE DOC_ID = ?)", docId, docId);
		if (m == null || m.isEmpty())
			throw new AdempiereException("Error in viewing detail: no MR master (TBL_MRMASTER) for document " + docId + ".");

		String trxName = Trx.createTrxName("MRViewDetail");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			int tab1 = DB.getSQLValueEx(trxName, "SELECT MR_VD_TAB1_ID.NEXTVAL FROM DUAL");
			// Compiere first deleted MR_VD_TAB2 / MR_MDI_VD_TAB4 / MR_VD_TAB3 rows of this id: a new sequence value has none, and without an
			// index on MR_VD_TAB1_ID those deletes were full scans of 4 GB + 2 GB - left out
			DB.executeUpdateEx("DELETE FROM MR_VD_TAB3 WHERE MR_VD_TAB1_ID = ?", new Object[] { tab1 }, trxName); // small table, kept
			String fa = status == 3 ? "Y" : "N";
			DB.executeUpdateEx("INSERT INTO MR_VD_TAB3 (MR_VD_TAB1_ID, SHOW_EXCEPTIONS_ONLY, FINALIZE_MR, ALLOW_EDIT, PRINT, MR_VD_TAB3_ID, ISACTIVE, CREATED, "
					+ "CREATEDBY, UPDATED, UPDATEDBY, AD_CLIENT_ID, AD_ORG_ID) VALUES (?, 'N', ?, ?, '', MR_VD_TAB3_ID.NEXTVAL, 'Y', sysdate, 0, sysdate, 0, 0, 0)",
					new Object[] { tab1, fa, fa }, trxName);
			DB.executeUpdateEx("INSERT INTO MR_VD_TAB1 (BILLING_CYCLE, BATCHNO, SUBDIV, TYPE, ISACTIVE, CREATED, CREATEDBY, UPDATED, UPDATEDBY, AD_CLIENT_ID, "
					+ "AD_ORG_ID, NO_OF_RECORDS, RECORDS_ENTERED, NO_OF_EXCEPTIONS, TOTAL_UNITS, TOTAL_UNITS_EXP, TOTAL_MDI, TOTAL_KVARH, DOC_ID, MR_VD_TAB1_ID, "
					+ "ACR_DOC_ID_REF) VALUES (?, ?, ?, ?, 'Y', sysdate, 0, sysdate, 0, 0, 0, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
					new Object[] { month, batch, subdiv, docType, toInt(m.get(0)), toInt(m.get(1)), toInt(m.get(2)), toInt(m.get(3)), toInt(m.get(6)),
							toInt(m.get(4)), toInt(m.get(5)), docId, tab1, docId },
					trxName);

			boolean general = doctId == 4 || doctId == 105;
			if (general)
				DB.executeUpdateEx(generalRows(tab1, docId, arc, billcyc), null, trxName);
			else
				DB.executeUpdateEx(industrialRows(tab1, docId, arc, billcyc), null, trxName);
			// Compiere: by the type NAME ("General" -> MR_VD_TAB2, else MR_MDI_VD_TAB4)
			boolean generalName = docType.trim().equalsIgnoreCase("General");
			markExceptions(trxName, tab1, docId, arc, generalName ? "MR_VD_TAB2" : "MR_MDI_VD_TAB4");
			DB.executeUpdateEx("UPDATE MR_VD_TAB3 SET ISSELECTED = ? WHERE MR_VD_TAB1_ID = ?", new Object[] { status == 3 ? "Y" : "N", tab1 }, trxName);
			trx.commit(true);
			log.info("MR View Details: doc " + docId + " (type " + doctId + ", status " + status + ") -> MR_VD_TAB1_ID " + tab1);
			// rows went to only one of the two meter tables: the other tab is opened empty without scanning its table
			return new Target(WINDOW_VIEW, "MR_VD_TAB1", "MR_VD_TAB1_ID", tab1, general ? "MR_MDI_VD_TAB4" : "MR_VD_TAB2");
		} catch (SQLException e) {
			trx.rollback();
			throw new AdempiereException("Error in viewing detail: " + e.getMessage(), e);
		} catch (RuntimeException e) {
			trx.rollback();
			throw e;
		} finally {
			trx.close();
		}
	}

	/**
	 * Compiere.jar (not in E: cm): { customer join, CUSTOMER_TYPE expression }. Current / later billing cycle: TBL_MD_CUSTOMERS, earlier ones the
	 * month-end copy TBL_ME_CUSTOMERS of that cycle.
	 */
	private static String[] customerJoin(int billcyc) {
		int current = DB.getSQLValueEx(null, "SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT = 1");
		boolean master = billcyc >= current;
		String amr = master ? "NVL(CUST_ISAMR,0)" : "NVL(MCUST_ISAMR,0)";
		return new String[] {
				master ? "INNER JOIN TBL_MD_CUSTOMERS ON CUST_ID = UMRD_CUST_ID_REF"
						: "INNER JOIN TBL_ME_CUSTOMERS ON MCUST_ID = UMRD_CUST_ID_REF AND MCUST_BILLCYC_ID_REF = " + billcyc,
				"CASE WHEN " + amr + " = 1 THEN 'AMI' WHEN " + amr + " = 2 THEN 'MDM' WHEN " + amr + " = 3 THEN 'Mute MDM' ELSE NULL END" };
	}

	/** General (doc type 4 / 105), view tables: the meter rows of the document's current version into MR_VD_TAB2 */
	private static String generalRows(int tab1, int docId, String arc, int billcyc) {
		String[] cust = customerJoin(billcyc);
		return "INSERT INTO MR_VD_TAB2 (MR_VD_TAB1_ID, ISOVERLOOKED, FEDER, TARIF, SANC_LOAD, CUSTOMER_ID, REF_NO, MF, METER_SEQ, METER_RANGE, "
				+ "PRE_METER_STATUS, PRE_METER_READING, CORRES_MONTH_UNITS, ISACTIVE, CREATED, CREATEDBY, UPDATED, UPDATEDBY, AD_CLIENT_ID, AD_ORG_ID, "
				+ "METER_STATUS, PRES_MR, UNITS_ADVANCED, UNITS_TOBE_BILLED, MR_VD_TAB2_ID, CUST_STATUS, REC_ID, CUST_ISWAPDAEMPLOYEE, PRV_MONTH_UNITS, "
				+ "LOCKTIMEREAD, CUSTOMER_TYPE) "
				+ "SELECT " + tab1 + ", CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END, LPAD(f_code,6,0), LPAD(trf_code,2,0), UMRD_LOAD, "
				+ "UMRD_CUST_ID_REF, (LPAD(DOCE_B_ID_REF,2,0) ||'-'|| ou_code ||'-'||LPAD(UMRD_CONSUMERNO,7,0)), UMRMD_MULTIPLYINGFACTOR, UMRMD_SETNO, "
				+ "UMRMD_METERRANGE, UMRMD_PREVOUSMETERSTATUS, UMRMD_PREVIOUSREADING, UMRMD_CORRESPONDINGMONTHUNITS, "
				+ "CASE WHEN UMRD_CUSTOMERSTATUS in(-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1 THEN 'N' ELSE 'Y' END, sysdate, 0, sysdate, 0, 0, 0, "
				+ "CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END, umrmd_presentreading, umrmd_unitsadvanced, "
				+ "UMRMD_UNITSTOBEBILLED, umrmd_id, UMRD_CUSTOMERSTATUS, MR_VD_TAB2_ID.NEXTVAL, 0, UMRMD_PREVIOUSMONTHUNITS, UMRMD_LOCKTIMEREAD, " + cust[1] + " "
				+ "FROM tbl_doc_index INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0 "
				+ "INNER JOIN tbl_md_operationunits ON ou_id = DOCE_ou_id_ref "
				+ "INNER JOIN tbl_mrdetail" + arc + " ON doc_id = umrd_doc_id_ref AND UMRD_VERSION = DOC_CURRENTVERSION " + cust[0] + " "
				+ "INNER JOIN tbl_mrmeterdetail" + arc + " ON umrd_id = umrmd_umrd_id_ref "
				+ "INNER JOIN tbl_md_tariffs ON trf_id = umrd_trf_id_ref INNER JOIN tbl_md_feeders ON UMRMD_F_ID_REF = f_id "
				+ "WHERE DOC_ID = " + docId + " AND NVL(UMRMD_METERSTATUS,0) IN (0,1,2,3,4,5,6,7,8,9)";
	}

	/**
	 * Industrial (doc types 5 / 6 / others), view tables: MR_MDI_VD_TAB4. Compiere quirks kept: REC_ID from sequence MR_VD_TAB2_ID,
	 * CUST_ISWAPDAEMPLOYEE = UMRMD_VOLTSPHASEWIRES.
	 */
	private static String industrialRows(int tab1, int docId, String arc, int billcyc) {
		String[] cust = customerJoin(billcyc);
		return "INSERT INTO MR_MDI_VD_TAB4 (MR_VD_TAB1_ID, ISOVERLOOKED, PREV_RESETNO, METER_CAT, RESETNO, FEEDER, TARIFF, SANC_LOAD, CUSTOMER_ID, "
				+ "REF_NO, MF, METER_SEQ, METER_RANGE, PRE_METER_STATUS, PRE_METER_READING, CORRES_MONTH_UNITS, ISACTIVE, CREATED, CREATEDBY, UPDATED, "
				+ "UPDATEDBY, AD_CLIENT_ID, AD_ORG_ID, METER_STATUS, PRES_MR, UNITS_ADVANCED, UNITS_TOBE_BILLED, MR_MDI_VD_TAB4_ID, CUST_STATUS, REC_ID, "
				+ "CUST_ISWAPDAEMPLOYEE, PRV_MONTH_UNITS, CUSTOMER_TYPE) "
				+ "SELECT " + tab1 + ", CASE WHEN UMRMD_ISOVERLOOKED = 1 THEN 'Y' ELSE 'N' END, NVL(UMRMD_PREVIOUS_RESETNO,0), "
				+ "CASE WHEN umrmd_metercategory = 3 THEN 0 ELSE umrmd_metercategory END, UMRMD_RESETNO, LPAD(f_code,6,0), LPAD(trf_code,2,0), UMRD_LOAD, "
				+ "UMRD_CUST_ID_REF, (LPAD(DOCE_B_ID_REF,2,0) ||'-'|| ou_code ||'-'||LPAD(UMRD_CONSUMERNO,7,0)), UMRMD_MULTIPLYINGFACTOR, UMRMD_SETNO, "
				+ "UMRMD_METERRANGE, UMRMD_PREVOUSMETERSTATUS, UMRMD_PREVIOUSREADING, UMRMD_CORRESPONDINGMONTHUNITS, "
				+ "CASE WHEN UMRD_CUSTOMERSTATUS in (-3,-2,2) OR NVL(UMRMD_RECORD_LOCKED,0) = 1 THEN 'N' ELSE 'Y' END, sysdate, 0, sysdate, 0, 0, 0, "
				+ "CASE WHEN umrmd_meterstatus = 0 THEN '' ELSE to_char(umrmd_meterstatus) END, umrmd_presentreading, umrmd_unitsadvanced, "
				+ "UMRMD_UNITSTOBEBILLED, umrmd_id, UMRD_CUSTOMERSTATUS, MR_VD_TAB2_ID.NEXTVAL, UMRMD_VOLTSPHASEWIRES, UMRMD_PREVIOUSMONTHUNITS, " + cust[1] + " "
				+ "FROM tbl_doc_index INNER JOIN TBL_DOC_ENTITIES ON DOCE_DOC_ID_REF = DOC_ID AND DOCE_CUST_ID_REF = 0 "
				+ "INNER JOIN tbl_md_operationunits ON ou_id = DOCE_ou_id_ref "
				+ "INNER JOIN tbl_mrdetail" + arc + " ON doc_id = umrd_doc_id_ref AND UMRD_VERSION = DOC_CURRENTVERSION " + cust[0] + " "
				+ "INNER JOIN tbl_mrmeterdetail" + arc + " ON umrd_id = umrmd_umrd_id_ref "
				+ "INNER JOIN tbl_md_tariffs ON trf_id = umrd_trf_id_ref INNER JOIN tbl_md_feeders ON UMRMD_F_ID_REF = f_id "
				+ "WHERE DOC_ID = " + docId + " AND NVL(UMRMD_METERSTATUS,0) IN (0,1,2,3,4,5,6,7,8,9)";
	}

	/** error codes / descriptions of each meter row (TBL_MRERRORS) into EXCEPTIONS / ERR_DISC */
	private static void markExceptions(String trxName, int tab1, int docId, String arc, String table) throws SQLException {
		String sql = "SELECT umrmd_id, TO_STRING(CAST(COLLECT(UMRE_ERR_ID_REF) AS number_7_2_ntt)) AS Errors, "
				+ "TO_VSTRING(CAST(COLLECT(UMRE_ERR_DISCRIPTION) AS varchar2_ntt)) AS ERR_DESC FROM tbl_mrdetail" + arc + " "
				+ "INNER JOIN tbl_doc_index ON doc_id = umrd_doc_id_ref AND umrd_version = doc_currentversion "
				+ "INNER JOIN tbl_mrmeterdetail" + arc + " ON UMRMD_UMRD_ID_REF = umrd_id "
				+ "INNER JOIN tbl_mrerrors" + arc + " ON UMRE_UMRMD_ID_REF = umrmd_id WHERE doc_id = ? GROUP BY umrmd_id";
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(sql, trxName);
			ps.setInt(1, docId);
			rs = ps.executeQuery();
			while (rs.next()) {
				DB.executeUpdateEx("UPDATE " + table + " SET EXCEPTIONS = ?, ERR_DISC = ? WHERE " + table + "_ID = ? AND MR_VD_TAB1_ID = ?",
						new Object[] { rs.getString(2), rs.getString(3), rs.getLong(1), tab1 }, trxName);
			}
		} finally {
			DB.close(rs, ps);
		}
	}

	static int toInt(Object o) {
		if (o instanceof Number)
			return ((Number) o).intValue();
		try {
			return o == null ? 0 : Integer.parseInt(o.toString().trim());
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	/** pbl_str_showWindow: AD_Window_ID of a window name, 0 when not found */
	public static int windowId(String name) {
		return Math.max(0, DB.getSQLValueEx(null, "SELECT AD_Window_ID FROM AD_Window WHERE Name = ?", name));
	}

	static void logWarn(String msg, Exception e) {
		log.log(Level.WARNING, msg, e);
	}
}
