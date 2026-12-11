package com.lesco.process.process.cu;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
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
import com.lesco.process.process.cs.CustomerServicesFinalizeFilter;
import com.lesco.process.util.BillInstalmentWindow;
import com.lesco.process.util.CsSequence;
import com.lesco.process.util.ProcessWindowRefresh;
import com.lesco.process.util.cu.FinalizedButtons;
import com.lesco.process.util.cu.pbl_cls_CU_ViewDetails;
import com.lesco.process.util.cu.pbl_cls_DBChecks;
import com.lesco.process.util.cu.pbl_cls_NameContactsDocument;
import com.lesco.process.util.cu.pbl_cls_NewApplicationDocument;
import com.lesco.process.util.cu.cmf.CmfViewDetails;
import com.lesco.process.util.cu.mfed.MFEDViewDetails;
import com.lesco.process.util.cu.misc.MiscUpdatesViewDetails;
import com.lesco.process.util.cu.nca.ActViewDetails;
import com.lesco.process.util.cu.nca.NewAppViewDetails;
import com.lesco.process.util.cu.ownership.NameOwnershipViewDetails;
import com.lesco.process.util.cu.tariff.TariffLoadViewDetails;
import com.lesco.process.util.cu.urc.UnRegisteredConsumers;

/**
 * Port of Compiere <code>org.compiere.lesco.pbl_cls_FinalizedCUFilter</code> (E:\lesco), window 1000329 "Finalized Customer Updates":
 * <ul>
 * <li>1000272 Search (tab Filter, was pvt_bln_FilterFinalizedCU): approved / rejected documents (status 9, 10, 12) of the user's office
 * that match the filter values</li>
 * <li>1000273 View Details (tab Buttons, was pvt_int_ViewDetailsFinalizedCU): the ticked document is loaded read-only (can submit 0) into
 * the window of its type</li>
 * </ul>
 * View Details is ported for: Connection Activation (1000309), New Connection Application (1000321), Name/Contacts (1000341), Reference No
 * (1000349), Ownership (1000355), Misc Updates (1000372), Tariff/Load (1000383), ED &amp; Govt (1000825), Feeder &amp; Transformer (1000835),
 * Corporate Billing (1000838), Meter/Service Rent (1000893), FBR Tax Exemption (1001087) and (Step 8) Un-Registered Consumers (1000808).
 * Bank Guarantee, Zero Rated, Occupant CNIC and Change of AMI (type 190, window 1001233; only in the newer Compiere.jar) are not ported
 * (their windows are not in iDempiere): a message is shown and nothing is changed. Change of Meter Information has no branch in Compiere
 * either ("View Details Window Cannot Be Opened"). As in Compiere, the old window rows are not deleted before loading (no Del... call),
 * except for Un-Registered Consumers, where Compiere calls pbl_bln_DelUnRegisteredConsumers with the filter id (sic).
 * <p>
 * Differences to Compiere: values are bind variables; the rows get the login client / org / user (Compiere: 0) so the user can tick them;
 * "Invalid Date Range!" is an error message (Compiere: Swing dialog); Corporate Billing opens 1000838 "CORPORATE UPDATION" (Compiere code
 * returned 11 and opened the Feeder &amp; Transformer window 1000835: bug); the Buttons tab row is created when missing and its state
 * (UPDATETYPE / STATUS / NO_OF_REC) is recalculated after Search (all rows come back unticked); Record_ID (FINALIZED_BUTTONS_ID) is mapped to
 * the filter id; the FINALIZED_DETAIL_SEQ sequence is checked before inserting; an empty submit / approval date is stored as NULL
 * (Compiere: the insert failed or took the previous row's date).
 */
public class FinalizedCUFilter extends SvrProcess {

	public static final int PROCESS_SEARCH = 1000272;
	public static final int PROCESS_VIEWDETAILS = 1000273;

