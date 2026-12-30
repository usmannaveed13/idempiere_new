package com.lesco.process.process.cu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.model.MTable;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.process.cm.pbl_cls_Document;
import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cu.CuQueueButtons;
import com.lesco.process.util.cu.pbl_cls_CU_ViewDetails;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_OccupantDocument;
import com.lesco.process.util.cu.pbl_cls_NameContactsDocument;
import com.lesco.process.util.cu.ownership.NameOwnershipViewDetails;
import com.lesco.process.util.cu.mfed.MFEDViewDetails;
import com.lesco.process.util.cu.cmf.CmfViewDetails;
import com.lesco.process.util.cu.tariff.TariffLoadPanel;
import com.lesco.process.util.cu.tariff.TariffLoadViewDetails;
import com.lesco.process.util.cu.misc.MiscUpdatesViewDetails;
import com.lesco.process.util.cu.pbl_cls_MiscUpdatesDocument;
import com.lesco.process.util.cu.urc.UnRegisteredConsumers;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_CustomerUpdatesFilter</code> (E:\lesco), window 1000304 "Customer Updates Queue":
 * <ul>
 * <li>1000217 Filter (tab Filter, was pvt_bln_FilterCUQueue): queue rows of the chosen update type / status / batch</li>
 * <li>1000249 Show All (tab Filter, was pvt_bln_ShowAllCUQueue): all queue rows of the user's office</li>
 * <li>1000227 Edit (tab Buttons, was pvt_int_editCUDocument): an "Editing Allowed" document is loaded into its window again
 * (Correction of Name/Contacts 1000341, can be submitted again; Change of Feeder &amp; Transformer 1000833)</li>
 * <li>1000238 View Details (tab Buttons, was pvt_int_ViewDetailsCUDocument): the document is loaded into the read-only window
 * 1000734 / 1000835, whose buttons Approve / Reject / Allow Edit work on it</li>
 * </ul>
 * Edit / View Details are ported for document types 9 (Correction of Name/Contacts), 10 (Correction of Reference No, windows 1000349 /
 * 1000736) and 130 (Change of Feeder &amp; Transformer) only;
 * for other types a message is shown and nothing is changed. (Later steps added the other CU panel types, New Connection and, Step 8,
 * 125 Un-Registered Consumers: Edit and View Details both open window 1000808. Step 9: 170 Occupant CNIC, as in Compiere from the data
 * entry tables (TBL_DOC_INDEX_cu_dataentry ...): Filter with Update Type 'Occupant CNIC' builds its own queue insert; Edit and View Details
 * open window 1001118 (View: Submit read-only).)
 * <p>
 * Differences to Compiere: filter values and ids are bind variables; the queue rows get the login client / org / user (Compiere: 0)
 * like the ported Customer Services Queue, so the user can tick them; SQL errors of the queue insert are reported (Compiere ignored
 * them); the Buttons tab row is created when missing and its counters are reset (all rows come back unticked). Kept as in Compiere: the
 * header counts of a Filter with a batch fail in SQL (the header query has no TBL_DOC_ENTITIES join), so the header stays empty.
 */
public class CustomerUpdatesFilter extends SvrProcess {

	public static final int PROCESS_FILTER = 1000217;
	public static final int PROCESS_SHOWALL = 1000249;
	public static final int PROCESS_EDIT = 1000227;
	public static final int PROCESS_VIEWDETAILS = 1000238;

	public static final int DOCT_NAME_CONTACTS = 9;
	public static final int DOCT_FEEDER_TRANSFORMER = 130;
	public static final int DOCT_REFERENCE_NO = 10;
	public static final int DOCT_MULTIPLYING_FACTOR = 78;
	public static final int DOCT_ED_GOVT = 129;
	public static final int DOCT_MISC_UPDATES = 13;
	public static final int DOCT_TARIFF_LOAD = 12;
	public static final int DOCT_CORPORATION = 131;
	public static final int DOCT_METER_SERVICE_RENT = 139;
	public static final int DOCT_FBR = 164;
	public static final int DOCT_NEW_APPLICATION = 2;
	public static final int DOCT_CONNECTION_ACTIVATION = 3;
	public static final int DOCT_UNREGISTERED = UnRegisteredConsumers.DOCT_UNREG; // 125
	private static final int WINDOW_EDIT_NC = 1000341, WINDOW_EDIT_FT = 1000833, WINDOW_EDIT_REFNO = 1000349;
	private static final int WINDOW_VIEW_NC = 1000734, WINDOW_VIEW_FT = 1000835, WINDOW_VIEW_REFNO = 1000736;

