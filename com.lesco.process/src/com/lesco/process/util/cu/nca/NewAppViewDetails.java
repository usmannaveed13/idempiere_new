package com.lesco.process.util.cu.nca;

import java.util.ArrayList;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_NewApplicationDocument;

/**
 * Port of the New Connection Application part of Compiere <code>org.compiere.lesco.pbl_cls_CU_ViewDetails</code> (E:\lesco; same in the
 * deployed Compiere.jar): View Details of a queue row of document type 2 "New Connection Application" in the Customer Updates Queue
 * (process 1000238; Compiere pbl_cls_CustomerUpdatesFilter.pvt_int_ViewDetailsCUDocument, return 1 = window 1000321 "New Connection
 * Application(RO)").
 * <ul>
 * <li>pbl_bln_DelFromAppWindow (line 7973) / pbl_bln_DeleteFromAppWindow (line 7580): the 4 window tables of one NEWAPPLICATION_ID</li>
 * <li>pbl_bln_LoadNewAppFromDoc (line 6103): the document (current version) is copied into NEWAPPLICATION / NEW_PERSONALINFO /
 * NEW_BUTTONS / NEW_CUS_ATTRIBUTES, commit or rollback</li>
 * </ul>
 * Kept as in Compiere: DelFromAppWindow is called with the CUQUEUE_FILTER_ID (it deletes nothing useful); LoadNewAppFromDoc first deletes
 * the rows of the brand-new id; NEW_BUTTONS gets no DOC_ID / status (the table has no such columns). Compiere had no Edit branch for this
 * type ("Edit CU Window cannot Be Opened").
 * <p>
 * Differences: Compiere did not set m_int_recid in LoadNewAppFromDoc, so window 1000321 was started with record id 0; here it is the new
 * NEWAPPLICATION_ID and the window opens on it. A failed copy returns false (Compiere rolled back and still returned true). Ids from the
 * Oracle sequences NEWAPPLICATION_SEQ, NEW_PERSONALINFO_SEQ, NEW_BUTTONS_SEQ, NEW_CUS_ATTRIBUTES_SEQ (one value per row; Compiere counted
 * up from one value). ' in text values doubled.
 */
public class NewAppViewDetails {

	private static final CLogger log = CLogger.getCLogger(NewAppViewDetails.class);

	/** TBL_DOC_TYPES "New Connection Application" */
	public static final int DOCT_NEW_APPLICATION = 2;
	/** window "New Connection Application(RO)" */
	public static final int WINDOW_VIEW = 1000321;
	public static final String KEY = "NEWAPPLICATION_ID";

	/** the new NEWAPPLICATION_ID (window record to open) */
	public int m_int_recid = 0;

	/**
	 * Queue Edit (1000227) / View Details (1000238) for a document of type 2: Compiere pvt_int_ViewDetailsCUDocument branch + window start.
	 * The caller (CustomerUpdatesFilter.openDocument) calls pbl_cls_Document.pbl_stc_vid_closeOpen() in its finally.
	 */
	public static String openFromQueue(int filterId, int docId, boolean edit) {
		if (edit) // Compiere pvt_int_editCUDocument has no branch for New Connection Application
			throw new AdempiereException("Edit CU Window cannot Be Opened");
		pbl_cls_Document doc = new pbl_cls_Document();
		if (!doc.pbl_bln_StartTransaction())
			throw new AdempiereException("View Details Window Cannot Be Opened: Transaction Could not be Started!");
		NewAppViewDetails v = new NewAppViewDetails();
		boolean ok = v.pbl_bln_DelFromAppWindow(doc, filterId) && v.pbl_bln_LoadNewAppFromDoc(doc, docId);
		if (!ok) {
			doc.pbl_bln_RollbackTransaction();
			throw new AdempiereException("View Details Window Cannot Be Opened. Details are in the server log.");
		}
		// Compiere: pi.setWindowRecID(m_int_recid) + "StartWindowFromProcess: 1000321"
		BillInstalmentWindow.open(WINDOW_VIEW, pbl_cls_NewApplicationDocument.T_APP, KEY, v.m_int_recid);
		return "";
	}

	/** was pbl_bln_DelFromAppWindow(p_Doc, p_int_recID) */
	public boolean pbl_bln_DelFromAppWindow(pbl_cls_Document p_Doc, int p_int_recID) {
		return delete(p_Doc, p_int_recID, " =");
	}

