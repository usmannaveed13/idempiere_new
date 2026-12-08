package com.lesco.process.process.cs;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.model.MProcess;
import org.compiere.model.MTable;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Env;

import com.lesco.process.util.cs.TransReportLauncher;
import com.lesco.process.util.cu.CuQueueButtons;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_TransReports</code> (E:\cs). One class serves 10 AD_Process rows; the branch is
 * chosen by AD_Process_ID. Ported branches (all four that the Compiere class has):
 * <ul>
 * <li>1001289 cs_queue_printTrasaction: Customer Services Queue "Print Transaction" (table CS_Queue)</li>
 * <li>1001335 CSFinalizeprntTrns: Finalized Queue (table CS_FQueue), same type to report map as 1001289</li>
 * <li>1001307 customerupdate_prntTran: Customer Update Queue (table CUQueue)</li>
 * <li>1001315 cashadj_Que: Cash Adjustment Queue (table CAQ_DETAIL)</li>
 * </ul>
 * The other AD_Process rows that use this class (1001425, 1001433, 1001435, 1001443, 1001427, 1000643) have NO branch in Compiere
 * (it would end in a NullPointerException); they answer "Print not yet ported for &lt;process value&gt;".
 * <p>
 * Each branch reads the FIRST selected row (document id, transaction type), maps the type to the AD_Process_ID of a report and
 * starts it with the parameter DOC_ID (Compiere <code>pi.startReport</code>, here {@link TransReportLauncher}).
 * Compiere and iDempiere share the same database: no table or Application Dictionary change is needed.
 */
public class TransReports extends SvrProcess {

	/** type (lower case) -> report AD_Process_ID; 0 = "Report is yet incomplete" */
	private static final Map<String, Integer> CS_QUEUE_REPORTS = new HashMap<>();
	private static final Map<String, Integer> CU_QUEUE_REPORTS = new HashMap<>();
	private static final Map<String, Integer> CASH_ADJ_REPORTS = new HashMap<>();
	static {
		// pid 1001289 and 1001335 (identical in Compiere)
		CS_QUEUE_REPORTS.put("bill instalment", 0); // Compiere: "RtnError: Report is  yet incomplete"
		CS_QUEUE_REPORTS.put("cp-52", 1001293);
		CS_QUEUE_REPORTS.put("due date extension", 1001291);
		CS_QUEUE_REPORTS.put("ptv fee adjustment", 1001295);
		CS_QUEUE_REPORTS.put("paid bill correction", 1001297);
		CS_QUEUE_REPORTS.put("segregation", 1001299);
		CS_QUEUE_REPORTS.put("wapda employee free supply", 1001301);
		CS_QUEUE_REPORTS.put("withdrawal of instalment", 0); // Compiere: "RtnError: Report is  yet incomplete"
		CS_QUEUE_REPORTS.put("withdrawl of lps", 1001303);
		CS_QUEUE_REPORTS.put("wrong reading correction", 1001305);
		// pid 1001307
		CU_QUEUE_REPORTS.put("change of name (ownership)", 1001309);
		CU_QUEUE_REPORTS.put("correction of name/contacts", 1001305); // as in Compiere (same id as Wrong Reading Correction)
		CU_QUEUE_REPORTS.put("correction of reference no", 1001313);
		CU_QUEUE_REPORTS.put("new connection application", 1001337);
		// pid 1001315
		CASH_ADJ_REPORTS.put("iot posting", 1001317);
		CASH_ADJ_REPORTS.put("advice of court order", 1001319);
		CASH_ADJ_REPORTS.put("security adjustment", 1001321);
		CASH_ADJ_REPORTS.put("security repayment", 1001323);
		CASH_ADJ_REPORTS.put("journal adjustment", 1001325);
		CASH_ADJ_REPORTS.put("un-identified cash deletion", 1001327);
		CASH_ADJ_REPORTS.put("un-identified cash posting", 1001329);
		CASH_ADJ_REPORTS.put("reversal of iot", 1001331);
		CASH_ADJ_REPORTS.put("with drawal of court order", 1001333);
	}

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		int recId = getRecord_ID();
		switch (pid) {
		case 1001289:
			return print(recId, "SELECT doc_id, UPDATETYPE FROM CS_Queue WHERE SELECTED='Y' AND CS_QUEUEFILTER_ID=?", CS_QUEUE_REPORTS);
		case 1001335:
			return print(recId, "SELECT doc_id, UPDATETYPE FROM CS_FQueue WHERE SELECTED='Y' AND CS_QUEUEFILTER_ID=?", CS_QUEUE_REPORTS);
		case 1001307:
			// the button sits on the CUQueue_Buttons tab: its Record_ID is CUQUEUE_BUTTONS_ID -> filter id (as the other CU Queue buttons)
			String table = getTable_ID() > 0 ? MTable.getTableName(getCtx(), getTable_ID()) : null;
			return print(CuQueueButtons.filterId(table, recId), "SELECT DOC_ID, UPDATETYPE FROM CUQueue WHERE SELECTED='Y' AND CUQUEUE_FILTER_ID=?",
					CU_QUEUE_REPORTS);
		case 1001315:
			return print(recId, "SELECT RECORD_ID, ADJUSTMENTTYPE FROM CAQ_DETAIL WHERE ACTIVECAQ='Y' AND TABLE_ID=?", CASH_ADJ_REPORTS);
		default:
			MProcess p = MProcess.get(Env.getCtx(), pid);
			return "Print not yet ported for " + (p == null ? String.valueOf(pid) : p.getValue());
		}
	}

	private String print(int recId, String sql, Map<String, Integer> reports) {
		// Compiere read the first selected row without ORDER BY (the button is enabled for exactly one selected row)
		List<Object> row = DB.getSQLValueObjectsEx(null, sql, recId);
		if (row == null || row.size() < 2 || !(row.get(0) instanceof Number))
			throw new AdempiereException("Please select a transaction first (nothing selected, or no document id).");
		int docId = ((Number) row.get(0)).intValue();
		String type = row.get(1) == null ? "" : row.get(1).toString().trim();
		Integer report = reports.get(type.toLowerCase());
		log.info("Print transaction: process=" + getProcessInfo().getAD_Process_ID() + " filter=" + recId + " doc=" + docId + " type=" + type
				+ " report process=" + report);
		if (report == null)
			throw new AdempiereException("No print report is defined for transaction type '" + type + "'.");
		if (report == 0)
			throw new AdempiereException("Report is yet incomplete"); // Compiere text
		TransReportLauncher.start(getProcessInfo(), report, docId, getAD_User_ID());
		return "Report " + report + " started for document " + docId + " (" + type + ")";
	}
}
