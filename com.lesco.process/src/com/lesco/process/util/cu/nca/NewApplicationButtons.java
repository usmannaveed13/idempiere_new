package com.lesco.process.util.cu.nca;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.model.MTable;
import org.compiere.process.ProcessInfo;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.CuChecks;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_NewApplicationDocument;
import com.lesco.process.util.cu.misc.cls_TariffAndLoad;

/**
 * Port of the New Connection Application part of Compiere <code>org.compiere.lesco.CUStateManager</code> (E:\lesco; checked against the
 * class deployed in C:\Compiere2\lib\Compiere.jar, decompiled to D:\lesco_fixes\compiere_decompiled\nca_app). Buttons of the Buttons tab
 * (NEW_BUTTONS) of window 1000110 "New Connection Application":
 * <ul>
 * <li>1000055 Submit Application (doIt lines 85-129): validation, document type 2 "Submitted Application" written, window rows deleted,
 * window closed</li>
 * <li>1000057 Connection Activation (doIt lines 130-197): same submit, then the application is copied into window 1000287 "New Connection
 * Activation", which is opened</li>
 * <li>pbl_bln_submitConnectionApplication (768), pbl_bln_PrepareActWindow (813), pbl_bln_ValidateNewApplication (1179), pvt_MakeQueryValue
 * (7398), pvt_NullToZero (7407), isNumericString (7415)</li>
 * </ul>
 * The validation is the one of the DEPLOYED class (it differs from E:\lesco): load empty or "0" gives 2021, load &lt; 1 gives 2254. The
 * checks cls_ApplicationNumber / cls_ApplicationDate (E:\lesco) are {@link #appNumberCheck(String)} / {@link #appDateCheck(LocalDate)};
 * cls_NICNumber = CuChecks.nicCheck; cls_TariffAndLoad = util.cu.misc.cls_TariffAndLoad.
 * <p>
 * Record_ID: Compiere (Consolidated View) passed the NEWAPPLICATION_ID; in iDempiere the buttons are on the Buttons tab, so a NEW_BUTTONS_ID
 * is mapped to its NEWAPPLICATION_ID ({@link #newApplicationId(int, int)}).
 * <p>
 * Kept as in Compiere: button 1000057 never worked on LESCO, because pbl_cls_NewApplicationDocument.pbl_bln_DelActWindow deletes from the
 * table NEWACTIVATION_BUTTONS, which does not exist (everything is rolled back, message "Could Not Open Connection Activation Window !").
 * Code 2247 is listed for the "G" application number / tariff check while the text is the one of 2189 (sic). The NIC is put into the
 * FNC_GET_VALIDATED_CNIC query as it is (only ' doubled).
 * <p>
 * Differences: errors are raised as AdempiereException; when the validation passed but a statement failed, Compiere returned "Valid User
 * Information" as if it had worked - here the error "Submit failed, nothing was saved" is shown.
 */
public class NewApplicationButtons {

	private static final CLogger log = CLogger.getCLogger(NewApplicationButtons.class);

	public static final int PROCESS_SUBMIT_APPLICATION = 1000055;
	public static final int PROCESS_CONNECTION_ACTIVATION = 1000057;
	/** window "New Connection Activation" (Compiere: StartWindowFromProcess: 1000287) */
	public static final int WINDOW_ACTIVATION = 1000287;
	public static final String T_ACTIVATION = "newactivation", KEY_ACTIVATION = "NEWACTIVATION_ID";

	private String m_pvt_str_Errors = "";
	private boolean flag = true;
	private final int m_User_ID;
	private final int m_AD_Org_ID;

	public NewApplicationButtons(int userId, int orgId) {
		m_User_ID = userId;
		m_AD_Org_ID = orgId;
	}

	public String getErrors() {
		return m_pvt_str_Errors;
	}

	// ---------------------------------------------------------------- button entry points

	/** Record_ID of a button -&gt; NEWAPPLICATION_ID (a NEW_BUTTONS row is mapped, any other Record_ID is used as it is) */
	public static int newApplicationId(int tableId, int recordId) {
		String tableName = tableId > 0 ? MTable.getTableName(Env.getCtx(), tableId) : null;
		if (tableName != null && tableName.equalsIgnoreCase(pbl_cls_NewApplicationDocument.T_BUTTONS)) {
			int id = DB.getSQLValue(null, "SELECT NEWAPPLICATION_ID FROM new_buttons WHERE new_buttons_id=?", recordId);
			if (id > 0)
				return id;
		}
		return recordId;
	}

