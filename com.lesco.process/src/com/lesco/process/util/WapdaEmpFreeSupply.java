package com.lesco.process.util;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.util.List;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;

/**
 * WAPDA Employee Free Supply (WEFS), Customer Services Panel button "WE Free Supply" (AD_Process 1000358) and window 1000422 "WE Free Supply".
 * Port of Compiere (E:\cs):
 * <ul>
 * <li><code>pbl_cls_CSPanelFilterButton</code>: RunProcess branch pid == 1000358 (line 492), prt_bln_isDocInProcess_update (1078),
 * prt_bln_setDoc WEFS part (1221), prt_bln_PrepareWEFSDoc (2251), prt_bln_PrepareUser, prt_bln_WEFSHistory (3078)</li>
 * <li><code>pbl_cls_CSPanelFilterButton_DataEntry</code>: prt_bln_updateDoc WEFS part (1276, the newer text with COMPNY_CODE)</li>
 * </ul>
 * CS_CUSTOMERDETAIL and CS_METERINFO are filled by the caller (same code as Bill Instalment). Intended differences from Compiere:
 * <ul>
 * <li>SQL errors while preparing are not swallowed; the caller removes everything written for the new id and shows the error.</li>
 * <li>View / edit: COMPNY_CODE of a document without company is set to NULL (Compiere built "COMPNY_CODE = ," and the update failed, so the
 * form stayed empty). prv_bln_showCompDetail is not ported: its tab "NEWComponent" is inactive in the AD.</li>
 * <li>History: name and department name are cut to the column length (Compiere: the insert failed silently for long names).</li>
 * <li>A missing locked age / tariff value counts as 0 (Compiere: a parse error closed the button without a message).</li>
 * </ul>
 */
public final class WapdaEmpFreeSupply {

	private static final CLogger log = CLogger.getCLogger(WapdaEmpFreeSupply.class);

	/** Customer Services Panel button "WE Free Supply" */
	public static final int PROCESS_ID = 1000358;
	/** AD window "WE Free Supply" */
	public static final int AD_WINDOW_ID = 1000422;
	/** TBL_DOC_TYPES.DOCT_NAME (DOCT_ID 25) */
	public static final String DOC_TYPE = "WAPDA Employee Free Supply";

	public static final String T_WEFS = "CS_WAPDAEMPFREESUPPLY";
	public static final String T_WEFS_BUTTON = "CS_WEFS_BUTTON";
	public static final String T_WEFS_WED = "CS_WEFS_WED";

	private static final String[] HELPER_TABLES = { BillInstalment.T_CUSTOMERDETAIL, BillInstalment.T_METERINFO, T_WEFS,
			BillInstalment.T_DDE_USER, T_WEFS_BUTTON, T_WEFS_WED };

	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";

	private WapdaEmpFreeSupply() {
	}

	/** CS_QUEUE / CS_FQUEUE.UPDATETYPE of a WEFS document */
	public static boolean isWefs(String type) {
		return type != null && DOC_TYPE.equalsIgnoreCase(type.trim());
	}

	// ------------------------------------------------------------------ pre-checks

	/**
	 * Compiere branch pid == 1000358: tariff must be domestic when electricity duty is 1 (5052), premises not locked (5053), then "form is in
	 * process" (prt_bln_isDocInProcess_update).
	 * @throws AdempiereException with the text to show when the window must not be opened
	 */
	public static void checkEligibility(int custId) {
		List<Object> r = DB.getSQLValueObjectsEx(null, "SELECT trf_code,ca_LockedAge,scc_code,CUST_ELECTRICITYDUTY FROM tbl_md_customers "
				+ "INNER JOIN TBL_MD_STANDARDCLASSCODES ON scc_id = cust_scc_id_ref AND cust_id = ? INNER JOIN tbl_md_tariffs ON cust_trf_id_ref = trf_id "
				+ "INNER JOIN tbl_md_customeraccount ON cust_id = ca_cust_id_ref", custId);
		if (r != null && r.size() >= 4) {
			int trfCode = toInt(r.get(0)), lockAge = toInt(r.get(1)), sccCode = toInt(r.get(2)), edCode = toInt(r.get(3));
			if (!((trfCode == 1 || trfCode == 3) && (sccCode == 101 || sccCode == 0)) && edCode == 1)
				throw new AdempiereException("Error Code(5052): For WAPDA Employee customer's Tariff must be domestic.");
			if (lockAge > 0 && lockAge < 900)
				throw new AdempiereException("Error Code(5053): Premises is locked.");
		}
		if (isDocInProcess(custId, false, null))
			throw new AdempiereException(DOC_TYPE + " form for Customer ID " + custId + " is in Process"); // prt_vid_ErrorMsg
	}

