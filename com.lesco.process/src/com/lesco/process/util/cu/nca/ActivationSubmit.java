package com.lesco.process.util.cu.nca;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.ProcessInfo;
import org.compiere.util.DB;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.cu.pbl_cls_ConnectionActivationDocument;

/**
 * Port of the button "Submit" (AD_Process 1000074, submitconnectionactivation) of window 1000287 "New Connection Activation": Compiere
 * <code>org.compiere.lesco.CUStateManager</code> doIt branch 1000074, pbl_bln_submitConnectionActivation, pbl_bln_ValidateActivation,
 * pvt_MakeQueryValue, pvt_NullToZero, isNumericString, pbl_bln_MeterCodesCheck.
 * <p>
 * <b>Source:</b> the deployed class in C:\Compiere2\lib\Compiere.jar (CUStateManager.class 2026-09-11, decompiled to
 * D:\lesco_fixes\compiere_decompiled\nca_sub) is newer than E:\lesco\CUStateManager.java (Oct 2025). It has more checks (2254 load &lt; 1,
 * load "0" = empty, 2587 meter no already installed, 2594 / 2595 net metering, FNC_GEN_CHECK_STR, 2262 EV charging station data),
 * TBL_EVCS_DETAILS and a new TBL_NMADVANCEUNITS insert, UCI_DT_ID_REF in tbl_connectioninfo and UMI_CTA_ID_REF = 0 when not net metering.
 * The deployed version is what runs in Compiere, so it is the one ported (same checks, order, SQL text, error codes).
 * <p>
 * Flow (as Compiere): the window rows are read (newactivation, cus_attributes, act_connectioninfo, act_othercharges, act_capitalcost,
 * act_bankgurantee, act_noofmeters, act_streetlightcategory, act_preapprovalinfo); every tab must have a row; the validation collects all
 * errors and builds the insert queries; when there is no error, one transaction deletes the earlier rows of this DOC_ID in the TBL_*
 * document tables, inserts the new rows, updates TBL_DOC_INDEX to type 3 / status 18 (Submitted) and writes TBL_DOC_HISTORY. The window
 * rows are NOT deleted (pbl_bln_DeleteFromActWindow is commented out in Compiere) and the window is closed.
 * <p>
 * Compiere quirks kept:
 * <ul>
 * <li>a validation error message ends with "Records Missing" (doIt added it whenever the submit returned false)</li>
 * <li>the checks run in one try block: an exception (e.g. an unparsable number, isNumericString(null)) stops the remaining checks and
 * adds 2556</li>
 * <li>industrial meter type 3 (MDI): mu_industrialmeters is read with CU_NAMECONTACTS_DETAIL_ID = NEWACTIVATION_ID and the first query
 * does not select METERRANGE, so the meter code of the MDI meter of the first row stays empty (2078)</li>
 * <li>the bank guarantee branch reads SecDate from the security payment date, ID columns are put unquoted into the SQL, texts with a '
 * are not escaped (pvt_MakeQueryValue)</li>
 * </ul>
 * Intended differences: errors are an AdempiereException (Compiere "RtnError: ..."); when the validation passed but a statement of the
 * transaction failed Compiere showed "Submitted successfully!\nRecords Missing" although nothing was saved, here "Submit failed, nothing
 * was saved..." is shown; a failed commit is reported as a failure (Compiere ignored the result). Open result sets are closed after the
 * validation. pbl_bln_MeterCodesCheck is ported but not called (its only call is in commented-out code, as in Compiere).
 */
public class ActivationSubmit extends ActivationValidateInserts {

	public static final int PROCESS_SUBMIT = 1000074;

	/** true when pbl_bln_ValidateActivation found no error (to tell a failed transaction from a validation error) */
	private boolean m_bln_Validated = false;

	public ActivationSubmit(int userId, int newActivationId) {
		m_User_ID = userId;
		m_int_recID = newActivationId;
	}

