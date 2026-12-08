package com.lesco.process.util;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Trx;

/**
 * UI-independent port of the Compiere "WEFS Submit" (AD_Process 1000512, window 1000422 "WE Free Supply"):
 * <ul>
 * <li>pbl_cls_CSStateManager.submitWEFS (E:\cs\pbl_cls_CSStateManager.java line 3981)</li>
 * <li>pbl_cls_WapdaEmployeeFreeSupply checks ({@link WapdaEmpFreeSupplyChecks})</li>
 * <li>pbl_cls_CSDocument.pbl_int_prepareDoc / pbl_int_UpdateDoc with table TBL_WEFreeSupply (same pair as PTV / Withdrawal: document OU =
 * customer OU, history action 11)</li>
 * </ul>
 * All writes run in ONE transaction; any failure rolls everything back and throws an {@link AdempiereException} with the Compiere text.
 * <p>
 * Kept from Compiere: version 0 stores the panel customer and the actual units, version n the customer of the form (CUSTID, the new
 * customer for a Change) and the units to be adjusted; employee code 10 is saved as 0; for a retired employee UWEFS_RETIREMENTDATE of
 * every version is set to the expiry date; CS_NCOMPONENTS rows of the form are copied to TBL_WENCOMPONENTS (none, the Calculate Adjustment
 * button is hidden). Intended differences:
 * <ul>
 * <li>Missing Update Type, Department or Grade gives a clear message (Compiere: a parse error skipped the rest of the form and ended
 * with a misleading 5551 / 5064).</li>
 * <li>A PPO no. shorter than 15 characters gives 5545 / 5546 (Compiere crashed with StringIndexOutOfBounds).</li>
 * <li>After success the form is set to 'Submitted' with BSTATUS 1, so Submit cannot be pressed twice (same as BI / PTV ports).</li>
 * </ul>
 */
public final class WapdaEmpFreeSupplySubmit {

	private static final CLogger log = CLogger.getCLogger(WapdaEmpFreeSupplySubmit.class);

	public static final int PROCESS_ID = 1000512;
	public static final String SUCCESS = "Submitted successfully";

	private static final int DOCS_ALLOW_EDIT = 7;
	private static final int DOCS_SUBMITTED = 18;
	private static final int DOCS_PREPARED = 21;
	private static final int DOCA_SUBMIT = 11;

	private static final String CURRENT_CYCLE = "(SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1)";

	/** PPO no. characters 1-5 = company name -> company code (submitWEFS line 4124) */
	private static final Map<String, Integer> PPO_COMPANY = new HashMap<>();
	static {
		PPO_COMPANY.put("LESCO", 11);
		PPO_COMPANY.put("GEPCO", 12);
		PPO_COMPANY.put("FESCO", 13);
		PPO_COMPANY.put("IESCO", 14);
		PPO_COMPANY.put("MEPCO", 15);
		PPO_COMPANY.put("PESCO", 26);
		PPO_COMPANY.put("HESCO", 37);
		PPO_COMPANY.put("SEPCO", 38);
		PPO_COMPANY.put("QESCO", 48);
		PPO_COMPANY.put("TESCO", 59);
		PPO_COMPANY.put("WAPDA", 61);
		PPO_COMPANY.put("PEPCO", 71);
		PPO_COMPANY.put("NTDCL", 72);
		PPO_COMPANY.put("GNCO1", 73);
		PPO_COMPANY.put("GNCO2", 74);
		PPO_COMPANY.put("GNCO3", 75);
		PPO_COMPANY.put("GNCO4", 76);
		PPO_COMPANY.put("PITCO", 77);
		PPO_COMPANY.put("GPPAO", 78);
	}