	/**
	 * prt_bln_isDocInProcess (Submit, current version only) / prt_bln_isDocInProcess_update (panel button, any version), WEFS branch: a WEFS
	 * document of the customer (UWEFS_CUST_ID_REF) in the current cycle is Submitted / Editing Allowed.
	 */
	public static boolean isDocInProcess(int custId, boolean currentVersionOnly, String trxName) {
		String sql = "SELECT NVL(MAX(doc_id),0) FROM tbl_doc_index INNER JOIN TBL_WEFREESUPPLY ON doc_id = UWEFS_DOC_ID_REF"
				+ (currentVersionOnly ? " AND doc_currentversion = UWEFS_version" : "")
				+ " INNER JOIN tbl_doc_types ON doc_doct_id_ref = doct_id INNER JOIN tbl_doc_status ON doc_docs_id_ref = docs_id"
				+ " WHERE UWEFS_CUST_ID_REF = ? AND doct_name = ? AND DOC_BILLCYC_ID_REF = " + CURRENT_CYCLE
				+ " AND docs_name IN ('Submitted','Editing Allowed')";
		try {
			return DB.getSQLValueEx(trxName, sql, custId, DOC_TYPE) > 0;
		} catch (Exception e) {
			log.log(Level.WARNING, "isDocInProcess " + custId, e); // Compiere: printStackTrace, "not in process"
			return false;
		}
	}

	// ------------------------------------------------------------------ id guard / cleanup

	/** stop when rows with this CS_PANELFILTER_ID already exist (sequence behind the data). Call BEFORE writing anything. */
	public static void assertIdFree(int newRec) {
		for (String table : HELPER_TABLES) {
			int n = DB.getSQLValue(null, "SELECT COUNT(*) FROM " + table + " WHERE CS_PANELFILTER_ID=?", newRec);
			if (n > 0)
				throw new AdempiereException("The generated panel id " + newRec + " already exists in " + table + " (Oracle sequence "
						+ CsSequence.SEQ_CUSTOMERDETAIL + " is behind the data). Nothing was changed. Please ask the administrator to advance the sequence.");
		}
	}

	/** remove everything written for newRec after a failed preparation */
	public static void cleanup(int newRec) {
		for (String table : HELPER_TABLES) {
			try {
				DB.executeUpdateEx("DELETE FROM " + table + " WHERE CS_PANELFILTER_ID=?", new Object[] { newRec }, null);
			} catch (Exception e) {
				log.log(Level.WARNING, "cleanup " + table + " " + newRec, e);
			}
		}
	}

	// ------------------------------------------------------------------ prepare

	/** prt_bln_setDoc for WEFS with doc id 0 / status "": prt_bln_PrepareWEFSDoc (+ PrepareUser) and prt_bln_WEFSHistory */
	public static void prepare(int newRec, int custId) {
		prepareEntry(newRec, custId, "", 0);
		prepareHistory(newRec, custId);
	}

	/** Queue / Finalized View Detail (isvd=1): status of the row, values of the document's latest version */
	public static void prepareViewDetail(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status == null ? "" : status, 1);
		prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/** Queue Edit Transaction (isvd=0; status 'Editing Allowed' gives button status 0 = Submit enabled) */
	public static void prepareEdit(int newRec, int custId, int docId, String status) {
		prepareEntry(newRec, custId, status == null ? "" : status, 0);
		prepareHistory(newRec, custId);
		applyDocument(newRec, docId);
	}

	/** Compiere: Submitted = 1, Approved / Rejected = 2, otherwise 0 */
	static int buttonStatus(String status) {
		if ("Submitted".equalsIgnoreCase(status))
			return 1;
		if ("Approved".equalsIgnoreCase(status) || "Rejected".equalsIgnoreCase(status))
			return 2;
		return 0;
	}