	/** Compiere DB.getNextID(ctx, "finalized_detail") = Oracle sequence FINALIZED_DETAIL_SEQ */
	public static final String SEQ_DETAIL = "FINALIZED_DETAIL_SEQ";

	/** Compiere.jar version (newer than E:\lesco): + 190 "Change of AMI" (type not in the LESCO DB yet) */
	private static final String DOC_TYPES = "2,3,9,10,11,12,13,78,125,127,129,130,131,139,164,165,170,190";

	// document types (TBL_DOC_TYPES) and the windows Compiere opens for them
	private static final int DOCT_APP = 2, DOCT_ACT = 3, DOCT_NC = 9, DOCT_REFNO = 10, DOCT_NO = 11, DOCT_TL = 12, DOCT_MU = 13,
			DOCT_UNREG = 125, DOCT_BG = 127, DOCT_EDGOV = 129, DOCT_FT = 130, DOCT_CC = 131, DOCT_MR_SR = 139, DOCT_FBR = 164,
			DOCT_ZRIR = 165, DOCT_OCCUPANT_CNIC = 170, DOCT_AMI = 190;
	private static final int WINDOW_NC = 1000341, WINDOW_REFNO = 1000349, WINDOW_NO = 1000355, WINDOW_MU = 1000372, WINDOW_TL = 1000383,
			WINDOW_EDGOV = 1000825, WINDOW_FT = 1000835, WINDOW_CC = 1000838, WINDOW_MR_SR = 1000893, WINDOW_FBR = 1001087;

