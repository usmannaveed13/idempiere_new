package com.lesco.process.process.cs;

import java.sql.CallableStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Trx;

import com.lesco.process.util.BillInstalment;
import com.lesco.process.util.ProcessWindowRefresh;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_MDICH_StateManager</code> (E:\cs\pbl_cls_MDICH_StateManager.java), buttons of the
 * "Change MDI History" windows 1001173 / 1001175 (Record_ID = CS_PANELFILTER_ID):
 * <ul>
 * <li>1002705 Show: old peak / off-peak MDI of the chosen billing month from TBL_MRHISTORY (MH_MDI_SET2 / MH_MDI_SET1) into the form, new
 * values cleared, Submit enabled ("No history available for this month" when there is no reading)</li>
 * <li>1002707 Submit: Oracle FNC_MDI_CORRECTION_HIS_SUBMIT(rec, ou, user); "Submit Successfully" = commit and refresh (Compiere did not
 * close the window), anything else = rollback and show the returned text</li>
 * </ul>
 * Intended differences: no billing month chosen gives a clear message (Compiere: a number parse error); a database error is shown and
 * nothing is kept.
 */
public class MdichStateManager extends SvrProcess {

	public static final int PROCESS_SHOW = 1002705;
	public static final int PROCESS_SUBMIT = 1002707;
	private static final String FUNCTION = "FNC_MDI_CORRECTION_HIS_SUBMIT";

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		int recID = getRecord_ID();
		if (log.isLoggable(Level.INFO))
			log.info("pid=" + pid + " CS_PANELFILTER_ID=" + recID + " user=" + getAD_User_ID());
		if (pid == PROCESS_SHOW)
			return show(recID);
		if (pid == PROCESS_SUBMIT)
			return submit(recID);
		return CSPanelFilterButton.NOT_PORTED;
	}

	/** was doIt branch 1002705 */
	private String show(int recID) {
		List<Object> r = DB.getSQLValueObjectsEx(null, "SELECT BILLCYC, CUST_ID_REF, isvd FROM cs_change_mdi_history WHERE CS_PANELFILTER_ID = ?",
				recID);
		if (r == null || r.isEmpty())
			throw new AdempiereException("Error Code(5011): No. Record Exsisted.");
		if (r.get(0) == null || r.get(0).toString().trim().isEmpty())
			throw new AdempiereException("Please select the billing month first.");
		int billcyc;
		try {
			billcyc = Integer.parseInt(r.get(0).toString().trim());
		} catch (NumberFormatException e) {
			throw new AdempiereException("Invalid billing month: " + r.get(0));
		}
		int custId = r.get(1) instanceof Number ? ((Number) r.get(1)).intValue() : 0;

		int count = DB.getSQLValueEx(null, "SELECT COUNT(*) FROM tbl_mrhistory WHERE mh_billcyc_id_ref = ? AND mh_cust_id_ref = ?", billcyc, custId);
		if (count == 0)
			return "No history available for this month";
		List<Object> mdi = DB.getSQLValueObjectsEx(null, "SELECT NVL(MH_MDI_SET1,0), NVL(MH_MDI_SET2,0) FROM tbl_mrhistory "
				+ "WHERE mh_billcyc_id_ref = ? AND mh_cust_id_ref = ?", billcyc, custId);
		int oldOffpeak = ((Number) mdi.get(0)).intValue(); // Compiere: getInt of the first row
		int oldPeak = ((Number) mdi.get(1)).intValue();

		DB.executeUpdateEx("UPDATE cs_change_mdi_history SET old_offpeak_mdi = ?, old_peak_mdi = ?, NEW_PEAK_MDI = NULL, NEW_OFFPEAK_MDI = NULL "
				+ "WHERE CS_PANELFILTER_ID = ?", new Object[] { oldOffpeak, oldPeak, recID }, null);
		DB.executeUpdateEx("UPDATE cs_cng_mdi_his_button SET submit = 'Y' WHERE cs_panelfilter_id = ?", new Object[] { recID }, null);
		ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo()); // Compiere: pi.refreshWindow(2), (3), (4)
		return "";
	}

	/** was doIt branch 1002707 */
	private String submit(int recID) {
		int userId = getAD_User_ID();
		int ouId = BillInstalment.officeOf(userId);
		String trxName = Trx.createTrxName("CMHSubmit");
		Trx trx = Trx.get(trxName, true);
		String ret;
		try {
			trx.start();
			log.info(FUNCTION + "(" + recID + "," + ouId + "," + userId + ")");
			CallableStatement cs = null;
			try {
				cs = trx.getConnection().prepareCall("{ ? = call " + FUNCTION + "(?,?,?) }");
				cs.registerOutParameter(1, Types.VARCHAR);
				cs.setInt(2, recID);
				cs.setInt(3, ouId);
				cs.setInt(4, userId);
				cs.execute();
				ret = cs.getString(1);
			} finally {
				DB.close(cs);
			}
			if ("Submit Successfully".equals(ret)) {
				trx.commit(true);
			} else {
				trx.rollback();
				throw new AdempiereException(ret == null || ret.trim().isEmpty() ? FUNCTION + " returned no result. Nothing was changed." : ret);
			}
		} catch (SQLException e) {
			trx.rollback();
			log.log(Level.SEVERE, FUNCTION + " " + recID, e);
			throw new AdempiereException("Database error, nothing was changed: " + e.getMessage(), e);
		} finally {
			trx.close();
		}
		ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo()); // Compiere: pi.refreshWindow(2)..(5)
		final String msg = "Submited Successfully";
		// the process message of a window button is not shown as a popup here: show it like the other Submits (window stays open, as Compiere)
		try {
			org.adempiere.webui.apps.AEnv.executeAsyncDesktopTask(
					() -> org.zkoss.zk.ui.util.Clients.showNotification(msg, "info", null, "middle_center", 4000));
		} catch (Exception e) {
			log.log(Level.WARNING, "Could not show the message", e);
		}
		return msg;
	}
}
