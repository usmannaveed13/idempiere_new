package com.lesco.process.process.cu;

import java.util.ArrayList;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.model.MTable;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;

import com.lesco.process.process.cm.ErrorDescription;
import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cu.pbl_cls_OccupantDocument;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_OccupantStateManager</code> (Compiere.jar, decompiled), button Submit (AD_Process
 * 1002443) of window 1001118 "Customer Occupant CNIC Entry Form" (tab occupantNIC, table CU_occupantCNIC):
 * <ul>
 * <li>reads the filter, the occupant row (with the CNIC length / blank / invalid checks computed in SQL), the customer details and the
 * customer master row</li>
 * <li>checks: 2244 CNIC code missing, 2008 CNIC empty, 2009 length not 15, 2242 invalid CNIC (all one digit or not 13 digits), 2242 blank
 * (code 2008 added), 2243 same CNIC as in the master data, 2352 an Occupant CNIC of the customer is already Submitted / Editing Allowed in
 * this billing cycle; an exception gives 2556</li>
 * <li>pbl_cls_OccupantDocument.pbl_bln_InsertInOccupant (document type 170 in the data entry tables) + pbl_bln_Clear, one transaction</li>
 * <li>"Submitted successfully."; the form is reloaded (Compiere: refreshWindow 1..3)</li>
 * </ul>
 * Record_ID: Compiere (Consolidated View) got the CU_PANEL_FILTER_ID; in iDempiere the button is on the child tab occupantNIC, so the
 * CU_OCCUPANTCNIC_ID is mapped to its CU_PANEL_FILTER_ID. Messages: Compiere returned "RtnError: ..." as text; here an error is raised
 * (nothing is saved).
 */
public class OccupantStateManager extends SvrProcess {

	public static final int PROCESS_SUBMIT = 1002443;

