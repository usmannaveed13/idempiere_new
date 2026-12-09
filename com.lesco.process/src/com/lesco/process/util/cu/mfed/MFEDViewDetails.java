package com.lesco.process.util.cu.mfed;

import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.Env;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_EdGovDocument;
import com.lesco.process.util.cu.pbl_cls_MutiplyingFactorDocument;
import com.lesco.process.util.cu.pbl_cls_NameContactsDocument;
import com.lesco.process.util.cs.Cp52CustomerDetails;

/**
 * Customer Updates Queue (window of CustomerUpdatesFilter), Edit (AD_Process 1000227) and View Details (1000238) of the types 78
 * "Change of Meter Information" and 129 "Change of ED &amp; Govt. Dept":
 * <ul>
 * <li>129: Compiere <code>pbl_cls_CU_ViewDetails.pbl_bln_DelFromEdGov</code> (line 7828), <code>pbl_bln_LoadEdGov</code> (line 3146,
 * Edit, window 1000825) and <code>pbl_bln_LoadEdGovViewDetails</code> (line 3324, View Details, window 1000825), called by
 * CustomerUpdatesFilter.openDocument like the other loaders (window code 10 of pvt_int_editCUDocument / pvt_int_ViewDetailsCUDocument).
 * </li>
 * <li>78: Compiere <code>pbl_cls_CustomerUpdatesFilter.doIt</code> branches 1000227 (lines 50-88) and 1000238 (lines 150-195), which
 * handle "Change of Meter Information" before the generic path: {@link #openMultiplyingFactorFromQueue(int, boolean)}.</li>
 * </ul>
 * Differences to Compiere: the ED &amp; Gov loaders put every statement into the caller's transaction and commit / roll back at the end
 * (Compiere executed them one by one with auto-commit and a "commit"); the customer comes from TBL_DOC_ENTITIES.DOCE_CUST_ID_REF of the
 * document (Compiere: CUSTOMERID of the cuqueue table of the document, which the queue fills from the same column). Kept as in Compiere:
 * the ED &amp; Gov window shows the electricity duty / department code of the highest version of the document, 0 when a value is empty
 * or the row is missing (rs.getInt); the Change of Meter Information Edit has no "Editing Allowed" check and opens on any status.
 */
public class MFEDViewDetails {

	private static final CLogger log = CLogger.getCLogger(MFEDViewDetails.class);

	public static final int WINDOW_MF_EDIT = 1000722;
	public static final int WINDOW_MF_VIEW = 1000724;
	public static final int WINDOW_ED_GOV = 1000825;

	/** CU_NAMECONTACTS_DETAIL_ID of the loaded window (Compiere: m_int_recid, pi.setWindowRecID) */
	public int m_int_recid = 0;

	// ---------------------------------------------------------------- Change of ED & Gov (type 129)

	/** was pbl_cls_CU_ViewDetails.pbl_bln_DelFromEdGov(p_Doc, id) */
	public boolean pbl_bln_DelFromEdGov(pbl_cls_Document p_Doc, int p_int_NameContacts_id) {
		return pbl_cls_EdGovDocument.pbl_bln_DelFromEdGov(p_Doc, p_int_NameContacts_id);
	}

	/**
	 * was pbl_bln_LoadEdGov(p_obj_UserData, p_int_CU_Doc_ID, p_int_CanSubmit) (Queue Edit): window 1000825 with the buttons of the
	 * document status (Submitted: Approve / Reject / Allow Edit, Editing Allowed: Submit, Approved / Rejected: none, other: all).
	 * p_int_CanSubmit is not used (as in Compiere). Commits / rolls back the transaction of d.
	 */
	public boolean pbl_bln_LoadEdGov(pbl_cls_Document d, int p_int_CU_Doc_ID, int p_int_CanSubmit) {
		int documentStatusId = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery("select doc_docs_id_ref from tbl_doc_index where doc_id = " + p_int_CU_Doc_ID);
		char approved = 'Y', reject = 'Y', allowEdit = 'Y', submit = 'Y', flag = 'Y';
		switch (documentStatusId) {
		case 10:
		case 9:
			approved = 'N';
			reject = 'N';
			allowEdit = 'N';
			submit = 'N';
			flag = 'N';
			break;
		case 18:
			approved = 'Y';
			reject = 'Y';
			allowEdit = 'Y';
			submit = 'N';
			flag = 'N';
			break;
		case 7:
			approved = 'N';
			reject = 'N';
			allowEdit = 'N';
			submit = 'Y';
			flag = 'Y';
			break;
		default:
			break;
		}
		return loadEdGov(d, p_int_CU_Doc_ID, approved, reject, allowEdit, submit, flag, true);
	}

