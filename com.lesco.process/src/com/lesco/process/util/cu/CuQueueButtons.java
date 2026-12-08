package com.lesco.process.util.cu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Env;

/**
 * Button state of the Customer Updates Queue (window 1000304): CUQUEUE_BUTTONS.SELECTEDRECORDS / SELECTION_CODE of a filter. The
 * read-only logic of the buttons (AD_Column) uses them, e.g. Approve / Allow Edit: SELECTEDRECORDS &gt;= 1 and SELECTION_CODE = 3, Edit:
 * exactly 1 and code 4, View Details: exactly 1 and code not 0 / 5 / 6.
 * <p>
 * {@link #update(int)} is the logic of Compiere's callout <code>org.compiere.model.cls_Callout4U.pbl_str_callout4CUQUEUE_Select</code>
 * (Compiere.jar, decompiled; column CUQUEUE.SELECTED), unchanged. Codes: 1 = applications Submitted Application, 2 = applications
 * Re-opened, 3 = updates Submitted, 4 = updates Editing Allowed, 5 = 1 and 2 mixed, 6 = 1 and 3 mixed, 0 = any other mix, -1 = nothing
 * selected.
 */
public final class CuQueueButtons {

	private static final CLogger log = CLogger.getCLogger(CuQueueButtons.class);

	public static final String TABLE_BUTTONS = "CUQueue_Buttons";
	/** AD_Sequence name of the table (exact case, read by iDempiere's DB.getNextID) */
	private static final String ADSEQ_BUTTONS = "CUQueue_Buttons";

	/** the update types the callout knows (compared ignoring case) */
	private static final List<String> UPDATE_TYPES = Arrays.asList("Connection Activation", "Correction of Name/Contacts",
			"Correction of Reference No", "Change of Name (Ownership)", "Change of Tariff/Load", "Miscellaneous Updates",
			"Change of Meter Information", "Un-Registered Consumers", "Change of ED & Govt. Dept", "Change of Feeder & Transformer",
			"CORPORATE BILLING", "Bank Guarantee", "Meter/Service Rent Updation", "FBR Tax Exemption", "Zero Rated Addition Deletion",
			"Occupant CNIC", "Change of AMI");

	/** next SELECTION_CODE by [previous code 1..6][current code 0..4], from the Compiere callout */
	private static final int[][] NEXT = {
			/* 1 */ { 0, 1, 5, 6, 0 },
			/* 2 */ { 0, 5, 2, 0, 0 },
			/* 3 */ { 0, 6, 0, 3, 0 },
			/* 4 */ { 0, 0, 0, 0, 4 },
			/* 5 */ { 0, 5, 5, 0, 0 },
			/* 6 */ { 0, 6, 0, 6, 0 } };

	private CuQueueButtons() {
	}

	/** @return { SELECTEDRECORDS, SELECTION_CODE } of the selected CUQUEUE rows of the filter */
	public static int[] state(int filterId) {
		int code = -1, count = 0;
		PreparedStatement ps = null;
		ResultSet rs = null;
		try {
			ps = DB.prepareStatement("select UPDATETYPE,STATUS from cuqueue where SELECTED='Y' and cuqueue_filter_id=?", null);
			ps.setInt(1, filterId);
			rs = ps.executeQuery();
			while (rs.next()) {
				count++;
				int current = current(rs.getString(1), rs.getString(2));
				if (code == -1)
					code = current;
				else if (code >= 1 && code <= 6)
					code = NEXT[code - 1][current];
				// code 0 stays 0 (Compiere has no branch for 0)
			}
		} catch (Exception e) {
			log.log(Level.SEVERE, "CUQUEUE selection", e); // Compiere: printStackTrace, the update below still runs
		} finally {
			DB.close(rs, ps);
		}
		return new int[] { count, code };
	}

	/** code of one selected row */
	private static int current(String type, String status) {
		type = type == null ? "" : type;
		status = status == null ? "" : status;
		if (type.equalsIgnoreCase("New Connection Application") && status.equalsIgnoreCase("Submitted Application"))
			return 1;
		if (type.equalsIgnoreCase("New Connection Application") && status.equalsIgnoreCase("Re-opened"))
			return 2;
		boolean update = false;
		for (String t : UPDATE_TYPES)
			if (t.equalsIgnoreCase(type))
				update = true;
		if (update && status.equalsIgnoreCase("Submitted"))
			return 3;
		if (update && status.equalsIgnoreCase("Editing Allowed"))
			return 4;
		return 0;
	}

	/** was the callout's "update cuqueue_buttons set SELECTEDRECORDS=..,SELECTION_CODE=.. where cuqueue_filter_id=.." (autocommit) */
	public static int[] update(int filterId) {
		int[] s = state(filterId);
		DB.executeUpdateEx("update cuqueue_buttons set SELECTEDRECORDS=?, SELECTION_CODE=? where cuqueue_filter_id=?",
				new Object[] { s[0], s[1], filterId }, null);
		return s;
	}

	/**
	 * iDempiere: the Buttons tab is a child tab of the filter (TabLevel 1). Compiere's Consolidated View created its row together with the
	 * filter; here it is created when missing (id from AD_Sequence "CUQueue_Buttons", like a row saved in the window).
	 */
	public static void ensureRow(int filterId, int clientId, int orgId, int userId) {
		if (DB.getSQLValue(null, "SELECT COUNT(*) FROM cuqueue_buttons WHERE cuqueue_filter_id = ?", filterId) > 0)
			return;
		int id = DB.getNextID(Env.getCtx(), ADSEQ_BUTTONS, null);
		if (id <= 0)
			throw new AdempiereException("No ID for CUQUEUE_BUTTONS (AD_Sequence " + ADSEQ_BUTTONS + ")");
		DB.executeUpdateEx("INSERT INTO cuqueue_buttons (cuqueue_buttons_id, cuqueue_filter_id, ad_client_id, ad_org_id, isactive, created,"
				+ " createdby, updated, updatedby, selectedrecords, selection_code) VALUES (?, ?, ?, ?, 'Y', SYSDATE, ?, SYSDATE, ?, 0, -1)",
				new Object[] { id, filterId, clientId, orgId, userId, userId }, null);
	}

	/**
	 * Record_ID of a queue button -&gt; CUQUEUE_FILTER_ID. Compiere (Consolidated View, all tabs level 0) passed the filter id; in iDempiere
	 * the buttons are on the Buttons tab, whose Record_ID is the CUQUEUE_BUTTONS_ID. Any other Record_ID is used as it is.
	 */
	public static int filterId(String tableName, int recId) {
		if (tableName != null && tableName.equalsIgnoreCase(TABLE_BUTTONS)) {
			int id = DB.getSQLValue(null, "SELECT cuqueue_filter_id FROM cuqueue_buttons WHERE cuqueue_buttons_id = ?", recId);
			if (id > 0)
				return id;
		}
		return recId;
	}
}
