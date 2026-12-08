package com.lesco.process.process.cm;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.logging.Level;

import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Env;
import org.compiere.util.Trx;

import com.lesco.process.process.cs.CSPanelFilterButton;
import com.lesco.process.util.ProcessWindowRefresh;

/**
 * Port of Compiere <code>org.compiere.apps.cm.pbl_cls_CustomerMeteringFilter</code> (E:\cm\pbl_cls_CustomerMeteringFilter.java; same logic
 * as the running Compiere.jar for these process ids), window 1000208 "MR Control Panel" / 1001179 "DT MR Control Panel", Record_ID =
 * MR_CP_TAB1_ID:
 * <ul>
 * <li>1000136 Filter: MR documents (doc types 4, 5, 6, 135; statuses 1-7, 17, 58) of the batch / subdivision / type / billing cycle of the
 * filter row, inside the user's office scope, into MR_CP_TAB2 via Oracle FNC_EXECUTE_QUERY; new button row MR_CP_TAB3</li>
 * <li>1002731 DT Filter: the same for Distribution Transformer MR (doc type 155, TBL_DT_MRMASTER, ISSELECTED_DT, button row DT_CP_TAB3)</li>
 * <li>1000262 Show All: the documents of the billing cycle (no batch / subdivision / type), statuses 1-7, 17 (no 58), direct insert</li>
 * </ul>
 * Office scope = Compiere pi.getAD_Org_ID() = the login organization, whose id is the OU code (e.g. 11000). Nothing in the MR / billing
 * data is changed: only the panel tables MR_CP_TAB2 / MR_CP_TAB3 / DT_CP_TAB3 of this filter row. Compiere ran every statement on an
 * auto-commit connection; here too (no transaction).
 * <p>
 * Intended differences: when FNC_EXECUTE_QUERY does not return 1 the message is shown (Compiere only printed it); the type value is
 * quote-escaped inside the SQL text.
 */
public class CustomerMeteringFilter extends SvrProcess {

	public static final int PROCESS_FILTER = 1000136;
	public static final int PROCESS_SHOW_ALL = 1000262;
	public static final int PROCESS_DT_FILTER = 1002731;

