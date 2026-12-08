package com.lesco.process.process.cs;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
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
 * Port of Compiere <code>org.compiere.cs.pbl_cls_CustomerServicesFilter_DataEntry</code> (E:\cs, window
 * "Customer Services Queue", AD_Window 1000393), branches:
 * <ul>
 * <li>1000417 Filter    (was pvt_bln_FilterCSQueue)</li>
 * <li>1000415 Show All  (was pvt_bln_ShowAllCSQueue)</li>
 * </ul>
 * both followed by prt_bln_setButtons (one CS_QUEUEBUTTONS row), then the tabs are reloaded (was pi.refreshWindow(1),(2)).
 * Any other AD_Process_ID of the class (1000504/1000506 finalized queue) gets {@link CSPanelFilterButton#NOT_PORTED}.
 * <p>
 * Compiere and iDempiere share the same database: no table or Application Dictionary change is needed.
 * Differences to Compiere: filter values and ids are bind variables (Compiere pasted them into the SQL and ran it through the
 * DB function FNC_EXECUTE_QUERY); the INSERT ... SELECT is run directly; SQL errors are reported instead of being swallowed.
 */
public class CustomerServicesFilter extends SvrProcess {

	public static final int PROCESS_FILTER = 1000417;
	public static final int PROCESS_SHOWALL = 1000415;

	/** Oracle sequence used by Compiere in "CS_QUEUE_ID.nextval" (the sequence name is the column name) */
	public static final String SEQ_QUEUE = "CS_QUEUE_ID";

	/** AD_Role of the "CSCenterEntry" users on the production DB (Compiere: 1000436 on the test DB, commented out) */
	private static final int ROLE_CSCENTER_ENTRY = 1000448;
	/** Compiere: documents of this user are hidden from everybody except users 0, 100 and 1001996 */
	private static final int HIDDEN_USER = 1001996;
	/** all transaction types of the queue: Compiere doct_id list */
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

		if (pid != PROCESS_FILTER && pid != PROCESS_SHOWALL)
			return CSPanelFilterButton.NOT_PORTED;

		try {
			if (pid == PROCESS_FILTER)
				filterQueue(recID);
			else
				showAllQueue(recID);
			setButtons(recID);
		} finally {
			ProcessWindowRefresh.refreshAllTabs(getProcessInfo());
		}
		return "";
	}

	// ------------------------------------------------------------------ Show All

	/** was pvt_bln_ShowAllCSQueue */
	private void showAllQueue(int recID) throws SQLException {
		int billcycId = DB.getSQLValue(null, "SELECT BILLCYC_ID FROM TBL_MD_BILLINGCYCLES WHERE BILLCYC_ISCURRENT=1");
		if (billcycId < 0)
			billcycId = 0;
		deleteQueue(recID);
		checkSequence();

		// 1. live documents of all queue types
		showAllInsert(recID, billcycId, Src.LIVE);
		// 2. Compiere ins_CP_52: bill adjustments (doct 84) of the data entry copy of the tables
		showAllInsert(recID, billcycId, Src.DATAENTRY);
	}

	private void showAllInsert(int recID, int billcycId, Src src) throws SQLException {
		boolean de = src == Src.DATAENTRY;
		List<Object> params = new ArrayList<>();
		StringBuilder sql = new StringBuilder(insert(false));
		sql.append(select(params, recID, src, true, false));
		sql.append(de ? " FROM tbl_doc_index_dataentry " : " FROM tbl_doc_index ");
		sql.append(" inner join tbl_doc_types on doc_doct_id_ref = doct_id and doct_id ").append(de ? "= 84" : "IN (" + DOC_TYPES + ")");
		sql.append(" inner join tbl_doc_status on doc_docs_id_ref = docs_id AND docs_id IN (18,7) AND DOC_ID > 0 ");
		sql.append(" where DOC_BILLCYC_ID_REF = ? AND ");
		params.add(billcycId);
		sql.append(hiddenUserClause(params)).append(" and ").append(ouScope(params));
		run(sql.toString(), params);
	}

	// -------------------------------------------------------------------- Filter

	/** was pvt_bln_FilterCSQueue */
	private void filterQueue(int recID) throws SQLException {
		String col1 = "", col2 = "", col4 = "";
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("select TRANSACTIONTYPE,status,BATCH_NO from cs_queuefilter where cs_queuefilter_id = ?", null);
			ps.setInt(1, recID);
			rs = ps.executeQuery();
			if (rs.next()) {
				col1 = nvl(rs.getString(1));
				col2 = nvl(rs.getString(2));
				col4 = nvl(rs.getString(3));
			}
		} finally {
			DB.close(rs, ps);
		}

		// users of role CSCenterEntry (only the first role is looked at, as in Compiere)
		int roleId = 0;
		if (DB.getSQLValue(null, "SELECT count(*) FROM AD_USER_ROLES WHERE ad_role_id IN (SELECT ad_role_id FROM AD_ROLE "
				+ "WHERE NAME = 'CSCenterEntry') and ad_user_id = ?", userId) > 0)
			roleId = Math.max(0, DB.getSQLValue(null, "SELECT DISTINCT AD_ROLE_ID FROM AD_USER_ROLES WHERE ad_role_id IN "
					+ "(SELECT ad_role_id FROM AD_ROLE WHERE NAME = 'CSCenterEntry') and ad_user_id = ?", userId));

		int userOu = userOuId();
		// quirk kept: users of OU 9001 cannot filter "Revised Bill" (the filter is ignored)
		if (userOu == 9001 && col1.trim().equals("Revised Bill"))
			col1 = "";

		deleteQueue(recID);

		// where clause
		List<Object> wp = new ArrayList<>();
		StringBuilder wh = new StringBuilder(" where ");
		if (roleId == ROLE_CSCENTER_ENTRY) {
			wh.append(" DOC_DOCT_ID_rEF IN ( 84,23,16) AND doc_usr_id_ref = ? and ");
			wp.add(userId);
		}
		wh.append(hiddenUserClause(wp)).append(" and ");
		boolean first = true;
		boolean applyFilter = false;
		boolean entitiesJoin = false;
		if (!col1.trim().equals("")) {
			wh.append(first ? "" : " and ").append(" doct_name= ? ");
			wp.add(col1);
			first = false;
			applyFilter = true;
		}
		if (!col2.trim().equals("")) {
			wh.append(first ? "" : " and ").append(" docs_name LIKE ? ");
			wp.add(col2);
			first = false;
			applyFilter = true;
		}
		if (!col4.trim().equals("") && !col4.trim().equals("0")) {
			BigDecimal batch;
			try {
				batch = new BigDecimal(col4.trim());
			} catch (NumberFormatException e) {
				throw new AdempiereException("Invalid Batch: " + col4);
			}
			entitiesJoin = true;
			wh.append(first ? "" : " and ").append(" DOCE_B_ID_REF= ? ");
			wp.add(batch);
			first = false;
			applyFilter = true;
		}
		if (!applyFilter) {
			log.info("Filter Data Not Selected");
			return;
		}

		// ou restriction
		List<Object> op = new ArrayList<>();
		String ou;
		if (userOu >= 9001 && userOu <= 9012) {
			ou = " and doc_ou_id_ref = ? ";
			op.add(userOu);
		} else {
			ou = " and " + ouScope(op);
		}

		String login = DB.getSQLValueString(null, "SELECT substr(USR_LOGIN,0,3) FROM TBL_AC_USERS WHERE USR_ID = ?", userId);
		login = nvl(login);
		boolean special = userId == 1006837 || userId == 1006838 || userId == 1006839 || login.equalsIgnoreCase("Dmo")
				|| login.equalsIgnoreCase("Amo") || login.equalsIgnoreCase("Mgo");

		String sql;
		List<Object> params = new ArrayList<>();
		if (col1.equalsIgnoreCase("Bill Instalment") && special) {
			// only bill instalments (doct 23), live tables
			sql = insert(false) + select(params, recID, Src.LIVE, false, false)
					+ " FROM tbl_doc_index "
					+ " inner join tbl_doc_types on doc_doct_id_ref = doct_id and doct_id = 23  \n "
					+ " inner join tbl_doc_status on doc_docs_id_ref = docs_id  AND docs_id IN (18,7)  \n "
					+ (entitiesJoin ? " inner join tbl_doc_entities on doc_id = doce_doc_id_ref  \n " : "");
		} else if (col1.equalsIgnoreCase("CP-52") && !special) {
			// bill adjustments (doct 84) of the data entry copy, with ADJUSTED_UNITS
			sql = insert(true) + select(params, recID, Src.DATAENTRY, false, true)
					+ " FROM TBL_DOC_INDEX_DATAENTRY  \n "
					+ " inner join tbl_doc_types on doc_doct_id_ref = doct_id and doct_id = 84  \n  "
					+ " inner join tbl_doc_status on doc_docs_id_ref = docs_id AND docs_id IN (18,7) \n "
					+ (entitiesJoin ? " inner join TBL_DOC_ENTITIES_DATAENTRY on doc_id = doce_doc_id_ref \n  " : "");
		} else if (!special) {
			// all queue types, live tables
			sql = insert(false) + select(params, recID, Src.LIVE, false, false)
					+ " FROM tbl_doc_index  \n "
					+ " inner join tbl_doc_types on doc_doct_id_ref = doct_id and doct_id IN (" + DOC_TYPES + ")   \n "
					+ " inner join tbl_doc_status on doc_docs_id_ref = docs_id   AND docs_id IN (18,7) AND DOC_ID > 0  \n  "
					+ (entitiesJoin ? " inner join tbl_doc_entities on doc_id = doce_doc_id_ref \n  " : "");
		} else {
			// Compiere quirk kept: special users (Dmo/Amo/Mgo, 1006837-9) get nothing for any type except Bill Instalment
			log.info("Filter: nothing is listed for this user and transaction type (same as Compiere)");
			return;
		}
		sql += wh + ou;
		params.addAll(wp);
		params.addAll(op);
		checkSequence();
		run(sql, params);
	}

	// ----------------------------------------------------------- SQL building

	/** table set: live documents or the "data entry" copy */
	private enum Src {
		LIVE("tbl_doc_entities", "tbl_doc_history", "TBL_CUSTOMERBILLADJUSTMENT"),
		DATAENTRY("TBL_DOC_ENTITIES_DATAENTRY", "TBL_DOC_HISTORY_DATAENTRY", "TBL_CUSTOMERBILLADJ_DATAENTRY");

		final String entities, history, adj;

		Src(String entities, String history, String adj) {
			this.entities = entities;
			this.history = history;
			this.adj = adj;
		}
	}

	/** "insert into cs_queue (...) " (column list is the same in all Compiere variants, ADJUSTED_UNITS only for CP-52 filter) */
	private static String insert(boolean withUnits) {
		return "insert into cs_queue (CS_QUEUE_ID,SELECTED,CUSTOMERID,REFERENCENO,DATETIME,UPDATETYPE,STATUS,DOC_ID,CATEGORY,"
				+ (withUnits ? "ADJUSTED_UNITS," : "") + "ADJUSTED_AMOUNT,SUBMITTED_BY,AD_CLIENT_ID,AD_ORG_ID,ISACTIVE,CREATED,UPDATED,"
				+ "CREATEDBY,UPDATEDBY,CS_QUEUEFILTER_ID,TARIFF) ";
	}

	/**
	 * "SELECT ..." list (the part before FROM). Adds the bind values of the list to params.
	 * @param showAll Show All amount (sum of billed components) instead of the Filter amount (amount payable / kwh units)
	 * @param units adds the ADJUSTED_UNITS expression (CP-52 filter only)
	 */
	private String select(List<Object> params, int recID, Src s, boolean showAll, boolean units) {
		boolean de = s == Src.DATAENTRY;
		String hint = de ? "" : "/*+ INDEX (TBL_DOC_INDEX TBL_DOCINDEX_INDEX) */ ";
		String amount84;
		if (showAll) {
			if (de)
				amount84 = "(select NVL(to_char(SUM(UBILLC_COMPVALUE)),'') FROM TBL_BILLEDCOMPONENTS_DATAENTRY where UBILLC_UBILLD_ID_REF="
						+ "(select UBILLD_ID from TBL_BILLINGDETAIL_DATAENTRY where UBILLD_DOC_ID_REF=DOC_ID and UBILLD_VERSION=DOC_CURRENTVERSION) "
						+ "and UBILLC_CHARGESTYPE in (1,33,34,31))";
			else
				amount84 = "(select NVL(to_char(SUM(UBILLC_COMPVALUE)),'') FROM tbl_BilledComponents where UBILLC_UBILLD_ID_REF="
						+ "(select UBILLD_ID from tbl_BillingDetail where UBILLD_DOC_ID_REF=DOC_ID and UBILLD_VERSION=DOC_CURRENTVERSION) "
						+ "and UBILLC_CHARGESTYPE=1)";
		} else {
			amount84 = "(select NVL(to_char(UBILLD_AMNTPAYABLE),'') || CASE WHEN UBILLD_KWHUNITS <> 0 THEN   ' / '|| UBILLD_KWHUNITS  ELSE '' END "
					+ "from TBL_BILLINGDETAIL_DATAENTRY where UBILLD_DOC_ID_REF=DOC_ID and UBILLD_VERSION=DOC_CURRENTVERSION)";
		}
		String submittedBy = "(SELECT TO_CHAR(DOCH_TIMESTAMP,'DD-MM-YYYY HH:MI AM')||'  BY  ' FROM " + s.history
				+ " WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF in ( 18))"
				+ "||NVL((SELECT UPPER(NAME) FROM AD_USER WHERE AD_USER_ID = (SELECT DOCH_USR_ID_REF FROM " + s.history
				+ " WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF in ( 18))),'')";

		StringBuilder sb = new StringBuilder();
		sb.append(" SELECT ").append(hint).append(SEQ_QUEUE).append(".nextval, 'N', ");
		sb.append("(Select doce_cust_id_ref from ").append(s.entities).append(" where doc_id = doce_doc_id_ref), ");
		sb.append("(SELECT Lpad(b_no,2,0)|| '-' ||ou_code|| '-' || Lpad(doce_consumerno,7,0) FROM ").append(s.entities)
				.append(" inner join tbl_md_batches on b_id=doce_b_id_ref inner join tbl_md_operationUnits on ou_id = doce_ou_id_ref "
						+ "Where doc_id = doce_doc_id_ref) RefNo, ");
		sb.append("(SELECT max(doch_timestamp) FROM ").append(s.history).append(" WHERE doch_doc_id_ref=doc_id), ");
		sb.append("doct_name, docs_name, doc_id, ");
		// CATEGORY
		sb.append(" case when doct_id = 84 then (select UCBILLA_CATAGORY FROM ").append(s.adj)
				.append(" WHERE doc_id = UCBILLA_DOC_ID_REF AND UCBILLA_VERSION = DOC_CURRENTVERSION) ")
				.append(" when doct_id = 25 then (select Decode(UWEFS_UPDATETYPE,1,'A',2,'C',3,'D') FROM TBL_WEFREESUPPLY "
						+ "WHERE doc_id = UWEFS_DOC_ID_REF AND UWEFS_VERSION = DOC_CURRENTVERSION ) END, ");
		if (units)
			sb.append(" case when doct_id = 84 then (select UCBILLA_TOTALUNITADJUSTED FROM ").append(s.adj)
					.append(" WHERE doc_id = UCBILLA_DOC_ID_REF AND UCBILLA_VERSION = DOC_CURRENTVERSION) end, ");
		// ADJUSTED_AMOUNT
		sb.append(" case when doct_id = 84 then ").append(amount84)
				.append(" when doct_id = 23 then (select (((ubi_amountperinstallments*(ubi_noofinstallment-1))+ubi_downpayment)||'/'||(ubi_noofinstallment)) "
						+ "amount from tbl_billinstallment where ubi_doc_id_ref = doc_id and ubi_version = DOC_CURRENTVERSION)  END, ");
		sb.append(submittedBy).append(", ");
		sb.append("?,?,'Y',sysdate,sysdate,?,?,?, ");
		params.add(clientId);
		params.add(orgId);
		params.add(userId);
		params.add(userId);
		params.add(recID);
		sb.append("(select TRF_ABBREVIATION From ").append(s.entities)
				.append(" inner join tbl_md_customers on doce_cust_id_REf=  cust_id "
						+ " inner join tbl_md_tariffs on trf_id = cust_trf_id_Ref where doce_doc_id_Ref = doc_id ) trf_code \n ");
		return sb.toString();
	}

	/** Compiere: documents of user 1001996 are visible only to users 0, 100 and 1001996 */
	private String hiddenUserClause(List<Object> params) {
		params.add(userId);
		return "(doc_usr_id_ref <> " + HIDDEN_USER + " or (doc_usr_id_ref = " + HIDDEN_USER + " and ? in  (0,100," + HIDDEN_USER + "))   )";
	}

	/** office scope of Filter: operation units under the user's office, or the subset of it */
	private String ouScope(List<Object> params) {
		params.add(orgId);
		params.add(orgId);
		return "( doc_ou_id_ref in  \n (SELECT ou_id FROM tbl_md_operationunits ou \n  "
				+ " WHERE ''||ou_code like  \n "
				+ " (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code=?) ) \n  "
				+ " OR (doc_ou_id_ref in  \n  "
				+ "(SELECT ou_id FROM tbl_md_operationunits ou  WHERE ''||ou_code in  (SELECT REPLACE(''||OUS_SUBSET,'0','_') "
				+ "FROM TBL_MD_OU_SUBSET WHERE OUS_OU_ID_REF in (Select ou_id FROM tbl_md_operationunits WHERE ou_code = ?))) ))  \n ";
	}

	// ------------------------------------------------------------------- helpers

	/** was prt_bln_setButtons: one button-state row whose key is the filter id */
	private void setButtons(int recID) throws SQLException {
		execute("DELETE FROM CS_QUEUEBUTTONS where CS_QUEUEFILTER_ID = ?", recID);
		// never overwrite / collide with a row of another filter
		int clash = DB.getSQLValue(null, "SELECT count(*) FROM CS_QUEUEBUTTONS WHERE CS_QUEUEBUTTONS_ID = ?", recID);
		if (clash > 0)
			throw new AdempiereException("CS_QUEUEBUTTONS_ID " + recID + " is already used by a row of another filter");
		execute("insert into CS_QUEUEBUTTONS (AD_Client_ID,AD_Org_ID,Created,CreatedBy,Updated,UpdatedBy,IsActive,"
				+ " ALLOWEDIT,APPROVE,CS_QUEUEBUTTONS_ID,EDIT,NO_OF_REC,PRINTREVISEDBILL,PRINTTRANS,REJECT,BStatus,VIEWDETAILS,CS_QUEUEFILTER_ID) "
				+ " VALUES(0,0,SYSDATE,0,SYSDATE,0,'Y','N','N',?,'N',0,'N','N','N',0,'N',?)", recID, recID);
	}

	private void deleteQueue(int recID) throws SQLException {
		execute("delete from cs_queue where CS_QUEUEFILTER_ID = ? ", recID);
	}

	/**
	 * Guard: the Oracle sequence CS_QUEUE_ID must be ahead of the data, otherwise the insert would collide with existing rows.
	 * (A sequence value is used up by the check; sequences are not transactional.)
	 */
	private void checkSequence() {
		int max = DB.getSQLValue(null, "SELECT NVL(MAX(CS_QUEUE_ID),0) FROM CS_QUEUE");
		int next = CsSequence.nextId(SEQ_QUEUE);
		if (next <= max)
			throw new AdempiereException("Oracle sequence " + SEQ_QUEUE + " (next " + next + ") is behind CS_QUEUE (max CS_QUEUE_ID " + max
					+ "). Nothing was inserted. Ask the DBA to advance the sequence.");
	}

	/** was plb_int_returnOUid: operation unit of the newest TBL_USERS row of the user, 0 when none */
	private int userOuId() {
		try {
			int v = DB.getSQLValueEx(null, "SELECT UUSR_OU_ID_REF FROM TBL_USERS WHERE UUSR_ID = ? AND uusr_doc_id_ref = "
					+ "(select max(uusr_doc_id_ref) FROM TBL_USERS WHERE UUSR_ID = ?)", userId, userId);
			return Math.max(v, 0);
		} catch (Exception e) {
			return 0;
		}
	}

	private void run(String sql, List<Object> params) throws SQLException {
		if (log.isLoggable(Level.FINE))
			log.fine(sql + " params=" + params);
		PreparedStatement ps = null;
		try {
			ps = DB.prepareStatement(sql, null);
			for (int i = 0; i < params.size(); i++)
				ps.setObject(i + 1, params.get(i));
			int n = ps.executeUpdate();
			if (log.isLoggable(Level.INFO))
				log.info("cs_queue rows inserted: " + n);
		} catch (SQLException e) {
			log.log(Level.SEVERE, sql, e);
			throw new AdempiereException("Could not build the queue: " + e.getMessage(), e);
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