	/** document types whose queue Approve / Reject / Allow Edit / Edit / View Details are ported */
	public static boolean isPorted(int doct) {
		return doct == DOCT_NAME_CONTACTS || doct == DOCT_REFERENCE_NO || doct == DOCT_FEEDER_TRANSFORMER
				|| doct == CUNameOwnershipStateManager.DOCT_NAME_OWNERSHIP || doct == DOCT_MULTIPLYING_FACTOR || doct == DOCT_ED_GOVT
				|| doct == DOCT_TARIFF_LOAD || doct == DOCT_MISC_UPDATES || doct == DOCT_CORPORATION || doct == DOCT_METER_SERVICE_RENT || doct == DOCT_FBR
				|| doct == DOCT_NEW_APPLICATION || doct == DOCT_CONNECTION_ACTIVATION || doct == DOCT_UNREGISTERED;
	}

	/** Oracle sequence used by Compiere in "CUQUEUE_ID.nextval" */
	public static final String SEQ_QUEUE = "CUQUEUE_ID";
	/** Compiere DB.getNextID(ctx, "cuqueue_header") = Oracle sequence CUQUEUE_HEADER_SEQ */
	public static final String SEQ_HEADER = "CUQUEUE_HEADER_SEQ";
	/** document types of the queue rows (Filter / Show All) and of the header counts */
	private static final String QUEUE_TYPES = "2,3,9,10,11,12,13,78,125,127,129,130,131,139,164,165";
	private static final String HEADER_TYPES = "2,3,9,10,11,12,13,78,125,127,129,130,131,139";

