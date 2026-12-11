package com.lesco.process.util.cu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Env;

/**
 * Button state of the Customer Security Update Queue (window 1001153): SUQ_QUEUE_BUTTONS.SELECTEDRECORDS / SELECTION_CODE of a filter.
 * Read-only logic of the buttons (AD_Column): Approve <code>@SELECTEDRECORDS@&lt;1|@SELECTION_CODE@!3</code>, Reject
 * <code>@SELECTEDRECORDS@&lt;1 | @SELECTION_CODE@=0|2|4...</code>.
 * <p>
 * {@link #update(int)} is the logic of Compiere's callout <code>org.compiere.model.cls_Callout4U.pbl_str_callout4SecurityUpdate</code>
 * (Compiere.jar, decompiled; column CSU_QUEUE.SELECTED), unchanged: only "Miscellaneous Updates" is known, code 3 = Submitted, 4 =
 * Editing Allowed, 0 = anything else or a mix, -1 = nothing selected. The combination table is the one of the Customer Updates Queue
 * (codes 1 / 2 cannot occur here).
 */
public final class SecurityQueueButtons {

	private static final CLogger log = CLogger.getCLogger(SecurityQueueButtons.class);

	public static final String TABLE_BUTTONS = "SUQ_QUEUE_BUTTONS";
	/** AD_Sequence name of the table (exact case, read by iDempiere's DB.getNextID) */
	private static final String ADSEQ_BUTTONS = "SUQ_QUEUE_BUTTONS";

	/** next SELECTION_CODE by [previous code 1..6][current code 0..4], from the Compiere callout */
	private static final int[][] NEXT = {
			/* 1 */ { 0, 1, 5, 6, 0 },
			/* 2 */ { 0, 5, 2, 0, 0 },
			/* 3 */ { 0, 6, 0, 3, 0 },
			/* 4 */ { 0, 0, 0, 0, 4 },
			/* 5 */ { 0, 5, 5, 0, 0 },
			/* 6 */ { 0, 6, 0, 6, 0 } };

	private SecurityQueueButtons() {
	}

	/** @return { SELECTEDRECORDS, SELECTION_CODE } of the selected CSU_QUEUE rows of the filter */
	public static int[] state(int filterId) {
		int code = -1, count = 0;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("select UPDATETYPE,STATUS from CSU_QUEUE where SELECTED='Y' and cuqueue_filter_id=?", null);
			ps.setInt(1, filterId);
			rs = ps.executeQuery();
			while (rs.next()) {
				count++;
				String type = rs.getString(1) == null ? "" : rs.getString(1);
				String status = rs.getString(2) == null ? "" : rs.getString(2);
				int current = 0;
				if (type.equalsIgnoreCase("Miscellaneous Updates") && status.equalsIgnoreCase("Submitted"))
					current = 3;
				else if (type.equalsIgnoreCase("Miscellaneous Updates") && status.equalsIgnoreCase("Editing Allowed"))
					current = 4;
				if (code == -1)
					code = current;
				else if (code >= 1 && code <= 6)
					code = NEXT[code - 1][current];
				// code 0 stays 0 (Compiere has no branch for 0)
			}
		} catch (Exception e) {
			log.log(Level.SEVERE, "CSU_QUEUE selection", e); // Compiere: printStackTrace, the update below still runs
		} finally {
			DB.close(rs, ps);
		}
		return new int[] { count, code };
	}

	/** was the callout's "update SUQ_QUEUE_BUTTONS set SELECTEDRECORDS=..,SELECTION_CODE=.. where cuqueue_filter_id=.." (autocommit) */
	public static int[] update(int filterId) {
		int[] s = state(filterId);
		DB.executeUpdateEx("update SUQ_QUEUE_BUTTONS set SELECTEDRECORDS=?, SELECTION_CODE=? where cuqueue_filter_id=?",
				new Object[] { s[0], s[1], filterId }, null);
		return s;
	}

	/**
	 * iDempiere: the Buttons tab is a child tab of the filter (TabLevel 1). Compiere's Consolidated View created its row together with the
	 * filter; here it is created when missing (id from AD_Sequence "SUQ_QUEUE_BUTTONS", like a row saved in the window).
	 */
	public static void ensureRow(int filterId, int clientId, int orgId, int userId) {
		if (DB.getSQLValue(null, "SELECT COUNT(*) FROM SUQ_QUEUE_BUTTONS WHERE cuqueue_filter_id = ?", filterId) > 0)
			return;
		int id = DB.getNextID(Env.getCtx(), ADSEQ_BUTTONS, null);
		if (id <= 0)
			throw new AdempiereException("No ID for SUQ_QUEUE_BUTTONS (AD_Sequence " + ADSEQ_BUTTONS + ")");
		DB.executeUpdateEx("INSERT INTO SUQ_QUEUE_BUTTONS (cuqueue_buttons_id, cuqueue_filter_id, ad_client_id, ad_org_id, isactive, created,"
				+ " createdby, updated, updatedby, selectedrecords, selection_code) VALUES (?, ?, ?, ?, 'Y', SYSDATE, ?, SYSDATE, ?, 0, -1)",
				new Object[] { id, filterId, clientId, orgId, userId, userId }, null);
	}

	/**
	 * Record_ID of a queue button -&gt; CUQUEUE_FILTER_ID (SECURITY_UQUEUE_FILTER). Compiere (Consolidated View, all tabs level 0) passed the
	 * filter id; in iDempiere Approve / Reject are on the Buttons tab, whose Record_ID is the CUQUEUE_BUTTONS_ID. Any other Record_ID is
	 * used as it is.
	 */
	public static int filterId(String tableName, int recId) {
		if (tableName != null && tableName.equalsIgnoreCase(TABLE_BUTTONS)) {
			int id = DB.getSQLValue(null, "SELECT cuqueue_filter_id FROM SUQ_QUEUE_BUTTONS WHERE cuqueue_buttons_id = ?", recId);
			if (id > 0)
				return id;
		}
		return recId;
	}
}