	private static final String CANNOT = "View Details Window Cannot Be Opened";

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
		int filterId = FinalizedButtons.filterId(table, getRecord_ID());
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " Record_ID=" + getRecord_ID() + " FINALIZED_FILTER_ID=" + filterId + " org=" + orgId + " user=" + userId);

		if (pid == PROCESS_SEARCH) {
			try {
				return filter(filterId);
			} finally {
				try {
					FinalizedButtons.ensureRow(filterId, clientId, orgId, userId);
					FinalizedButtons.update(filterId);
				} catch (Exception e) {
					log.log(Level.WARNING, "finalized_buttons", e);
				}
				ProcessWindowRefresh.refreshAllTabs(getProcessInfo()); // Compiere: pi.refreshWindow(1)
			}
		}
		if (pid == PROCESS_VIEWDETAILS) {
			try {
				return viewDetails(filterId);
			} finally {
				pbl_cls_Document.pbl_stc_vid_closeOpen();
			}
		}
		return CSPanelFilterButton.NOT_PORTED;
	}

	// ---------------------------------------------------------------- Search (1000272)

	/** was pvt_bln_FilterFinalizedCU; returns the process message ("" or "No record found.") */
	private String filter(int recID) throws SQLException {
		String col1 = "", col2 = "", col3 = "", col4 = "";
		Timestamp col5 = null, col6 = null;
		BigDecimal col7 = null, col8 = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("select CUSTOMERID,REFERENCENO,UPDATETYPE,STATUS,UPDATE_DATE1,UPDATE_DATE2,BILLING_MONTH,BATCH "
					+ "from finalized_filter where finalized_filter_id=?", null);
			ps.setInt(1, recID);
			rs = ps.executeQuery();
			if (rs.next()) {
				col1 = nvl(rs.getString(1));
				col2 = nvl(rs.getString(2));
				col3 = nvl(rs.getString(3));
				col4 = nvl(rs.getString(4));
				col5 = rs.getTimestamp(5);
				col6 = rs.getTimestamp(6);
				col7 = rs.getBigDecimal(7);
				col8 = rs.getBigDecimal(8);
			}
		} finally {
			DB.close(rs, ps);
		}

		String submitDate = "to_char((select min(doch_timestamp) from tbl_doc_history where doch_doc_id_ref=doc_id and doch_doca_id_ref="
				+ "(select doca_id from tbl_doc_actions where doca_name='Submit')),'YYYY-MM-DD')";
		List<Object> wp = new ArrayList<>();
		StringBuilder wh = new StringBuilder(" where ");
		boolean first = true;
		if (!col1.trim().equals("")) {
			wh.append(first ? "" : " and ").append(" doce_cust_id_ref=? ");
			wp.add(number(col1, "Customer ID"));
			first = false;
		}
		if (!col2.trim().equals("") && !col2.trim().equals("--")) {
			int[] ids = CustomerServicesFinalizeFilter.parseReferenceNo(col2); // cls_ReferenceNo_Parser.pbl_int_ParseIDs(1)
			wh.append(first ? "" : " and ").append(" doce_b_id_ref=? AND doce_ou_id_ref=? AND doce_consumerno=? ");
			wp.add(ids[0]);
			wp.add(ids[1]);
			wp.add(ids[2]);
			first = false;
		}
		if (!col3.trim().equals("")) {
			wh.append(first ? "" : " and ").append(" doct_name=? ");
			wp.add(col3);
			first = false;
		}
		if (!col4.trim().equals("")) {
			wh.append(first ? "" : " and ").append(" docs_name LIKE ? ");
			wp.add(col4 + "%");
			first = false;
		}
		if (col5 != null) {
			wh.append(first ? "" : " and ").append(submitDate).append(" >= ? ");
			wp.add(day(col5));
			first = false;
		}
		if (col6 != null) {
			wh.append(first ? "" : " and ").append(submitDate).append(" <= ? ");
			wp.add(day(col6));
			first = false;
		}
		if (col7 != null && col7.signum() != 0) {
			wh.append(first ? "" : " and ").append(" DOC_BILLCYC_ID_REF=? ");
			wp.add(col7);
			first = false;
		}
		if (col8 != null && col8.signum() != 0) {
			wh.append(first ? "" : " and ").append(" DOCE_B_ID_REF=? ");
			wp.add(col8);
			first = false;
		}
		boolean applyFilter = !first;

		// date check (Compiere: year, month, day of the two dates)
		if (col5 != null && col6 != null && day(col5).compareTo(day(col6)) > 0) {
			execute("delete from finalized_detail where FINALIZED_FILTER_ID=?", recID);
			throw new AdempiereException("Invalid Date Range!");
		}

		execute("delete from finalized_detail where FINALIZED_FILTER_ID=?", recID);
		if (!applyFilter) {
			log.info("Filter Data Not Selected");
			return "";
		}
		checkSequence();

		String sql = "select /*+ INDEX (TBL_DOC_INDEX TBL_DOCINDEX_INDEX) */ doc_id, doce_cust_id_ref,"
				+ " (select LPAD(b_no,2,0) from tbl_md_batches where b_id=doce_b_id_ref)||'-'||(Select ou_code from tbl_md_operationUnits where ou_id = doce_ou_id_ref)||'-'||LPAD(doce_consumerno,7,0) RefNo,"
				+ " trunc((select min(doch_timestamp) from tbl_doc_history where doch_doc_id_ref=doc_id and doch_doca_id_ref=(select doca_id from tbl_doc_actions where doca_name='Submit'))),"
				+ " doct_name, docs_name,"
				+ " trunc((select max(doch_timestamp) from tbl_doc_history where doch_doc_id_ref=doc_id)),"
				+ " DOC_USR_ID_REF,"
				+ " (SELECT TO_CHAR(DOCH_TIMESTAMP,'DD-MM-YYYY HH:MI AM')||'  BY  ' FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = 18)"
				+ "||NVL((SELECT UPPER(NAME) FROM AD_USER WHERE AD_USER_ID = (SELECT DOCH_USR_ID_REF FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = 18)),''),"
				+ " (select max(upi_applicationno) from tbl_personalinfo where upi_doc_id_ref=doc_id)"
				+ " from tbl_doc_index"
				+ " inner join tbl_doc_types on doc_doct_id_ref = doct_id AND nvl(DOC_PREAPPROVEDREFNO,0) <> '123' AND doc_doct_id_ref IN (" + DOC_TYPES + ")"
				+ " inner join tbl_doc_status on doc_docs_id_ref = docs_id AND doc_docs_id_ref IN (9,12,10)"
				+ " inner join tbl_doc_entities on doc_id = doce_doc_id_ref and doc_id not in (SELECT RCR_CU_DOC_ID_REF FROM TBL_RCO_CU_RELATIONS)"
				+ wh
				+ " and ( doc_ou_id_ref in (SELECT ou_id FROM tbl_md_operationunits ou WHERE ''||ou_code like "
				+ " (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code=?) ) "
				+ " OR (doc_ou_id_ref in (SELECT ou_id FROM tbl_md_operationunits ou WHERE ''||ou_code in (SELECT REPLACE(''||OUS_SUBSET,'0','_') "
				+ " FROM TBL_MD_OU_SUBSET WHERE OUS_OU_ID_REF in (Select ou_id FROM tbl_md_operationunits WHERE ou_code = ?))) )) "
				+ " order by doc_id";
		List<Object> params = new ArrayList<>(wp);
		params.add(orgId);
		params.add(orgId);
		if (log.isLoggable(Level.FINE))
			log.fine(sql + " params=" + params);

		String insert = "insert into finalized_detail (FINALIZED_DETAIL_ID,SELECTED,CUSTOMERID,REFERENCENO,UPDATE_DATE,UPDATETYPE,STATUS,"
				+ "APPROVAL_DATE,APPROVEDBY,SUBMITTED_BY,DOCID,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY,FINALIZED_FILTER_ID)"
				+ " values (?,'N',?,?,?,?,?,?,?,?,?,?,?,'Y',sysdate,sysdate,?,?,?)";
		int rows = 0, failed = 0;
		ps = null;
		rs = null;
		try {
			ps = DB.prepareStatement(sql, null);
			for (int i = 0; i < params.size(); i++)
				ps.setObject(i + 1, params.get(i));
			rs = ps.executeQuery();
			while (rs.next()) {
				rows++;
				int docId = rs.getInt(1);
				String type = rs.getString(5);
				String refNo = rs.getString(3);
				// Display Application Number instead of Reference Number in case of New Connection Application
				if ("New Connection Application".equals(type) && rs.getString(10) != null)
					refNo = rs.getString(10);
				Object[] v = { CsSequence.nextId(SEQ_DETAIL), String.valueOf(rs.getInt(2)), refNo, rs.getTimestamp(4), type, rs.getString(6),
						rs.getTimestamp(7), String.valueOf(rs.getInt(8)), rs.getString(9), docId, clientId, orgId, userId, userId, recID };
				try {
					DB.executeUpdateEx(insert, v, null);
				} catch (Exception e) { // Compiere: pbl_stc_bln_ExecuteUpdate ignored a failed row
					failed++;
					log.log(Level.WARNING, "finalized_detail of doc_id " + docId + " not inserted: " + e.getMessage());
				}
			}
		} catch (SQLException e) {
			log.log(Level.SEVERE, sql, e);
			throw new AdempiereException("Could not build the finalized list: " + e.getMessage(), e);
		} finally {
			DB.close(rs, ps);
		}
		if (log.isLoggable(Level.INFO))
			log.info("finalized_detail rows: " + (rows - failed) + " (failed " + failed + ")");
		if (rows == 0) {
			execute("delete from finalized_detail where FINALIZED_FILTER_ID=?", recID);
			return "No record found.";
		}
		return failed == 0 ? "" : failed + " of " + rows + " documents could not be listed. Details are in the server log.";
	}

	// ---------------------------------------------------------------- View Details (1000273)

	/** was pvt_int_ViewDetailsFinalizedCU + the window start in doIt */
	private String viewDetails(int filterId) {
		Map<String, Object> f = pbl_cls_DBChecks
				.pbl_stc_map_firstRow("select DOCID, CUSTOMERID from finalized_detail where SELECTED='Y' and FINALIZED_FILTER_ID=" + filterId);
		if (f == null)
			throw new AdempiereException(CANNOT + ": No Record Selected !");
		int docId = pbl_cls_DBChecks.getInt(f, "DOCID");
		int custId = 0;
		try {
			custId = Integer.parseInt(String.valueOf(f.get("CUSTOMERID")).trim());
		} catch (Exception e) {
			log.log(Level.WARNING, "CUSTOMERID " + f.get("CUSTOMERID"), e); // Compiere: printStackTrace, 0 used
		}
		Map<String, Object> idx = pbl_cls_DBChecks.pbl_stc_map_firstRow("select * from TBL_DOC_INDEX where doc_id=" + docId);
		int doct = pbl_cls_DBChecks.getInt(idx, "DOC_DOCT_ID_REF");
		if (doct == DOCT_BG || doct == DOCT_ZRIR || doct == DOCT_OCCUPANT_CNIC || doct == DOCT_AMI) {
			String type = pbl_cls_DBChecks.pbl_stc_str_getStringFromSelectQuery("select doct_name from tbl_doc_types where doct_id=" + doct);
			throw new AdempiereException("View Details of '" + type + "' is not ported to iDempiere yet. Nothing was changed.");
		}
		boolean known = doct == DOCT_APP || doct == DOCT_ACT || doct == DOCT_NC || doct == DOCT_REFNO || doct == DOCT_NO || doct == DOCT_MU
				|| doct == DOCT_TL || doct == DOCT_EDGOV || doct == DOCT_FT || doct == DOCT_CC || doct == DOCT_MR_SR || doct == DOCT_FBR
				|| doct == DOCT_UNREG;
		if (!known) // Compiere: "Invalid Type of Document.....View Details is Not Allowed!"
			throw new AdempiereException(CANNOT);

		pbl_cls_Document doc = new pbl_cls_Document();
		if (!doc.pbl_bln_StartTransaction())
			throw new AdempiereException(CANNOT + ": Transaction Could not be Started!");
		int canSubmit = 0; // for view details
		boolean ok;
		int window;
		String table = pbl_cls_NameContactsDocument.T_DETAIL, key = "CU_NAMECONTACTS_DETAIL_ID";
		int recId;
		if (doct == DOCT_ACT) {
			ActViewDetails v = new ActViewDetails();
			ok = v.pbl_bln_LoadNewActFromDoc(doc, docId, canSubmit);
			window = ActViewDetails.WINDOW_VIEW; // 1000309
			table = ActViewDetails.T_ACTIVATION;
			key = ActViewDetails.KEY_ACTIVATION;
			recId = v.m_int_recid;
		} else if (doct == DOCT_APP) {
			NewAppViewDetails v = new NewAppViewDetails();
			ok = v.pbl_bln_LoadNewAppFromDoc(doc, docId);
			window = NewAppViewDetails.WINDOW_VIEW; // 1000321
			table = pbl_cls_NewApplicationDocument.T_APP;
			key = NewAppViewDetails.KEY;
			recId = v.m_int_recid;
		} else if (doct == DOCT_UNREG) { // Compiere: Del (sic: filter id as CU_CP136D_ID) + Load, window 1000808
			pbl_cls_CU_ViewDetails v = new pbl_cls_CU_ViewDetails();
			ok = v.pbl_bln_DelUnRegisteredConsumers(doc, filterId) && v.pbl_bln_LoadUnRegisteredConsumers(doc, docId, canSubmit);
			window = UnRegisteredConsumers.WINDOW;
			table = UnRegisteredConsumers.T_CP136D;
			key = UnRegisteredConsumers.KEY;
			recId = v.m_int_recid;
		} else if (doct == DOCT_NC || doct == DOCT_REFNO || doct == DOCT_FT) {
			pbl_cls_CU_ViewDetails v = new pbl_cls_CU_ViewDetails();
			if (doct == DOCT_NC) {
				ok = v.pbl_bln_LoadNameContacts(doc, docId, canSubmit);
				window = WINDOW_NC;
			} else if (doct == DOCT_REFNO) {
				ok = v.pbl_bln_LoadReferenceNo(doc, docId, canSubmit);
				window = WINDOW_REFNO;
			} else {
				ok = v.pbl_bln_LoadFT(doc, docId, canSubmit);
				window = WINDOW_FT;
			}
			recId = v.m_int_recid;
		} else if (doct == DOCT_NO) {
			NameOwnershipViewDetails v = new NameOwnershipViewDetails();
			ok = v.pbl_bln_LoadNameOwnership(doc, docId, canSubmit);
			window = WINDOW_NO;
			recId = v.m_int_recid;
		} else if (doct == DOCT_MU) {
			MiscUpdatesViewDetails v = new MiscUpdatesViewDetails();
			ok = v.pbl_bln_LoadMiscUpdates(doc, docId, canSubmit);
			window = WINDOW_MU;
			recId = v.m_int_recid;
		} else if (doct == DOCT_TL) {
			TariffLoadViewDetails v = new TariffLoadViewDetails();
			ok = v.pbl_bln_LoadTariffLoad(doc, docId, canSubmit);
			window = WINDOW_TL;
			recId = v.m_int_recid;
		} else if (doct == DOCT_EDGOV) {
			MFEDViewDetails v = new MFEDViewDetails();
			ok = v.pbl_bln_LoadEdGovViewDetails(doc, docId, canSubmit);
			window = WINDOW_EDGOV;
			recId = v.m_int_recid;
		} else {
			CmfViewDetails v = new CmfViewDetails();
			if (doct == DOCT_CC) {
				ok = v.pbl_bln_LoadCCViewDetails(doc, docId, canSubmit);
				window = WINDOW_CC; // Compiere: 1000835 (bug)
			} else if (doct == DOCT_MR_SR) {
				ok = v.pbl_bln_LoadMeterServiceRent(doc, docId, canSubmit);
				window = WINDOW_MR_SR;
			} else {
				ok = v.pbl_bln_LoadFBR_ITExemptionFinaled(doc, docId, canSubmit, custId);
				window = WINDOW_FBR;
			}
			recId = v.m_int_recid;
		}
		if (!ok)
			throw new AdempiereException(CANNOT + ". Details are in the server log.");
		BillInstalmentWindow.open(window, table, key, recId);
		return "";
	}

	// ---------------------------------------------------------------- helpers

	/** Guard: FINALIZED_DETAIL_SEQ must be ahead of the data (one sequence value is used up by the check) */
	private void checkSequence() {
		int max = DB.getSQLValue(null, "SELECT NVL(MAX(FINALIZED_DETAIL_ID),0) FROM FINALIZED_DETAIL");
		int next = CsSequence.nextId(SEQ_DETAIL);
		if (next <= max)
			throw new AdempiereException("Oracle sequence " + SEQ_DETAIL + " (next " + next + ") is behind FINALIZED_DETAIL (max FINALIZED_DETAIL_ID "
					+ max + "). Nothing was inserted. Ask the DBA to advance the sequence.");
	}

	/** YYYY-MM-DD of a filter date (Compiere: col.substring(0,10)) */
	private static String day(Timestamp t) {
		return t.toString().substring(0, 10);
	}

	private static BigDecimal number(String value, String field) {
		try {
			return new BigDecimal(value.trim());
		} catch (NumberFormatException e) {
			throw new AdempiereException("Invalid " + field + ": " + value);
		}
	}

	private static void execute(String sql, Object... params) {
		DB.executeUpdateEx(sql, params, null);
	}

	private static String nvl(String s) {
		return s == null ? "" : s;
	}
}
