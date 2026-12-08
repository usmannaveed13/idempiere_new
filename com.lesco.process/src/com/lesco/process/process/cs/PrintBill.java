package com.lesco.process.process.cs;

import java.sql.CallableStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.adempiere.webui.apps.AEnv;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Trx;
import org.zkoss.zk.ui.Executions;

/**
 * Port of Compiere <code>org.compiere.cs.Pbl_cls_Printbill</code> (E:\cs\Pbl_cls_Printbill.java), Customer Services Panel button "Print Bill"
 * (column DUPLICATE_BILL, AD_Process 1000362; Record_ID = CS_PANELFILTER_ID of the panel).
 * <ol>
 * <li>Oracle FNC_SET_REVISEDBILL(panel id). Compiere ran it on an auto-commit connection (pbl_str_StartTransaction_Fnc_ReturnString without a
 * started transaction, read from Compiere.jar bytecode), so whatever the function changed is committed, whatever it returns. Kept.</li>
 * <li>Result "1": the LESCO bill page <code>http://192.168.0.135:8090/CIBS_Bill.aspx?CustID=&lt;CUSTOMER_NO of CS_CUSTOMERDETAILS&gt;</code>
 * is opened. Compiere started Microsoft Edge on the PC; here it opens in a new browser tab (UI converted). The page is on the LESCO
 * internal server: it opens only from a PC inside the LESCO network, as before.</li>
 * <li>Other result: "Problem in printing bill." (Compiere returned it as message).</li>
 * </ol>
 */
public class PrintBill extends SvrProcess {

	public static final int PROCESS_ID = 1000362;
	private static final String FUNCTION = "FNC_SET_REVISEDBILL";
	/** Compiere OpenRevisedBill */
	static final String BILL_URL = "http://192.168.0.135:8090/CIBS_Bill.aspx?CustID=";

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		int recID = getRecord_ID();
		if (pid != PROCESS_ID)
			return CSPanelFilterButton.NOT_PORTED;
		String custNo = DB.getSQLValueStringEx(null, "SELECT CUSTOMER_NO FROM CS_CUSTOMERDETAILS WHERE CS_PANELFILTER_ID = ?", recID);
		if (log.isLoggable(Level.INFO))
			log.info(FUNCTION + "(" + recID + ") customer=" + custNo);

		String ret;
		String trxName = Trx.createTrxName("PrintBill");
		Trx trx = Trx.get(trxName, true);
		try {
			trx.start();
			CallableStatement cs = null;
			try {
				cs = trx.getConnection().prepareCall("{ ? = call " + FUNCTION + "(?) }");
				cs.registerOutParameter(1, Types.VARCHAR);
				cs.setInt(2, recID);
				cs.execute();
				ret = cs.getString(1);
			} finally {
				DB.close(cs);
			}
			trx.commit(true); // Compiere: auto-commit connection
		} catch (SQLException e) {
			trx.rollback();
			log.log(Level.SEVERE, FUNCTION + " " + recID, e);
			throw new AdempiereException("Database error, nothing was changed: " + e.getMessage(), e);
		} finally {
			trx.close();
		}

		if (!"1".equals(ret == null ? null : ret.trim()))
			throw new AdempiereException("Problem in printing bill.");
		if (custNo == null || custNo.trim().isEmpty())
			throw new AdempiereException("No customer on the panel. Press Details first.");
		final String url = BILL_URL + custNo.trim();
		try {
			AEnv.executeAsyncDesktopTask(() -> Executions.getCurrent().sendRedirect(url, "_blank"));
		} catch (Exception e) {
			log.log(Level.WARNING, "Could not open " + url, e);
			return "Bill prepared. Open it here: " + url;
		}
		return "";
	}
}
