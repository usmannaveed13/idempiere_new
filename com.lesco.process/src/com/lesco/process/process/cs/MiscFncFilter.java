package com.lesco.process.process.cs;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Types;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.process.SvrProcess;
import org.compiere.util.DB;
import org.compiere.util.Trx;

import com.lesco.process.util.BillInstalment;
import com.lesco.process.util.ProcessWindowRefresh;

/**
 * Port of Compiere <code>org.compiere.cs.pbl_cls_MISC_FNCFilter</code> (E:\cs\pbl_cls_MISC_FNCFilter.java). Generic: every button using this
 * class calls the Oracle function <code>FNC_MISC_FILTER(process, user, ou, record)</code>, which does the work for its AD_Process_ID
 * (1002852 "Show Record" of window 1000422 WE Free Supply: employee data from the ERP view VU_ERPUSERS by ERP number; also 1002846, 1002786,
 * 1002798 of other windows). Result "1" = commit and refresh the window, anything else = rollback and show the returned text.
 * <p>
 * OU = TBL_USERS.UUSR_OU_ID_REF of the user (0 when not found), as in Compiere. A database error (e.g. the function is INVALID) rolls
 * back and is shown; Compiere's helper printed it.
 */
public class MiscFncFilter extends SvrProcess {

	private static final String FUNCTION = "FNC_MISC_FILTER";

	@Override
	protected void prepare() {
	}

	@Override
	protected String doIt() throws Exception {
		int pid = getProcessInfo().getAD_Process_ID();
		int recID = getRecord_ID();
		int userId = getAD_User_ID();
		int ouId = BillInstalment.officeOf(userId);
		if (log.isLoggable(Level.INFO))
			log.info(FUNCTION + "(" + pid + "," + userId + "," + ouId + "," + recID + ")");

		String trxName = Trx.createTrxName("MiscFncFilter");
		Trx trx = Trx.get(trxName, true);
		String ret;
		try {
			trx.start();
			ret = call(trx, pid, userId, ouId, recID);
			if ("1".equals(ret == null ? null : ret.trim())) {
				trx.commit(true);
			} else {
				trx.rollback();
				throw new AdempiereException(ret == null || ret.trim().isEmpty() ? FUNCTION + " returned no result. Nothing was changed." : ret);
			}
		} catch (SQLException e) {
			trx.rollback();
			log.log(Level.SEVERE, FUNCTION + " " + pid + " / " + recID, e);
			throw new AdempiereException("Database error, nothing was changed: " + e.getMessage(), e);
		} finally {
			trx.close();
		}
		// Compiere: pi.refreshWindow(1) / (2)
		ProcessWindowRefresh.refreshAllTabsAndDisplay(getProcessInfo());
		return "";
	}

	/** { ? = call FNC_MISC_FILTER(pid,user,ou,rec) } on the transaction connection (Compiere ReturnString3) */
	private static String call(Trx trx, int pid, int userId, int ouId, int recID) throws SQLException {
		Connection conn = trx.getConnection();
		CallableStatement cs = null;
		try {
			cs = conn.prepareCall("{ ? = call " + FUNCTION + "(?,?,?,?) }");
			cs.registerOutParameter(1, Types.VARCHAR);
			cs.setInt(2, pid);
			cs.setInt(3, userId);
			cs.setInt(4, ouId);
			cs.setInt(5, recID);
			cs.execute();
			return cs.getString(1);
		} finally {
			DB.close(cs);
		}
	}
}
