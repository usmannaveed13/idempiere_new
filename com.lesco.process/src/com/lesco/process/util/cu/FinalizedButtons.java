package com.lesco.process.util.cu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.logging.Level;

import org.adempiere.exceptions.AdempiereException;
import org.compiere.util.CLogger;
import org.compiere.util.DB;
import org.compiere.util.Env;

/**
 * Button state of window 1000329 "Finalized Customer Updates": FINALIZED_BUTTONS.UPDATETYPE / STATUS / NO_OF_REC of a filter. The
 * read-only logic of the buttons (AD_Field) uses them: Re-Open needs UPDATETYPE 'New Connection Application' and STATUS 'Rejected
 * Application', View Details needs NO_OF_REC = 1.
 * <p>
 * {@link #update(int)} is the logic of Compiere's callout <code>org.compiere.model.cls_Callout4U.pbl_str_Finalized_CU</code>
 * (Compiere.jar, decompiled; column FINALIZED_DETAIL.SELECTED): exactly one ticked row -&gt; its type / status and NO_OF_REC = 1, else
 * '' / '' / 0.
 */
public final class FinalizedButtons {

	private static final CLogger log = CLogger.getCLogger(FinalizedButtons.class);

	public static final String TABLE_BUTTONS = "finalized_buttons";
	/** AD_Sequence name of the table (exact case, read by iDempiere's DB.getNextID) */
	private static final String ADSEQ_BUTTONS = "finalized_buttons";

	private FinalizedButtons() {
	}

	/** was the callout's count + "update finalized_buttons set UPDATETYPE=.., STATUS=.., NO_OF_REC=.. where FINALIZED_FILTER_ID=.." */
	public static void update(int filterId) {
		int count = DB.getSQLValue(null, "select count(*) from finalized_detail where SELECTED='Y' AND FINALIZED_FILTER_ID=?", filterId);
		String type = "", status = "";
		if (count == 1) {
			PreparedStatement ps = null;
			ResultSet rs = null;
			try {
				ps = DB.prepareStatement("select UPDATETYPE, STATUS from finalized_detail where SELECTED='Y' AND FINALIZED_FILTER_ID=?", null);
				ps.setInt(1, filterId);
				rs = ps.executeQuery();
				if (rs.next()) {
					type = rs.getString(1);
					status = rs.getString(2);
				}
			} catch (Exception e) {
				log.log(Level.SEVERE, "finalized_detail selection", e); // Compiere: printStackTrace
			} finally {
				DB.close(rs, ps);
			}
		}
		DB.executeUpdateEx("update finalized_buttons set UPDATETYPE=?, STATUS=?, NO_OF_REC=? WHERE FINALIZED_FILTER_ID=?",
				new Object[] { type == null ? "" : type, status == null ? "" : status, count == 1 ? 1 : 0, filterId }, null);
	}

	/**
	 * iDempiere: the Buttons tab is a child tab of the filter (TabLevel 1). Compiere's Consolidated View created its row together with the
	 * filter; here it is created when missing (id from AD_Sequence "finalized_buttons", like a row saved in the window). Ids that are
	 * already used are skipped (on LESCO the AD_Sequence row is behind the data).
	 */
	public static void ensureRow(int filterId, int clientId, int orgId, int userId) {
		if (DB.getSQLValue(null, "SELECT COUNT(*) FROM finalized_buttons WHERE finalized_filter_id = ?", filterId) > 0)
			return;
		int id = 0;
		for (int i = 0; i < 1000; i++) {
			id = DB.getNextID(Env.getCtx(), ADSEQ_BUTTONS, null);
			if (id <= 0)
				throw new AdempiereException("No ID for FINALIZED_BUTTONS (AD_Sequence " + ADSEQ_BUTTONS + ")");
			if (DB.getSQLValue(null, "SELECT COUNT(*) FROM finalized_buttons WHERE finalized_buttons_id = ?", id) == 0)
				break;
			id = 0;
		}
		if (id <= 0)
			throw new AdempiereException("AD_Sequence " + ADSEQ_BUTTONS + " is behind FINALIZED_BUTTONS. Ask the DBA to advance it.");
		DB.executeUpdateEx("INSERT INTO finalized_buttons (finalized_buttons_id, finalized_filter_id, ad_client_id, ad_org_id, isactive, created,"
				+ " createdby, updated, updatedby, no_of_rec, reopen, viewdetails, print, select_all, unselect_all)"
				+ " VALUES (?, ?, ?, ?, 'Y', SYSDATE, ?, SYSDATE, ?, 0, 'N', 'N', 'N', 'N', 'N')",
				new Object[] { id, filterId, clientId, orgId, userId, userId }, null);
	}

	/**
	 * Record_ID of a button -&gt; FINALIZED_FILTER_ID. Compiere (Consolidated View, all tabs level 0) passed the filter id; in iDempiere the
	 * buttons are on the Buttons tab, whose Record_ID is the FINALIZED_BUTTONS_ID. Any other Record_ID is used as it is.
	 */
	public static int filterId(String tableName, int recId) {
		if (tableName != null && tableName.equalsIgnoreCase(TABLE_BUTTONS)) {
			int id = DB.getSQLValue(null, "SELECT finalized_filter_id FROM finalized_buttons WHERE finalized_buttons_id = ?", recId);
			if (id > 0)
				return id;
		}
		return recId;
	}
}