	/** button 1000055 Submit Application: returns the message, closes the window; AdempiereException on error */
	public static String submitApplication(ProcessInfo pi, int tableId, int recordId, int userId) {
		int appId = newApplicationId(tableId, recordId);
		log.info("Submit Application Record_ID=" + recordId + " NEWAPPLICATION_ID=" + appId + " user=" + userId);
		NewApplicationButtons b = new NewApplicationButtons(userId, Env.getAD_Org_ID(Env.getCtx()));
		try {
			pbl_cls_NewApplicationDocument doc = b.prepareDoc(appId, false);
			boolean ok = b.pbl_bln_submitConnectionApplication(doc);
			if (ok) {
				ok = doc.pbl_bln_CommitTransaction();
				if (!ok)
					throw new AdempiereException("Submit could not be committed. Nothing was saved.");
				String msg = "New application submit successfully ";
				BillInstalmentWindow.closeAfterSubmit(pi, msg); // Compiere: m_obj_pi.setCloseWindow()
				return msg;
			}
			doc.pbl_bln_RollbackTransaction();
			throw new AdempiereException(b.failureText(null));
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	/**
	 * button 1000057 Connection Activation: submit + copy into window 1000287, which is opened (Compiere setCloseWindow + setWindowRecID +
	 * "StartWindowFromProcess: 1000287"). Returns "" on success; AdempiereException on error (always on LESCO, see class comment).
	 */
	public static String connectionActivation(ProcessInfo pi, int tableId, int recordId, int userId) {
		int appId = newApplicationId(tableId, recordId);
		log.info("Connection Activation Record_ID=" + recordId + " NEWAPPLICATION_ID=" + appId + " user=" + userId);
		NewApplicationButtons b = new NewApplicationButtons(userId, Env.getAD_Org_ID(Env.getCtx()));
		try {
			pbl_cls_NewApplicationDocument doc = b.prepareDoc(appId, true);
			boolean bln_IsSubmitted = b.pbl_bln_submitConnectionApplication(doc);
			if (bln_IsSubmitted)
				bln_IsSubmitted = b.pbl_bln_PrepareActWindow(doc);
			if (bln_IsSubmitted)
				bln_IsSubmitted = doc.pbl_bln_CommitTransaction();
			else
				doc.pbl_bln_RollbackTransaction();
			if (!bln_IsSubmitted)
				throw new AdempiereException(b.failureText("Could Not Open Connection Activation Window !"));
			BillInstalmentWindow.closeAfterSubmit(pi, "New application submit successfully ");
			BillInstalmentWindow.open(WINDOW_ACTIVATION, T_ACTIVATION, KEY_ACTIVATION, doc.m_int_recID);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	/** the result sets of Compiere's doIt branch (1000057 also reads the attributes a second time as "new_cus_attributes1") */
	private pbl_cls_NewApplicationDocument prepareDoc(int appId, boolean forActivation) {
		pbl_cls_NewApplicationDocument doc = new pbl_cls_NewApplicationDocument(m_User_ID);
		doc.setAppID(appId);
		doc.pbl_bln_addNewTable("newapplication", "Select * from newapplication where newapplication_id=" + appId);
		doc.pbl_bln_addNewTable("new_cus_attributes", "Select * from new_cus_attributes where newapplication_id=" + appId);
		if (forActivation)
			doc.pbl_bln_addNewTable("new_cus_attributes1", "Select * from new_cus_attributes where newapplication_id=" + appId);
		doc.pbl_bln_addNewTable("new_personalinfo", "Select * from new_personalinfo where newapplication_id=" + appId);
		return doc;
	}

	/** error text after a failed submit: validation errors / record not found, else a statement failed */
	private String failureText(String suffix) {
		String text;
		if (!flag || !"Valid User Information".equals(m_pvt_str_Errors))
			text = m_pvt_str_Errors.trim(); // validation errors or "... Record Not Found !"
		else
			text = "Submit failed, nothing was saved. Details are in the server log.";
		if (suffix != null)
			text = (suffix + "\n" + text).trim();
		return text.isEmpty() ? "Nothing was saved." : text;
	}

	// ---------------------------------------------------------------- Compiere methods

	/** was pbl_bln_submitConnectionApplication(p_obj_UserData) */
	public boolean pbl_bln_submitConnectionApplication(pbl_cls_NewApplicationDocument p_obj_UserData) {
		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("newapplication"))) {
			m_pvt_str_Errors = "Customer Information Record Not Found !";
			return false;
		} else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("new_personalinfo"))) {
			m_pvt_str_Errors = "Personal Information Record Not Found !";
			return false;
		}
		ArrayList<Integer> obj_ErrorList = pbl_bln_ValidateNewApplication(p_obj_UserData);
		if (0 != obj_ErrorList.size())
			return false; // Submission failure
		boolean bln_InsertResult = p_obj_UserData.pbl_bln_InsertNewApplicationData(m_AD_Org_ID); // Compiere: getProcessInfo().getAD_Org_ID()
		if (bln_InsertResult)
			bln_InsertResult = p_obj_UserData.pbl_bln_DeleteFromAppWindow();
		return bln_InsertResult;
	}