	private static final String STATUSES = "DOCS_ID IN(1,2,3,4,5,6,7,17,58 )";

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		int recID = getRecord_ID();
		int org = Env.getAD_Org_ID(getCtx()); // Compiere pi.getAD_Org_ID(): login org = OU code
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " MR_CP_TAB1_ID=" + recID + " org=" + org);
		if (pid != PROCESS_FILTER && pid != PROCESS_SHOW_ALL && pid != PROCESS_DT_FILTER)
			return CSPanelFilterButton.NOT_PORTED;

		// batchno_subdiv_type_billcyc of the filter row (Compiere: one string split on "_", bad parts = 0)
		List<Object> f = DB.getSQLValueObjectsEx(null, "SELECT NVL(batchno,0), NVL(subdiv,0), NVL(type,'0'), NVL(BILLCYC,0) FROM mr_cp_tab1 "
				+ "WHERE mr_cp_tab1_id = ?", recID);
		int batch = 0, subdiv = 0, billcyc = 0;
		String type = null;
		if (f != null && f.size() >= 4) {
			batch = toInt(f.get(0));
			subdiv = toInt(f.get(1));
			type = f.get(2) == null ? null : f.get(2).toString();
			billcyc = toInt(f.get(3));
		}
		if (type == null || type.equals("0"))
			type = null;

		String msg = "";
		if (pid == PROCESS_SHOW_ALL) {
			showAll(recID, billcyc, org);
		} else {
			boolean dt = pid == PROCESS_DT_FILTER;
			DB.executeUpdateEx("DELETE FROM mr_cp_tab2 WHERE mr_cp_tab1_id = ?", new Object[] { recID }, null);
			if (type == null && subdiv == 0 && batch == 0 && billcyc == 0) {
				ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo()); // Compiere: return false, nothing listed
				return "";
			}
			String schedule = DB.getSQLValueStringEx(null, "SELECT TO_CHAR(UBSD_MRFINALDATE,'YYYYMMDD') FROM TBL_DOC_INDEX "
					+ "INNER JOIN TBL_BILLINGSCHEDULE ON UBS_DOC_ID_REF = DOC_ID AND UBS_VERSION = DOC_CURRENTVERSION "
					+ "INNER JOIN TBL_BILLINGSCHEDULEDETAIL ON UBSD_DOC_ID_REF = DOC_ID AND UBSD_VERSION = DOC_CURRENTVERSION "
					+ "WHERE DOC_DOCT_ID_REF = 41 AND DOC_DOCS_ID_REF = 37 AND DOC_BILLCYC_ID_REF = ? AND UBSD_B_ID_REF = ?", billcyc, batch);
			if (type == null && subdiv == 0 && batch == 0) {
				// Compiere built SQL without "where" here, the function failed and nothing was listed
				msg = "Please select Batch, Sub Division or Type.";
			} else {
				String insert = filterInsert(recID, batch, subdiv, type, billcyc, org, schedule == null ? "" : schedule, dt);
				String ret = executeQuery(insert);
				if (!"1".equals(ret == null ? null : ret.trim())) {
					log.warning("FNC_EXECUTE_QUERY returned " + ret + " for MR filter " + recID);
					msg = "Error in Filter: FNC_EXECUTE_QUERY returned " + ret;
				}
			}
			newButtonRow(recID, dt);
		}
		ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo()); // Compiere: pi.refreshWindow(1), (2)
		return msg;
	}

	/** the INSERT ... SELECT of Filter (doc types 4,5,6,135) / DT Filter (doc type 155), as passed to FNC_EXECUTE_QUERY */
	private static String filterInsert(int recID, int batch, int subdiv, String type, int billcyc, int org, String schedule, boolean dt) {
		String master = dt ? "TBL_DT_MRMASTER" : "TBL_MRMASTER";
		String p = dt ? "UDTMRM" : "UMRM";
		StringBuilder q = new StringBuilder();
		q.append(" insert into mr_cp_tab2 (MR_CP_TAB1_ID,DOC_ID, BATCHNO, SUBDIV, TYPE, STATUS, SCHEDULED_DATE, ACTUAL_DATE, MR_DOCS_ID_REF , MR_CP_TAB2_ID, ")
				.append(dt ? "ISSELECTED_DT" : "ISSELECTED")
				.append(", ISACTIVE, CREATED, CREATEDBY, UPDATED, UPDATEDBY, AD_CLIENT_ID, AD_ORG_ID,SUBMITTEDBY,FINALIZEDBY,TOTAL_CUSTOMERS,ENTERED_RECORDS) ")
				.append(" select /*+ INDEX (TBL_DOC_INDEX TBL_DOCINDEX_INDEX) */  ").append(recID).append(" as MR_CP_TAB1_ID,  doc_id,  B_NO as batchno, ")
				.append(" OU_CODE as subdiv, doct_name as type, docs_name as status,  TO_DATE('").append(schedule).append("','YYYYMMDD'),")
				.append(" case when docs_id = 6 then to_date((select to_char(max(doch_timeStamp),'dd/mm/yyyy') from tbl_doc_history where doch_doc_id_ref = doc_id),'dd/mm/yyyy') else null end as ACTUAL_DATE ,  ")
				.append(" DOCS_ID as MR_DOCS_ID_REF,  MR_CP_TAB2_ID.nextval,  'N',  'Y', sysdate, 0, sysdate, 0, 0, 0,  ")
				.append(submittedFinalizedBy())
				.append("  GREATEST(NVL(").append(p).append("_NOOFMRRECORDS,0),NVL(").append(p).append("_MRRECORDSENTERED,0)) ").append(p)
				.append("_NOOFMRRECORDS, ").append(p).append("_MRRECORDSENTERED ")
				.append(fromJoins())
				.append("  LEFT OUTER JOIN ").append(master).append(" ON ").append(p).append("_DOC_ID_REF = DOC_ID AND ").append(p)
				.append("_VERSION = DOC_CURRENTVERSION ");
		String t = type == null ? null : type.replace("'", "''");
		if (t != null && subdiv != 0 && batch != 0)
			q.append("where  doce_b_id_ref = ").append(batch).append(" and doce_ou_id_ref = ").append(subdiv).append(" and doct_name like ('").append(t).append("%') and ");
		else if (t != null && subdiv != 0)
			q.append("where  doce_ou_id_ref = ").append(subdiv).append(" and doct_name like ('").append(t).append("%') and ");
		else if (t != null && batch != 0)
			q.append("where  doce_b_id_ref = ").append(batch).append(" and doct_name like ('").append(t).append("%') and ");
		else if (t != null)
			q.append("where   doct_name like ('").append(t).append("%') and ");
		else if (subdiv != 0 && batch != 0)
			q.append("where  doce_b_id_ref = ").append(batch).append(" and doce_ou_id_ref =").append(subdiv).append(" and ");
		else if (subdiv != 0)
			q.append("where   doce_ou_id_ref = ").append(subdiv).append(" and  ");
		else if (batch != 0)
			q.append("where  doce_b_id_ref = ").append(batch).append(" and  ");
		q.append(" DOCE_CUST_ID_REF = 0 and DOCE_CONSUMERNO = 0 and doc_billcyc_id_ref = ").append(billcyc).append(" ")
				.append(" and DOCT_ID IN(").append(dt ? "155" : "4,5,6,135").append(") and ").append(STATUSES).append("  ")
				.append(officeScope(org));
		return q.toString();
	}

	/** was branch 1000262: every MR document of the billing cycle in the office scope, direct insert (statuses without 58) */
	private void showAll(int recID, int billcyc, int org) {
		DB.executeUpdateEx("DELETE FROM mr_cp_tab2 WHERE mr_cp_tab1_id = ?", new Object[] { recID }, null);
		String q = " insert into mr_cp_tab2 (MR_CP_TAB1_ID,DOC_ID, BATCHNO, SUBDIV, TYPE, STATUS, SCHEDULED_DATE, ACTUAL_DATE, MR_DOCS_ID_REF , MR_CP_TAB2_ID, "
				+ "ISSELECTED, ISACTIVE, CREATED, CREATEDBY, UPDATED, UPDATEDBY, AD_CLIENT_ID, AD_ORG_ID,SUBMITTEDBY,FINALIZEDBY,TOTAL_CUSTOMERS,ENTERED_RECORDS) "
				+ " select /*+ INDEX (TBL_DOC_INDEX TBL_DOCINDEX_INDEX) */   " + recID + " as MR_CP_TAB1_ID,  doc_id,  B_NO as batchno, OU_CODE as subdiv, "
				+ " doct_name as type, docs_name as status,  "
				+ " (select ubsd_mrfinaldate from tbl_billingscheduledetail where ubsd_doc_id_ref = (select doc_id from tbl_doc_index where doc_doct_id_ref = 41 "
				+ "and doc_billcyc_id_ref = " + billcyc + " ) and ubsd_b_id_ref = doce_b_id_ref ) as scheduled_date,  "
				+ " case when docs_id = 6 then to_date((select to_char(max(doch_timeStamp),'dd/mm/yyyy') from tbl_doc_history where doch_doc_id_ref = doc_id),'dd/mm/yyyy') else null end as ACTUAL_DATE ,  "
				+ " DOCS_ID as MR_DOCS_ID_REF,  MR_CP_TAB2_ID.nextval,  'N',  'Y', sysdate, 0, sysdate, 0, 0, 0  ,  "
				+ submittedFinalizedBy()
				+ "  GREATEST(NVL(UMRM_NOOFMRRECORDS,0),NVL(UMRM_MRRECORDSENTERED,0)) UMRM_NOOFMRRECORDS, UMRM_MRRECORDSENTERED "
				+ fromJoins()
				+ "  LEFT OUTER JOIN TBL_MRMASTER ON UMRM_DOC_ID_REF = DOC_ID AND UMRM_VERSION = DOC_CURRENTVERSION "
				+ "where     DOCE_CUST_ID_REF = 0 and DOCE_CONSUMERNO = 0 and doc_billcyc_id_ref = " + billcyc + " "
				+ " and DOCT_ID IN(4,5,6,135) and DOCS_ID IN(1,2,3,4,5,6,7,17 )  " + officeScope(org);
		DB.executeUpdateEx(q, null);
		newButtonRow(recID, false);
	}

	/** delete + insert the button row (MR_CP_TAB3 / DT_CP_TAB3), all buttons '' and BTNSTS 0 */
	private static void newButtonRow(int recID, boolean dt) {
		String t = dt ? "DT_CP_TAB3" : "mr_cp_tab3";
		DB.executeUpdateEx("DELETE FROM " + t + " WHERE mr_cp_tab1_id = ?", new Object[] { recID }, null);
		DB.executeUpdateEx("INSERT INTO " + t + " (GENERATE_PRE_ENTER,KEYPUNCH_MR,IMPORT_SOFTCOPY,VIEW_DETAILS,FINALIZE_MR,ALLOW_EDIT,ISACTIVE,CREATED,"
				+ "CREATEDBY,UPDATED,UPDATEDBY,AD_CLIENT_ID,AD_ORG_ID," + (dt ? "DT_CP_TAB3_ID" : "MR_CP_TAB3_ID") + ",BTNSTS,MR_CP_TAB1_ID) "
				+ "VALUES ('','','','','','','Y',sysdate,0,sysdate,0,0,0,mr_cp_tab3_id.nextval ,0,?)", new Object[] { recID }, null);
	}

	private static String submittedFinalizedBy() {
		return " (SELECT ''||TO_CHAR(DOCH_TIMESTAMP,'DD-MM-YYYY HH:MI AM')||'  BY  ' FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND "
				+ "DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = 3)||NVL((SELECT UPPER(NAME) FROM AD_USER WHERE AD_USER_ID =  "
				+ "(SELECT DOCH_USR_ID_REF FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = 3)),'') SUBMITTEDBY, "
				+ " (SELECT ''||TO_CHAR(DOCH_TIMESTAMP,'DD-MM-YYYY HH:MI AM')||'  BY  ' FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND "
				+ "DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = 6)||NVL((SELECT NAME FROM AD_USER WHERE AD_USER_ID =  "
				+ "(SELECT DOCH_USR_ID_REF FROM TBL_DOC_HISTORY WHERE DOCH_DOC_ID_REF = DOC_ID AND DOCH_VERSION = DOC_CURRENTVERSION AND DOCH_DOCS_ID_REF = 6)),'')  FINALIZEDBY, ";
	}

	private static String fromJoins() {
		return " from  tbl_doc_entities  INNER JOIN TBL_MD_BATCHES ON B_ID = DOCE_B_ID_REF INNER JOIN TBL_MD_OPERATIONUNITS ON OU_ID = DOCE_OU_ID_REF "
				+ " inner join  tbl_doc_index  on  tbl_doc_entities.doce_doc_id_ref=tbl_doc_index.doc_id  inner join  tbl_doc_status  on  "
				+ "tbl_doc_index.doc_docs_id_ref=tbl_doc_status.docs_id   inner join  tbl_doc_types  on  tbl_doc_index.doc_doct_id_ref=tbl_doc_types.doct_id  "
				+ "inner join  tbl_md_billingcycles  on  tbl_doc_index.doc_billcyc_id_ref=tbl_md_billingcycles.billcyc_id    ";
	}

	/** documents of the user's OU (code pattern), of 11800 for OU 11600, and of the OU subsets */
	private static String officeScope(int org) {
		return " and ( doc_ou_id_ref in  (SELECT ou_id FROM tbl_md_operationunits ou  WHERE ''||ou_code like "
				+ " (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code=" + org + ") ) "
				+ "	OR doc_ou_id_ref in  (SELECT ou_id FROM tbl_md_operationunits ou  WHERE ''||ou_code like "
				+ " (SELECT REPLACE(''||ou_code,'0','_') FROM tbl_md_operationunits WHERE ou_code= CASE WHEN " + org + " = 11600 THEN 11800 END) ) "
				+ " OR (doc_ou_id_ref in  (SELECT ou_id FROM tbl_md_operationunits ou  WHERE ''||ou_code in  (SELECT REPLACE(''||OUS_SUBSET,'0','_') "
				+ "FROM TBL_MD_OU_SUBSET WHERE OUS_OU_ID_REF in (Select ou_id FROM tbl_md_operationunits WHERE ou_code = " + org + "))) ))";
	}

	/** { ? = call FNC_EXECUTE_QUERY(sql) } on an auto-commit connection (Compiere pbl_str_StartTransaction_Fnc_ReturnString) */
	private String executeQuery(String sql) throws SQLException {
		String trxName = Trx.createTrxName("MRFilter");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			Connection conn = trx.getConnection();
			CallableStatement cs = null;
			String ret;
			try {
				cs = conn.prepareCall("{ ? = call FNC_EXECUTE_QUERY(?) }");
				cs.registerOutParameter(1, Types.VARCHAR);
				cs.setString(2, sql);
				cs.execute();
				ret = cs.getString(1);
			} finally {
				DB.close(cs);
			}
			trx.commit(true);
			return ret;
		} catch (SQLException e) {
			trx.rollback();
			log.log(Level.SEVERE, "FNC_EXECUTE_QUERY", e);
			throw e;
		} finally {
			trx.close();
		}
	}

	private static int toInt(Object o) {
		if (o instanceof Number)
			return ((Number) o).intValue();
		try {
			return o == null ? 0 : Integer.parseInt(o.toString().trim());
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}
