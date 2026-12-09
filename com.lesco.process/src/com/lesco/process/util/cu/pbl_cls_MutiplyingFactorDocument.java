package com.lesco.process.util.cu;

import java.util.ArrayList;
import java.util.Map;
import java.util.logging.Level;

import org.compiere.util.CLogger;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.util.BillInstalmentApprove;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.cs.Cp52CustomerDetails;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_MutiplyingFactorDocument</code> (E:\lesco, 1691 lines), document type 78 "Change of
 * Meter Information" (Change of Multiplying Factor), windows 1000722 (edit) / 1000724 (view details). Same SQL as Compiere; it extends
 * the ported pbl_cls_Document, so values are read the same way (pbl_str_getData: NUMERIC null = "0", VARCHAR null = null) and all
 * statements of one button run in one transaction.
 * <ul>
 * <li>pbl_bln_CopyMultiplyingFactorFromCustID (line 21): panel button 1001104, fills the window (customer details + meters, the
 * General meters (connection type 1) or Industrial meters (type 2 / 3) of TBL_MD_CUSTOMERMETERDETAILS into MU_GENERALMETERS_R /
 * MU_INDUSTRIALMETERS_R, approval and buttons rows)</li>
 * <li>pbl_bln_editViewMultiplyingFactorFromCustID (line 350): queue Edit / View Details, the same from TBL_METERDETAILS of the
 * document's current version, buttons row with STATUS / DOCID</li>
 * <li>pbl_bln_InsertMultiplyingFactorData (line 743): Submit, fresh document (TBL_DOC_INDEX / ENTITIES / HISTORY, TBL_METERDETAILS
 * version 0 = master MF + version 1 = new values) or re-submit of an Editing Allowed document (next version)</li>
 * <li>pbl_bln_ApproveMutiplyingFactor (line 1395): new MF / meter range / meter number into TBL_MD_CUSTOMERMETERDETAILS, document
 * Approved and posted at once</li>
 * <li>pbl_bln_RejectMultiplyingFactor / pbl_bln_AllowEditMultiplyingFactor (line 1521 / 1605), pbl_bln_DelMultiplyingFactorLoad
 * (line 684)</li>
 * </ul>
 * Kept as in Compiere (documented in the report):
 * <ul>
 * <li>Copy, General meters: DISTRIBUTIONTRANSFORMER is read from column DT_ID, which the query does not return (the join with
 * TBL_MD_DISTTRANSFORMERS is commented out in Compiere), so it is always NULL; Industrial meters get no PREVIOUSSTATUS</li>
 * <li>Submit of a fresh document, version 0 rows: the master MF but the NEW meter range / meter number of the window; Industrial: the
 * status / combo / KVARH / feeder / meter type / location / transformer come from the first master meter of the set (query without
 * meter category), the meter id and MF from the meter of the category</li>
 * <li>re-submit (Editing Allowed), Industrial: the meter number written is the master's (not the window's)</li>
 * <li>the history line of a re-submit is "' Change of Multiplying Factor Submitted'" (leading blank)</li>
 * <li>Approve does not check the document status (the window buttons' display logic does)</li>
 * <li>a value that cannot be read as a number (e.g. no master meter for a set no) throws, as in Compiere; the state manager turns it
 * into an error message and nothing is saved</li>
 * </ul>
 * Intended differences: ' in text values is doubled; the unused DB.getNextID("MU_INDUSTRIALMETERS_R") before the industrial loop is
 * dropped; the History tab (CU_MF_History) stays empty because cls_UpdateHistory.pbl_al_CreateHistory returns nothing in Compiere
 * (switched off); Approve "DOC_ISPOSTED=1WHERE" got its blank (same SQL for Oracle). Record IDs: Compiere DB.getNextID(ctx, "&lt;TABLE&gt;")
 * = Oracle sequence &lt;TABLE&gt;_SEQ, used through CsSequence.
 */
public class pbl_cls_MutiplyingFactorDocument extends pbl_cls_Document {

	private static final CLogger log = CLogger.getCLogger(pbl_cls_MutiplyingFactorDocument.class);

	public static final String T_DETAIL = "cu_namecontacts_detail";
	/** buttons table of windows 1000722 / 1000724; its id column is CU_TARIFF_BUTTONS_ID (not a key column in the AD) */
	public static final String T_BUTTONS = "CU_MF_Buttons";
	public static final String KEY_BUTTONS = "CU_TARIFF_BUTTONS_ID";
	/** was DB.getNextID(ctx, "CU_MF_Buttons") */
	public static final String SEQ_BUTTONS = "CU_MF_BUTTONS_SEQ";
	/** was DB.getNextID(ctx, "MU_GENERALMETERS_R") */
	public static final String SEQ_GENERAL = "MU_GENERALMETERS_R_SEQ";
	/** was DB.getNextID(ctx, "MU_INDUSTRIALMETERS_R") */
	public static final String SEQ_INDUSTRIAL = "MU_INDUSTRIALMETERS_R_SEQ";
	public static final int DOCT_MF = 78;

	public int m_int_recid;
	public int m_int_UserID = -1;
	public String AproveError = "";

	public pbl_cls_MutiplyingFactorDocument(int user_id) {
		m_int_UserID = user_id;
	}

	public pbl_cls_MutiplyingFactorDocument() {
	}

	private String cmd(String col) {
		return super.pbl_str_getData("tbl_md_customermeterdetails", col);
	}

	private String umd(String col) {
		return super.pbl_str_getData("TBL_METERDETAILS", col);
	}

	// ---------------------------------------------------------------- Panel button: fill the window

	/** was pbl_bln_CopyMultiplyingFactorFromCustID */
	public boolean pbl_bln_CopyMultiplyingFactorFromCustID(int p_int_CustID) {
		if (!super.pbl_bln_addNewTable("tbl_md_customerothercharges",
				"select * from tbl_md_customerothercharges where COC_CUST_ID_REF=" + p_int_CustID))
			return false; // Could not add OC Table in Document
		if (!super.pbl_bln_addNewTable("tbl_md_customermeterdetails",
				"select * from tbl_md_customermeterdetails where CMD_CUST_ID_REF=" + p_int_CustID + " and cmd_meterstatus>=0"))
			return false; // Could not add Tbl_MD_CustomerMeteretails Table in Document

		String str_CONNECTIONTYPE = customerConnectionType(p_int_CustID);
		if (CONN_DATE_MISSING.equals(str_CONNECTIONTYPE))
			return false;

		int detailId = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!pbl_bln_DelMultiplyingFactorLoad(detailId))
			return false;
		ArrayList<String> al_CustDetails = customerDetails(p_int_CustID, detailId);
		if (al_CustDetails == null)
			return false;
		ArrayList<String> al_CMD_Queries = meterRows(detailId, str_CONNECTIONTYPE, "tbl_md_customermeterdetails", false);

		String insApproval = approval(detailId);
		String insButtons = "Insert into CU_MF_Buttons (CU_NAMECONTACTS_DETAIL_ID,CU_TARIFF_BUTTONS_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,"
				+ "UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + CsSequence.nextId(SEQ_BUTTONS) + ",0,0,'Y',sysdate,sysdate,0,0)";
		return addAll(insApproval, insButtons, al_CustDetails, al_CMD_Queries);
	}

	/**
	 * was pbl_bln_editViewMultiplyingFactorFromCustID: queue Edit (window 1000722) and View Details (1000724); the meters come from
	 * TBL_METERDETAILS of the current version, the buttons row gets STATUS / DOCID of the queue row.
	 */
	public boolean pbl_bln_editViewMultiplyingFactorFromCustID(int p_int_CustID, int p_int_docID, String p_str_Status) {
		if (!super.pbl_bln_addNewTable("tbl_md_customerothercharges",
				"select * from tbl_md_customerothercharges where COC_CUST_ID_REF=" + p_int_CustID))
			return false;
		if (!super.pbl_bln_addNewTable("TBL_METERDETAILS", "select * from TBL_METERDETAILS inner join tbl_doc_index on UCMD_DOC_ID_REF = doc_id "
				+ "where UCMD_CUST_ID_REF =" + p_int_CustID + " and UCMD_VERSION = DOC_CURRENTVERSION and UCMD_DOC_ID_REF = " + p_int_docID))
			return false;

		String str_CONNECTIONTYPE = customerConnectionType(p_int_CustID);
		if (CONN_DATE_MISSING.equals(str_CONNECTIONTYPE))
			return false;

		int detailId = m_int_recid = CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_DETAIL);
		if (!pbl_bln_DelMultiplyingFactorLoad(detailId))
			return false;
		ArrayList<String> al_CustDetails = customerDetails(p_int_CustID, detailId);
		if (al_CustDetails == null)
			return false;
		al_CustDetails.add("UPDATE CU_NAMECONTACTS_DETAIL set ACR_DOC_ID_REF = " + p_int_docID + " WHERE CU_NAMECONTACTS_DETAIL_ID =" + detailId);
		ArrayList<String> al_CMD_Queries = meterRows(detailId, str_CONNECTIONTYPE, "TBL_METERDETAILS", true);

		String insApproval = approval(detailId);
		String insButtons = "Insert into CU_MF_Buttons (CU_NAMECONTACTS_DETAIL_ID,CU_TARIFF_BUTTONS_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,"
				+ "UPDATED,CREATEDBY,UPDATEDBY,STATUS,DOCID ) values(" + detailId + "," + CsSequence.nextId(SEQ_BUTTONS)
				+ ",0,0,'Y',sysdate,sysdate,0,0," + text(p_str_Status) + "," + p_int_docID + ")";
		return addAll(insApproval, insButtons, al_CustDetails, al_CMD_Queries);
	}

	private static final String CONN_DATE_MISSING = "\u0000no connection date";

	/**
	 * Compiere read the master row into variables of which only CUST_CONNECTIONTYPE is used; rs.getDate("CUST_DATEOFCONNECTION")
	 * .toString() threw for an empty date (-&gt; return false). No row: "No Rows", the connection type stays "" (no meters).
	 */
	private static String customerConnectionType(int custId) {
		Map<String, Object> c = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from tbl_md_customers where cust_id=" + custId);
		if (c == null)
			return "";
		if (c.get("CUST_DATEOFCONNECTION") == null)
			return CONN_DATE_MISSING;
		return s(c.get("CUST_CONNECTIONTYPE"));
	}

	/** was new pbl_cls_CustomerDetailsLoader().pbl_bln_LoadCustomerDetails(custId, detailId, PARENT_TAB) */
	private static ArrayList<String> customerDetails(int custId, int detailId) {
		try {
			return Cp52CustomerDetails.loadCustomerDetails(custId, detailId);
		} catch (Exception e) {
			log.log(Level.WARNING, "customer details " + custId, e);
			return null;
		}
	}

	/**
	 * the MU_GENERALMETERS_R (connection type 1) / MU_INDUSTRIALMETERS_R (type 2, 3) rows. fromDoc = false: master meters
	 * (CMD_ columns), true: document meters (UCMD_ columns).
	 */
	private ArrayList<String> meterRows(int detailId, String connType, String table, boolean fromDoc) {
		String p = fromDoc ? "UCMD_" : "CMD_";
		ArrayList<String> al = new ArrayList<>();
		if (null != connType && connType.equals("1")) {
			while (super.pbl_bln_isNextRowAvailable(table)) {
				String g = super.pbl_str_getData(table, p + "SETNO");
				// Copy: PREVIOUSSTATUS = CMD_METERSTATUS, DISTRIBUTIONTRANSFORMER from column DT_ID which the query does not return
				// (always NULL, kept as in Compiere); Edit / View: no PREVIOUSSTATUS, transformer UCMD_DT_ID_REF
				al.add("insert into MU_GENERALMETERS_R(CU_NAMECONTACTS_DETAIL_ID,MU_GENERALMETERS_R_ID,METER_SEQ_NO,FEEDER,METERNUMBER,LOCATION,"
						+ "MANUFACTURER,METERCODE,MULTIPLYFACTOR,METERRANGE,PREVIOUSMR,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,"
						+ "UPDATEDBY," + (fromDoc ? "" : "PREVIOUSSTATUS,") + "DISTRIBUTIONTRANSFORMER ) values(" + detailId + ","
						+ CsSequence.nextId(SEQ_GENERAL) + "," + g + "," + q(super.pbl_str_getData(table, p + "F_ID_REF")) + ","
						+ q(super.pbl_str_getData(table, p + "METERNUMBER")) + "," + q(super.pbl_str_getData(table, p + "ML_ID_REF")) + ","
						+ q(super.pbl_str_getData(table, p + "MANUF_ID_REF")) + "," + q(super.pbl_str_getData(table, p + "MT_ID_REF")) + ","
						+ q(super.pbl_str_getData(table, p + "MULTIPLYINGFACTOR")) + "," + q(super.pbl_str_getData(table, p + "METERRANGE")) + ","
						+ q(super.pbl_str_getData(table, p + "PRESENTREADING")) + ",0,0,'Y',sysdate,sysdate,0,0,"
						+ (fromDoc ? "" : q(super.pbl_str_getData(table, "CMD_METERSTATUS")) + ",")
						+ q(super.pbl_str_getData(table, fromDoc ? "UCMD_DT_ID_REF" : "DT_ID")) + ")");
			}
		} else if (null != connType && (connType.equals("2") || connType.equals("3"))) {
			while (super.pbl_bln_isNextRowAvailable(table)) {
				String str_MeterType = super.pbl_str_getData(table, p + "METERCATEGORY");
				String feederCol = "", feederVal = "", kvarhCol = "", kvarhVal = "", resetCol = "", resetVal = "", rangeCol = "", rangeVal = "";
				if (str_MeterType != null && str_MeterType.equals("1")) {
					feederCol = "FEEDER,";
					feederVal = q(super.pbl_str_getData(table, p + "F_ID_REF")) + ",";
					rangeCol = "METERRANGE,";
					rangeVal = q(super.pbl_str_getData(table, p + "METERRANGE")) + ",";
				} else if (str_MeterType != null && str_MeterType.equals("2")) {
					kvarhCol = "KVARH_Code,";
					kvarhVal = q(super.pbl_str_getData(table, p + "KVARHCODE")) + ",";
					rangeCol = "METERRANGE,";
					rangeVal = q(super.pbl_str_getData(table, p + "METERRANGE")) + ",";
				} else if (str_MeterType != null && str_MeterType.equals("3")) {
					resetCol = "RESETNO,";
					resetVal = q(super.pbl_str_getData(table, p + "RESETNO")) + ",";
				} else {
					log.warning("Invalid Meter Category " + str_MeterType);
				}
				al.add("insert into MU_INDUSTRIALMETERS_R(CU_NAMECONTACTS_DETAIL_ID,MU_INDUSTRIALMETERS_R_ID,SETNO,METERTYPE," + feederCol + kvarhCol
						+ resetCol + "METERNO,LOCATION,MANUFACTURER,METERCODE,MULTIPLYFACTOR," + rangeCol + "PREVIOUSMR,AD_CLIENT_ID,AD_ORG_ID,"
						+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY,DISTRIBUTIONTRANSFORMER ) values(" + detailId + ","
						+ CsSequence.nextId(SEQ_INDUSTRIAL) + "," + super.pbl_str_getData(table, p + "SETNO") + ","
						+ super.pbl_str_getData(table, p + "METERCATEGORY") + "," + feederVal + kvarhVal + resetVal
						+ q(super.pbl_str_getData(table, p + "METERNUMBER")) + "," + q(super.pbl_str_getData(table, p + "ML_ID_REF")) + ","
						+ q(super.pbl_str_getData(table, p + "MANUF_ID_REF")) + "," + q(super.pbl_str_getData(table, p + "MT_ID_REF")) + ","
						+ q(super.pbl_str_getData(table, p + "MULTIPLYINGFACTOR")) + "," + rangeVal
						+ q(super.pbl_str_getData(table, p + "PRESENTREADING")) + ",0,0,'Y',sysdate,sysdate,0,0,"
						+ q(super.pbl_str_getData(table, fromDoc ? "UCMD_DT_ID_REF" : "DT_ID")) + ")");
			}
		}
		return al;
	}

	private static String approval(int detailId) {
		return "Insert into CU_NAMECONTACTS_APPROVAL (CU_NAMECONTACTS_DETAIL_ID,CU_NAMECONTACTS_APPROVAL_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,"
				+ "CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(" + detailId + "," + CsSequence.nextId(pbl_cls_NameContactsDocument.SEQ_APPROVAL)
				+ ",0,0,'Y',sysdate,sysdate,0,0)";
	}

	/** Compiere order: approval, buttons, customer details, meters, (history: empty) */
	private boolean addAll(String approval, String buttons, ArrayList<String> custDetails, ArrayList<String> meters) {
		boolean ok = super.pbl_bln_AddToTransaction(approval);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(buttons);
		for (String s : custDetails) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(s);
		}
		for (String s : meters) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(s);
		}
		return ok;
	}

	/** was pbl_bln_DelMultiplyingFactorLoad: the window rows of one id */
	public boolean pbl_bln_DelMultiplyingFactorLoad(int p_int_Record_id) {
		String[] tables = { "cu_namecontacts_detail", "cu_namecontacts_meters", "mu_generalmeters_r", "mu_industrialmeters_r",
				"cu_namecontacts_approval", "cu_mf_buttons" };
		boolean ok = true;
		for (String t : tables) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction("delete from " + t + " where cu_namecontacts_detail_id=" + p_int_Record_id);
		}
		return ok;
	}

	// ---------------------------------------------------------------- Submit

	/** first column of a query run on this document (Compiere prt_vid_setQuery + pbl_bln_executeQuery(i)) */
	private String sel(String sql, int col) {
		super.prt_vid_setQuery(sql);
		return pbl_bln_executeQuery(col);
	}

	/**
	 * was pbl_bln_InsertMultiplyingFactorData. Needs the tables cu_namecontacts_detail, cu_mf_buttons, tbl_md_customers (positioned) and
	 * mu_generalmeters_r / mu_industrialmeters_r of the window. A value that is not a number throws (as in Compiere).
	 */
	public boolean pbl_bln_InsertMultiplyingFactorData() {
		int int_DocID = super.pbl_int_getNextDocID();
		int int_Version = 1;
		int int_DocT_ID = DOCT_MF;
		int int_Submitted_DocS_ID = 18;
		int int_EA_DocS_ID = 7;
		int int_Submit_Action_ID = 11;

		int int_Curr_DOC_ID = 0;
		int int_Curr_DOCS_ID = 0;
		String str_DOCID = super.pbl_str_getData("cu_mf_buttons", "DOCID");
		String str_DOC_STATUS = super.pbl_str_getData("cu_mf_buttons", "STATUS");
		ArrayList<String> al_CMD_Quries = new ArrayList<>();
		try {
			if (null != str_DOCID && !(str_DOCID.trim().equals("")))
				int_Curr_DOC_ID = Integer.parseInt(str_DOCID);
			if (null != str_DOC_STATUS && !(str_DOC_STATUS.trim().equals("")))
				int_Curr_DOCS_ID = Integer.parseInt(sel("select DOCS_ID from TBL_DOC_STATUS where DOCS_NAME=" + text(str_DOC_STATUS), 1));
		} catch (Exception exp) {
			log.log(Level.WARNING, "buttons", exp);
		}

		String str_CustID = super.pbl_str_getData("tbl_md_customers", "CUST_ID");
		int int_BID = Integer.parseInt(super.pbl_str_getData("tbl_md_customers", "CUST_B_ID_REF"));
		int int_OUID = Integer.parseInt(super.pbl_str_getData("tbl_md_customers", "CUST_OU_ID_REF"));
		int int_CNo = Integer.parseInt(super.pbl_str_getData("tbl_md_customers", "CUST_CONSUMERNO"));
		int int_DT_Feeder_ID = Integer.parseInt(super.pbl_str_getData("tbl_md_customers", "CUST_F_ID_REF"));
		// billing cycle of the parent operation unit (not the current billing cycle)
		int int_billcyc_id = Integer.parseInt(sel(" SELECT o2.ou_billcyc_id_ref FROM tbl_md_operationunits o1 "
				+ " inner join tbl_md_operationunits o2 on o1.OU_PARENT_REF = o2.ou_id "
				+ " inner join tbl_md_customers on o1.ou_id = cust_ou_id_ref " + " WHERE cust_id = " + str_CustID, 1));

		String str_ConnType = super.pbl_str_getData("tbl_md_customers", "CUST_CONNECTIONTYPE");
		int int_ConnType = 0;
		if (null != str_ConnType)
			int_ConnType = Integer.parseInt(str_ConnType);

		String q1, q2, q3;
		if (int_Curr_DOC_ID > 0 && int_Curr_DOCS_ID == int_EA_DocS_ID) {
			// ---------------- re-submit of a document with status Editing Allowed: next version
			int int_curr_ver = Integer.parseInt(sel("SELECT DOC_CURRENTVERSION FROM tbl_doc_index WHERE doc_id=" + str_DOCID, 1));
			int_Version = 1 + int_curr_ver;
			int_DocID = int_Curr_DOC_ID;

			q1 = "Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + int_Submitted_DocS_ID + ",DOC_OU_ID_REF=" + int_OUID + ",doc_usr_id_ref= "
					+ m_int_UserID + ",DOC_LASTACTION_TIMESTAMP = systimestamp , DOC_EXECUTIONDATE=sysdate,DOC_CURRENTVERSION=" + int_Version
					+ " WHERE DOC_ID=" + int_DocID;
			q2 = "Update TBL_DOC_ENTITIES Set DOCE_B_ID_REF=" + int_BID + ",DOCE_OU_ID_REF=" + int_OUID + ",DOCE_CONSUMERNO=" + int_CNo
					+ ",DOCE_F_ID_REF=" + int_DT_Feeder_ID + " WHERE DOCE_DOC_ID_REF	=" + int_DocID;
			q3 = history(int_DocID, int_OUID, int_Version, "' Change of Multiplying Factor Submitted'", int_Submitted_DocS_ID, int_Submit_Action_ID);

			if (int_ConnType == 1) {
				while (super.pbl_bln_isNextRowAvailable("mu_generalmeters_r")) {
					int int_CMD_Meter_ID = Integer.parseInt(sel("select cmd_meter_id from tbl_md_customermeterdetails where cmd_cust_id_ref="
							+ str_CustID + " and cmd_setno=" + gen("METER_SEQ_NO") + " and cmd_meterstatus>=0", 1));
					String m = "select cmd_meterstatus,cmd_iscombo,cmd_KVARHCode,cmd_f_id_ref,cmd_mt_id_ref,cmd_ml_id_ref from "
							+ "tbl_md_CustomerMeterDetails where cmd_meter_id=" + int_CMD_Meter_ID;
					Integer.parseInt(sel(m, 1)); // previous status (read, not used)
					int int_isCombo = Integer.parseInt(sel(m, 2));
					int int_KVARHCode = Integer.parseInt(sel(m, 3));
					int int_f_id_ref = Integer.parseInt(sel(m, 4));
					int int_mt_id_ref = Integer.parseInt(sel(m, 5));
					int int_ml_id_ref = Integer.parseInt(sel(m, 6));

					int int_MStatus = intOr0(gen("METERSTATUS"));
					int int_PrevMR = intOr0(gen("PREVIOUSMR"));
					int int_MRange = intOr0(gen("METERRANGE"));
					double int_MF = dblOr0(gen("MULTIPLYFACTOR"));
					String str_meterno = gen("METERNUMBER") == null ? "" : gen("METERNUMBER");
					int int_manufacturer_id = intOr0(gen("MANUFACTURER"));
					int int_DT_ID = intOr0(gen("DISTRIBUTIONTRANSFORMER"));
					int int_SetNo = intOr0(gen("METER_SEQ_NO"));

					al_CMD_Quries.add(meterDetail(false, int_DocID, str_CustID, int_CMD_Meter_ID, int_SetNo, 0, int_isCombo, int_KVARHCode,
							int_f_id_ref, str_meterno, int_manufacturer_id, int_mt_id_ref, int_MF, int_ml_id_ref, int_MRange, int_Version,
							int_PrevMR, int_MStatus, int_DT_ID));
				}
			} else if (int_ConnType == 2 || int_ConnType == 3) {
				while (super.pbl_bln_isNextRowAvailable("mu_industrialmeters_r")) {
					String str_MeterType = ind("METERTYPE");
					int int_CMD_Meter_ID = Integer.parseInt(sel("select cmd_meter_id from tbl_md_customermeterdetails where cmd_cust_id_ref="
							+ str_CustID + " and cmd_setno=" + ind("SETNO") + " and cmd_metercategory=" + str_MeterType
							+ " and cmd_meterstatus>=0", 1));
					String m = "select cmd_meterstatus,cmd_iscombo,cmd_KVARHCode,cmd_f_id_ref,cmd_mt_id_ref,cmd_ml_id_ref,CMD_METERNUMBER from "
							+ "tbl_md_CustomerMeterDetails where cmd_meter_id=" + int_CMD_Meter_ID;
					String v1 = sel(m, 1);
					if (v1 != null)
						Integer.parseInt(v1); // previous status (read, not used)
					int int_isCombo = intOrNull(sel(m, 2));
					int int_KVARHCode = intOrNull(sel(m, 3));
					int int_f_id_ref = intOrNull(sel(m, 4));
					int int_mt_id_ref = intOrNull(sel(m, 5));
					int int_ml_id_ref = intOrNull(sel(m, 6));
					String str_meterno = sel(m, 7); // kept as in Compiere: the master's meter number, not the window's

					int int_METERTYPE = intOr0(ind("METERTYPE"));
					int int_MStatus = intOr0(ind("PREVIOUSSTATUS"));
					int int_PrevMR = intOr0(ind("PREVIOUSMR"));
					int int_MRange = intOr0(ind("METERRANGE"));
					double int_MF = dblOr0(ind("MULTIPLYFACTOR"));
					int int_SetNo = intOr0(ind("SETNO"));
					int int_manufacturer_id = intOr0(ind("MANUFACTURER"));
					int int_DT_ID = intOr0(ind("DISTRIBUTIONTRANSFORMER"));

					al_CMD_Quries.add(meterDetail(true, int_DocID, str_CustID, int_CMD_Meter_ID, int_SetNo, int_METERTYPE, int_isCombo,
							int_KVARHCode, int_f_id_ref, str_meterno, int_manufacturer_id, int_mt_id_ref, int_MF, int_ml_id_ref, int_MRange,
							int_Version, int_PrevMR, int_MStatus, int_DT_ID));
				}
			}
			// no new TBL_DOC_ENTITIES row and no version 0 for a re-submit
		} else {
			// ---------------- fresh document (Compiere: any other DOCID / STATUS also lands here)
			q1 = "Insert into TBL_DOC_INDEX (DOC_ID,DOC_DOCT_ID_REF,DOC_DOCS_ID_REF,DOC_OU_ID_REF,DOC_EXECUTIONDATE,DOC_USR_ID_REF,"
					+ "DOC_BILLCYC_ID_REF,DOC_CURRENTVERSION,DOC_LASTACTION_TIMESTAMP,DOC_ISPOSTED) VALUES (" + int_DocID + "," + int_DocT_ID + ","
					+ int_Submitted_DocS_ID + "," + int_OUID + ",sysdate," + m_int_UserID + "," + int_billcyc_id + "," + int_Version
					+ ",systimestamp,0)";
			q2 = "Insert into TBL_DOC_ENTITIES (DOCE_DOC_ID_REF,DOCE_CUST_ID_REF,DOCE_DEF_ID_REF,DOCE_B_ID_REF,DOCE_OU_ID_REF,DOCE_CONSUMERNO,"
					+ "DOCE_F_ID_REF) VALUES (" + int_DocID + "," + str_CustID + ",0," + int_BID + "," + int_OUID + "," + int_CNo + ","
					+ int_DT_Feeder_ID + ")";
			q3 = history(int_DocID, int_OUID, int_Version, "'Change of Multiplying Factor Submitted'", int_Submitted_DocS_ID, int_Submit_Action_ID);

			if (int_ConnType == 1) {
				while (super.pbl_bln_isNextRowAvailable("mu_generalmeters_r")) {
					String s1 = "select cmd_meter_id,CMD_MULTIPLYINGFACTOR from tbl_md_customermeterdetails where cmd_cust_id_ref=" + str_CustID
							+ " and cmd_setno=" + gen("METER_SEQ_NO") + " and cmd_meterstatus>=0";
					int int_CMD_Meter_ID = Integer.parseInt(sel(s1, 1));
					double int_actMF = Double.parseDouble(sel(s1, 2));
					String m = "select cmd_meterstatus,cmd_iscombo,cmd_KVARHCode,cmd_f_id_ref,cmd_mt_id_ref,cmd_ml_id_ref,CMD_DT_ID_REF from "
							+ "tbl_md_CustomerMeterDetails where cmd_meter_id=" + int_CMD_Meter_ID;
					int int_MStatus = Integer.parseInt(sel(m, 1)); // the master status
					int int_isCombo = Integer.parseInt(sel(m, 2));
					int int_KVARHCode = Integer.parseInt(sel(m, 3));
					int int_f_id_ref = Integer.parseInt(sel(m, 4));
					int int_mt_id_ref = Integer.parseInt(sel(m, 5));
					int int_ml_id_ref = Integer.parseInt(sel(m, 6));
					int int_DT_ID_ref = Integer.parseInt(sel(m, 7));

					int int_PrevMR = intOr0(gen("PREVIOUSMR"));
					int int_MRange = intOr0(gen("METERRANGE"));
					double int_MF = dblOr0(gen("MULTIPLYFACTOR"));
					String str_meterno = gen("METERNUMBER") == null ? "" : gen("METERNUMBER");
					int int_manufacturer_id = intOr0(gen("MANUFACTURER"));
					int int_SetNo = intOr0(gen("METER_SEQ_NO"));

					// version 0 = master MF (kept as in Compiere: with the new range / meter number), version 1 = the new values
					al_CMD_Quries.add(meterDetail(false, int_DocID, str_CustID, int_CMD_Meter_ID, int_SetNo, 0, int_isCombo, int_KVARHCode,
							int_f_id_ref, str_meterno, int_manufacturer_id, int_mt_id_ref, int_actMF, int_ml_id_ref, int_MRange, 0, int_PrevMR,
							int_MStatus, int_DT_ID_ref));
					al_CMD_Quries.add(meterDetail(false, int_DocID, str_CustID, int_CMD_Meter_ID, int_SetNo, 0, int_isCombo, int_KVARHCode,
							int_f_id_ref, str_meterno, int_manufacturer_id, int_mt_id_ref, int_MF, int_ml_id_ref, int_MRange, 1, int_PrevMR,
							int_MStatus, int_DT_ID_ref));
				}
			} else if (int_ConnType == 2 || int_ConnType == 3) {
				while (super.pbl_bln_isNextRowAvailable("mu_industrialmeters_r")) {
					String str_MeterType = ind("METERTYPE");
					// kept as in Compiere: first meter of the set (any category) for status / combo / KVARH / feeder / type / location / DT
					int int_CMD_Meter_ID = Integer.parseInt(sel("select cmd_meter_id from tbl_md_customermeterdetails where cmd_cust_id_ref="
							+ str_CustID + " and cmd_setno=" + ind("SETNO") + " and cmd_meterstatus>=0", 1));
					String m = "select cmd_meterstatus,cmd_iscombo,cmd_KVARHCode,cmd_f_id_ref,cmd_mt_id_ref,cmd_ml_id_ref,cmd_dt_id_ref from "
							+ "tbl_md_CustomerMeterDetails where cmd_meter_id=" + int_CMD_Meter_ID;
					Integer.parseInt(sel(m, 1)); // previous status (read, not used)
					int int_isCombo = Integer.parseInt(sel(m, 2));
					int int_KVARHCode = Integer.parseInt(sel(m, 3));
					int int_f_id_ref = Integer.parseInt(sel(m, 4));
					int int_mt_id_ref = Integer.parseInt(sel(m, 5));
					int int_ml_id_ref = Integer.parseInt(sel(m, 6));
					int int_DT_ID_ref = Integer.parseInt(sel(m, 7));

					String str_meterno = ind("METERNO") == null ? "" : ind("METERNO");
					int int_manufacturer_id = intOr0(ind("MANUFACTURER"));

					String s2 = "select cmd_meter_id,CMD_MULTIPLYINGFACTOR from tbl_md_customermeterdetails where cmd_cust_id_ref=" + str_CustID
							+ " and cmd_setno=" + ind("SETNO") + " and cmd_metercategory=" + str_MeterType + " and cmd_meterstatus>=0";
					int_CMD_Meter_ID = Integer.parseInt(sel(s2, 1));
					double int_actMF = Double.parseDouble(sel(s2, 2));

					int int_METERTYPE = intOr0(ind("METERTYPE"));
					int int_MStatus = intOr0(ind("PREVIOUSSTATUS"));
					int int_PrevMR = intOr0(ind("PREVIOUSMR"));
					int int_MRange = intOr0(ind("METERRANGE"));
					double int_MF = dblOr0(ind("MULTIPLYFACTOR"));
					int int_SetNo = intOr0(ind("SETNO"));

					al_CMD_Quries.add(meterDetail(true, int_DocID, str_CustID, int_CMD_Meter_ID, int_SetNo, int_METERTYPE, int_isCombo,
							int_KVARHCode, int_f_id_ref, str_meterno, int_manufacturer_id, int_mt_id_ref, int_actMF, int_ml_id_ref, int_MRange, 0,
							int_PrevMR, int_MStatus, int_DT_ID_ref));
					al_CMD_Quries.add(meterDetail(true, int_DocID, str_CustID, int_CMD_Meter_ID, int_SetNo, int_METERTYPE, int_isCombo,
							int_KVARHCode, int_f_id_ref, str_meterno, int_manufacturer_id, int_mt_id_ref, int_MF, int_ml_id_ref, int_MRange, 1,
							int_PrevMR, int_MStatus, int_DT_ID_ref));
				}
			}
		}

		boolean ok = super.pbl_bln_AddToTransaction(q1);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(q2);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(q3);
		for (String s : al_CMD_Quries) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(s);
		}
		return ok;
	}

	private String gen(String col) {
		return super.pbl_str_getData("mu_generalmeters_r", col);
	}

	private String ind(String col) {
		return super.pbl_str_getData("mu_industrialmeters_r", col);
	}

	/** Compiere: try { x = Integer.parseInt(value); } catch (Exception) {} -&gt; 0 */
	private static int intOr0(String v) {
		try {
			return Integer.parseInt(v);
		} catch (Exception e) {
			return 0;
		}
	}

	private static double dblOr0(String v) {
		try {
			return Double.parseDouble(v);
		} catch (Exception e) {
			return 0;
		}
	}

	/** Compiere: if (s != null) x = Integer.parseInt(s); ("" still throws) */
	private static int intOrNull(String v) {
		return v == null ? 0 : Integer.parseInt(v);
	}

	/** a TBL_METERDETAILS row (industrial rows have UCMD_METERCATEGORY); UCMD_RESETNO = set no, as in Compiere */
	private static String meterDetail(boolean industrial, int docId, String custId, int meterId, int setNo, int meterType, int isCombo,
			int kvarh, int fId, String meterNo, int manufId, int mtId, double mf, int mlId, int range, int version, int prevMr, int status,
			int dtId) {
		return "INSERT INTO tbl_meterdetails (  UCMD_DOC_ID_REF,UCMD_CUST_ID_REF,UCMD_CMD_ID_REF,UCMD_SETNO,"
				+ (industrial ? "UCMD_METERCATEGORY," : "") + "UCMD_ISCOMBO,UCMD_KVARHCODE,UCMD_F_ID_REF,UCMD_METERNUMBER,UCMD_MANUF_ID_REF,"
				+ "UCMD_MT_ID_REF,UCMD_MULTIPLYINGFACTOR,UCMD_ML_ID_REF,UCMD_METERRANGE,UCMD_VERSION,UCMD_PRESENTREADING,UCMD_RESETNO,"
				+ "UCMD_METERSTATUS,UCMD_DT_ID_REF ) VALUES (" + docId + "," + Integer.parseInt(custId) + "," + meterId + "," + setNo + ","
				+ (industrial ? meterType + "," : "") + isCombo + "," + kvarh + "," + fId + "," + text(meterNo) + "," + manufId + "," + mtId + ","
				+ mf + "," + mlId + "," + range + "," + version + "," + prevMr + "," + setNo + "," + status + "," + dtId + ")";
	}

	private String history(int docId, int ouId, int version, String remarks, int status, int action) {
		return "Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,"
				+ "DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + docId + ",sysdate," + m_int_UserID + "," + ouId + "," + version + "," + remarks
				+ "," + status + "," + action + ")";
	}

	// ---------------------------------------------------------------- Approve

	/** was pbl_bln_ApproveMutiplyingFactor: new values of the current version into TBL_MD_CUSTOMERMETERDETAILS, Approved + posted */
	public boolean pbl_bln_ApproveMutiplyingFactor(int p_int_Doc_ID) {
		if (0 == p_int_Doc_ID)
			return false; // Document ID is ZERO (Invalid)
		if (BillInstalmentApprove.isLocked(p_int_Doc_ID)) {
			AproveError = "The transaction(s) cannot be approved at this time because Billing and Updation is under process for customer(s) "
					+ "involved in the transaction(s). Please try after some time.";
			return false;
		}
		int int_Approved_Status_ID = 10;
		int int_Approve_Action_ID = 10;
		int int_ou_id = Integer.parseInt(sel("select DOC_OU_ID_REF from tbl_doc_index where DOC_ID =" + p_int_Doc_ID, 1));
		int int_CurrrentVersion = Integer.parseInt(sel("select DOC_CURRENTVERSION from tbl_doc_index where DOC_ID =" + p_int_Doc_ID, 1));
		Integer.parseInt(sel("select DOC_USR_ID_REF from tbl_doc_index where DOC_ID =" + p_int_Doc_ID, 1)); // read, not used

		boolean ok = super.pbl_bln_addNewTable("tbl_meterdetails",
				"select * from tbl_meterdetails where ucmd_doc_id_ref=" + p_int_Doc_ID + " AND ucmd_version=" + int_CurrrentVersion);
		if (!ok)
			return false; // One of Form_DB Tables is Not Added in Document
		ArrayList<String> al_Meter_Queries = new ArrayList<>();
		while (super.pbl_bln_isNextRowAvailable("tbl_meterdetails")) {
			String t = "tbl_meterdetails";
			al_Meter_Queries.add("update tbl_md_customermeterdetails set CMD_MultiplyingFactor =" + super.pbl_str_getData(t, "UCMD_MULTIPLYINGFACTOR")
					+ ",CMD_METERRANGE =" + super.pbl_str_getData(t, "UCMD_METERRANGE") + ",CMD_METERNUMBER =" + text(super.pbl_str_getData(t,
							"UCMD_METERNUMBER")) + " where CMD_Meter_ID =" + super.pbl_str_getData(t, "UCMD_CMD_ID_REF"));
		}
		String q1 = "Update TBL_DOC_INDEX Set DOC_DOCS_ID_REF=" + int_Approved_Status_ID + ",doc_usr_id_ref= " + m_int_UserID
				+ ",DOC_LASTACTION_TIMESTAMP = systimestamp , DOC_ISPOSTED=1 WHERE DOC_ID=" + p_int_Doc_ID;
		String q2 = "insert into TBL_DOC_history (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,"
				+ "DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) values(" + p_int_Doc_ID + ",sysdate," + m_int_UserID + "," + int_ou_id + ","
				+ int_CurrrentVersion + ",'Change of Multiplying Factor Approved'," + int_Approved_Status_ID + "," + int_Approve_Action_ID + ")";
		ok = super.pbl_bln_AddToTransaction(q1);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(q2);
		for (String s : al_Meter_Queries) {
			if (ok)
				ok = super.pbl_bln_AddToTransaction(s);
		}
		return ok;
	}

	// ---------------------------------------------------------------- Reject / Allow Edit

	/** was pbl_bln_RejectMultiplyingFactor: Submitted (18) -&gt; Rejected (9), action Reject (8) */
	public boolean pbl_bln_RejectMultiplyingFactor(int p_int_DocID) {
		return changeStatus(p_int_DocID, 9, 8);
	}

	/** was pbl_bln_AllowEditMultiplyingFactor: Submitted (18) -&gt; Editing Allowed (7), action Allow Edit (9) */
	public boolean pbl_bln_AllowEditMultiplyingFactor(int p_int_DocID) {
		return changeStatus(p_int_DocID, 7, 9);
	}

	private boolean changeStatus(int docId, int newStatus, int action) {
		int int_Submitted_DocS_ID = 18;
		int int_docs_id = 0, int_ou_id = 0, int_version = 0, int_usr_id = 0;
		if (!super.pbl_bln_addNewTable("tbl_doc_index", "select * from tbl_doc_index where DOC_ID =" + docId))
			return false; // One of Form_DB Tables is Not Added in Document
		try {
			while (super.pbl_bln_isNextRowAvailable("tbl_doc_index")) {
				Integer.parseInt(super.pbl_str_getData("tbl_doc_index", "DOC_DOCT_ID_REF"));
				int_docs_id = Integer.parseInt(super.pbl_str_getData("tbl_doc_index", "DOC_DOCS_ID_REF"));
				int_ou_id = Integer.parseInt(super.pbl_str_getData("tbl_doc_index", "DOC_OU_ID_REF"));
				int_version = Integer.parseInt(super.pbl_str_getData("tbl_doc_index", "DOC_CURRENTVERSION"));
				int_usr_id = Integer.parseInt(super.pbl_str_getData("tbl_doc_index", "DOC_USR_ID_REF"));
			}
		} catch (Exception e) {
			log.log(Level.WARNING, "document " + docId, e);
			return false;
		}
		if (int_docs_id != int_Submitted_DocS_ID)
			return false; // Action is Allowed only for Submitted Updates Only
		String upd = "update tbl_doc_index set doc_docs_id_ref=" + newStatus + " , DOC_LASTACTION_TIMESTAMP = systimestamp where doc_id=" + docId;
		String hist = "Insert into TBL_DOC_HISTORY (DOCH_DOC_ID_REF,DOCH_TIMESTAMP,DOCH_USR_ID_REF,DOCH_OU_ID_REF,DOCH_VERSION,DOCH_REMARKS,"
				+ "DOCH_DOCS_ID_REF,DOCH_DOCA_ID_REF) VALUES (" + docId + ",sysdate," + int_usr_id + "," + int_ou_id + "," + int_version
				+ ",' '," + newStatus + "," + action + ")";
		boolean ok = super.pbl_bln_AddToTransaction(upd);
		if (ok)
			ok = super.pbl_bln_AddToTransaction(hist);
		return ok;
	}

	// ---------------------------------------------------------------- helpers

	/** rs.getString of a value read with pbl_cls_DBChecks.pbl_stc_map_firstRow (numbers without ".0", null stays null) */
	static String s(Object o) {
		if (o == null)
			return null;
		if (o instanceof java.math.BigDecimal)
			return ((java.math.BigDecimal) o).toPlainString();
		return o.toString();
	}

	/** was pvt_MakeQueryValue: null / blank -&gt; null, else quoted (iDempiere: ' doubled) */
	static String q(String v) {
		return pbl_cls_NameContactsDocument.q(v);
	}

	/** Compiere's '" + value + "' (always quoted; null -&gt; 'null' as Compiere's string concatenation), ' doubled */
	static String text(String v) {
		return "'" + String.valueOf(v).replace("'", "''") + "'";
	}
}