	/** was pbl_bln_PrepareActWindow(obj_UserDoc) */
	public boolean pbl_bln_PrepareActWindow(pbl_cls_NewApplicationDocument obj_UserDoc) {
		return obj_UserDoc.pbl_bln_CopyDataToActWindow();
	}

	/** was pbl_bln_ValidateNewApplication (deployed version): error codes; the texts are collected in m_pvt_str_Errors */
	public ArrayList<Integer> pbl_bln_ValidateNewApplication(pbl_cls_NewApplicationDocument d) {
		ArrayList<Integer> al_ErrorList = new ArrayList<>();
		StringBuilder str_ErrorList = new StringBuilder();
		try {
			String str_AppNo = d.pbl_str_getData("newapplication", "APPLICATIONNO");
			String str_AppDate = d.pbl_str_getData("newapplication", "APPLICATIONDATE");
			String str_Trf = d.pbl_str_getData("newapplication", "TARIFF");
			String str_Load = d.pbl_str_getData("newapplication", "LOAD");
			String str_Name = d.pbl_str_getData("new_personalinfo", "NAME");
			String str_RelType = d.pbl_str_getData("new_personalinfo", "RELATIONTYPE");
			String str_RelName = d.pbl_str_getData("new_personalinfo", "RELATIONNAME");
			String str_Address = d.pbl_str_getData("new_personalinfo", "ADDRESSLINE1");
			String str_City = d.pbl_str_getData("new_personalinfo", "CITY");
			String str_Area = d.pbl_str_getData("new_personalinfo", "AREA");
			String str_Block = d.pbl_str_getData("new_personalinfo", "BLOCK");
			String str_Cell = d.pbl_str_getData("new_personalinfo", "CELL");
			String str_NIC = d.pbl_str_getData("new_personalinfo", "NIC");
			String str_ConnectionType = d.pbl_str_getData("newapplication", "CONNECTIONTYPE");
			double dbl_Load = -1;

			// application number
			char char_AppNo_Letter = ' ';
			int int_AppNo_Result = appNumberCheck(str_AppNo);
			if (0 != int_AppNo_Result)
				add(al_ErrorList, str_ErrorList, int_AppNo_Result);
			else
				char_AppNo_Letter = str_AppNo.charAt(0);

			// application date
			if (null == str_AppDate || str_AppDate.trim().equals("")) {
				add(al_ErrorList, str_ErrorList, 2006);
			} else {
				int int_AppDate_Result = appDateCheck(LocalDate.parse(str_AppDate.trim().substring(0, 10))); // Compiere: parse error -> 2556
				if (0 != int_AppDate_Result)
					add(al_ErrorList, str_ErrorList, int_AppDate_Result);
			}

			// tariff & load
			if (null == str_Trf || str_Trf.trim().equals("")) {
				add(al_ErrorList, str_ErrorList, 2020);
			} else if (null == str_Load || str_Load.trim().equals("") || str_Load.trim().equals("0")) {
				add(al_ErrorList, str_ErrorList, 2021);
			} else {
				int int_TariffID = -1;
				if (Double.parseDouble(str_Load) < 1)
					add(al_ErrorList, str_ErrorList, 2254);
				try {
					int_TariffID = Integer.parseInt(str_Trf);
				} catch (Exception ex) {
					add(al_ErrorList, str_ErrorList, 2037);
				}
				try {
					dbl_Load = Double.parseDouble(str_Load);
				} catch (Exception ex) {
					add(al_ErrorList, str_ErrorList, 2036);
				}
				if (str_Cell != null && str_Cell.length() != 12)
					add(al_ErrorList, str_ErrorList, 2238);

				if (-1 != int_TariffID && -1 != dbl_Load) {
					cls_TariffAndLoad obj_TL = new cls_TariffAndLoad(int_TariffID, dbl_Load);
					int int_Tariff_Result = obj_TL.pbl_int_CheckTariffExistence();
					if (0 != int_Tariff_Result) {
						add(al_ErrorList, str_ErrorList, int_Tariff_Result);
					} else {
						int_Tariff_Result = obj_TL.pbl_int_MatchLoadWithTariff();
						if (0 != int_Tariff_Result) {
							add(al_ErrorList, str_ErrorList, int_Tariff_Result);
						} else {
							int int_TrfCode = obj_TL.pbl_int_getTariffCode();
							// WAPDA employee: tariff code 1 / 3 and connection type 1 only
							if (char_AppNo_Letter == 'W' && ((int_TrfCode != 1 && int_TrfCode != 3) || !str_ConnectionType.trim().equals("1")))
								add(al_ErrorList, str_ErrorList, 2119);
							int_Tariff_Result = obj_TL.pbl_int_MatchConnectionTypeWithTariff(Integer.parseInt(str_ConnectionType));
							if (0 != int_Tariff_Result)
								add(al_ErrorList, str_ErrorList, int_Tariff_Result);
						}
					}
				}
			}

			if (str_ConnectionType.equals("1") && dbl_Load > 40)
				add(al_ErrorList, str_ErrorList, 2173);

			if (null == str_Name || str_Name.trim().equals(""))
				add(al_ErrorList, str_ErrorList, 2019);
			if (null != str_RelType && !(str_RelType.trim().equals("")) && (null == str_RelName || str_RelName.trim().equals("")))
				add(al_ErrorList, str_ErrorList, 2123);
			if (null == str_Address || str_Address.trim().equals(""))
				add(al_ErrorList, str_ErrorList, 2035);
			if (null == str_City || str_City.trim().equals(""))
				add(al_ErrorList, str_ErrorList, 2124);
			if (null != str_Area && !(str_Area.trim().equals("")) && (null == str_Block || str_Block.trim().equals("")))
				add(al_ErrorList, str_ErrorList, 2131);

			int int_NIC_Result = CuChecks.nicCheck(str_NIC); // cls_NICNumber
			if (0 != int_NIC_Result)
				add(al_ErrorList, str_ErrorList, int_NIC_Result);

			String nic = str_NIC == null ? "null" : str_NIC.replace("'", "''"); // Compiere: '"+str_NIC+"'
			String str_value = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery(
					"SELECT NVL(FNC_GET_VALIDATED_CNIC(REGEXP_REPLACE('" + nic + "', '\\D', '')),0) FROM DUAL");
			if (str_value.equals("0"))
				add(al_ErrorList, str_ErrorList, 2251);

			int int_TariffID = Integer.parseInt(str_Trf);
			String str_appStart = (str_AppNo.trim()).substring(0, 1);
			if (str_appStart.equals("G") && int_TariffID != 13 && int_TariffID != 14 && int_TariffID != 16 && int_TariffID != 17) {
				str_ErrorList.append("\n").append(ErrorDescription.pbl_stc_getCompleteErrorDesc(2189)); // sic: text 2189, code 2247
				al_ErrorList.add(2247);
			}
		} catch (Exception ex) {
			log.log(Level.WARNING, "ValidateNewApplication", ex);
			add(al_ErrorList, str_ErrorList, 2556);
		}
		if (str_ErrorList.toString().trim().equals("")) {
			m_pvt_str_Errors = "Valid User Information";
		} else {
			flag = false;
			m_pvt_str_Errors = str_ErrorList.toString().trim();
		}
		return al_ErrorList;
	}

