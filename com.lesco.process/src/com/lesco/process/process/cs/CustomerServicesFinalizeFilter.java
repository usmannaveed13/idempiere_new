package com.lesco.process.process.cs;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.util.CsSequence;
import com.lesco.process.util.ProcessWindowRefresh;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_CustomerServicesFilter</code> (E:\cs), the finalized-queue branches used by window
 * 1000420 "Finalized Customer Service Transactions":
 * <ul>
 * <li>1000504 Filter (was pvt_bln_FilterCSFinalizeQueue, line 471) followed by prt_bln_setFButtons (line 1126)</li>
 * </ul>
 * 1000506 Show All (field hidden in the AD) is not ported: Compiere writes text ("dd-mm-yyyy ... BY NAME") into SUBMITTED_BY, which is a
 * User table reference and would break the grid. The same Compiere class also serves 1000417/1000415, but the AD runs those through
 * pbl_cls_CustomerServicesFilter_DataEntry ({@link CustomerServicesFilter}).
 * <p>
 * Kept from Compiere (decision 27 Nov 2026: keep Compiere behaviour):
 * <ul>
 * <li>Only approved (10) and rejected (9) documents; the Status filter field is not used.</li>
 * <li>The SELECT uses customer / batch / consumer / office columns of TBL_DOC_ENTITIES, which Compiere joins only when Reference No, Customer No,
 * Billing Month or Batch is given. Without one of them the Compiere statement fails (error swallowed) and the list stays EMPTY: same here.</li>
 * <li>Customer service centres (OU 9001-9020): types 84/23/16 only, live tables for 16/23 and the *_DATAENTRY tables for 84; role 1000448
 * (CSCenterEntry) sees only documents it approved itself, other centre users only their own office. "Revised Bill" is ignored.</li>
 * <li>Documents of user 1001996 are visible only to users 0, 100 and 1001996. Reference no. built from the batch ID (Lpad(doce_b_id_Ref)).</li>
 * </ul>
 * Differences: values are bind variables (Compiere pasted them into the SQL text and ran it through FNC_EXECUTE_QUERY), the INSERT runs
 * directly, SQL errors are shown instead of swallowed, and the CS_FQUEUE_ID sequence is checked before inserting.
 */
public class CustomerServicesFinalizeFilter extends SvrProcess {

	public static final int PROCESS_FILTER = 1000504;
	public static final int PROCESS_SHOWALL = 1000506;

	/** Oracle sequence of "CS_FQueue_ID.nextval" */
	public static final String SEQ_FQUEUE = "CS_FQUEUE_ID";

	/** AD_Role "CSCenterEntry" on the production DB (Compiere: 1000436 on the test DB, commented out) */
	private static final int ROLE_CSCENTER_ENTRY = 1000448;
	/** Compiere: documents of this user are hidden from everybody except users 0, 100 and 1001996 */
	private static final int HIDDEN_USER = 1001996;
	/** all transaction types of the finalized queue (Compiere doct_id_Ref) */
	private static final String DOC_TYPES = "16,18,26,21,23,24,20,25,22,84,174";

	private int clientId;
	private int orgId;
	private int userId;

	@Override
	protected void prepare() {
	}