	private String m_pvt_str_Errors = "";
	private boolean flag = true;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		ErrorDescription.pbl_bln_PrepareErrors();
		int pid = getProcessInfo().getAD_Process_ID();
		int userId = getAD_User_ID();
		int filterId = filterId(getTable_ID(), getRecord_ID());
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CU_PANEL_FILTER_ID=" + filterId + " user=" + userId);
		if (pid != PROCESS_SUBMIT)
			return "";
		pbl_cls_OccupantDocument doc = new pbl_cls_OccupantDocument(userId);
		try {
			String occupantQuery = "  SELECT  \n   case when  length(replace(OCCUPANT_NIC,'-','')) in(0,1) then 1 else 0 end as Blank_CNIC,  \n    "
					+ "case when length(replace(OCCUPANT_NIC,'-',''))>1  \n     and not(  replace(OCCUPANT_NIC,'-','')<>'0000000000000'  \n    "
					+ "and  replace(OCCUPANT_NIC,'-','')<>'1111111111111' and  replace(OCCUPANT_NIC,'-','')<>'2222222222222' \n    "
					+ "and  replace(OCCUPANT_NIC,'-','')<>'3333333333333' \n    and  replace(OCCUPANT_NIC,'-','')<>'4444444444444' \n    "
					+ "and  replace(OCCUPANT_NIC,'-','')<>'5555555555555' \n     and  replace(OCCUPANT_NIC,'-','')<>'6666666666666' \n    "
					+ "and  replace(OCCUPANT_NIC,'-','')<>'7777777777777' \n    and  replace(OCCUPANT_NIC,'-','')<>'8888888888888' \n    "
					+ "and  replace(OCCUPANT_NIC,'-','')<>'9999999999999') then 1 else 0 end    as Invalid_CNIC , LENGTH(OCCUPANT_NIC) NIC_LENGTH,   "
					+ "LENGTH(   replace(replace(OCCUPANT_NIC,'-',''),' ','')     ) NIC_LENGTH_1 , \n    CU_occupantCNIC.*  \n   FROM  CU_occupantCNIC "
					+ "where CU_PANEL_FILTER_ID = " + filterId + "   \n ";
			doc.pbl_bln_addNewTable("cu_panel_filter", "Select * from cu_panel_filter where CU_PANEL_FILTER_ID=" + filterId);
			doc.pbl_bln_addNewTable(pbl_cls_OccupantDocument.T_OCCUPANT, occupantQuery);
			doc.pbl_bln_addNewTable("cu_panel_detail", "Select * from cu_panel_detail where CU_PANEL_FILTER_ID=" + filterId);
			if (!doc.pbl_bln_StartTransaction())
				throw new AdempiereException("Transaction Could Not be Started");
			boolean ok = pbl_bln_submitOccupant(doc);
			if (ok) {
				ok = doc.pbl_bln_CommitTransaction();
				if (!ok)
					m_pvt_str_Errors = "Submit could not be committed. Nothing was saved.";
				else
					m_pvt_str_Errors = "Submitted successfully.";
			} else {
				doc.pbl_bln_RollbackTransaction();
				if (flag && (m_pvt_str_Errors.isEmpty() || m_pvt_str_Errors.equals("Valid User Information")))
					m_pvt_str_Errors = "Submit failed, nothing was saved. Details are in the server log.";
			}
			if (!ok)
				throw new AdempiereException(m_pvt_str_Errors.trim());
			return m_pvt_str_Errors;
		} finally {
			pbl_cls_Document.pbl_stc_vid_closeOpen();
			ProcessWindowRefresh.refreshAllTabs(getProcessInfo());
		}
	}

	/** Record_ID of the button (CU_OCCUPANTCNIC_ID on the child tab) -&gt; CU_PANEL_FILTER_ID; any other Record_ID is used as it is */
	private int filterId(int tableId, int recId) {
		String table = tableId > 0 ? MTable.getTableName(getCtx(), tableId) : null;
		if (table != null && table.equalsIgnoreCase(pbl_cls_OccupantDocument.T_OCCUPANT)) {
			int id = DB.getSQLValue(null, "SELECT CU_PANEL_FILTER_ID FROM CU_occupantCNIC WHERE CU_OCCUPANTCNIC_ID = ?", recId);
			if (id > 0)
				return id;
		}
		return recId;
	}

	/** was pbl_bln_submitOccupant */
	public boolean pbl_bln_submitOccupant(pbl_cls_OccupantDocument d) {
		if (!d.pbl_bln_isNextRowAvailable("cu_panel_filter")) {
			m_pvt_str_Errors = "filter Detail  Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable(pbl_cls_OccupantDocument.T_OCCUPANT)) {
			m_pvt_str_Errors = "Correction Information Record IN (CU_occupantCNIC ) Not Found !";
			return false;
		}
		if (!d.pbl_bln_isNextRowAvailable("cu_panel_detail")) {
			m_pvt_str_Errors = "cu_panel_detail information Record Not Found !";
			return false;
		}
		String custId = d.pbl_str_getData("cu_panel_detail", "CUSTOMERID");
		d.pbl_bln_addNewTable("tbl_md_customers", "Select * from tbl_md_customers where cust_id=" + custId);
		if (!d.pbl_bln_isNextRowAvailable("tbl_md_customers")) {
			m_pvt_str_Errors = "Customer Record Not Found From Master DB against Cust_ID=" + custId;
			return false;
		}
		if (pbl_bln_ValidateOccupantNIC(d).size() != 0)
			return false;
		boolean ok = d.pbl_bln_InsertInOccupant();
		if (ok) {
			int filterId = 0;
			try {
				filterId = Integer.parseInt(d.pbl_str_getData("cu_panel_detail", "CU_PANEL_FILTER_ID"));
			} catch (Exception ex) {
				log.warning("CU_PANEL_FILTER_ID: " + ex);
			}
			ok = d.pbl_bln_Clear(filterId);
		}
		return ok;
	}

	/** was pbl_bln_ValidateOccupantNIC: the error texts are collected in m_pvt_str_Errors */
	public ArrayList<Integer> pbl_bln_ValidateOccupantNIC(pbl_cls_OccupantDocument d) {
		ArrayList<Integer> al_ErrorList = new ArrayList<>();
		String str_ErrorList = "";
		int int_NIC_Code = -1;
		String T = pbl_cls_OccupantDocument.T_OCCUPANT;
		try {
			int int_lengthCNIC = Integer.parseInt(d.pbl_str_getData(T, "NIC_LENGTH"));
			int int_Invalid_CNIC = Integer.parseInt(d.pbl_str_getData(T, "Invalid_CNIC"));
			int int_Blank_CNIC = Integer.parseInt(d.pbl_str_getData(T, "Blank_CNIC"));
			int int_lengthCNIC_1 = Integer.parseInt(d.pbl_str_getData(T, "NIC_LENGTH_1"));
			int int_Doc_id = Integer.parseInt(d.pbl_str_getData(T, "DOCID"));
			String str_OCCUPANT_NIC = d.pbl_str_getData(T, "OCCUPANT_NIC");
			String str_NIC_Code = d.pbl_str_getData_str(T, "CNIC_CODE");
			if (str_NIC_Code != null)
				int_NIC_Code = Integer.parseInt(str_NIC_Code);
			String str_MD_CUST_ID = d.pbl_str_getData("tbl_md_customers", "CUST_ID");
			String str_MD_CUST_OCCUPANT_NIC = d.pbl_str_getData("tbl_md_customers", "CUST_OCCUPANT_CNIC");
			if (int_NIC_Code == -1) {
				str_ErrorList += "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2244);
				al_ErrorList.add(2244);
			}
			if (str_OCCUPANT_NIC == null || str_OCCUPANT_NIC.trim().equals("")) {
				str_ErrorList += "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2008);
				al_ErrorList.add(2008);
			}
			if (int_lengthCNIC != 15) {
				str_ErrorList += "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2009);
				al_ErrorList.add(2009);
			}
			if (int_Invalid_CNIC != 0 || int_lengthCNIC_1 != 13) {
				str_ErrorList += "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2242);
				al_ErrorList.add(2242);
			}
			if (int_Blank_CNIC != 0) { // kept as in Compiere: text of 2242, code 2008
				str_ErrorList += "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2242);
				al_ErrorList.add(2008);
			}
			// Compiere: a null master CNIC threw a NullPointerException here, which was caught and ignored
			if (str_MD_CUST_OCCUPANT_NIC != null && str_MD_CUST_OCCUPANT_NIC.equals(str_OCCUPANT_NIC)) {
				str_ErrorList += "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2243);
				al_ErrorList.add(2243);
			}
			String checkExistanceInQ = " select count(*) From tbl_doc_index_cu_dataentry \n  inner join tbl_doc_entities_cu_dataentry on "
					+ "doce_doc_id_Ref =doc_id \n  where doce_cust_id_Ref = " + str_MD_CUST_ID + " and tbl_doc_index_cu_dataentry.doc_billcyc_id_ref \n "
					+ " in ( select billcyc_id from tbl_md_billingcycles where tbl_md_billingcycles.billcyc_iscurrent = 1 )\n "
					+ " and doc_doct_id_Ref = 170 and doc_docs_id_Ref in ( 7,18) and doc_id <>" + int_Doc_id;
			d.prt_vid_setQuery(checkExistanceInQ);
			int int_Existance = Integer.parseInt(d.pbl_bln_executeQuery(1));
			if (int_Existance != 0) {
				str_ErrorList += "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2352);
				al_ErrorList.add(2352);
			}
		} catch (Exception p_obj_ex) {
			log.log(Level.WARNING, "ValidateOccupantNIC", p_obj_ex);
			str_ErrorList += "\n" + ErrorDescription.pbl_stc_getCompleteErrorDesc(2556);
			al_ErrorList.add(2556);
		}
		if (!str_ErrorList.trim().equals("")) {
			flag = false;
			m_pvt_str_Errors = str_ErrorList;
		} else {
			m_pvt_str_Errors = "Valid User Information";
		}
		return al_ErrorList;
	}
}