	/**
	 * prt_bln_PrepareWEFSDoc (panel text: DEPTCODE NULL "instead of 1 2019-03-05") + prt_bln_PrepareUser. Ref. no. of the customer, monthly
	 * free units of grade 1 / code 0, update type 1, ISRETIRED 'N', effective date today.
	 */
	private static void prepareEntry(int newRec, int custId, String status, int isvd) {
		String refNo = DB.getSQLValueStringEx(null, "SELECT cust_B_ID_Ref||'-'||cust_ou_id_ref||'-'||cust_consumerNo FROM tbl_md_customers "
				+ "WHERE cust_id = ?", custId);

		DB.executeUpdateEx("DELETE FROM CS_WapdaEmpFreeSupply WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("DELETE FROM cs_WEFS_Button WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("DELETE FROM cs_components WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("INSERT INTO CS_WapdaEmpFreeSupply(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "CS_WAPDAEmpFS_ID,Cs_PanelFilter_Id,doc_id,Status,DATEOFJOINING,DEPTCODE,EMPCODE,EPF_NO,PPO_NO,GRADE,"
				+ "MONTHLYFREEUNITS,Name,UNITSTOBEADJUSTED,UPDATETYPE,CALCULATE_ADJUSTMENT,BALANCEUNITS,ACTUAL_UNITS,isvd,Cust_ID_ref,ISRETIRED,"
				+ "EffectiveDate,custID,Eref_No) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y',?,?,0,?,sysdate,NULL,'0',0,'',1,"
				+ "(SELECT FreeUnits FROM wefreeunitstructure WHERE P1 = 0 AND Grade = 1),'',0,1,'N',0,0,?,?,'N',sysdate,?,?)",
				new Object[] { newRec, newRec, status, isvd, custId, custId, refNo == null ? "" : refNo }, null);
		DB.executeUpdateEx("INSERT INTO cs_WEFS_Button(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Print_Trans,Print_RevisedBill,Submit,Approve,Reject,AllowEdit,CS_Button_ID,Cs_PanelFilter_Id,BStatus) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N','N','N','N','N','N',?,?,?)", new Object[] { newRec, newRec, buttonStatus(status) }, null);

		// prt_bln_PrepareUser
		DB.executeUpdateEx("DELETE FROM cs_DDE_User WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		DB.executeUpdateEx("INSERT INTO cs_DDE_User(Ad_Org_Id,Ad_Client_id,Created,createdBy,Updated,UpdatedBy,IsActive,"
				+ "Trans_Pre_Approved,By_User,ADCTION,Ref_No,CS_User_ID,Cs_PanelFilter_Id) "
				+ "VALUES(0,0,Sysdate,0,Sysdate,0,'Y','N',1,Sysdate,0,?,?)", new Object[] { newRec, newRec }, null);
	}

	/** prt_bln_WEFSHistory: the customer's current WAPDA employee record (first row) into CS_WEFS_WED */
	static void prepareHistory(int newRec, int custId) {
		DB.executeUpdateEx("DELETE FROM CS_WEFS_WED WHERE CS_PanelFilter_ID=?", new Object[] { newRec }, null);
		List<Object> r = DB.getSQLValueObjectsEx(null, "SELECT WE_EPFNO, SUBSTR(WE_NAME,1,25), WE_MONTHLYFREEUNITS, WE_BALANCEUNITS, WCD_CODE, "
				+ "SUBSTR(WCD_NAME,1,55) FROM tbl_md_WapdaEmployee INNER JOIN tbl_md_WapdaCompanyDeptCodes ON WE_WDC_ID_REF = WCD_ID "
				+ "WHERE WE_Cust_ID_Ref = ? AND ROWNUM = 1", custId);
		if (r == null || r.isEmpty())
			return;
		DB.executeUpdateEx("INSERT INTO CS_WEFS_WED(Ad_Org_Id,Ad_Client_ID,Created,Updated,CreatedBy,UpdatedBy,isActive,"
				+ "CS_WEFS_WED_ID,CS_PanelFilter_ID,BALANCEUNITS,DEPTNAME,EPF_NO,MONTHLYFREEUNITS,Name,DEPTCODE) "
				+ "VALUES(0,0,sysdate,sysdate,0,0,'Y',?,?,?,?,?,?,?,?)",
				new Object[] { newRec, newRec, toInt(r.get(3)), text(r.get(5)), toInt(r.get(0)), toInt(r.get(2)), text(r.get(1)),
						r.get(4) == null ? null : r.get(4).toString() },
				null);
	}

	/**
	 * prt_bln_updateDoc, branch WEFS (_DataEntry text): the document's HIGHEST version into the form. ISRETIRED 'Y' for employee codes 5-7.
	 * Then CUSTID / EREF_NO of the document's customer (UWEFS_CUST_ID_REF = the new customer for a Change).
	 */
	private static void applyDocument(int newRec, int docId) {
		List<Object> d = DB.getSQLValueObjectsEx(null, "SELECT NVL(UWEFS_UPDATETYPE,0), NVL(UWEFS_WDC_ID_REF,1), NVL(UWEFS_GRADE,2), "
				+ "NVL(UWEFS_EMPLOYEECODE,'1'), NVL(UWEFS_EPFNO,0), NVL(UWEFS_NAME,' '), NVL(UWEFS_DATEOFJOINING,sysdate), "
				+ "NVL(UWEFS_FREEUNITSPERMONTHS,0), NVL(UWEFS_BALANCEFREEUNITS,0), NVL(UWEFS_UNITSTOBEADJUSTED,0), NVL(UWEFS_EffectiveDate,sysdate), "
				+ "UWEFS_CUST_ID_REF, TRUNC(UWEFS_CONT_EXP_DATE), NVL(UWEFS_NIC,'0'), UWEFS_PPONO, UWEFS_WC_CODE_ID_REF "
				+ "FROM tbl_WEFreeSupply WHERE UWEFS_VERSION = (SELECT MAX(UWEFS_VERSION) FROM tbl_WEFreeSupply WHERE UWEFS_Doc_ID_Ref = ?) "
				+ "AND UWEFS_Doc_ID_Ref = ?", docId, docId);
		if (d == null || d.isEmpty())
			throw new AdempiereException(DOC_TYPE + " document " + docId + " has no data.");
		int updateType = toInt(d.get(0));
		int empCode = toInt(d.get(3));
		int actUnit = toInt(d.get(9));
		int cCustID = toInt(d.get(11));
		String compCode = d.get(15) == null ? null : d.get(15).toString();
		String retired = empCode > 4 && empCode < 8 ? "Y" : "N";
		DB.executeUpdateEx("UPDATE CS_WapdaEmpFreeSupply SET COMPNY_CODE=?, BALANCEUNITS=?, DATEOFJOINING=TRUNC(?), DEPTCODE=?, EMPCODE=?, EPF_NO=?, "
				+ "GRADE=?, MONTHLYFREEUNITS=?, ACTUAL_UNITS=?, Name=?, UNITSTOBEADJUSTED=?, UPDATETYPE=?, EFFECTIVEDATE=TRUNC(?), Doc_ID=?, ISRETIRED=?, "
				+ "EXPIRYDATE=?, NIC=?, PPO_NO=? WHERE CS_WAPDAEMPFS_ID=?",
				new Object[] { compCode, toInt(d.get(8)), d.get(6), toInt(d.get(1)), String.valueOf(empCode), toInt(d.get(4)), toInt(d.get(2)),
						toInt(d.get(7)), actUnit, text(d.get(5)), actUnit, updateType, d.get(10), docId, retired, d.get(12), text(d.get(13)),
						d.get(14) == null ? "" : d.get(14).toString(), newRec },
				null);
		if (cCustID != 0) {
			String refNo = DB.getSQLValueStringEx(null, "SELECT cust_B_ID_Ref||'-'||cust_ou_id_ref||'-'||cust_consumerNo FROM tbl_md_customers "
					+ "WHERE cust_id = ?", cCustID);
			DB.executeUpdateEx("UPDATE CS_WapdaEmpFreeSupply SET custID=?, ERef_No=? WHERE CS_WAPDAEMPFS_ID=?",
					new Object[] { cCustID, refNo == null ? "" : refNo, newRec }, null);
		}
	}

	// ------------------------------------------------------------------ helpers

	static String text(Object o) {
		return o == null ? "" : o.toString();
	}

	static int toInt(Object o) {
		if (o instanceof Number)
			return ((Number) o).intValue();
		if (o instanceof Timestamp)
			return 0;
		if (o != null) {
			try {
				return new BigDecimal(o.toString().trim()).intValue();
			} catch (NumberFormatException e) {
				return 0;
			}
		}
		return 0;
	}
}