	/** texts of E:\cs\ErrorDescription.java */
	static final Map<Integer, String> ERRORS = new HashMap<>();
	static {
		ERRORS.put(5003, "Invalid Document Status.Document Must be in (Prepare)/(Editing Allowed) Status.");
		ERRORS.put(5004, "Database or Required Fields Not Available.");
		ERRORS.put(5010, "Customer Record Not Found.");
		ERRORS.put(5011, "No. Record Exsisted.");
		ERRORS.put(5019, "Invalid Grade.");
		ERRORS.put(5025, "WAPDA Employee Free Units must be greater than Zero.");
		ERRORS.put(5026, "Name must be non-blank.");
		ERRORS.put(5044, "Balance Free Units must not exceed the yearly allowance.");
		ERRORS.put(5045, "Enter valid expiry/retirment Date.");
		ERRORS.put(5046, "Enter valid Date of Joining.");
		ERRORS.put(5047, "Enter valid EPF Number.");
		ERRORS.put(5049, "Already a WAPDA Employee.");
		ERRORS.put(5052, "For WAPDA Employee customer's Tariff must be domestic.");
		ERRORS.put(5053, "Premises is locked.");
		ERRORS.put(5055, "Data of Joining must be less or equal to currant Date.");
		ERRORS.put(5056, "Date of Retirement must be greater than date of Joining.");
		ERRORS.put(5057, "Enter valid Effective Date.");
		ERRORS.put(5058, "Effective Date must be greater than or equal to Date of Joining.");
		ERRORS.put(5062, "EPF No. is already assigned.");
		ERRORS.put(5063, "Effective Date must be in the year.");
		ERRORS.put(5064, "Invalid change to Customer. Customer ID and Reference Number must be of the same customer.");
		ERRORS.put(5067, "Form for this Customer is in process.");
		ERRORS.put(5077, "Balance Units must be given.");
		ERRORS.put(5081, "EPF Number Must be given.");
		ERRORS.put(5082, "New customer already WAPDA Employee.");
		ERRORS.put(5083, "Not an Active WAPDA Employee please Activate it.");
		ERRORS.put(5084, "This EPF No. is not available in EPF File");
		ERRORS.put(5094, "Not an Active customer please Activate it.");
		ERRORS.put(5095, "For retired wapda employee PPO No must be Given.");
		ERRORS.put(5098, "PPO No must be unique in Master.");
		ERRORS.put(5099, "PPO Number can not changed.");
		ERRORS.put(5101, "ED Code of This Customer Must Be 1 or 0.");
		ERRORS.put(5102, "ED Code of Changing Customer Must Be 1 or 0.");
		ERRORS.put(5529, "Wapda Employee Free Supply Is Not Allowed For MDI Customer.");
		ERRORS.put(5530, "PPO No And EPF NO Both Are Not Allowed.");
		ERRORS.put(5545, "PPO First 5 charactor must be according to the company Code (Name)");
		ERRORS.put(5546, "Invalid pension type enterd in PPO number");
		ERRORS.put(5547, "Fist charactor in EPF must be 2 against (Normal contract Employee)");
		ERRORS.put(5549, "company code must be selected againt ( Normal contract Employee");
		ERRORS.put(5550, "2nd and 3rd charactor in EPF must be equal of  company code (Normal contract Employee)");
		ERRORS.put(5551, "Company Code must be selected");
		ERRORS.put(5555, "With Employee code 3,4 EPF OR PPO Must be provided");
	}

	private WapdaEmpFreeSupplySubmit() {
	}

	/** the form values (CS_WapdaEmpFreeSupply row) */
	private static final class Form {
		int updateType, wdcID, grade, empCode, companyCode, ePFNo, freeUnit, balanceUnit, adjustedUnit, actUnit, cCustID, docID;
		boolean isRetired;
		String ppono = "", name = "", nic = "", status;
		Timestamp joining, effective, expiry;
		String[] refNo;
	}

