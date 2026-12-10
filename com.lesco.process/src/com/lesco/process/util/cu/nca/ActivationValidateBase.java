package com.lesco.process.util.cu.nca;

import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import org.compiere.util.CLogger;
import org.compiere.util.DB;

/**
 * State of one Submit of window 1000287 "New Connection Activation" (Compiere <code>org.compiere.lesco.CUStateManager</code>, process
 * 1000074): the instance fields of CUStateManager the submit uses, the locals of pbl_bln_ValidateActivation that live before its try block,
 * and the small private helpers of CUStateManager (pvt_MakeQueryValue, pvt_NullToZero, isNumericString, isNullOrEmpty, getSQL*Value).
 * The validation itself is split over ActivationValidateGeneral, ...Charges, ...Meters, ...IndMeters, ...StreetLight, ...Inserts (each
 * extends the previous one); {@link ActivationSubmit} runs them.
 * <p>
 * iDempiere: Compiere's pbl_cls_DBChecks.pbl_stc_rst_executeQuery returned an open ResultSet that was never closed; here
 * {@link #pbl_stc_rst_executeQuery(String)} returns the same open ResultSet (so the Compiere code, incl. its quirks, runs unchanged) and
 * remembers it; {@link #pvt_vid_closeResultSets()} closes them all after the validation.
 */
public abstract class ActivationValidateBase {

	protected static final CLogger log = CLogger.getCLogger(ActivationValidateBase.class);

	// ---------------------------------------------------------------- CUStateManager fields
	/** the message of the button: the error list, or "Submitted successfully!" */
	protected String m_pvt_str_Errors = "";
	/** false when the validation found errors (Compiere returned "RtnError: ...") */
	protected boolean flag = true;
	protected int m_User_ID = 0;
	/** Record_ID of the button = NEWACTIVATION_ID */
	protected int m_int_recID;

	protected String m_str_Doc_Query = null;
	protected String m_str_Entities_Query = null;
	protected String m_str_History_Query = null;
	protected String m_str_Customer_Query = null;
	protected String m_str_PersonalInfo_Query = null;
	protected String m_str_ConnectionInfo_Query = null;
	protected String m_str_MiscInfo_Query = null;
	protected String m_str_StreetLightInfo_Query = null;
	protected String m_str_BG_Query = null;
	protected ArrayList<String> m_obj_CT_Queries = null;
	protected ArrayList<String> m_obj_OC_Queries = null;
	protected ArrayList<String> m_obj_CabInfo_Queries = null;
	protected ArrayList<String> m_obj_CabDetail_Queries = null;
	protected ArrayList<String> m_obj_Meters_Queries = null;
	protected ArrayList<String> m_obj_StreetLightDetail_Queries = null;

	// ---------------------------------------------------------------- locals of pbl_bln_ValidateActivation before its try block
	protected ArrayList<Integer> al_ErrorList;
	protected String str_ErrorList;
	protected int cableOperator_value;
	protected String str_ActDocID;
	protected int int_NextDocID;
	protected int int_Version;
	protected boolean bln_IsEditingAllowed;
	protected String query;

	/** iDempiere: the result sets of pbl_stc_rst_executeQuery, closed by pvt_vid_closeResultSets */
	private final List<Statement> m_openStatements = new ArrayList<>();

	protected ActivationValidateBase() {
	}

	/** Compiere pbl_cls_DBChecks.pbl_stc_rst_executeQuery: an open ResultSet, null on an SQL error */
	protected ResultSet pbl_stc_rst_executeQuery(String p_str_Query) {
		try {
			Statement st = DB.createStatement();
			m_openStatements.add(st);
			return st.executeQuery(p_str_Query);
		} catch (Exception ex) {
			log.warning(p_str_Query + ": " + ex);
			return null;
		}
	}

	/** iDempiere: closes the statements / result sets opened by pbl_stc_rst_executeQuery */
	protected void pvt_vid_closeResultSets() {
		for (Statement st : m_openStatements)
			DB.close(st);
		m_openStatements.clear();
	}

	/** was pvt_MakeQueryValue (line 7398): 'text' or null (kept as in Compiere: a ' inside the text is not doubled) */
	protected String pvt_MakeQueryValue(String p_str_Val) {
		if (null == p_str_Val || p_str_Val.trim().equals(""))
			return "null";
		return "'" + p_str_Val + "'";
	}

	/** was pvt_NullToZero (line 7407) */
	protected String pvt_NullToZero(String p_str_Val) {
		if (null == p_str_Val || p_str_Val.trim().equals(""))
			return "0";
		return p_str_Val;
	}

	/** was isNumericString (line 7415): only digits (NullPointerException for null, as in Compiere) */
	public static boolean isNumericString(String str) {
		return str.matches("\\d+");
	}

	/** was isNullOrEmpty (deployed Compiere.jar only) */
	protected boolean isNullOrEmpty(String value) {
		return value == null || value.trim().length() == 0 || value.trim().equalsIgnoreCase("NULL");
	}

	/** was getSQLStringValue (deployed Compiere.jar only): 'text' with ' doubled, or NULL */
	protected String getSQLStringValue(String value) {
		return isNullOrEmpty(value) ? "NULL" : "'" + value.replaceAll("'", "''") + "'";
	}

	/** was getSQLNumberValue (deployed Compiere.jar only) */
	protected String getSQLNumberValue(String value) {
		return isNullOrEmpty(value) ? "NULL" : value.trim();
	}

	/** was getSQLDateValue (deployed Compiere.jar only) */
	protected String getSQLDateValue(String value) {
		return isNullOrEmpty(value) ? "NULL" : "to_date('" + value.trim() + "','YYYY-MM-DD')";
	}
}