	/** was pbl_bln_DeleteFromAppWindow(p_Doc, int_NewApplication_ID) */
	public boolean pbl_bln_DeleteFromAppWindow(pbl_cls_Document p_Doc, int int_NewApplication_ID) {
		return delete(p_Doc, int_NewApplication_ID, " = ");
	}

	private static boolean delete(pbl_cls_Document d, int id, String eq) {
		boolean ok = true;
		for (String t : new String[] { "newapplication", "new_cus_attributes", "new_personalinfo", "new_buttons" }) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction("delete from " + t + " where NEWAPPLICATION_ID" + eq + id);
		}
		return ok;
	}

	/** was pbl_bln_LoadNewAppFromDoc(p_obj_UserData, p_int_CU_Doc_ID); commits when everything worked */
	public boolean pbl_bln_LoadNewAppFromDoc(pbl_cls_Document d, int p_int_CU_Doc_ID) {
		int ver = pbl_cls_DBChecks.pbl_stc_str_getIntFromSelectQuery("select doc_currentversion from tbl_doc_index where doc_id=" + p_int_CU_Doc_ID);
		int int_NewApplication_ID = CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_NEWAPPLICATION);

		d.pbl_bln_addNewTable("tbl_customer", "select * from tbl_customer where ucust_doc_id_ref=" + p_int_CU_Doc_ID + "  and ucust_version=" + ver);
		d.pbl_bln_addNewTable("tbl_personalinfo", "select * from tbl_personalinfo where upi_doc_id_ref=" + p_int_CU_Doc_ID + " and UPI_VERSION=" + ver);
		d.pbl_bln_addNewTable("tbl_connectioninfo",
				"select * from tbl_connectioninfo where uci_doc_id_ref=" + p_int_CU_Doc_ID + " and uci_version=" + ver);
		d.pbl_bln_addNewTable("tbl_miscinfo", "select * from tbl_miscinfo where umi_doc_id_ref=" + p_int_CU_Doc_ID + " and umi_version=" + ver);
		d.pbl_bln_addNewTable("tbl_customertypedetail",
				"select * from tbl_customertypedetail where uctd_doc_id_ref=" + p_int_CU_Doc_ID + " and UCTD_VERSION=" + ver);

		String[] need = { "tbl_customer", "tbl_personalinfo", "tbl_connectioninfo", "tbl_miscinfo" };
		for (String t : need) {
			if (!d.pbl_bln_isNextRowAvailable(t)) {
				log.warning("No Document Record Available against Given Document(" + t + ") doc_id=" + p_int_CU_Doc_ID);
				return false;
			}
		}

		String str_CONNECTIONTYPE = s(d, "tbl_customer", "UCUST_CONNECTIONTYPE_REF");
		if ("3".equals(str_CONNECTIONTYPE))
			str_CONNECTIONTYPE = "2";
		String pi = "tbl_personalinfo", ci = "tbl_connectioninfo", mi = "tbl_miscinfo";
		String str_CopyQuery1 = "Insert into newapplication (NEWAPPLICATION_ID,APPLICATIONNO,APPLICATIONDATE,CORPORATEID,CONNECTIONTYPE,TARIFF,"
				+ "LOAD,NEIGHBORREFERENCENO,NOOFACS,NOOFTVSETS,CUSTOMERTYPE,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY,"
				+ "ACR_DOC_ID_REF) values(" + int_NewApplication_ID + "," + q(s(d, pi, "UPI_APPLICATIONNO")) + "," + "to_date('"
				+ s(d, pi, "UPI_APPLICATIONDATE") + "','YYYY-MM-DD')," + s(d, "tbl_customer", "UCUST_CORPORATE_ID") + "," + str_CONNECTIONTYPE
				+ "," + s(d, ci, "UCI_TRF_ID_REF") + "," + s(d, ci, "UCI_LOAD") + "," + q(s(d, pi, "UPI_NEIGHBOURREFNO")) + ","
				+ s(d, mi, "UMI_NOOFACS") + "," + s(d, mi, "UMI_NOOFTVSETS") + "," + s(d, mi, "UMI_CTA_ID_REF") + ","
				+ "0,0,'Y',sysdate,sysdate,0,0," + p_int_CU_Doc_ID + ")";

		ArrayList<String> al_CTD_Quries = new ArrayList<>();
		while (d.pbl_bln_isNextRowAvailable("tbl_CustomerTypeDetail")) {
			int cus_attributes_id = CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_NEW_CUS_ATTRIBUTES); // Compiere: id++
			al_CTD_Quries.add("insert into new_cus_attributes(NEW_CUS_ATTRIBUTES_ID,NEWAPPLICATION_ID,ATTRIBUTE,VALUE,CUSTOMERTYPE,AD_CLIENT_ID,"
					+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + cus_attributes_id + "," + int_NewApplication_ID + ","
					+ s(d, "tbl_CustomerTypeDetail", "UCTD_CTA_ID_REF") + "," + s(d, "tbl_CustomerTypeDetail", "UCTD_CAV_ID_REF") + ","
					+ s(d, mi, "UMI_CTA_ID_REF") + "," + "0,0,'Y',sysdate,sysdate,0,0)");
		}

		int int_New_PersonalInfo_ID = CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_NEW_PERSONALINFO);
		String str_CopyQuery2 = "Insert into new_personalinfo (NEWAPPLICATION_ID,PERSONALINFO_ID,NAME,RELATIONTYPE,RELATIONNAME,PRESENTOCCUPANT,"
				+ "ADDRESSLINE1,ADDRESSLINE2,CITY,AREA,BLOCK,PHONE,CELL,FAX,EMAIL,NIC,GSTNO,NTN,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,"
				+ "CREATEDBY,UPDATEDBY) values(" + int_NewApplication_ID + "," + int_New_PersonalInfo_ID + "," + q(s(d, pi, "UPI_NAME")) + ","
				+ s(d, pi, "UPI_RELATIONTYPE_REF") + "," + q(s(d, pi, "UPI_RELATIONNAME")) + "," + q(s(d, mi, "UMI_PRESENTOCCUPANT")) + ","
				+ q(s(d, pi, "UPI_ADDRESS1")) + "," + q(s(d, pi, "UPI_ADDRESS2")) + "," + s(d, pi, "UPI_CTY_ID_REF") + ","
				+ s(d, pi, "UPI_AREA_AB_ID_REF") + "," + s(d, pi, "UPI_BLOCK_AB_ID_REF") + "," + q(s(d, pi, "UPI_PHONE")) + ","
				+ q(s(d, pi, "UPI_CELL")) + "," + q(s(d, pi, "UPI_FAX")) + "," + q(s(d, pi, "UPI_EMAIL")) + "," + q(s(d, pi, "UPI_NIC")) + ","
				+ q(s(d, pi, "UPI_GST")) + "," + q(s(d, pi, "UPI_NTN")) + "," + "0,0,'Y',sysdate,sysdate,0,0)";

		int int_New_Buttons_ID = CsSequence.nextId(pbl_cls_NewApplicationDocument.SEQ_NEW_BUTTONS);
		String str_CopyQuery3 = "Insert into new_buttons (NEWAPPLICATION_ID,new_buttons_id,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,"
				+ "CREATEDBY,UPDATEDBY) values(" + int_NewApplication_ID + "," + int_New_Buttons_ID + "," + "0,0,'Y',sysdate,sysdate,0,0)";

		boolean ok = pbl_bln_DeleteFromAppWindow(d, int_NewApplication_ID);
		if (ok)
			ok = d.pbl_bln_AddToTransaction(str_CopyQuery1);
		if (ok)
			ok = d.pbl_bln_AddToTransaction(str_CopyQuery2);
		if (ok)
			ok = d.pbl_bln_AddToTransaction(str_CopyQuery3);
		for (String sql : al_CTD_Quries) {
			if (ok)
				ok = d.pbl_bln_AddToTransaction(sql);
		}
		if (ok) {
			ok = d.pbl_bln_CommitTransaction();
			if (ok)
				m_int_recid = int_NewApplication_ID;
			return ok;
		}
		d.pbl_bln_RollbackTransaction();
		return false;
	}

	private static String s(pbl_cls_Document d, String table, String col) {
		return d.pbl_str_getData(table, col);
	}

	/** was pvt_MakeQueryValue */
	private static String q(String v) {
		return pbl_cls_NewApplicationDocument.q(v);
	}
}