	private static void add(ArrayList<Integer> errors, StringBuilder text, int code) {
		text.append("\n").append(ErrorDescription.pbl_stc_getCompleteErrorDesc(code));
		errors.add(code);
	}

	// ---------------------------------------------------------------- checks (E:\lesco cls_ApplicationNumber / cls_ApplicationDate)

	/**
	 * cls_ApplicationNumber.pbl_int_PerformCheck: 2001 empty, 2002 first character not a letter, 2003 length not 7, 2004 digits = 0, 2005
	 * digits part not a number
	 */
	public static int appNumberCheck(String appNo) {
		if (null == appNo || appNo.trim().equals(""))
			return 2001;
		if (!Character.isLetter(appNo.charAt(0)))
			return 2002;
		if (appNo.length() != 7)
			return 2003;
		try {
			return Integer.parseInt(appNo.substring(1)) == 0 ? 2004 : 0;
		} catch (Exception ex) {
			return 2005;
		}
	}

	/** cls_ApplicationDate.pbl_int_PerformCheck: 2006 empty, 2007 after today (year / month / day compare = date compare) */
	public static int appDateCheck(LocalDate appDate) {
		if (null == appDate)
			return 2006;
		return appDate.isAfter(LocalDate.now()) ? 2007 : 0;
	}

	// ---------------------------------------------------------------- small helpers of the Compiere class (not used by the methods above)

	/** was pvt_MakeQueryValue: empty -&gt; null, else 'value' (' doubled) */
	public static String pvt_MakeQueryValue(String p_str_Val) {
		return pbl_cls_NewApplicationDocument.q(p_str_Val);
	}

	/** was pvt_NullToZero */
	public static String pvt_NullToZero(String p_str_Val) {
		if (null == p_str_Val || p_str_Val.trim().equals(""))
			return "0";
		return p_str_Val;
	}

	/** was isNumericString: digits only */
	public static boolean isNumericString(String str) {
		return str.matches("\\d+");
	}
}