	/** was RunProcess + doIt */
	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		int recID = getRecord_ID();
		clientId = getAD_Client_ID();
		userId = getAD_User_ID();
		orgId = Env.getAD_Org_ID(getCtx());
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " CS_QueueFilter_ID=" + recID + " client=" + clientId + " org=" + orgId + " user=" + userId);

		if (pid != PROCESS_FILTER)
			return CSPanelFilterButton.NOT_PORTED;

		try {
			filter(recID);
			setFButtons(recID);
		} finally {
			ProcessWindowRefresh.refreshAllTabs(getProcessInfo());
		}
		return "";
	}

	// -------------------------------------------------------------------- Filter

	/** was pvt_bln_FilterCSFinalizeQueue */
	private void filter(int recID) throws SQLException {
		String col1 = "", col2 = "", col5 = "", col6 = "", col7 = "";
		Timestamp col3 = null, col4 = null;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("select TRANSACTIONTYPE,ReferenceNo,TRANSDATEFROM,TRANSDATETO,CustomerNo,BILLING_MONTH,BATCH "
					+ "from cs_FQueuefilter where cs_queuefilter_id = ?", null);
			ps.setInt(1, recID);
			rs = ps.executeQuery();
			if (rs.next()) {
				col1 = nvl(rs.getString(1));
				col2 = nvl(rs.getString(2));
				col3 = rs.getTimestamp(3);
				col4 = rs.getTimestamp(4);
				col5 = nvl(rs.getString(5));
				col6 = nvl(rs.getString(6));
				col7 = nvl(rs.getString(7));
			}
		} finally {
			DB.close(rs, ps);
		}

		// role CSCenterEntry (only the first role is looked at, as in Compiere)
		int roleId = 0;
		if (DB.getSQLValue(null, "SELECT count(*) FROM AD_USER_ROLES WHERE ad_role_id IN (SELECT ad_role_id FROM AD_ROLE "
				+ "WHERE NAME = 'CSCenterEntry') and ad_user_id = ?", userId) > 0)
			roleId = Math.max(0, DB.getSQLValue(null, "SELECT DISTINCT AD_ROLE_ID FROM AD_USER_ROLES WHERE ad_role_id IN "
					+ "(SELECT ad_role_id FROM AD_ROLE WHERE NAME = 'CSCenterEntry') and ad_user_id = ?", userId));
		int userOu = userOuId();
		boolean centre = userOu >= 9001 && userOu <= 9020;

		// --- where clause: fixed part
		List<Object> wp = new ArrayList<>();
		StringBuilder wh = new StringBuilder(" where ");
		String subdiv = "";
		List<Object> sp = new ArrayList<>();
		if (centre) {
			if (roleId == ROLE_CSCENTER_ENTRY) {
				wh.append(" DOC_DOCT_ID_rEF IN ( 84,23,16) and doc_currentversion = doch_version and doch_docs_id_Ref= 10 AND DOCH_USR_ID_REF = ? and ");
				wp.add(userId);
				wh.append(hiddenUserClause(wp)).append(" and ");
			} else {
				wh.append(" DOC_DOCT_ID_rEF IN ( 84,23,16) AND ").append(hiddenUserClause(wp)).append(" and ");
				subdiv = " and doc_ou_id_ref = ? ";
				sp.add(userOu);
			}
			if (col1.trim().equals("Revised Bill"))
				col1 = "";
		} else
			wh.append(hiddenUserClause(wp)).append(" and ");

		// --- where clause: filter values
		boolean first = true;
		boolean applyFilter = false;
		boolean entitiesJoin = false;
		if (!col1.trim().equals("") && !col1.equals("Revised Bill")) {
			wh.append(first ? "" : " and ").append(" doct_name = ? ");
			wp.add(col1);
			first = false;
			applyFilter = true;
		}
		if (!col2.trim().equals("") && !col2.trim().equals("--")) {
			int[] ids = parseReferenceNo(col2); // org.compiere.lesco.cls_ReferenceNo_Parser.pbl_int_ParseIDs(1)
			entitiesJoin = true;
			wh.append(first ? "" : " and ").append(" doce_B_ID_Ref = ? and doce_OU_ID_Ref = ? and docE_ConsumerNo = ? ");
			wp.add(ids[0]);
			wp.add(ids[1]);
			wp.add(ids[2]);
			first = false;
			applyFilter = true;
		}
		if (col3 != null) {
			wh.append(first ? "" : " and ").append(" To_Char(doc_ExecutionDate,'YYYY-MM-DD') >= ? ");
			wp.add(col3.toString().substring(0, 10));
			first = false;
			applyFilter = true;
		}
		if (col4 != null) {
			wh.append(first ? "" : " and ").append(" To_Char(doc_ExecutionDate,'YYYY-MM-DD') <= ? ");
			wp.add(col4.toString().substring(0, 10));
			first = false;
			applyFilter = true;
		}
		if (!col5.trim().equals("0") && !col5.trim().equals("")) {
			entitiesJoin = true;
			wh.append(first ? "" : " and ").append(" docE_cust_id_ref = ? ");
			wp.add(number(col5, "Customer No"));
			first = false;
			applyFilter = true;
		}
		if (!col6.trim().equals("0") && !col6.trim().equals("")) {
			entitiesJoin = true;
			wh.append(first ? "" : " and ").append(" DOC_BILLCYC_ID_REF = ? ");
			wp.add(number(col6, "Billing Month"));
			first = false;
			applyFilter = true;
		}
		if (!col7.trim().equals("0") && !col7.trim().equals("")) {
			entitiesJoin = true;
			wh.append(first ? "" : " and ").append(" DOCE_B_ID_REF = ? ");
			wp.add(number(col7, "Batch"));
			first = false;
			applyFilter = true;
		}

		// Compiere deletes the old rows of this filter in every case
		execute("delete from cs_Fqueue where CS_QUEUEFILTER_ID = ? ", recID);
		if (!applyFilter) {
			log.info("Filter Data Not Selected");
			return;
		}
		if (!entitiesJoin) {
			// Compiere quirk kept (decision a): its statement references TBL_DOC_ENTITIES without joining it -> Oracle error -> empty list
			log.info("Finalized filter without Reference No / Customer No / Billing Month / Batch: list stays empty (same as Compiere)");
			return;
		}

		checkSequence();
		if (centre) {
			// live documents (16, 23) and the bill adjustments (84) of the data entry copy
			run(recID, " from tbl_doc_index  inner join tbl_doc_types on doc_doct_id_ref = doct_id and doct_id IN (16,23) "
					+ " inner join tbl_doc_status on doc_docs_id_ref = docs_id AND docs_id IN (9,10) "
					+ " INNER JOIN TBL_DOC_HISTORY ON DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = DOC_DOCS_ID_REF "
					+ " inner join tbl_doc_entities on doc_id = doce_doc_id_ref inner join tbl_md_operationUnits on ou_id = doce_ou_id_ref "
					+ wh + subdiv, wp, sp);
			run(recID, " from tbl_doc_index_DATAENTRY  inner join tbl_doc_types on doc_doct_id_ref = doct_id and doct_id IN (84) "
					+ " inner join tbl_doc_status on doc_docs_id_ref = docs_id AND docs_id IN (9,10) "
					+ " INNER JOIN TBL_DOC_HISTORY_DATAENTRY ON DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = DOC_DOCS_ID_REF "
					+ " inner join tbl_doc_entities_DATAENTRY on doc_id = doce_doc_id_ref inner join tbl_md_operationUnits on ou_id = doce_ou_id_ref "
					+ wh + subdiv, wp, sp);
		} else {
			List<Object> op = new ArrayList<>();
			op.add(orgId);
			op.add(orgId);
			run(recID, " from tbl_doc_index inner join tbl_doc_types on doc_doct_id_ref = doct_id and doct_id IN (" + DOC_TYPES + ") "
					+ " inner join tbl_doc_status on doc_docs_id_ref = docs_id AND docs_id IN (9,10) "
					+ " INNER JOIN TBL_DOC_HISTORY ON DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = DOC_DOCS_ID_REF "
					+ " inner join tbl_doc_entities on doc_id = doce_doc_id_ref inner join tbl_md_operationUnits on ou_id = doce_ou_id_ref "
					+ wh
					+ " and ( doce_ou_id_ref in (SELECT ou_id FROM tbl_md_operationunits ou WHERE ''||ou_code like "
					+ " (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code= ?) ) "
					+ " OR (doc_ou_id_ref in (SELECT ou_id FROM tbl_md_operationunits ou WHERE ''||ou_code in (SELECT REPLACE(''||OUS_SUBSET,'0','_') "
					+ " FROM TBL_MD_OU_SUBSET WHERE OUS_OU_ID_REF in (Select ou_id FROM tbl_md_operationunits WHERE ou_code = ?))) )) ",
					wp, op);
		}
	}

	// ----------------------------------------------------------- SQL building

	/** Compiere str_InsertQuery / insertTab + SelectPortion (same column list and expressions in all variants) */
	private String insertSelect(List<Object> params, int recID) {
		params.add(clientId);
		params.add(orgId);
		params.add(userId);
		params.add(userId);
		params.add(recID);
		return "insert into cs_FQueue (CS_QUEUE_ID,SELECTED,CUSTOMERID,REFERENCENO,DATETIME,UPDATETYPE,ApproveDate,ApprovedBy,Status,DOC_ID,"
				+ "CATEGORY,ADJUSTED_AMOUNT,SUBMITTED_BY,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,CREATEDBY,UPDATEDBY,CS_QUEUEFILTER_ID,TARIFF) "
				+ " select /*+ INDEX (TBL_DOC_INDEX TBL_DOCINDEX_INDEX) */ " + SEQ_FQUEUE + ".nextval, 'N', doce_cust_id_ref, "
				+ " Lpad(doce_b_id_Ref,2,0)|| '-' ||ou_code|| '-' || Lpad(doce_consumerno,7,0) RefNo, "
				+ " (select min(doch_timestamp) from tbl_doc_history where doch_doc_id_ref=doc_id), "
				+ " doct_name, "
				+ " (select max(doch_timestamp) from tbl_doc_history where doch_doc_id_ref=doc_id), "
				+ " NVL(DOCH_USR_ID_REF,0), "
				+ " DOCS_NAME || case when DOC_ISPOSTED = 0 and doc_doct_id_Ref in (84,16,23) and doc_docs_id_Ref = 10 then '(Queue for Month End)' else '' end as status, "
				+ " doc_id, "
				+ " case when doct_id = 84 then (select UCBILLA_CATAGORY FROM TBL_CUSTOMERBILLADJ_DATAENTRY WHERE doc_id = UCBILLA_DOC_ID_REF AND UCBILLA_VERSION = DOC_CURRENTVERSION) "
				+ " when doct_id = 25 then (select Decode(UWEFS_UPDATETYPE,1,'A',2,'C',3,'D') FROM TBL_WEFREESUPPLY WHERE doc_id = UWEFS_DOC_ID_REF AND UWEFS_VERSION = DOC_CURRENTVERSION ) END, "
				+ " case when doct_id = 84 then (select NVL(to_char(UBILLD_AMNTPAYABLE),'') || CASE WHEN UBILLD_KWHUNITS <> 0 THEN ' / '|| UBILLD_KWHUNITS ELSE '' END "
				+ "   from TBL_BILLINGDETAIL_DATAENTRY where UBILLD_DOC_ID_REF=DOC_ID and UBILLD_VERSION=DOC_CURRENTVERSION) "
				+ " when doct_id = 23 then (select (((ubi_amountperinstallments*(ubi_noofinstallment-1))+ubi_downpayment)||'/'||(ubi_noofinstallment)) amount "
				+ "   from tbl_billinstallment where ubi_doc_id_ref = doc_id and ubi_version = DOC_CURRENTVERSION) END, "
				+ " (SELECT DOCH_USR_ID_REF FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = 18), "
				+ " ?, ?, 'Y', sysdate, sysdate, ?, ?, ?, "
				+ " (select TRF_ABBREVIATION From tbl_doc_entities inner join tbl_md_customers on doce_cust_id_REf= cust_id "
				+ "   inner join tbl_md_tariffs on trf_id = cust_trf_id_Ref where doce_doc_id_Ref = doc_id ) trf_code ";
	}

	/** Compiere: documents of user 1001996 are visible only to users 0, 100 and 1001996 */
	private String hiddenUserClause(List<Object> params) {
		params.add(userId);
		return "(doc_usr_id_ref <> " + HIDDEN_USER + " or (doc_usr_id_ref = " + HIDDEN_USER + " and ? in (0,100," + HIDDEN_USER + ")) )";
	}

	/**
	 * cls_ReferenceNo_Parser.pbl_int_ParseIDs: "batch-ou-consumer" split on "-", each part an int; a missing or non-numeric part stops the
	 * parsing and leaves it and the following parts 0 (Compiere ignored the error code).
	 */
	public static int[] parseReferenceNo(String refNo) {
		int[] ids = new int[3];
		String[] parts = refNo.split("-", 0);
		for (int i = 0; i < 3; i++) {
			if (i >= parts.length || parts[i] == null || parts[i].trim().equals(""))
				break;
			try {
				ids[i] = Integer.parseInt(parts[i]);
			} catch (NumberFormatException e) {
				break;
			}
		}
		return ids;
	}

	private static BigDecimal number(String value, String field) {
		try {
			return new BigDecimal(value.trim());
		} catch (NumberFormatException e) {
			throw new AdempiereException("Invalid " + field + ": " + value);
		}
	}

	// ------------------------------------------------------------------- helpers

	/** was prt_bln_setFButtons: one CS_FQUEUEBUTTONS row whose key is the filter id */
	private void setFButtons(int recID) throws SQLException {
		execute("DELETE FROM CS_FQUEUEBUTTONS where CS_QUEUEFILTER_ID = ?", recID);
		int clash = DB.getSQLValue(null, "SELECT count(*) FROM CS_FQUEUEBUTTONS WHERE CS_QUEUEBUTTONS_ID = ?", recID);
		if (clash > 0)
			throw new AdempiereException("CS_FQUEUEBUTTONS.CS_QUEUEBUTTONS_ID " + recID + " is already used by a row of another filter");
		execute("insert into CS_FQUEUEBUTTONS (AD_Client_ID,AD_Org_ID,Created,CreatedBy,Updated,UpdatedBy,IsActive,"
				+ " CS_QUEUEBUTTONS_ID,NO_OF_REC,PRINTREVISEDBILL,PRINTTRANS,VIEWDETAILS,CS_QUEUEFILTER_ID) "
				+ " VALUES(0,0,SYSDATE,0,SYSDATE,0,'Y',?,0,'N','N','N',?)", recID, recID);
	}

	/** Guard: CS_FQUEUE_ID must be ahead of the data (one sequence value is used up by the check) */
	private void checkSequence() {
		int max = DB.getSQLValue(null, "SELECT NVL(MAX(CS_QUEUE_ID),0) FROM CS_FQUEUE");
		int next = CsSequence.nextId(SEQ_FQUEUE);
		if (next <= max)
			throw new AdempiereException("Oracle sequence " + SEQ_FQUEUE + " (next " + next + ") is behind CS_FQUEUE (max CS_QUEUE_ID " + max
					+ "). Nothing was inserted. Ask the DBA to advance the sequence.");
	}

	/** was plb_int_returnOUid / int_ou_id_Ref: OU of the newest TBL_USERS row of the user, 0 when none */
	private int userOuId() {
		try {
			int v = DB.getSQLValueEx(null, "SELECT UUSR_OU_ID_REF FROM TBL_USERS WHERE UUSR_ID = ? AND uusr_doc_id_ref = "
					+ "(select max(uusr_doc_id_ref) FROM TBL_USERS WHERE UUSR_ID = ?)", userId, userId);
			return Math.max(v, 0);
		} catch (Exception e) {
			return 0;
		}
	}

	/** INSERT ... SELECT + fromWhere; parameters: select list, then where, then tail (sub-division / office scope) */
	private void run(int recID, String fromWhere, List<Object> whereParams, List<Object> tailParams) {
		List<Object> params = new ArrayList<>();
		String sql = insertSelect(params, recID) + fromWhere;
		params.addAll(whereParams);
		params.addAll(tailParams);
		if (log.isLoggable(Level.FINE))
			log.fine(sql + " params=" + params);
		PreparedStatement ps = null;
		try {
			ps = DB.prepareStatement(sql, null);
			for (int i = 0; i < params.size(); i++)
				ps.setObject(i + 1, params.get(i));
			int n = ps.executeUpdate();
			if (log.isLoggable(Level.INFO))
				log.info("cs_FQueue rows inserted: " + n);
		} catch (SQLException e) {
			log.log(Level.SEVERE, sql, e);
			throw new AdempiereException("Could not build the finalized list: " + e.getMessage(), e);
		} finally {
			DB.close(ps);
		}
	}

	private void execute(String sql, Object... params) throws SQLException {
		PreparedStatement ps = null;
		try {
			ps = DB.prepareStatement(sql, null);
			for (int i = 0; i < params.length; i++)
				ps.setObject(i + 1, params[i]);
			ps.executeUpdate();
		} finally {
			DB.close(ps);
		}
	}

	private static String nvl(String s) {
		return s == null ? "" : s;
	}
}