	private int clientId, orgId, userId;

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		clientId = getAD_Client_ID();
		orgId = Env.getAD_Org_ID(getCtx());
		userId = getAD_User_ID();
		String table = getTable_ID() > 0 ? MTable.getTableName(getCtx(), getTable_ID()) : null;
		int filterId = CuQueueButtons.filterId(table, getRecord_ID());
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " CUQUEUE_FILTER_ID=" + filterId + " org=" + orgId + " user=" + userId);

		if (pid == PROCESS_FILTER || pid == PROCESS_SHOWALL) {
			try {
				if (pid == PROCESS_FILTER)
					filterQueue(filterId);
				else
					showAllQueue(filterId);
				CuQueueButtons.ensureRow(filterId, clientId, orgId, userId);
				CuQueueButtons.update(filterId);
			} finally {
				ProcessWindowRefresh.refreshAllTabs(getProcessInfo()); // Compiere: pi.refreshWindow(1), (2), (3)
			}
			return "";
		}
		if (pid == PROCESS_EDIT || pid == PROCESS_VIEWDETAILS) {
			try {
				return openDocument(filterId, pid == PROCESS_EDIT);
			} finally {
				pbl_cls_Document.pbl_stc_vid_closeOpen();
			}
		}
		return CSPanelFilterButton.NOT_PORTED;
	}

	// ---------------------------------------------------------------- Show All (1000249)

	/** was pvt_bln_ShowAllCUQueue */
	private void showAllQueue(int recID) throws SQLException {
		int billcycId = billingCycle();
		execute("delete from cuqueue where cuqueue_filter_id=?", recID);
		checkSequence();
		List<Object> p = new ArrayList<>();
		String sql = insert(false) + select(p, recID, false) + " from tbl_doc_index "
				+ " inner join tbl_doc_entities on doc_id = doce_doc_id_ref  "
				+ " inner join tbl_doc_types on doc_doct_id_ref = doct_id  "
				+ " INNER JOIN TBL_DOC_STATUS ON DOC_DOCS_ID_REF = DOCS_ID  "
				+ " AND DOC_BILLCYC_ID_REF= ? "
				+ " and DOC_DOCT_ID_REF IN (" + QUEUE_TYPES + ")  "
				+ " AND DOC_DOCS_ID_REF IN (18,11,8,7) "
				+ " and " + ouScope(p, billcycId);
		run(sql, p);

		int headerId = CsSequence.nextId(SEQ_HEADER);
		execute("delete from cuqueue_header where cuqueue_filter_id=?", recID);
		List<Object> h = new ArrayList<>();
		String header = headerInsert(h, headerId, recID) + " from tbl_doc_index  "
				+ " inner join tbl_doc_types on doc_doct_id_ref = doct_id  "
				+ " INNER JOIN TBL_DOC_STATUS ON DOC_DOCS_ID_REF = DOCS_ID  "
				+ " AND DOC_BILLCYC_ID_REF= ? "
				+ " and DOC_DOCT_ID_REF IN (" + HEADER_TYPES + ")  "
				+ " AND DOC_DOCS_ID_REF IN (18,11,8,7) "
				+ " and " + ouScope(h, billcycId);
		runHeader(header, h);
	}

	// ---------------------------------------------------------------- Filter (1000217)

	/** was pvt_bln_FilterCUQueue */
	private void filterQueue(int recID) throws SQLException {
		String col1 = "", col2 = "", col3 = "";
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("Select updatetype,status,batch from cuqueue_filter where cuqueue_filter_id=?", null);
			ps.setInt(1, recID);
			rs = ps.executeQuery();
			if (rs.next()) {
				col1 = nvl(rs.getString(1));
				col2 = nvl(rs.getString(2));
				col3 = nvl(rs.getString(3));
			}
		} finally {
			DB.close(rs, ps);
		}
		int billcycId = billingCycle();

		// where clause
		List<Object> wp = new ArrayList<>();
		StringBuilder wh = new StringBuilder(" where ");
		boolean first = true;
		if (!col1.trim().equals("")) {
			wh.append(first ? "" : " and ").append(" doct_name=? ");
			wp.add(col1);
			first = false;
		}
		if (!col2.trim().equals("")) {
			wh.append(first ? "" : " and ").append(" docs_name LIKE ? ");
			wp.add(col2 + "%");
			first = false;
		}
		if (!col3.trim().equals("") && !col3.trim().equals("0")) {
			wh.append(first ? "" : " and ").append(" DOCE_B_ID_REF=? ");
			wp.add(col3);
			first = false;
		}
		boolean applyFilter = !first;

		if (applyFilter) {
			execute("delete from cuqueue where cuqueue_filter_id=?", recID);
			checkSequence();
			List<Object> p = new ArrayList<>();
			if (col1.equals(CUQueueStateManager.OCCUPANT_CNIC)) // Compiere: own insert from the data entry tables (type 170)
				run(occupantQueue(p, recID, wh.toString(), wp, billcycId), p);
			else {
			String sql = insert(true) + select(p, recID, true) + " from tbl_doc_index "
					+ " inner join tbl_doc_entities on doc_id = doce_doc_id_ref  "
					+ " inner join tbl_doc_types on doc_doct_id_ref = doct_id  "
					+ " INNER JOIN TBL_DOC_STATUS ON DOC_DOCS_ID_REF = DOCS_ID  " + wh
					+ " AND DOC_BILLCYC_ID_REF= ? "
					+ "   and  DOC_DOCT_ID_REF IN (" + QUEUE_TYPES + ")  "
					+ " AND DOC_DOCS_ID_REF IN (18,11,8,7,59) AND nvl(DOC_PREAPPROVEDREFNO,0) <> '123'  "
					+ " and " + ouScope(p, wp, billcycId);
			run(sql, p);
			}

			int headerId = CsSequence.nextId(SEQ_HEADER);
			execute("delete from cuqueue_header where cuqueue_filter_id=?", recID);
			List<Object> h = new ArrayList<>();
			// 29 Dec 2026 (user request): Compiere's header SQL used DOCE_B_ID_REF without joining TBL_DOC_ENTITIES -> ORA-00904 whenever a
			// Batch was chosen, so the counters stayed empty. The batch is now checked through TBL_DOC_ENTITIES (each document counted once,
			// same bind value in the same place); without a batch the SQL is unchanged.
			String headerWh = wh.toString().replace(" DOCE_B_ID_REF=? ",
					" doc_id in (select doce_doc_id_ref from tbl_doc_entities where DOCE_B_ID_REF=?) ");
			String header = headerInsert(h, headerId, recID) + " from tbl_doc_index  "
					+ " inner join tbl_doc_types on doc_doct_id_ref = doct_id  "
					+ " INNER JOIN TBL_DOC_STATUS ON DOC_DOCS_ID_REF = DOCS_ID  " + headerWh
					+ " AND DOC_BILLCYC_ID_REF= ? "
					+ "  and DOC_DOCT_ID_REF IN (" + HEADER_TYPES + ")  "
					+ " AND DOC_DOCS_ID_REF IN (18,11,8,7)  AND nvl(DOC_PREAPPROVEDREFNO,0) <> '123' "
					+ " and " + ouScope(h, wp, billcycId);
			runHeader(header, h);
		} else {
			// no filter value: empty header (all counters 0) and no queue rows
			execute("delete from cuqueue_header where cuqueue_filter_id=?", recID);
			int headerId = CsSequence.nextId(SEQ_HEADER);
			execute("insert into cuqueue_header (CUQUEUE_HEADER_ID,CUQUEUE_FILTER_ID,SUBMITTED,EDITINGALLOWED,REOPENED,TOTAL,AD_CLIENT_ID,"
					+ "AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) values(?,?,0,0,0,0,?,?,'Y',sysdate,sysdate,?,?)", headerId, recID,
					clientId, orgId, userId, userId);
			execute("delete from cuqueue where cuqueue_filter_id=?", recID);
			log.info("Filter Data Not Selected");
		}
	}

	// ---------------------------------------------------------------- SQL building

	/**
	 * was the "Occupant CNIC" insert of pvt_bln_FilterCUQueue: the queue rows of document type 170 from TBL_DOC_INDEX_cu_dataentry /
	 * TBL_DOC_ENTITIES_cu_dataentry / TBL_DOC_HISTORY_cu_dataentry (Compiere text; CA_CONSUBDIV 0)
	 */
	private String occupantQueue(List<Object> p, int recID, String wh, List<Object> wp, int billcycId) {
		String cond = "DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = CASE WHEN doct_name = "
				+ "'New Connection Application' THEN 11 ELSE ";
		String by18 = " (SELECT TO_CHAR(DOCH_TIMESTAMP,'DD-MM-YYYY HH:MI AM')||'  BY  ' FROM TBL_DOC_HISTORY_cu_dataentry WHERE " + cond + "18 END)"
				+ "||NVL((SELECT UPPER(NAME) FROM AD_USER WHERE AD_USER_ID =  (SELECT DOCH_USR_ID_REF FROM TBL_DOC_HISTORY_cu_dataentry WHERE " + cond
				+ "18 END)),'') ";
		String by59 = by18.replace("18 END", "59 END");
		p.add(recID);
		String sql = insert(true) + " SELECT /*+ INDEX (TBL_DOC_INDEX TBL_DOCINDEX_INDEX) */ " + SEQ_QUEUE + ".nextval , ? , 'N' , DOCE_CUST_ID_REF, "
				+ " CASE WHEN DOCT_NAME LIKE 'New Connection Application' THEN ( SELECT UPI_APPLICATIONNO||'-'||(SELECT OU_CODE FROM "
				+ "TBL_MD_OPERATIONUNITS WHERE OU_ID=(SELECT MAX(DOCH_OU_ID_REF) FROM TBL_DOC_HISTORY_cu_dataentry WHERE DOCH_DOC_ID_REF=doc_id))  "
				+ "FROM tbl_personalinfo_cu_dataentry WHERE UPI_DOC_ID_REF =doc_id) "
				+ " ELSE lpad(doce_b_id_ref,2,0)||'-'||(Select ou_code from tbl_md_operationUnits where ou_id = doce_ou_id_ref)||'-'||"
				+ "lpad(doce_consumerno,7,0) end , "
				+ " (select max(doch_timestamp) from tbl_doc_history_cu_dataentry where doch_doc_id_ref=doc_id) , DOCT_NAME, DOCS_NAME, " + by18
				+ " , " + by59 + " , DOC_ID, ?,?,'Y',sysdate,sysdate,?,?,0 ";
		p.add(clientId);
		p.add(orgId);
		p.add(userId);
		p.add(userId);
		return sql + " from tbl_doc_index_cu_dataentry inner join tbl_doc_entities_cu_dataentry on doc_id = doce_doc_id_ref  "
				+ " inner join tbl_doc_types on doc_doct_id_ref = doct_id  INNER JOIN TBL_DOC_STATUS ON DOC_DOCS_ID_REF = DOCS_ID  " + wh
				+ " AND DOC_BILLCYC_ID_REF= ? and DOC_DOCT_ID_REF IN (" + pbl_cls_OccupantDocument.DOCT_OCCUPANT_CNIC + ")  "
				+ " AND nvl(DOC_PREAPPROVEDREFNO,0) <> '123'  AND DOC_DOCS_ID_REF IN (18,11,8,7,59) and " + ouScope(p, wp, billcycId);
	}

	private static String insert(boolean withSupervisedBy) {
		return "insert into cuqueue (CUQUEUE_ID,CUQUEUE_FILTER_ID,SELECTED,CUSTOMERID,REFERENCENO,DATETIME,UPDATETYPE,STATUS,SUBMITTED_BY,"
				+ (withSupervisedBy ? "SUPERVISED_BY ," : "") + "DOC_ID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY,"
				+ "CA_CONSUBDIV) ";
	}

	/** the SELECT list of the queue insert (Compiere text; Filter adds SUPERVISED_BY = history row of status 59) */
	private String select(List<Object> p, int recID, boolean withSupervisedBy) {
		StringBuilder sb = new StringBuilder(" SELECT /*+ INDEX (TBL_DOC_INDEX TBL_DOCINDEX_INDEX) */ ").append(SEQ_QUEUE).append(".nextval , ");
		sb.append(" ? , 'N' , DOCE_CUST_ID_REF, ");
		p.add(recID);
		sb.append(" CASE WHEN DOCT_NAME LIKE 'New Connection Application' THEN ")
				.append("  ( SELECT UPI_APPLICATIONNO||'-'||(SELECT OU_CODE FROM TBL_MD_OPERATIONUNITS WHERE OU_ID=(SELECT MAX(DOCH_OU_ID_REF) ")
				.append("FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF=doc_id))  FROM TBL_PERSONALINFO WHERE UPI_DOC_ID_REF =doc_id) ")
				.append(" ELSE lpad(doce_b_id_ref,2,0)||'-'||(Select ou_code from tbl_md_operationUnits where ou_id = doce_ou_id_ref)||'-'||")
				.append("lpad(doce_consumerno,7,0) end , ");
		sb.append(" (select max(doch_timestamp) from tbl_doc_history where doch_doc_id_ref=doc_id) , DOCT_NAME, DOCS_NAME, ");
		sb.append(byUser(18)).append(" , ");
		if (withSupervisedBy)
			sb.append(byUser(59)).append(" , ");
		sb.append(" DOC_ID, ?,?,'Y',sysdate,sysdate,?,?,0 ");
		p.add(clientId);
		p.add(orgId);
		p.add(userId);
		p.add(userId);
		return sb.toString();
	}

	/** "DD-MM-YYYY HH:MI AM  BY  USER" of the current version's history row of the status (applications: 11) */
	private static String byUser(int status) {
		String cond = "DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = CASE WHEN doct_name = "
				+ "'New Connection Application' THEN 11 ELSE " + status + " END";
		return " (SELECT TO_CHAR(DOCH_TIMESTAMP,'DD-MM-YYYY HH:MI AM')||'  BY  ' FROM TBL_DOC_HISTORY WHERE " + cond + ")"
				+ "||NVL((SELECT UPPER(NAME) FROM AD_USER WHERE AD_USER_ID =  (SELECT DOCH_USR_ID_REF FROM TBL_DOC_HISTORY WHERE " + cond
				+ ")),'') ";
	}

	private String headerInsert(List<Object> h, int headerId, int recID) {
		h.add(headerId);
		h.add(recID);
		h.add(clientId);
		h.add(orgId);
		h.add(userId);
		h.add(userId);
		return "insert into cuqueue_header (CUQUEUE_HEADER_ID,CUQUEUE_FILTER_ID,SUBMITTED,EDITINGALLOWED,REOPENED,TOTAL,AD_CLIENT_ID,AD_ORG_ID,"
				+ "ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY) "
				+ " SELECT /*+ INDEX (TBL_DOC_INDEX TBL_DOCINDEX_INDEX) */ ? , ? , "
				+ " COUNT(CASE WHEN DOC_DOCS_ID_REF in (18,11) THEN 1 END), COUNT(CASE WHEN DOC_DOCS_ID_REF = 7 THEN 1 END),"
				+ " COUNT(CASE WHEN DOC_DOCS_ID_REF = 8 THEN 1 END), COUNT(*), ?,?,'Y',sysdate,sysdate,?,? ";
	}

	/** office scope: operation units under the user's office (ou_code = login org), or its subset; adds billcycId first */
	private String ouScope(List<Object> p, int billcycId) {
		return ouScope(p, new ArrayList<>(), billcycId);
	}

	/** same, with the where-clause values first (they come before DOC_BILLCYC_ID_REF in the SQL) */
	private String ouScope(List<Object> p, List<Object> where, int billcycId) {
		p.addAll(where);
		p.add(billcycId);
		p.add(orgId);
		p.add(orgId);
		return " ( doc_ou_id_ref in  (SELECT ou_id FROM tbl_md_operationunits ou  WHERE ''||ou_code like "
				+ " (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code=?) ) "
				+ " OR (doc_ou_id_ref in  (SELECT ou_id FROM tbl_md_operationunits ou  WHERE ''||ou_code in  (SELECT REPLACE(''||OUS_SUBSET,'0','_') "
				+ "FROM TBL_MD_OU_SUBSET WHERE OUS_OU_ID_REF in (Select ou_id FROM tbl_md_operationunits WHERE ou_code = ?))) ))  ";
	}

	// ---------------------------------------------------------------- Edit (1000227) / View Details (1000238)

	/** was pvt_int_editCUDocument / pvt_int_ViewDetailsCUDocument (types 9 and 130) + the window start */
	private String openDocument(int filterId, boolean edit) {
		String cannot = edit ? "Edit CU Window cannot Be Opened" : "View Details Window Cannot Be Opened";
		Map<String, Object> q = pbl_cls_DBChecks
				.pbl_stc_map_firstRow("select DOC_ID, UPDATETYPE from cuqueue where SELECTED='Y' and cuqueue_filter_id=" + filterId);
		if (q == null)
			throw new AdempiereException("No Record Selected !");
		String type = q.get("UPDATETYPE") == null ? "" : q.get("UPDATETYPE").toString();
		int docId = pbl_cls_DBChecks.getInt(q, "DOC_ID");
		boolean occupant = type.equals(CUQueueStateManager.OCCUPANT_CNIC); // Compiere: document in TBL_DOC_INDEX_cu_dataentry
		Map<String, Object> idx = pbl_cls_DBChecks
				.pbl_stc_map_firstRow("select * from " + (occupant ? "TBL_DOC_INDEX_cu_dataentry" : "TBL_DOC_INDEX") + " where doc_id=" + docId);
		int doct = pbl_cls_DBChecks.getInt(idx, "DOC_DOCT_ID_REF");
		int docs = pbl_cls_DBChecks.getInt(idx, "DOC_DOCS_ID_REF");
		if (type.equals("Change of Meter Information")) // Compiere: own branch, no status check, windows 1000722 / 1000724
			return MFEDViewDetails.openMultiplyingFactorFromQueue(filterId, edit);
		if (doct == com.lesco.process.util.cu.nca.NewAppViewDetails.DOCT_NEW_APPLICATION) // view details only (window 1000321)
			return com.lesco.process.util.cu.nca.NewAppViewDetails.openFromQueue(filterId, docId, edit);
		if (!(occupant && doct == pbl_cls_OccupantDocument.DOCT_OCCUPANT_CNIC) && !isPorted(doct))
			throw new AdempiereException((edit ? "Edit" : "View Details") + " of '" + type + "' is not ported to iDempiere yet. Nothing was changed.");
		if (edit) {
			int editingAllowed = pbl_cls_DBChecks.pbl_stc_str_getIntFromStringValue("tbl_doc_status", "docs_id", "docs_name", "Editing Allowed");
			if (docs != editingAllowed)
				throw new AdempiereException(cannot + ": Edit is allowed only for updates with status 'Editing Allowed'.");
		}

		pbl_cls_Document doc = new pbl_cls_Document();
		if (!doc.pbl_bln_StartTransaction())
			throw new AdempiereException(cannot + ": Transaction Could not be Started!");
		if (doct == com.lesco.process.util.cu.nca.ActViewDetails.DOCT_CONNECTION_ACTIVATION) // windows 1000287 / 1000309
			return com.lesco.process.util.cu.nca.ActViewDetails.openFromQueue(doc, filterId, docId, edit);
		pbl_cls_CU_ViewDetails loader = new pbl_cls_CU_ViewDetails();
		int canSubmit = edit ? 1 : 0; // 1 = Editing Allowed, 0 = view details
		if (occupant) { // Compiere: window 1001118 for Edit (Submit on) and View Details (wiewtype 2: Submit read-only)
			if (!(loader.pbl_bln_DelOccupant(doc, filterId) && loader.pbl_bln_LoadOccupantDetail(doc, docId, canSubmit, edit ? 1 : 2)))
				throw new AdempiereException(cannot + ". Details are in the server log.");
			BillInstalmentWindow.open(pbl_cls_OccupantDocument.WINDOW_OCCUPANT, "cu_panel_filter", "CU_PANEL_FILTER_ID", loader.m_int_recid);
			return "";
		}
		if (doct == DOCT_UNREGISTERED) { // Compiere: window 1000808 for Edit and View Details; the buttons follow the document status
			if (!(loader.pbl_bln_DelUnRegisteredConsumers(doc, filterId) && loader.pbl_bln_LoadUnRegisteredConsumers(doc, docId, canSubmit)))
				throw new AdempiereException(cannot + ". Details are in the server log.");
			BillInstalmentWindow.open(UnRegisteredConsumers.WINDOW, UnRegisteredConsumers.T_CP136D, UnRegisteredConsumers.KEY, loader.m_int_recid);
			return "";
		}
		boolean ok;
		int window;
		int recId = -1; // tabs with their own loader class set it
		if (doct == DOCT_NAME_CONTACTS) {
			ok = loader.pbl_bln_DelNameContactsWindow(doc, filterId) && loader.pbl_bln_LoadNameContacts(doc, docId, canSubmit);
			window = edit ? WINDOW_EDIT_NC : WINDOW_VIEW_NC;
		} else if (doct == DOCT_REFERENCE_NO) {
			ok = loader.pbl_bln_DelReferenceNoWindow(doc, filterId) && loader.pbl_bln_LoadReferenceNo(doc, docId, canSubmit);
			window = edit ? WINDOW_EDIT_REFNO : WINDOW_VIEW_REFNO;
		} else if (doct == CUNameOwnershipStateManager.DOCT_NAME_OWNERSHIP) {
			NameOwnershipViewDetails no = new NameOwnershipViewDetails();
			ok = no.pbl_bln_DelNameOwnershipWindow(doc, filterId) && no.pbl_bln_LoadNameOwnership(doc, docId, canSubmit);
			window = edit ? CUNameOwnershipStateManager.WINDOW_EDIT : CUNameOwnershipStateManager.WINDOW_VIEW;
			recId = no.m_int_recid;
		} else if (doct == DOCT_CORPORATION || doct == DOCT_METER_SERVICE_RENT || doct == DOCT_FBR) {
			CmfViewDetails v = new CmfViewDetails();
			if (doct == DOCT_CORPORATION) { // Compiere: 0 also for Edit
				ok = v.pbl_bln_DelFromCC(doc, filterId)
						&& (edit ? v.pbl_bln_LoadCC(doc, docId, 0) : v.pbl_bln_LoadCCViewDetails(doc, docId, 0));
				window = pbl_cls_CUCorporationStateManager.WINDOW;
			} else if (doct == DOCT_METER_SERVICE_RENT) {
				ok = v.pbl_bln_DelFromMeterServiceRentWindow(doc, filterId) && v.pbl_bln_LoadMeterServiceRent(doc, docId, canSubmit);
				window = CUMeterServiceRentStateManager.WINDOW;
			} else {
				ok = v.pbl_bln_DelFromFBRWindw(doc, filterId) && v.pbl_bln_LoadFBR_ITExemption(doc, docId, canSubmit);
				window = CUFBRExemptionStateManager.WINDOW;
			}
			recId = v.m_int_recid;
		} else if (doct == DOCT_TARIFF_LOAD) {
			TariffLoadViewDetails tl = new TariffLoadViewDetails();
			ok = tl.pbl_bln_DelTariffLoadWindow(doc, filterId) && tl.pbl_bln_LoadTariffLoad(doc, docId, canSubmit);
			window = TariffLoadPanel.WINDOW_TARIFF_LOAD; // 1000383 for Edit and View
			recId = tl.m_int_recid;
		} else if (doct == DOCT_MISC_UPDATES) {
			MiscUpdatesViewDetails mv = new MiscUpdatesViewDetails();
			ok = mv.pbl_bln_DelMiscUpdatesWindow(doc, filterId) && mv.pbl_bln_LoadMiscUpdates(doc, docId, canSubmit);
			window = edit ? pbl_cls_MiscUpdatesDocument.WINDOW_MISC_UPDATES : pbl_cls_MiscUpdatesDocument.WINDOW_VIEW_MISC_UPDATES;
			recId = mv.m_int_recid;
		} else if (doct == DOCT_ED_GOVT) {
			MFEDViewDetails edg = new MFEDViewDetails();
			ok = edg.pbl_bln_DelFromEdGov(doc, filterId)
					&& (edit ? edg.pbl_bln_LoadEdGov(doc, docId, 0) : edg.pbl_bln_LoadEdGovViewDetails(doc, docId, 0)); // Compiere: 0
			window = MFEDViewDetails.WINDOW_ED_GOV;
			recId = edg.m_int_recid;
		} else {
			ok = loader.pbl_bln_DelFTWindow(doc, filterId) && loader.pbl_bln_LoadFT(doc, docId, 0); // Compiere: 0 also for Edit
			window = edit ? WINDOW_EDIT_FT : WINDOW_VIEW_FT;
		}
		if (!ok)
			throw new AdempiereException(cannot + ". Details are in the server log.");
		if (recId < 0)
			recId = loader.m_int_recid;
		// Compiere: pi.setWindowRecID(m_int_recid) + "StartWindowFromProcess: <window>"
		BillInstalmentWindow.open(window, pbl_cls_NameContactsDocument.T_DETAIL, "CU_NAMECONTACTS_DETAIL_ID", recId);
		return "";
	}

	// ---------------------------------------------------------------- helpers

	private static int billingCycle() {
		return Math.max(0, DB.getSQLValue(null, "select billcyc_id from TBL_MD_BILLINGCYCLES where BILLCYC_ISCURRENT = 1"));
	}

	/**
	 * Guard: the Oracle sequence CUQUEUE_ID must be ahead of the data, otherwise the insert would collide with existing rows. (A value is
	 * used up by the check; sequences are not transactional.)
	 */
	private void checkSequence() {
		int max = DB.getSQLValue(null, "SELECT NVL(MAX(CUQUEUE_ID),0) FROM CUQUEUE");
		int next = CsSequence.nextId(SEQ_QUEUE);
		if (next <= max)
			throw new AdempiereException("Oracle sequence " + SEQ_QUEUE + " (next " + next + ") is behind CUQUEUE (max CUQUEUE_ID " + max
					+ "). Nothing was inserted. Ask the DBA to advance the sequence.");
	}

	private void run(String sql, List<Object> params) {
		if (log.isLoggable(Level.FINE))
			log.fine(sql + " params=" + params);
		try {
			int n = DB.executeUpdateEx(sql, params.toArray(), null);
			if (log.isLoggable(Level.INFO))
				log.info("cuqueue rows inserted: " + n);
		} catch (Exception e) {
			log.log(Level.SEVERE, sql, e);
			throw new AdempiereException("Could not build the queue: " + e.getMessage(), e);
		}
	}

	/** header counts: an SQL error leaves the header empty (Compiere: pbl_stc_bln_ExecuteUpdate returned false); the Batch error is fixed (29 Dec) */
	private void runHeader(String sql, List<Object> params) {
		try {
			DB.executeUpdateEx(sql, params.toArray(), null);
		} catch (Exception e) {
			log.log(Level.WARNING, "cuqueue_header not filled (as in Compiere): " + e.getMessage());
		}
	}

	private static void execute(String sql, Object... params) {
		DB.executeUpdateEx(sql, params, null);
	}

	private static String nvl(String s) {
		return s == null ? "" : s;
	}
}