	/**
	 * Button Submit (1000074): Compiere CUStateManager.doIt branch 1000074. Record_ID of the Buttons tab = NEWACTIVATION_ID.
	 *
	 * @return "Submitted successfully!" (the window is closed)
	 * @throws AdempiereException with Compiere's error texts
	 */
	public static String submit(ProcessInfo pi, int newActivationId, int userId) {
		ErrorDescription.pbl_bln_PrepareErrors();
		ActivationSubmit sm = new ActivationSubmit(userId, newActivationId);
		if (log.isLoggable(Level.INFO))
			log.info("Submit Connection Activation NEWACTIVATION_ID=" + newActivationId + " user=" + userId);
		try {
			pbl_cls_ConnectionActivationDocument obj_UserDoc = new pbl_cls_ConnectionActivationDocument(userId);
			int int_Act_ID = newActivationId;
			obj_UserDoc.pbl_bln_addNewTable("newactivation", "Select * from newactivation where NEWACTIVATION_ID=" + int_Act_ID);
			obj_UserDoc.pbl_bln_addNewTable("cus_attributes", "Select * from cus_attributes where NEWACTIVATION_ID=" + int_Act_ID);
			obj_UserDoc.pbl_bln_addNewTable("act_connectioninfo", "Select * from act_connectioninfo where NEWACTIVATION_ID=" + int_Act_ID);
			obj_UserDoc.pbl_bln_addNewTable("act_othercharges", "Select * from act_othercharges where NEWACTIVATION_ID=" + int_Act_ID);
			obj_UserDoc.pbl_bln_addNewTable("act_capitalcost", "Select * from act_capitalcost where NEWACTIVATION_ID=" + int_Act_ID);
			obj_UserDoc.pbl_bln_addNewTable("act_bankgurantee", "Select act_bankgurantee.*,CASE WHEN EXPIRY_DATE = (ADD_MONTHS(START_DATE,36)-1) "
					+ "Then 1 else 0 end CResult from act_bankgurantee where NEWACTIVATION_ID=" + int_Act_ID);
			obj_UserDoc.pbl_bln_addNewTable("act_noofmeters", "Select * from act_noofmeters where NEWACTIVATION_ID=" + int_Act_ID);
			obj_UserDoc.pbl_bln_addNewTable("act_streetlightcategory",
					"Select * from act_streetlightcategory where NEWACTIVATION_ID=" + int_Act_ID);
			obj_UserDoc.pbl_bln_addNewTable("act_preapprovalinfo", "Select * from act_preapprovalinfo where NEWACTIVATION_ID=" + int_Act_ID);

			boolean bln_IsAdded = sm.pbl_bln_submitConnectionActivation(obj_UserDoc, int_Act_ID);
			if (!bln_IsAdded) {
				if (sm.m_bln_Validated) // validation passed, a statement / the commit failed: Compiere showed "Submitted successfully!"
					throw new AdempiereException("Submit failed, nothing was saved. Details are in the server log.");
				sm.m_pvt_str_Errors += "\nRecords Missing"; // kept as in Compiere doIt
				throw new AdempiereException(sm.m_pvt_str_Errors.trim());
			}
			BillInstalmentWindow.closeAfterSubmit(pi, sm.m_pvt_str_Errors); // Compiere: m_obj_pi.setCloseWindow()
			return sm.m_pvt_str_Errors;
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}

	/** was pbl_bln_submitConnectionActivation (E:\lesco line 903; deployed jar adds the TBL_EVCS_DETAILS delete) */
	public boolean pbl_bln_submitConnectionActivation(pbl_cls_ConnectionActivationDocument p_obj_UserData, int int_Act_ID) {
		if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("newactivation"))) {
			m_pvt_str_Errors = "Application Information Record Not Found !";
			return false;
		} else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("act_connectioninfo"))) {
			m_pvt_str_Errors = "Personal Information Record Not Found !";
			return false;
		} else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("act_othercharges"))) {
			m_pvt_str_Errors = "Other Charges Record Not Found !";
			return false;
		} else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("act_capitalcost"))) {
			m_pvt_str_Errors = "Capital Cost and Security Record Not Found !";
			return false;
		} else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("act_bankgurantee"))) {
			m_pvt_str_Errors = "Bank Guarantee Record Not Found !";
			return false;
		} else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("act_noofmeters"))) {
			m_pvt_str_Errors = "No of Meters / Sets Record Not Found !";
			return false;
		} else if (!(p_obj_UserData.pbl_bln_isNextRowAvailable("act_preapprovalinfo"))) {
			m_pvt_str_Errors = "Pre-Approval Information Record Not Found !";
			return false;
		}

		ArrayList<Integer> obj_ErrorList = this.pbl_bln_ValidateActivation(p_obj_UserData, int_Act_ID);
		if (0 != obj_ErrorList.size())
			return false;
		m_bln_Validated = true;

		String str_Curr_Doc_ID = p_obj_UserData.pbl_str_getData("newactivation", "DOC_ID");
		ArrayList<String> obj_DelPrevDoc_Queries = new ArrayList<String>();
		obj_DelPrevDoc_Queries.add("delete from tbl_customer where ucust_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_personalinfo where upi_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_meterdetails where ucmd_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_connectioninfo where uci_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_miscinfo where umi_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_streetlightdetail where ucsld_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_streetlightinfo where ucsli_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_customertypedetail where uctd_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_otherchargesdetails where ucocd_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_doc_entities where doce_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_cabledetail where ucabd_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_cableinfo where ucabi_doc_id_ref=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from TBL_NMADVANCEUNITS where NM_DOC_ID_REF=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from TBL_EVCS_DETAILS where UEV_DOC_ID_REF=" + str_Curr_Doc_ID);
		obj_DelPrevDoc_Queries.add("delete from tbl_bankgurantee where bg_doc_id_ref=" + str_Curr_Doc_ID);
		// kept as in Compiere: TBL_BILLINSTALLMENT rows of an earlier submit of this DOC_ID are not deleted

		if (!p_obj_UserData.pbl_bln_StartTransaction()) {
			log.warning("Connection to Server Could Not be Created");
			return false;
		}
		// deleting the earlier rows of this document
		for (String q : obj_DelPrevDoc_Queries)
			if (!add(p_obj_UserData, q, "Prev Document Record Deleting"))
				return false;
		if (!add(p_obj_UserData, m_str_Customer_Query, "Customer"))
			return false;
		if (!add(p_obj_UserData, m_str_PersonalInfo_Query, "PersonalInfo"))
			return false;
		if (!add(p_obj_UserData, m_str_ConnectionInfo_Query, "ConnectionInfo"))
			return false;
		if (!add(p_obj_UserData, m_str_MiscInfo_Query, "MiscInfo"))
			return false;
		if (!addAll(p_obj_UserData, m_obj_CT_Queries, "CustomerTypeDetail"))
			return false;
		if (!addAll(p_obj_UserData, m_obj_OC_Queries, "OtherCharges / instalments / bank guarantee / net metering / EVCS"))
			return false;
		if (!addAll(p_obj_UserData, m_obj_Meters_Queries, "MeterDetails"))
			return false;
		if (null != m_str_StreetLightInfo_Query && !(m_str_StreetLightInfo_Query.trim().equals("")))
			if (!add(p_obj_UserData, m_str_StreetLightInfo_Query, "StreetLightInfo"))
				return false;
		if (!addAll(p_obj_UserData, m_obj_StreetLightDetail_Queries, "StreetLightDetail"))
			return false;
		if (!addAll(p_obj_UserData, m_obj_CabInfo_Queries, "CableInfo"))
			return false;
		if (!addAll(p_obj_UserData, m_obj_CabDetail_Queries, "CableDetail"))
			return false;
		if (!add(p_obj_UserData, m_str_Doc_Query, "Document"))
			return false;
		if (!add(p_obj_UserData, m_str_Entities_Query, "Entities"))
			return false;
		if (!add(p_obj_UserData, m_str_History_Query, "History"))
			return false;
		// Compiere: Bank Guarantee m_str_BG_Query is not added here (it is in m_obj_OC_Queries); DeleteFromActWindow is commented out
		return p_obj_UserData.pbl_bln_CommitTransaction();
	}

	/** one statement of the submit transaction; on failure rollback (as each Compiere block) */
	private boolean add(pbl_cls_ConnectionActivationDocument d, String q, String what) {
		if (d.pbl_bln_AddToTransaction(q))
			return true;
		log.warning(what + " Data Could Not be Inserted: " + q);
		d.pbl_bln_RollbackTransaction();
		return false;
	}

	private boolean addAll(pbl_cls_ConnectionActivationDocument d, ArrayList<String> qs, String what) {
		if (null == qs)
			return true;
		for (String q : qs)
			if (!add(d, q, what))
				return false;
		return true;
	}

	/**
	 * was pbl_bln_ValidateActivation (E:\lesco lines 2500-7397; ported from the deployed jar, decompiled lines 1578-4497): all checks of
	 * the window. Returns the error codes; the texts are in m_pvt_str_Errors ("Submitted successfully!" when there is none). The checks are
	 * in the ActivationValidate* parts, in the Compiere order.
	 */
	public ArrayList<Integer> pbl_bln_ValidateActivation(pbl_cls_ConnectionActivationDocument p_obj_UserData, int int_ParentLink_ID) {
		al_ErrorList = new ArrayList<Integer>();
		cableOperator_value = 0;
		str_ActDocID = p_obj_UserData.pbl_str_getData("newactivation", "DOC_ID");
		int_NextDocID = 0;
		int_Version = 0;
		bln_IsEditingAllowed = false;
		if (!(str_ActDocID != null && !str_ActDocID.trim().equals(""))) {
			// Document ID not found (Compiere: no text, only the code)
			al_ErrorList.add(2000);
			return al_ErrorList;
		}
		int_NextDocID = Integer.parseInt(str_ActDocID);
		int int_AllowEdit_DocS_ID = com.lesco.process.util.cu.pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id",
				"docs_name", "Editing Allowed");
		int int_docs_id = com.lesco.process.util.cu.pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "doc_docs_id_ref", "doc_id",
				int_NextDocID);
		int_Version = com.lesco.process.util.cu.pbl_cls_DBChecks.pbl_stc_int_getStatus("tbl_doc_index", "doc_currentversion", "doc_id",
				int_NextDocID);
		if (int_AllowEdit_DocS_ID == int_docs_id) {
			++int_Version;
			bln_IsEditingAllowed = true;
		}
		m_obj_Meters_Queries = new ArrayList<String>();
		m_obj_CT_Queries = new ArrayList<String>();
		m_obj_OC_Queries = new ArrayList<String>();
		m_obj_CabInfo_Queries = new ArrayList<String>();
		m_obj_CabDetail_Queries = new ArrayList<String>();
		m_obj_StreetLightDetail_Queries = new ArrayList<String>();
		str_ErrorList = "";
		query = "";

		try {
			pvt_vid_ValidateGeneral(p_obj_UserData, int_ParentLink_ID);
			pvt_vid_ValidateCharges(p_obj_UserData, int_ParentLink_ID);
			pvt_vid_ValidateMeters(p_obj_UserData, int_ParentLink_ID);
			pvt_vid_ValidateIndMeters(p_obj_UserData, int_ParentLink_ID);
			pvt_vid_ValidateStreetLight(p_obj_UserData, int_ParentLink_ID);
			pvt_vid_BuildDocumentQueries(p_obj_UserData, int_ParentLink_ID);
		} catch (Exception p_obj_ex) {
			log.log(Level.SEVERE, "pbl_bln_ValidateActivation NEWACTIVATION_ID=" + m_int_recID, p_obj_ex);
			str_ErrorList = str_ErrorList + "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2556);
			al_ErrorList.add(2556);
		} finally {
			pvt_vid_closeResultSets();
		}

		if (str_ErrorList != null && !str_ErrorList.trim().equals("")) {
			flag = false;
			m_pvt_str_Errors = str_ErrorList;
		} else {
			m_pvt_str_Errors = "Submitted successfully!";
		}
		return al_ErrorList;
	}

	/** was pbl_bln_MeterCodesCheck (line 7420): 4th character of the meter codes against a time-of-use tariff; 0 = valid, 1..8 = error */
	public int pbl_bln_MeterCodesCheck(int tariff, String meterCode1, String meterCode2, String meterCode3, String meterCode4) {
		int Tariff_CODE = 0;
		int NoOfTimeSlices = 0;
		char Char4for1 = 'a', Char4for2 = 'a', Char4for3 = 'a', Char4for4 = 'a';
		if (meterCode1 != null && !meterCode1.equals(""))
			Char4for1 = meterCode1.charAt(3);
		if (meterCode2 != null && !meterCode2.equals(""))
			Char4for2 = meterCode2.charAt(3);
		if (meterCode3 != null && !meterCode3.equals(""))
			Char4for3 = meterCode3.charAt(3);
		if (meterCode4 != null && !meterCode4.equals(""))
			Char4for4 = meterCode4.charAt(3);
		String sql = "select TRF_CODE,TRF_NOOFTIMESLICES from tbl_md_tariffs where TRF_ID=" + tariff;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement(sql, null);
			rs = ps.executeQuery();
			if (rs.next()) {
				Tariff_CODE = rs.getInt(1);
				NoOfTimeSlices = rs.getInt(2);
			}
		} catch (Exception e) {
			log.warning(sql + ": " + e);
		} finally {
			DB.close(rs, ps);
		}
		if (NoOfTimeSlices > 1) {
			if (Tariff_CODE != 47 && Tariff_CODE != 53) {
				if (Char4for2 != '4' && Char4for2 != '6')
					return 1;
				if ((Char4for1 != '3' && Char4for1 != '5'))
					return 2;
				if (Char4for3 != 'a' && (Char4for3 != '3' && Char4for3 != '5'))
					return 2;
				if (Char4for4 != 'a' && (Char4for4 != '3' && Char4for4 != '5'))
					return 2;
				if (Char4for2 == '4' && Char4for1 != '3' && (Char4for3 != 'a' && Char4for3 != '3') && (Char4for4 != 'a' && Char4for4 != '3'))
					return 3;
				if (Char4for2 == '6' && Char4for1 != '5' && (Char4for3 != 'a' && Char4for3 != '5') && (Char4for4 != 'a' && Char4for4 != '5'))
					return 4;
			} else if (Tariff_CODE == 47 || Tariff_CODE == 53) {
				if (Char4for1 != '4' && Char4for1 != '6')
					return 5;
				if ((Char4for2 != '3' && Char4for2 != '5'))
					return 6;
				if (Char4for3 != 'a' && (Char4for3 != '3' && Char4for3 != '5'))
					return 6;
				if (Char4for4 != 'a' && (Char4for4 != '3' && Char4for4 != '5'))
					return 6;
				if (Char4for1 == '4' && Char4for2 != '3' && (Char4for3 != 'a' && Char4for3 != '3') && (Char4for4 != 'a' && Char4for4 != '3'))
					return 7;
				if (Char4for1 == '6' && Char4for2 != '5' && (Char4for3 != 'a' && Char4for3 != '5') && (Char4for4 != 'a' && Char4for4 != '5'))
					return 8;
			}
		}
		return 0;
	}
}