	/** was pbl_bln_LoadEdGovViewDetails (Queue View Details): the same, all buttons 'N', no DOC_ID_REF */
	public boolean pbl_bln_LoadEdGovViewDetails(pbl_cls_Document d, int p_int_CU_Doc_ID, int p_int_CanSubmit) {
		return loadEdGov(d, p_int_CU_Doc_ID, 'N', 'N', 'N', 'N', 'N', false);
	}

	private boolean loadEdGov(pbl_cls_Document d, int docId, char approved, char reject, char allowEdit, char submit, char flag,
			boolean withDocId) {
		int customerId = pbl_cls_DBChecks
				.pbl_stc_str_getIntFromSelectQuery("select doce_cust_id_ref from tbl_doc_entities where doce_doc_id_ref = " + docId);
		if (customerId <= 0) { // Compiere: Integer.parseInt(null) threw
			log.warning("No customer for document " + docId);
			return commit(d, false);
		}
		int int_NAME_CONTACTS_DETAIL_ID = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!pbl_bln_DelFromEdGov(d, int_NAME_CONTACTS_DETAIL_ID))
			return commit(d, false);
		ArrayList<String> al_CustDetails;
		try {
			al_CustDetails = Cp52CustomerDetails.loadCustomerDetails(customerId, int_NAME_CONTACTS_DETAIL_ID);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + customerId, e);
			return commit(d, false);
		}
		int int_Cu_ChngEd_Correct_ID = CsSequence.nextId(pbl_cls_EdGovDocument.SEQ_CORRECT);

		// rs.getInt: 0 when the value is empty or there is no row
		Map<String, Object> r = pbl_cls_DBChecks.pbl_stc_map_firstRow(" SELECT UCI_ELECTRICITYDUTY, UMI_GDC_ID_REF " + " FROM tbl_ConnectionInfo "
				+ " inner join TBL_MISCINFO on UMI_DOC_ID_REF = UCI_DOC_ID_REF "
				+ " WHERE  UCI_VERSION = (select max(UCI_VERSION) FROM tbl_ConnectionInfo WHERE UCI_DOC_ID_REF =" + docId + " ) AND "
				+ " UMI_VERSION = (select max(UMI_VERSION) FROM TBL_MISCINFO WHERE UMI_DOC_ID_REF = " + docId + ")" + " AND UCI_DOC_ID_REF = "
				+ docId);
		int electricityDuty = pbl_cls_DBChecks.getInt(r, "UCI_ELECTRICITYDUTY");
		int govtDepartmentCode = pbl_cls_DBChecks.getInt(r, "UMI_GDC_ID_REF");

		String insertQuery1 = "insert into Cu_ChngEd_Correct (AD_CLIENT_ID," + "AD_ORG_ID," + "ISACTIVE," + "CREATED," + "UPDATED,"
				+ "CREATEDBY," + "UPDATEDBY, " + "CU_CHNGED_CORRECT_ID," + "CU_NAMECONTACTS_DETAIL_ID, " + "ELECTRICITYDUTY,"
				+ "GOVTDEPARTMENTCODE, FLAG" + (withDocId ? ",DOC_ID_REF" : "") + ") " + "values(0, 0, 'Y', sysdate, sysdate, 0, 0,"
				+ int_Cu_ChngEd_Correct_ID + ", " + int_NAME_CONTACTS_DETAIL_ID + "," + electricityDuty + "," + govtDepartmentCode + ",'" + flag
				+ "'" + (withDocId ? "," + docId : "") + " )";
		String insertQuery2 = "insert into Cu_ChngEd_Buttons ( CU_NAMECONTACTS_DETAIL_ID, CU_CHNGED_BUTTONS_ID, " + "SUBMIT, APPROVE, REJECT, "
				+ "ALLOWEDIT, CREATED, UPDATED, " + "ISACTIVE, AD_CLIENT_ID, AD_ORG_ID, " + "CREATEDBY, UPDATEDBY)" + "values("
				+ int_NAME_CONTACTS_DETAIL_ID + ", " + CsSequence.nextId(pbl_cls_EdGovDocument.SEQ_BUTTONS) + " ,'" + submit + "','" + approved
				+ "','" + reject + "','" + allowEdit + "', sysdate, sysdate, 'Y'," + "0, 0, 0, 0)";

		boolean bln_IsInserted = true;
		if (al_CustDetails != null) {
			for (String sql : al_CustDetails) {
				if (bln_IsInserted)
					bln_IsInserted = d.pbl_bln_AddToTransaction(sql);
			}
		}
		if (bln_IsInserted)
			bln_IsInserted = d.pbl_bln_AddToTransaction(insertQuery1);
		if (bln_IsInserted)
			bln_IsInserted = d.pbl_bln_AddToTransaction(insertQuery2);
		return commit(d, bln_IsInserted);
	}

	/** Compiere committed what was done; here: commit when every statement worked, else rollback */
	private static boolean commit(pbl_cls_Document d, boolean ok) {
		if (ok)
			return d.pbl_bln_CommitTransaction();
		d.pbl_bln_RollbackTransaction();
		return false;
	}

	// ---------------------------------------------------------------- Change of Meter Information (type 78)

	/**
	 * was pbl_cls_CustomerUpdatesFilter.doIt, "Change of Meter Information" branch of Edit (1000227, window 1000722) and View Details
	 * (1000238, window 1000724): the ticked cuqueue row of the filter is loaded with
	 * pbl_cls_MutiplyingFactorDocument.pbl_bln_editViewMultiplyingFactorFromCustID and its window is opened. Call it before the generic
	 * path (and before the "Editing Allowed" check, which Compiere did not make for this type) when UPDATETYPE is "Change of Meter
	 * Information". Messages of Compiere: "Change of Meter Information is not Open", "Transaction could'nt be start....".
	 */
	public static String openMultiplyingFactorFromQueue(int filterId, boolean edit) {
		try {
			Map<String, Object> row = pbl_cls_DBChecks
					.pbl_stc_map_firstRow("select CUSTOMERID, DOC_ID, STATUS from CUQUEUE where SELECTED='Y' and CUQUEUE_FILTER_ID =" + filterId);
			if (row == null)
				throw new AdempiereException("No Record Selected !");
			int int_cust_id = pbl_cls_DBChecks.getInt(row, "CUSTOMERID");
			int int_doc_id = pbl_cls_DBChecks.getInt(row, "DOC_ID");
			String str_Status = row.get("STATUS") == null ? null : row.get("STATUS").toString();

			pbl_cls_MutiplyingFactorDocument obj_UserDocM = new pbl_cls_MutiplyingFactorDocument(Env.getAD_User_ID(Env.getCtx()));
			if (!obj_UserDocM.pbl_bln_StartTransaction())
				throw new AdempiereException("Transaction could'nt be start....");
			boolean ok;
			try {
				ok = obj_UserDocM.pbl_bln_editViewMultiplyingFactorFromCustID(int_cust_id, int_doc_id, str_Status);
			} catch (RuntimeException e) {
				log.log(Level.WARNING, "Change of Meter Information " + int_doc_id, e);
				ok = false;
			}
			if (ok)
				ok = obj_UserDocM.pbl_bln_CommitTransaction();
			else
				obj_UserDocM.pbl_bln_RollbackTransaction();
			if (!ok)
				throw new AdempiereException("Change of Meter Information is not Open");
			BillInstalmentWindow.open(edit ? WINDOW_MF_EDIT : WINDOW_MF_VIEW, pbl_cls_MutiplyingFactorDocument.T_DETAIL,
					"CU_NAMECONTACTS_DETAIL_ID", obj_UserDocM.m_int_recid);
			return "";
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
		}
	}
}