	/**
	 * @param recID  Record_ID of the clicked button row = CS_PANELFILTER_ID of the helper rows
	 * @param userId AD_User_ID of the session
	 * @return {@link #SUCCESS}
	 * @throws AdempiereException with the Compiere error text; nothing is written in that case
	 */
	public static String submit(int recID, int userId) {
		String v = WapdaEmpFreeSupplyChecks.first("SELECT cust_id_ref FROM CS_WapdaEmpFreeSupply WHERE CS_PAnelFilter_ID = ?", recID);
		int custId = v.equals("") ? 0 : WapdaEmpFreeSupply.toInt(v);
		if (v.equals(""))
			throw error(5010);

		Form f = read(recID);
		if (f == null)
			throw error(5011);

		// active WAPDA employee: needed for Change / Remove, refused for Add
		int isWe = DB.getSQLValue(null, "SELECT COUNT(*) FROM tbl_md_wapdaemployee INNER JOIN tbl_md_customers ON cust_id = we_cust_id_ref "
				+ "AND cust_isWapdaEmployee = 1 AND we_cust_id_ref = ?", custId);
		if (f.updateType != 1 && isWe <= 0)
			throw error(5083);
		if (f.updateType == 1 && isWe > 0)
			throw error(5049);
		if (f.wdcID < 0)
			throw new AdempiereException("RtnError: Department Code must be selected.");
		if (f.grade < 0)
			throw new AdempiereException("RtnError: Grade must be selected.");
		if (f.balanceUnit < 0)
			throw error(5077);
		if (f.ePFNo > 0 && !(f.ppono.trim().equals("0") || f.ppono.trim().equals("")))
			throw error(5530);
		if (docStatusCheck(f.docID) != 0)
			throw error(5003);
		if (!(f.status == null || f.status.equals("") || f.status.equals("Editing Allowed")))
			throw error(5003);

		if (f.updateType == 1) {
			if (f.companyCode == 0)
				throw error(5551);
			if (!f.ppono.equals("")) {
				if (f.ppono.length() < 5)
					throw error(5545);
				Integer ppoCompany = PPO_COMPANY.get(f.ppono.substring(0, 5));
				if ((ppoCompany == null ? 0 : ppoCompany.intValue()) != f.companyCode)
					throw error(5545);
				String pension = f.ppono.length() >= 15 ? f.ppono.substring(13, 15) : "";
				if (!pension.equals("RP") && !pension.equals("SP") && !pension.equals("FP") && !pension.equals("CP"))
					throw error(5546);
			}
			if (f.ePFNo != 0 && f.empCode == 10) {
				if (f.companyCode == 0)
					throw error(5549);
				String epf = String.valueOf(f.ePFNo);
				if (!epf.substring(0, 1).equals("2"))
					throw error(5547);
				int comCode = epf.length() >= 3 ? Integer.parseInt(epf.substring(1, 3)) : -1;
				if (comCode != f.companyCode)
					throw error(5550);
			}
		}
		if (f.cCustID == 0)
			throw error(5064);
		if (f.empCode == 10)
			f.empCode = 0;

		int[] codes = new int[15];
		if (f.updateType != 0 && f.updateType != 3) {
			WapdaEmpFreeSupplyChecks wefs = new WapdaEmpFreeSupplyChecks(f.actUnit, f.grade, f.empCode, f.ePFNo, f.ppono, f.freeUnit,
					f.adjustedUnit, f.name, day(f.joining), f.balanceUnit, f.isRetired, day(f.expiry), day(f.effective), f.cCustID, f.refNo,
					f.updateType, custId);
			try {
				codes = wefs.pbl_int_perfromChecks();
			} catch (RuntimeException e) {
				log.log(Level.WARNING, "WEFS checks " + recID, e);
				throw new AdempiereException(printError(new int[] { 5004 }) + " " + e.getMessage(), e);
			}
		}

		// ED code 5 / 6 not allowed (Abdul Qayyum)
		String ed = WapdaEmpFreeSupplyChecks.first("SELECT cust_electricityduty FROM TBL_MD_CUSTOMERS WHERE CUST_ID = ?", custId);
		if (f.updateType == 1 && ("5".equals(ed) || "6".equals(ed)))
			throw error(5101);
		String edNew = WapdaEmpFreeSupplyChecks.first("SELECT cust_electricityduty FROM TBL_MD_CUSTOMERS WHERE CUST_ID = ?", f.cCustID);
		if (f.updateType == 2 && ("5".equals(edNew) || "6".equals(edNew)))
			throw error(5102);
		// not for MDI customers (batch > 20), panel customer and form customer (9 Aug 2015)
		if (DB.getSQLValue(null, "SELECT cust_b_id_ref FROM TBL_MD_CUSTOMERS WHERE CUST_ID = ?", custId) > 20)
			throw error(5529);
		if (DB.getSQLValue(null, "SELECT cust_b_id_ref FROM TBL_MD_CUSTOMERS WHERE CUST_ID = ?", f.cCustID) > 20)
			throw error(5529);
		if (codes[0] != 0)
			throw error(codes);

		String trxName = Trx.createTrxName("WEFSSubmit");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			int docID = f.docID;
			if ((f.status == null || f.status.equals("")) && docID == 0) {
				if (WapdaEmpFreeSupply.isDocInProcess(custId, true, trxName))
					throw error(5067);
				docID = prepareDoc(trxName, custId, f, userId);
			}
			if (docID == 0)
				throw error(5004);
			int ver = 1;
			if (f.status != null && f.status.equals("Editing Allowed")) {
				int max = DB.getSQLValueEx(trxName, "SELECT MAX(UWEFS_VERSION) FROM TBL_WEFreeSupply WHERE UWEFS_DOC_ID_REF = ?", docID);
				if (max < 0)
					throw error(5004);
				ver = max + 1;
			}
			updateDoc(trxName, docID, custId, ver, f, userId);
			if (f.isRetired)
				DB.executeUpdateEx("UPDATE TBL_WEFreeSupply SET UWEFS_RETIREMENTDATE = TRUNC(?) WHERE uwefs_doc_id_ref = ?",
						new Object[] { f.expiry, docID }, trxName);
			DB.executeUpdateEx("INSERT INTO TBL_WENCOMPONENTS(UWENC_C_1,UWENC_C_2,UWENC_C_3,UWENC_C_4,UWENC_C_5,UWENC_C_6,UWENC_C_7,UWENC_C_8,"
					+ "UWENC_C_9,UWENC_C_10,UWENC_C_11,UWENC_C_12,UWENC_C_13,UWENC_C_14,UWENC_C_15,UWENC_C_16,UWENC_C_17,UWENC_C_18,UWENC_C_19,"
					+ "UWENC_C_20,UWENC_C_21,UWENC_C_22,UWENC_C_23,UWENC_C_24,UWENC_C_25,UWENC_C_26,UWENC_C_27,UWENC_C_28,UWENC_C_29,UWENC_C_30,"
					+ "UWENC_C_31,UWENC_C_32,UWENC_C_33,UWENC_C_34,UWENC_C_35,UWENC_C_COMPTYPE,UWENC_DOC_ID_REF,UWENC_VERSION) "
					+ "SELECT C_1,C_2,C_3,C_4,C_5,C_6,C_7,C_8,C_9,C_10,C_11,C_12,C_13,C_14,C_15,C_16,C_17,C_18,C_19,C_20,C_21,C_22,C_23,C_24,"
					+ "C_25,C_26,C_27,C_28,C_29,C_30,C_31,C_32,C_33,C_34,C_35,CS_COMPTYPE,?,? FROM CS_NCOMPONENTS WHERE cs_panelfilter_id = ?",
					new Object[] { docID, ver, recID }, trxName);
			// form state (see class comment): Submit disabled by @BSTATUS@!0
			DB.executeUpdateEx("UPDATE CS_WAPDAEMPFREESUPPLY SET STATUS='Submitted', DOC_ID=? WHERE CS_PANELFILTER_ID=?", new Object[] { docID, recID },
					trxName);
			DB.executeUpdateEx("UPDATE CS_WEFS_BUTTON SET BSTATUS=1 WHERE CS_PANELFILTER_ID=?", new Object[] { recID }, trxName);
			try {
				trx.commit(true);
			} catch (java.sql.SQLException e) {
				log.log(Level.WARNING, "commit", e);
				throw error(5004);
			}
			log.info(WapdaEmpFreeSupply.DOC_TYPE + " document " + docID + " submitted for customer " + custId + " (panel id " + recID + ", version "
					+ ver + ", update type " + f.updateType + ", form customer " + f.cCustID + ")");
			return SUCCESS;
		} catch (AdempiereException e) {
			trx.rollback();
			throw e;
		} catch (RuntimeException e) {
			trx.rollback();
			log.log(Level.SEVERE, "WEFS submit " + recID, e);
			throw new AdempiereException(printError(new int[] { 5004 }) + " " + e.getMessage(), e);
		} finally {
			trx.close();
		}
	}

	/** the form row; null when missing. Missing Update Type / Department / Grade / Balance units are marked with -1. */
	private static Form read(int recID) {
		List<Object> r = DB.getSQLValueObjectsEx(null, "SELECT UPDATETYPE, DEPTCODE, GRADE, ISRETIRED, EMPCODE, COMPNY_CODE, EPF_NO, PPO_NO, NAME, "
				+ "MONTHLYFREEUNITS, BALANCEUNITS, UNITSTOBEADJUSTED, ACTUAL_UNITS, TRUNC(DATEOFJOINING), TRUNC(EFFECTIVEDATE), TRUNC(EXPIRYDATE), NIC, "
				+ "STATUS, CUSTID, EREF_NO, DOC_ID FROM CS_WapdaEmpFreeSupply WHERE CS_PANELFILTER_ID = ?", recID);
		if (r == null || r.isEmpty())
			return null;
		Form f = new Form();
		if (r.get(0) == null || r.get(0).toString().trim().equals(""))
			throw new AdempiereException("RtnError: Update Type must be selected.");
		f.updateType = WapdaEmpFreeSupply.toInt(r.get(0));
		f.wdcID = r.get(1) == null ? -1 : WapdaEmpFreeSupply.toInt(r.get(1));
		f.grade = r.get(2) == null ? -1 : WapdaEmpFreeSupply.toInt(r.get(2));
		f.isRetired = "Y".equals(r.get(3) == null ? null : r.get(3).toString());
		f.empCode = WapdaEmpFreeSupply.toInt(r.get(4));
		f.companyCode = WapdaEmpFreeSupply.toInt(r.get(5));
		f.ePFNo = WapdaEmpFreeSupply.toInt(r.get(6));
		f.ppono = WapdaEmpFreeSupply.text(r.get(7));
		f.name = WapdaEmpFreeSupply.text(r.get(8));
		f.freeUnit = WapdaEmpFreeSupply.toInt(r.get(9));
		f.balanceUnit = r.get(10) == null || r.get(10).toString().trim().equals("") ? -1 : WapdaEmpFreeSupply.toInt(r.get(10));
		f.adjustedUnit = WapdaEmpFreeSupply.toInt(r.get(11));
		f.actUnit = WapdaEmpFreeSupply.toInt(r.get(12));
		f.joining = (Timestamp) r.get(13);
		f.effective = (Timestamp) r.get(14);
		f.expiry = (Timestamp) r.get(15);
		f.nic = WapdaEmpFreeSupply.text(r.get(16));
		f.status = r.get(17) == null ? null : r.get(17).toString();
		f.cCustID = WapdaEmpFreeSupply.toInt(r.get(18));
		String ref = r.get(19) == null ? null : r.get(19).toString();
		f.refNo = ref == null || ref.equals("--") ? null : ref.split("-");
		f.docID = WapdaEmpFreeSupply.toInt(r.get(20));
		return f;
	}

	/** prt_int_IsDocStatusOK(docId, 18): 0 = ok, 5003 when an existing document is not in Editing Allowed (7) */
	private static int docStatusCheck(int docId) {
		if (docId == 0)
			return 0;
		String old = DB.getSQLValueString(null, "SELECT doc_docs_id_ref FROM tbl_doc_index WHERE doc_id=?", docId);
		if (old != null && !old.equals("" + DOCS_ALLOW_EDIT))
			return 5003;
		return 0;
	}

	/**
	 * pbl_int_prepareDoc: new document id, Tbl_Doc_Index (status 21, OU of the customer), Tbl_Doc_Entities and TBL_WEFreeSupply version 0.
	 * @return doc id, 0 on a missing customer (leads to 5004)
	 */
	private static int prepareDoc(String trxName, int custId, Form f, int userId) {
		int docID = CsSequence.nextId(CsSequence.SEQ_DOC_INDEX);
		List<Object> c = DB.getSQLValueObjectsEx(trxName, "SELECT Cust_b_id_ref,cust_ou_id_ref,cust_consumerNo FROM tbl_md_Customers WHERE cust_id=?",
				custId);
		if (c == null || c.size() < 3 || !(c.get(0) instanceof Number) || !(c.get(1) instanceof Number) || !(c.get(2) instanceof Number))
			return 0;
		int bId = ((Number) c.get(0)).intValue();
		int ouId = ((Number) c.get(1)).intValue();
		long cNo = ((Number) c.get(2)).longValue();

		DB.executeUpdateEx("INSERT INTO Tbl_Doc_Index(Doc_ID,Doc_Doct_id_ref,Doc_Docs_id_ref,Doc_ou_id_ref,Doc_ExecutionDate,"
				+ "Doc_PreApprovedRefNo,Doc_Usr_Id_ref,Doc_PreApprovedDate,Doc_BillCyc_Id_Ref,Doc_CurrentVersion,Doc_isPosted)"
				+ " VALUES(?,(SELECT doct_ID FROM tbl_doc_Types WHERE upper(doct_name)=upper(?)),?,?,sysdate,0,?,sysdate," + CURRENT_CYCLE + ",0,0)",
				new Object[] { docID, WapdaEmpFreeSupply.DOC_TYPE, DOCS_PREPARED, ouId, userId }, trxName);
		DB.executeUpdateEx("INSERT INTO Tbl_Doc_Entities(DocE_Doc_ID_Ref,DocE_def_id_Ref,DocE_Cust_Id_Ref,DocE_B_Id_Ref,DocE_ou_id_ref,"
				+ "DocE_ConsumerNo,DocE_f_id_Ref) VALUES(?,0,?,?,?,?,0)", new Object[] { docID, custId, bId, ouId, cNo }, trxName);
		// version 0: actual units, panel customer
		insertVersion(trxName, docID, 0, f, f.actUnit, custId);
		return docID;
	}

	/** one TBL_WEFreeSupply row (Compiere Column[] / Values[] of submitWEFS) */
	private static void insertVersion(String trxName, int docID, int ver, Form f, int units, int cust) {
		DB.executeUpdateEx("INSERT INTO TBL_WEFreeSupply(UWEFS_DOC_ID_REF,UWEFS_VERSION,UWEFS_UPDATETYPE,UWEFS_GRADE,UWEFS_EMPLOYEECODE,UWEFS_EPFNO,"
				+ "UWEFS_PPONO,UWEFS_NAME,UWEFS_DATEOFJOINING,UWEFS_FREEUNITSPERMONTHS,UWEFS_BALANCEFREEUNITS,UWEFS_UNITSTOBEADJUSTED,UWEFS_WDC_ID_REF,"
				+ "UWEFS_EFFECTIVEDATE,UWEFS_CUST_ID_REF,UWEFS_CONT_EXP_DATE,UWEFS_NIC,UWEFS_WC_CODE_ID_REF) "
				+ "VALUES(?,?,?,?,?,?,?,?,TRUNC(?),?,?,?,?,TRUNC(?),?,TRUNC(?),?,?)",
				new Object[] { docID, ver, f.updateType, f.grade, String.valueOf(f.empCode), f.ePFNo, f.ppono, f.name, f.joining, f.freeUnit,
						f.balanceUnit, units, f.wdcID, f.effective, cust, f.expiry, f.nic, f.companyCode },
				trxName);
	}

	/**
	 * pbl_int_UpdateDoc for "Submitted": Tbl_Doc_Index (status 18, version+1, OU of the customer), TBL_EOPS_RESPONSE_STATUS, Tbl_Doc_History
	 * (action 11) and TBL_WEFreeSupply version ver (units to be adjusted, form customer).
	 */
	private static void updateDoc(String trxName, int docID, int custId, int ver, Form f, int userId) {
		int ouId = Math.max(0, DB.getSQLValueEx(trxName, "SELECT cust_ou_id_ref FROM tbl_md_Customers WHERE cust_id=?", custId));
		DB.executeUpdateEx("UPDATE Tbl_Doc_Index SET Doc_Usr_Id_ref=?, doc_docS_Id_ref=?, doc_ExecutionDate=sysdate, doc_ou_id_ref=?,"
				+ " Doc_CurrentVersion=Doc_CurrentVersion+1, Doc_isPosted=0 WHERE Doc_id=?", new Object[] { userId, DOCS_SUBMITTED, ouId, docID },
				trxName);
		DB.executeUpdateEx("UPDATE TBL_EOPS_RESPONSE_STATUS SET STATUS='Rejected', UPDATED_DATE=SYSDATE WHERE Doc_Id_Ref=?", new Object[] { docID },
				trxName);
		int hVersion = DB.getSQLValueEx(trxName, "SELECT NVL(Max(DocH_Version),0) FROM tbl_Doc_History WHERE docH_doc_id_ref=?", docID) + 1;
		DB.executeUpdateEx("INSERT INTO Tbl_Doc_History(DocH_Doc_ID_Ref,DocH_TimeStamp,DocH_DocS_id_ref,DocH_ou_id_ref,"
				+ "DocH_Usr_Id_ref,DocH_DocA_Id_ref,DocH_Version,DocH_Remarks) VALUES(?,sysdate,?,?,?,?,?,' ')",
				new Object[] { docID, DOCS_SUBMITTED, ouId, userId, DOCA_SUBMIT, hVersion }, trxName);
		insertVersion(trxName, docID, ver, f, f.adjustedUnit, f.cCustID);
	}

	/** "yyyy-MM-dd" as Compiere's pbl_str_getData gave dates, "" when empty */
	private static String day(Timestamp t) {
		return t == null ? "" : new SimpleDateFormat("yyyy-MM-dd").format(t);
	}

	private static AdempiereException error(int... codes) {
		return new AdempiereException(printError(codes));
	}

	/** pbl_str_PrintError(int[]): "RtnError: " + "Error Code(n): text\n" for every non zero code */
	static String printError(int[] codes) {
		StringBuilder sb = new StringBuilder("RtnError: ");
		for (int c : codes) {
			if (c != 0)
				sb.append("Error Code(").append(c).append("): ").append(ERRORS.get(c) == null ? "(no description)" : ERRORS.get(c)).append("\n");
		}
		return sb.toString();
	}
}
